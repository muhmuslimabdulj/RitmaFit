/**
 * RitmaFit — Mesin Kalkulasi Kalori Olahraga Deterministik (MET Engine).
 * Rumus standar: kkal = MET × berat_aktif_kg × (durasi_detik / 3600)
 *
 * Catatan kejujuran algoritmik:
 * Nilai MET adalah estimasi rata-rata populasi (Compendium of Physical Activities),
 * bukan pengukuran kalorimetri laboratorium. Selalu gunakan berat terbaru dari log
 * dan izinkan override manual jika pengguna memakai heart-rate monitor.
 */

export const MET_FORMULA_LABEL = 'kkal = MET × berat_aktif_kg × (durasi_detik / 3600)';

/**
 * Ambil berat badan aktif terbaru dari daftar log berat.
 * Jika log kosong, gunakan fallback berat awal profil.
 * @param {Array<{weightKg:number, dateKey?:string, timestamp?:string}>} weightLogs
 * @param {number} fallbackKg
 * @returns {{weightKg:number, source:'log'|'profile', dateKey:string|null}}
 */
export function getLatestWeightKg(weightLogs = [], fallbackKg = 70) {
  const valid = (weightLogs || []).filter(
    (entry) => entry && Number.isFinite(Number(entry.weightKg)) && Number(entry.weightKg) > 15 && Number(entry.weightKg) < 400
  );
  if (valid.length === 0) {
    const fb = Number.isFinite(Number(fallbackKg)) && Number(fallbackKg) > 15 ? Number(fallbackKg) : 70;
    return { weightKg: fb, source: 'profile', dateKey: null };
  }
  const sorted = [...valid].sort((a, b) => {
    const da = String(a.dateKey || '');
    const db = String(b.dateKey || '');
    if (da !== db) return db.localeCompare(da);
    const ta = new Date(a.timestamp || 0).getTime() || 0;
    const tb = new Date(b.timestamp || 0).getTime() || 0;
    return tb - ta;
  });
  return {
    weightKg: Number(sorted[0].weightKg),
    source: 'log',
    dateKey: sorted[0].dateKey || null,
  };
}

/**
 * Hitung kalori deterministik dari nilai MET, berat aktif (kg), dan durasi (detik).
 * @param {{met:number, weightKg:number, durationSec:number, hrOverrideKcal?:number|null}} params
 */
export function calculateMetCalories({ met, weightKg, durationSec, hrOverrideKcal = null }) {
  const safeWeight = Number.isFinite(Number(weightKg)) && Number(weightKg) > 0 ? Number(weightKg) : 0;
  const safeDuration = Number.isFinite(Number(durationSec)) && Number(durationSec) > 0 ? Number(durationSec) : 0;
  const safeMet = Number.isFinite(Number(met)) && Number(met) > 0 ? Number(met) : 1;

  const metKcal = safeMet * safeWeight * (safeDuration / 3600);
  const hasOverride =
    hrOverrideKcal !== null &&
    hrOverrideKcal !== undefined &&
    hrOverrideKcal !== '' &&
    Number.isFinite(Number(hrOverrideKcal)) &&
    Number(hrOverrideKcal) >= 0;

  if (hasOverride) {
    return {
      kcal: Math.round(Number(hrOverrideKcal)),
      kcalExact: Number(hrOverrideKcal),
      metKcalExact: metKcal,
      metUsed: safeMet,
      weightKgUsed: safeWeight,
      durationSec: safeDuration,
      source: 'hr_override',
      formula: 'Override manual / heart-rate monitor',
    };
  }

  return {
    kcal: Math.round(metKcal),
    kcalExact: metKcal,
    metKcalExact: metKcal,
    metUsed: safeMet,
    weightKgUsed: safeWeight,
    durationSec: safeDuration,
    source: 'met',
    formula: `${safeMet.toFixed(1)} × ${safeWeight.toFixed(2)} kg × (${Math.round(safeDuration)} / 3600)`,
  };
}

/**
 * Hitung kalori untuk sesi dengan banyak segmen gerakan.
 * @param {Array<{met:number, durationSec:number}>} segments
 * @param {number} weightKg
 * @param {number|null} hrOverrideKcal
 */
export function calculateSessionCalories(segments = [], weightKg, hrOverrideKcal = null) {
  let totalDurationSec = 0;
  let totalExactKcal = 0;
  let weightedMetSum = 0;

  for (const seg of segments) {
    const dur = Math.max(0, Number(seg.durationSec) || 0);
    const met = Math.max(0.9, Number(seg.met) || 1);
    totalDurationSec += dur;
    weightedMetSum += met * dur;
    totalExactKcal += met * Math.max(0, Number(weightKg) || 0) * (dur / 3600);
  }

  const avgMet = totalDurationSec > 0 ? weightedMetSum / totalDurationSec : 0;
  const hasOverride =
    hrOverrideKcal !== null &&
    hrOverrideKcal !== undefined &&
    hrOverrideKcal !== '' &&
    Number.isFinite(Number(hrOverrideKcal)) &&
    Number(hrOverrideKcal) >= 0;

  return {
    kcal: Math.round(hasOverride ? Number(hrOverrideKcal) : totalExactKcal),
    kcalExact: hasOverride ? Number(hrOverrideKcal) : totalExactKcal,
    metKcalExact: totalExactKcal,
    avgMet: Number(avgMet.toFixed(2)),
    weightKgUsed: Number(weightKg) || 0,
    totalDurationSec,
    source: hasOverride ? 'hr_override' : 'met',
  };
}

/**
 * Estimasi MET berbasis kecepatan rata-rata untuk lari / jalan (GPX/TCX import).
 * Mengacu pada rentang Compendium of Physical Activities.
 */
export function estimateRunningMetBySpeedKmh(speedKmh) {
  const s = Math.max(0, Number(speedKmh) || 0);
  if (s < 3.2) return 2.8; // jalan santai
  if (s < 4.8) return 3.5; // jalan sedang
  if (s < 6.4) return 4.3; // brisk walk
  if (s < 7.5) return 6.0; // power walk / jog lambat
  if (s < 8.5) return 8.3; // jogging ~7:15/km
  if (s < 9.7) return 9.0; // jogging 6:15/km
  if (s < 11.3) return 10.5; // lari sedang 5:20/km
  if (s < 12.9) return 11.5; // lari cepat 4:40/km
  if (s < 14.5) return 12.8; // tempo cepat
  return 14.5; // sprint/interval cepat
}

/**
 * Hitung kalori estimasi dari sesi lari / jalan outdoor.
 */
export function estimateRunCalories({ distanceKm, durationSec, weightKg, elevationGainM = 0 }) {
  const dist = Math.max(0, Number(distanceKm) || 0);
  const dur = Math.max(0, Number(durationSec) || 0);
  if (dur <= 0 || weightKg <= 0) {
    return calculateMetCalories({ met: 3.5, weightKg, durationSec: dur });
  }
  const speedKmh = dist / (dur / 3600);
  const baseMet = estimateRunningMetBySpeedKmh(speedKmh);
  // Penyesuaian elevasi moderat deterministik (+0.15 MET per 50m tanjakan per km, dibatasi +2.0)
  const elevPerKm = dist > 0.1 ? Math.max(0, Number(elevationGainM) || 0) / dist : 0;
  const elevBonus = Math.min(2.0, (elevPerKm / 50) * 0.15);
  const finalMet = Number((baseMet + elevBonus).toFixed(2));
  return calculateMetCalories({ met: finalMet, weightKg, durationSec: dur });
}
