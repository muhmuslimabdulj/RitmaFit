/**
 * RitmaFit — ACWR Ringan (Acute:Chronic Workload Ratio) untuk pengingat deload / hari istirahat.
 * Bandingkan beban latihan 7 hari terakhir (Acute) vs rata-rata mingguan 28 hari terakhir (Chronic).
 * Skor beban per sesi: durasi_menit × faktor_intensitas (RPE 1–10; default dari MET jika tidak diisi).
 */

import { daysBetweenLocal, toLocalDateKey } from './units.js';

export function computeSessionLoad(workout) {
  const durationMin = Math.max(0, Number(workout?.durationSec || 0) / 60);
  if (durationMin <= 0) return 0;
  let rpe = Number(workout?.rpe);
  if (!Number.isFinite(rpe) || rpe < 1 || rpe > 10) {
    // Fallback deterministik dari rata-rata MET sesi
    const avgMet = Number(workout?.avgMet) || 5;
    rpe = Math.max(2, Math.min(9, Math.round(avgMet * 0.72)));
  }
  return durationMin * rpe;
}

/**
 * Hitung rasio ACWR untuk tanggal referensi tertentu.
 */
export function calculateAcwr(workouts = [], referenceDateKey = toLocalDateKey()) {
  let acuteLoad7d = 0;
  let chronicTotal28d = 0;
  let activeDays28d = new Set();
  let sessions7d = 0;
  let sessions28d = 0;
  let oldestGap = 0;

  for (const w of workouts || []) {
    if (!w || !w.dateKey) continue;
    const gap = daysBetweenLocal(w.dateKey, referenceDateKey);
    if (gap < 0 || gap > 27) continue;
    const load = computeSessionLoad(w);
    chronicTotal28d += load;
    sessions28d += 1;
    activeDays28d.add(w.dateKey);
    if (gap > oldestGap) oldestGap = gap;
    if (gap <= 6) {
      acuteLoad7d += load;
      sessions7d += 1;
    }
  }

  const chronicWeeklyAvg = chronicTotal28d / 4; // rata-rata per minggu dalam 28 hari

  if (chronicWeeklyAvg < 20 || sessions28d < 2) {
    return {
      ratio: null,
      status: 'building',
      label: 'Membangun Baseline',
      advice: 'Catat sesi latihan secara rutin selama 2–4 minggu agar rasio beban akurat.',
      acuteLoad7d: Math.round(acuteLoad7d),
      chronicWeeklyAvg: Math.round(chronicWeeklyAvg),
      sessions7d,
      sessions28d,
      activeDays28d: activeDays28d.size,
      formula: 'Beban = durasi_mnt × RPE • Rasio = Beban 7 hr ÷ Rata-rata 28 hr',
    };
  }

  const ratio = Number((acuteLoad7d / chronicWeeklyAvg).toFixed(2));
  let status = 'optimal';
  let label = 'Zona Optimal';
  let advice = 'Beban latihan mingguan seimbang dengan kebiasaan 4 minggu terakhir.';

  if (ratio < 0.8) {
    status = 'low';
    label = 'Ringan / Pemulihan';
    advice = 'Volume minggu ini lebih rendah dari biasanya. Cocok untuk pemulihan atau mulai naikkan bertahap.';
  } else if (ratio > 1.5) {
    status = 'high_risk';
    label = 'Lonjakan Tinggi • Deload';
    advice = 'Beban melonjak >50% dari rata-rata 28 hari. Pertimbangkan hari istirahat atau sesi mobilitas ringan.';
  } else if (ratio > 1.3) {
    status = 'caution';
    label = 'Waspada Tinggi';
    advice = 'Intensitas sedang meningkat cepat. Pastikan tidur & hidrasi cukup sebelum menambah durasi.';
  }

  return {
    ratio,
    status,
    label,
    advice,
    acuteLoad7d: Math.round(acuteLoad7d),
    chronicWeeklyAvg: Math.round(chronicWeeklyAvg),
    sessions7d,
    sessions28d,
    activeDays28d: activeDays28d.size,
    oldestGapDays: oldestGap,
    formula: `${Math.round(acuteLoad7d)} ÷ ${Math.round(chronicWeeklyAvg)} = ${ratio.toFixed(2)}`,
  };
}
