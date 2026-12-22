/**
 * RitmaFit — Estimasi TDEE Adaptif Transparan (100% lokal & deterministik).
 *
 * Rumus dasar:
 *   BMR (Mifflin-St Jeor):
 *     Pria  : 10×kg + 6.25×cm − 5×usia + 5
 *     Wanita: 10×kg + 6.25×cm − 5×usia − 161
 *   TDEE Adaptif:
 *     delta_energi_harian = ((EMA_akhir − EMA_awal) × 7700) / jumlah_hari
 *     TDEE_mentah = rata_rata_asupan_harian − delta_energi_harian
 *     TDEE_adaptif = baseline × (1 − w) + clamp(TDEE_mentah) × w
 *
 * Catatan kejujuran: angka 7700 kkal/kg adalah aproksimasi jaringan lemak/energi,
 * bukan konstanta biologis eksak. Selalu tampilkan tingkat keyakinan/jumlah sampel.
 */

import { daysBetweenLocal } from './units.js';

export const KCAL_PER_KG_APPROX = 7700;

/**
 * Hitung BMR dasar dengan rumus Mifflin-St Jeor.
 */
export function calculateMifflinBmr({ weightKg, heightCm, age, sex = 'male' }) {
  const w = Number(weightKg) || 70;
  const h = Number(heightCm) || 170;
  const a = Number(age) || 28;
  const base = 10 * w + 6.25 * h - 5 * a;
  return Math.round(sex === 'female' ? base - 161 : sex === 'other' ? base - 78 : base + 5);
}

/**
 * Estimasi TDEE adaptif berdasarkan perubahan tren EMA, log asupan (jika ada),
 * dan aktivitas tercatat. Dapat dimatikan atau di-reset pengguna kapan saja.
 */
export function calculateAdaptiveTdee({
  profile,
  trendPoints = [],
  workouts = [],
  intakeLogs = [],
  enabled = true,
  windowDays = 21,
}) {
  const baselineTdee = Math.round(
    Number(profile?.baselineTdee) ||
      calculateMifflinBmr({
        weightKg: profile?.startWeightKg || 70,
        heightCm: profile?.heightCm || 170,
        age: profile?.age || 28,
        sex: profile?.sex || 'male',
      }) * 1.4
  );

  if (!enabled) {
    return {
      enabled: false,
      adaptiveTdee: baselineTdee,
      baselineTdee,
      rawEstimatedTdee: baselineTdee,
      confidence: 'off',
      confidenceLabel: 'Nonaktif',
      sampleDays: 0,
      intakeSource: 'disabled',
      avgIntakeKcal: null,
      avgExerciseKcal: 0,
      energyBalancePerDay: 0,
      emaDeltaKg: 0,
      formulaText: 'Mode adaptif dimatikan — menggunakan Baseline TDEE profil.',
    };
  }

  if (!trendPoints || trendPoints.length < 5) {
    return {
      enabled: true,
      adaptiveTdee: baselineTdee,
      baselineTdee,
      rawEstimatedTdee: baselineTdee,
      confidence: 'low',
      confidenceLabel: 'Data minim (<5 hari)',
      sampleDays: trendPoints?.length || 0,
      intakeSource: 'baseline',
      avgIntakeKcal: Number(profile?.estimatedDailyIntakeKcal) || null,
      avgExerciseKcal: 0,
      energyBalancePerDay: 0,
      emaDeltaKg: 0,
      formulaText: `Menunggu minimal 5 hari data berat. Saat ini memakai baseline ${baselineTdee} kkal.`,
    };
  }

  const latest = trendPoints[trendPoints.length - 1];
  // Ambil titik awal mendekati windowDays ke belakang
  let start = trendPoints[0];
  for (let i = trendPoints.length - 1; i >= 0; i--) {
    const gap = daysBetweenLocal(trendPoints[i].dateKey, latest.dateKey);
    if (gap >= windowDays - 1) {
      start = trendPoints[i];
      break;
    }
  }

  const spanDays = Math.max(1, daysBetweenLocal(start.dateKey, latest.dateKey));
  const emaDeltaKg = latest.ema7 - start.ema7;
  const energyBalancePerDay = (emaDeltaKg * KCAL_PER_KG_APPROX) / spanDays;

  // Hitung rata-rata kalori olahraga tercatat dalam jendela waktu
  const windowWorkouts = (workouts || []).filter((w) => {
    if (!w || !w.dateKey) return false;
    const g = daysBetweenLocal(w.dateKey, latest.dateKey);
    return g >= 0 && g <= spanDays;
  });
  const totalExerciseKcal = windowWorkouts.reduce((acc, w) => acc + (Number(w.kcal) || 0), 0);
  const avgExerciseKcal = Math.round(totalExerciseKcal / spanDays);

  // Hitung rata-rata asupan harian jika tersedia di intakeLogs
  const windowIntake = (intakeLogs || []).filter((l) => {
    if (!l || !l.dateKey || !Number.isFinite(Number(l.kcal))) return false;
    const g = daysBetweenLocal(l.dateKey, latest.dateKey);
    return g >= 0 && g <= spanDays;
  });

  let avgIntakeKcal = baselineTdee;
  let intakeSource = 'baseline_assumed';
  if (windowIntake.length >= 3) {
    const sumIntake = windowIntake.reduce((a, l) => a + Number(l.kcal), 0);
    avgIntakeKcal = Math.round(sumIntake / windowIntake.length);
    intakeSource = 'intake_logs';
  } else if (Number.isFinite(Number(profile?.estimatedDailyIntakeKcal)) && Number(profile.estimatedDailyIntakeKcal) > 800) {
    avgIntakeKcal = Math.round(Number(profile.estimatedDailyIntakeKcal));
    intakeSource = 'profile_estimate';
  } else {
    // Tanpa log asupan, gunakan baseline sebagai asupan acuan agar pergeseran EMA tetap tercermin secara informatif
    avgIntakeKcal = baselineTdee;
    intakeSource = 'baseline_assumed';
  }

  const rawEstimatedTdee = Math.round(avgIntakeKcal - energyBalancePerDay);
  // Batasi deviasi ekstrem agar noise jangka pendek tidak menghasilkan angka tak masuk akal
  const clampedRaw = Math.max(baselineTdee - 650, Math.min(baselineTdee + 650, rawEstimatedTdee));

  // Damping weight berdasarkan jumlah hari sampel & kualitas sumber asupan
  let sampleWeight = 0.2;
  let confidence = 'low';
  let confidenceLabel = 'Rendah';
  if (spanDays >= 20 && trendPoints.length >= 14) {
    sampleWeight = intakeSource === 'intake_logs' ? 0.75 : 0.45;
    confidence = intakeSource === 'intake_logs' ? 'high' : 'medium';
    confidenceLabel = intakeSource === 'intake_logs' ? 'Tinggi' : 'Sedang (estimasi asupan)';
  } else if (spanDays >= 11 && trendPoints.length >= 8) {
    sampleWeight = intakeSource === 'intake_logs' ? 0.55 : 0.35;
    confidence = 'medium';
    confidenceLabel = 'Sedang';
  } else {
    sampleWeight = 0.22;
    confidence = 'low';
    confidenceLabel = 'Rendah (sampel pendek)';
  }

  const adaptiveTdee = Math.round(baselineTdee * (1 - sampleWeight) + clampedRaw * sampleWeight);
  const formulaText =
    `(${avgIntakeKcal} kkal − ((${emaDeltaKg >= 0 ? '+' : ''}${emaDeltaKg.toFixed(2)} kg × 7700) / ${spanDays} hr)) ` +
    `= ${rawEstimatedTdee} kkal → redam bobot ${Math.round(sampleWeight * 100)}% = ${adaptiveTdee} kkal`;

  return {
    enabled: true,
    adaptiveTdee,
    baselineTdee,
    rawEstimatedTdee,
    clampedRaw,
    confidence,
    confidenceLabel,
    sampleDays: spanDays,
    dataPointsCount: trendPoints.length,
    intakeDaysCount: windowIntake.length,
    intakeSource,
    avgIntakeKcal,
    avgExerciseKcal,
    energyBalancePerDay: Math.round(energyBalancePerDay),
    emaDeltaKg: Number(emaDeltaKg.toFixed(3)),
    sampleWeight,
    formulaText,
  };
}
