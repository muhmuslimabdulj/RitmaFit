/**
 * RitmaFit — Filter Tren Berat Badan (EMA 7/14, SMA 7), Deteksi Noise/Retensi, dan Deteksi Plateau.
 * Sepenuhnya deterministik di sisi klien dan bersifat edukatif non-medis.
 */

import { toLocalDateKey, daysBetweenLocal } from './units.js';

export const RETENTION_NOTICE_TEXT =
  'Kemungkinan fluktuasi cairan/isi cerna — pantau tren EMA';
export const DROP_NOTICE_TEXT =
  'Penurunan tajam sesaat (kemungkinan dehidrasi/pengosongan cerna) — pantau tren EMA';

/**
 * Mengelompokkan log berat per tanggal lokal. Jika ada >1 timbangan dalam satu hari,
 * gunakan nilai terbaru hari tersebut (tetapi simpan seluruh log dan gabungkan flag konteks).
 * @param {Array} weightLogs
 */
export function groupDailyWeights(weightLogs = []) {
  const byDay = new Map();
  const valid = (weightLogs || []).filter(
    (l) => l && Number.isFinite(Number(l.weightKg)) && Number(l.weightKg) > 15 && Number(l.weightKg) < 400
  );

  for (const log of valid) {
    const dateKey = log.dateKey ? String(log.dateKey) : toLocalDateKey(log.timestamp);
    if (!byDay.has(dateKey)) byDay.set(dateKey, []);
    byDay.get(dateKey).push({ ...log, dateKey, weightKg: Number(log.weightKg) });
  }

  const days = [...byDay.keys()].sort((a, b) => a.localeCompare(b));
  return days.map((dateKey) => {
    const entries = byDay.get(dateKey).sort((a, b) => {
      const ta = new Date(a.timestamp || 0).getTime() || 0;
      const tb = new Date(b.timestamp || 0).getTime() || 0;
      return ta - tb;
    });
    // Preferensi timbangan pagi pertama jika ada >=2 dalam sehari? Tidak — pakai yang terbaru
    // agar input koreksi terakhir pengguna langsung tercermin, tapi catat jumlah entri hari itu.
    const latest = entries[entries.length - 1];
    return {
      id: latest.id,
      dateKey,
      weightKg: latest.weightKg,
      timestamp: latest.timestamp,
      bowelMovement: Boolean(latest.bowelMovement),
      urinated: Boolean(latest.urinated),
      highSaltCarb: Boolean(latest.highSaltCarb),
      note: latest.note || '',
      entriesCount: entries.length,
    };
  });
}

/**
 * Hitung EMA (Exponential Moving Average) untuk deret nilai.
 * @param {Array<{dateKey:string, weightKg:number}>} dailyPoints
 * @param {number} period
 */
export function computeEMA(dailyPoints, period = 7) {
  if (!dailyPoints || dailyPoints.length === 0) return [];
  const alpha = 2 / (Math.max(1, period) + 1);
  const out = [];
  let prev = dailyPoints[0].weightKg;
  for (let i = 0; i < dailyPoints.length; i++) {
    const val = dailyPoints[i].weightKg;
    const ema = i === 0 ? val : alpha * val + (1 - alpha) * prev;
    out.push(Number(ema.toFixed(4)));
    prev = ema;
  }
  return out;
}

/**
 * Hitung SMA (Simple Moving Average) untuk deret nilai.
 */
export function computeSMA(dailyPoints, period = 7) {
  if (!dailyPoints || dailyPoints.length === 0) return [];
  const out = [];
  const p = Math.max(1, period);
  for (let i = 0; i < dailyPoints.length; i++) {
    const start = Math.max(0, i - p + 1);
    let sum = 0;
    for (let j = start; j <= i; j++) sum += dailyPoints[j].weightKg;
    out.push(Number((sum / (i - start + 1)).toFixed(4)));
  }
  return out;
}

/**
 * Deteksi lonjakan / noise cairan untuk satu titik berdasarkan konteks & perbandingan sebelumnya.
 */
export function detectPointNoise(point, prevPoint, prevEma7) {
  if (!point || !Number.isFinite(point.weightKg)) {
    return { isNoise: false, type: 'none', reasons: [], label: null };
  }

  const deltaPrev = prevPoint ? point.weightKg - prevPoint.weightKg : 0;
  const deltaEma = Number.isFinite(prevEma7) ? point.weightKg - prevEma7 : 0;
  const ref = Number.isFinite(prevEma7) && prevEma7 > 0 ? prevEma7 : prevPoint?.weightKg || point.weightKg;
  const pctFromRef = ref > 0 ? (deltaEma / ref) * 100 : 0;
  const pctFromPrev = prevPoint?.weightKg ? (deltaPrev / prevPoint.weightKg) * 100 : 0;

  const reasons = [];
  if (point.highSaltCarb) reasons.push('Tinggi garam/karbo');
  if (!point.bowelMovement && deltaEma >= 0.3) reasons.push('Belum BAB');
  if (!point.urinated && deltaEma >= 0.35) reasons.push('Belum BAK');

  // Aturan deterministik lonjakan naik (retensi air / isi cerna)
  const sharpRise =
    (prevPoint && (deltaPrev >= 0.55 || pctFromPrev >= 0.85)) ||
    (Number.isFinite(prevEma7) && (deltaEma >= 0.65 || pctFromRef >= 0.95));
  const contextualRise =
    (point.highSaltCarb && (deltaPrev >= 0.3 || deltaEma >= 0.35)) ||
    ((!point.bowelMovement || !point.urinated) && deltaPrev >= 0.45 && deltaEma >= 0.4);

  if (prevPoint && (sharpRise || contextualRise)) {
    return {
      isNoise: true,
      type: 'spike_up',
      reasons,
      deltaFromPrevKg: Number(deltaPrev.toFixed(3)),
      deltaFromEmaKg: Number(deltaEma.toFixed(3)),
      label: RETENTION_NOTICE_TEXT,
    };
  }

  // Aturan deterministik penurunan sangat tajam sesaat
  const sharpDrop =
    prevPoint &&
    (deltaPrev <= -0.8 || pctFromPrev <= -1.2) &&
    Number.isFinite(prevEma7) &&
    deltaEma <= -0.7;

  if (sharpDrop) {
    return {
      isNoise: true,
      type: 'drop_sharp',
      reasons: ['Penurunan cepat >1% dari tren'],
      deltaFromPrevKg: Number(deltaPrev.toFixed(3)),
      deltaFromEmaKg: Number(deltaEma.toFixed(3)),
      label: DROP_NOTICE_TEXT,
    };
  }

  return {
    isNoise: false,
    type: 'normal',
    reasons: [],
    deltaFromPrevKg: Number(deltaPrev.toFixed(3)),
    deltaFromEmaKg: Number(deltaEma.toFixed(3)),
    label: null,
  };
}

/**
 * Evaluasi plateau berdasarkan perubahan EMA 14 hari.
 * @param {Array} enrichedPoints
 * @param {{shortGoalKg?:number, longGoalKg?:number}} goals
 */
export function detectPlateau(enrichedPoints = [], goals = {}) {
  if (!enrichedPoints || enrichedPoints.length < 7) {
    return {
      isPlateau: false,
      status: 'insufficient_data',
      message: 'Butuh minimal 7 hari data berat untuk menilai tren plateau.',
      suggestion: null,
      ema14ChangeKg: 0,
      spanDays: enrichedPoints.length,
    };
  }

  const latest = enrichedPoints[enrichedPoints.length - 1];
  // Cari titik sekitar 14 hari ke belakang
  let basePoint = enrichedPoints[0];
  for (let i = enrichedPoints.length - 1; i >= 0; i--) {
    const gap = daysBetweenLocal(enrichedPoints[i].dateKey, latest.dateKey);
    if (gap >= 13) {
      basePoint = enrichedPoints[i];
      break;
    }
  }

  const spanDays = Math.max(1, daysBetweenLocal(basePoint.dateKey, latest.dateKey));
  const ema14ChangeKg = latest.ema14 - basePoint.ema14;
  const targetKg = Number(goals.shortGoalKg || goals.longGoalKg || latest.ema7);
  const gapToTarget = targetKg - latest.ema7; // negatif jika target turun

  // Jika sudah dalam ±0.4 kg dari target (maintenance)
  if (Math.abs(gapToTarget) <= 0.4) {
    return {
      isPlateau: false,
      status: 'near_target',
      message: 'Berat EMA sudah berada dekat zona target. Pertahankan konsistensi latihan & pola makan.',
      suggestion: null,
      ema14ChangeKg: Number(ema14ChangeKg.toFixed(3)),
      spanDays,
    };
  }

  if (spanDays < 10) {
    return {
      isPlateau: false,
      status: 'building',
      message: `Data tren masih ${spanDays} hari. Lanjutkan log hingga ≥14 hari untuk deteksi plateau stabil.`,
      suggestion: null,
      ema14ChangeKg: Number(ema14ChangeKg.toFixed(3)),
      spanDays,
    };
  }

  // Ambang stagnan deterministik: perubahan EMA 14 hari <= 0.25 kg saat masih jauh dari target
  const isLosingGoal = gapToTarget < -0.4;
  const isGainingGoal = gapToTarget > 0.4;
  const stalled =
    (isLosingGoal && ema14ChangeKg >= -0.22) ||
    (isGainingGoal && ema14ChangeKg <= 0.22);

  if (stalled) {
    return {
      isPlateau: true,
      status: 'plateau',
      message: `Tren EMA 14 hari relatif stagnan (${ema14ChangeKg >= 0 ? '+' : ''}${ema14ChangeKg.toFixed(2)} kg dalam ${spanDays} hari).`,
      suggestion: isLosingGoal
        ? 'Pertimbangkan +5–10 menit kardio ringan per sesi atau +1 sesi kekuatan minggu ini, lalu evaluasi ulang 14 hari ke depan.'
        : 'Pertimbangkan +1 sesi kekuatan bertahap & periksa kecukupan asupan energi harian.',
      ema14ChangeKg: Number(ema14ChangeKg.toFixed(3)),
      spanDays,
    };
  }

  const weeklyRateKg = (ema14ChangeKg / spanDays) * 7;
  return {
    isPlateau: false,
    status: 'progressing',
    message: `Tren bergerak searah target (${weeklyRateKg >= 0 ? '+' : ''}${weeklyRateKg.toFixed(2)} kg/minggu berbasis EMA-14).`,
    suggestion: null,
    ema14ChangeKg: Number(ema14ChangeKg.toFixed(3)),
    weeklyRateKg: Number(weeklyRateKg.toFixed(3)),
    spanDays,
  };
}

/**
 * Analisis lengkap tren berat badan: daily points, EMA7, EMA14, SMA7, noise flags, dan plateau.
 */
export function analyzeWeightTrend(weightLogs = [], options = {}) {
  const { detectNoise = true, shortGoalKg, longGoalKg, fallbackWeightKg = 70 } = options;
  const daily = groupDailyWeights(weightLogs);

  if (daily.length === 0) {
    return {
      points: [],
      latest: null,
      previous: null,
      latestRawKg: fallbackWeightKg,
      ema7: fallbackWeightKg,
      ema14: fallbackWeightKg,
      sma7: fallbackWeightKg,
      deltaDayKg: 0,
      delta7dEmaKg: 0,
      noiseCountLast14: 0,
      plateau: {
        isPlateau: false,
        status: 'insufficient_data',
        message: 'Belum ada log berat badan. Catat timbangan pertama untuk mulai melihat tren EMA.',
        suggestion: null,
        ema14ChangeKg: 0,
        spanDays: 0,
      },
    };
  }

  const ema7Arr = computeEMA(daily, 7);
  const ema14Arr = computeEMA(daily, 14);
  const sma7Arr = computeSMA(daily, 7);

  const points = daily.map((pt, i) => {
    const prevPt = i > 0 ? daily[i - 1] : null;
    const prevEma7 = i > 0 ? ema7Arr[i - 1] : pt.weightKg;
    const noise = detectNoise
      ? detectPointNoise(pt, prevPt, prevEma7)
      : { isNoise: false, type: 'normal', reasons: [], label: null, deltaFromPrevKg: prevPt ? Number((pt.weightKg - prevPt.weightKg).toFixed(3)) : 0, deltaFromEmaKg: Number((pt.weightKg - prevEma7).toFixed(3)) };

    return {
      ...pt,
      ema7: ema7Arr[i],
      ema14: ema14Arr[i],
      sma7: sma7Arr[i],
      noise,
    };
  });

  const latest = points[points.length - 1];
  const previous = points.length > 1 ? points[points.length - 2] : null;

  // Cari titik ~7 hari lalu untuk delta mingguan EMA
  let point7dAgo = points[0];
  for (let i = points.length - 1; i >= 0; i--) {
    if (daysBetweenLocal(points[i].dateKey, latest.dateKey) >= 7) {
      point7dAgo = points[i];
      break;
    }
  }

  const noiseCountLast14 = points.filter(
    (p) => p.noise.isNoise && daysBetweenLocal(p.dateKey, latest.dateKey) <= 14
  ).length;

  const plateau = detectPlateau(points, { shortGoalKg, longGoalKg });

  return {
    points,
    latest,
    previous,
    latestRawKg: latest.weightKg,
    ema7: latest.ema7,
    ema14: latest.ema14,
    sma7: latest.sma7,
    deltaDayKg: previous ? Number((latest.weightKg - previous.weightKg).toFixed(3)) : 0,
    delta7dEmaKg: Number((latest.ema7 - point7dAgo.ema7).toFixed(3)),
    noiseCountLast14,
    plateau,
  };
}

/**
 * Preview apakah sebuah input berat baru akan memicu peringatan fluktuasi/retensi.
 */
export function previewNoiseForInput(newEntry, weightLogs = []) {
  const analysis = analyzeWeightTrend(weightLogs, { detectNoise: true });
  if (!analysis.latest) {
    return { isNoise: false, type: 'normal', reasons: [], label: null };
  }
  return detectPointNoise(newEntry, analysis.latest, analysis.ema7);
}
