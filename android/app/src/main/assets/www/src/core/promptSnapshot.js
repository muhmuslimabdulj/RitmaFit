/**
 * RitmaFit — Generator Ringkasan Snapshot Deterministik ("Salin Ringkasan Prompt").
 * Menghasilkan teks ringkas terstruktur untuk disalin manual ke chat AI (100% lokal & tanpa API).
 */

import {
  daysBetweenLocal,
  fromKg,
  fromKm,
  toLocalDateKey,
} from './units.js';

function formatRunDurationCompact(totalSec) {
  const sec = Math.max(0, Math.round(Number(totalSec) || 0));
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  if (h > 0) return `${h}h${String(m).padStart(2, '0')}m${String(s).padStart(2, '0')}s`;
  return `${m}m${String(s).padStart(2, '0')}s`;
}

function formatPaceCompact(durationSec, distanceKm, dUnit = 'km') {
  const dist = fromKm(Number(distanceKm) || 0, dUnit);
  const dur = Number(durationSec) || 0;
  if (dist <= 0.01 || dur <= 0) return '-';
  const secPerUnit = dur / dist;
  const mins = Math.floor(secPerUnit / 60);
  const secs = Math.round(secPerUnit % 60);
  const adjM = secs === 60 ? mins + 1 : mins;
  const adjS = secs === 60 ? 0 : secs;
  return `${adjM}:${String(adjS).padStart(2, '0')}/${dUnit}`;
}

function mapAcwrStatusCode(status) {
  switch (status) {
    case 'optimal': return 'optimal';
    case 'low': return 'low_load';
    case 'caution': return 'caution';
    case 'high_risk': return 'high_deload';
    default: return 'building_baseline';
  }
}

/**
 * Buat snapshot teks deterministik siap copy-paste.
 * @param {object} params
 * @param {'7d'|'14d'|'30d'|'last_run'} params.rangeKey
 * @param {boolean} params.includeNotes - Default false (privasi: sembunyikan catatan & status sensitif BAB/BAK)
 * @param {object} params.profile
 * @param {object} params.trend - Output analyzeWeightTrend()
 * @param {Array} params.workouts
 * @param {Array} params.weightLogs
 * @param {object} params.acwr - Output calculateAcwr()
 * @param {string} [params.todayKey]
 */
export function generatePromptSnapshot({
  rangeKey = '14d',
  includeNotes = false,
  profile = {},
  trend = {},
  workouts = [],
  weightLogs = [],
  acwr = {},
  todayKey = toLocalDateKey(),
}) {
  const wUnit = profile?.weightUnit === 'lb' ? 'lb' : 'kg';
  const dUnit = profile?.distanceUnit === 'mi' ? 'mi' : 'km';
  const rangeLabel =
    rangeKey === '7d' ? '7D'
    : rangeKey === '30d' ? '30D'
    : rangeKey === 'last_run' ? 'LAST_RUN'
    : '14D';

  const daysWindow = rangeKey === '7d' ? 6 : rangeKey === '30d' ? 29 : 13;

  // Profile line
  const age = Math.round(Number(profile?.age) || 0);
  const height = Math.round(Number(profile?.heightCm) || 0);
  const cp1 = fromKg(Number(profile?.shortGoalKg) || 0, wUnit).toFixed(1);
  const cp2 = fromKg(Number(profile?.longGoalKg) || 0, wUnit).toFixed(1);

  // Weight line
  const latestPt = trend?.latest || null;
  let weightLine;
  if (!latestPt) {
    weightLine = `Weight: latest - | EMA7 - | EMA14 - | delta_24h 0.00${wUnit} (no_data)`;
  } else {
    const latestVal = fromKg(latestPt.weightKg, wUnit).toFixed(2);
    const ema7Val = fromKg(trend.ema7, wUnit).toFixed(2);
    const ema14Val = fromKg(trend.ema14, wUnit).toFixed(2);
    const dVal = fromKg(Number(trend.deltaDayKg) || 0, wUnit);
    const dSign = dVal > 0.004 ? '+' : dVal < -0.004 ? '-' : '';
    const dStr = `${dSign}${Math.abs(dVal).toFixed(2)}${wUnit}`;

    let flagStr;
    if (includeNotes) {
      const f = [];
      if (latestPt.noise?.isNoise) f.push('fluktuasi_cairan');
      f.push(`BAB:${latestPt.bowelMovement ? 'ya' : 'belum'}`);
      f.push(`BAK:${latestPt.urinated ? 'ya' : 'belum'}`);
      if (latestPt.highSaltCarb) f.push('garam_karbo:tinggi');
      flagStr = f.join(', ');
    } else {
      // Privasi ON (default): hanya kirim label non-sensitif dari deteksi tren algoritmik
      flagStr = latestPt.noise?.isNoise ? 'fluktuasi_cairan' : 'normal';
    }

    weightLine = `Weight: latest ${latestVal}${wUnit} | EMA7 ${ema7Val}${wUnit} | EMA14 ${ema14Val}${wUnit} | delta_24h ${dStr} (${flagStr})`;
  }

  // Last run lookup
  const runSessions = [...(workouts || [])]
    .filter((w) => w && (w.type === 'run' || Number(w.distanceKm) > 0))
    .sort((a, b) => String(b.dateKey || '').localeCompare(String(a.dateKey || '')) || String(b.timestamp || '').localeCompare(String(a.timestamp || '')));
  const lastRun = runSessions[0] || null;

  // Filtered workouts for Workout line
  let scopedWorkouts;
  if (rangeKey === 'last_run') {
    scopedWorkouts = lastRun ? [lastRun] : [];
  } else {
    scopedWorkouts = (workouts || []).filter((w) => {
      if (!w?.dateKey) return false;
      const gap = daysBetweenLocal(w.dateKey, todayKey);
      return gap >= 0 && gap <= daysWindow;
    });
  }

  const sessCount = scopedWorkouts.length;
  const totalKcal = Math.round(scopedWorkouts.reduce((a, w) => a + (Number(w.kcal) || 0), 0));
  const acwrVal = acwr?.ratio !== null && acwr?.ratio !== undefined ? Number(acwr.ratio).toFixed(2) : 'n/a';
  const acwrStatus = mapAcwrStatusCode(acwr?.status);
  const workoutLine = `Workout: ${sessCount} sessions, ${totalKcal} kcal (MET), ACWR ${acwrVal} (${acwrStatus})`;

  // Last_Run line
  let lastRunLine;
  if (!lastRun) {
    lastRunLine = 'Last_Run: none';
  } else {
    const dist = fromKm(Number(lastRun.distanceKm) || 0, dUnit).toFixed(2);
    const dur = formatRunDurationCompact(lastRun.durationSec);
    const pace = formatPaceCompact(lastRun.durationSec, lastRun.distanceKm, dUnit);
    const elev = Math.round(Number(lastRun.elevationGainM) || 0);
    lastRunLine = `Last_Run: ${dist} ${dUnit}, ${dur}, avg_pace ${pace}, elev +${elev}m`;
  }

  const lines = [
    `[RITMAFIT SNAPSHOT | ${rangeLabel} | UNIT: ${wUnit}, ${dUnit}, kcal]`,
    `Profile: ${age}y, ${height}cm, target ${cp1}${wUnit} -> ${cp2}${wUnit}`,
    weightLine,
    workoutLine,
    lastRunLine,
  ];

  // Notes line hanya disertakan jika toggle privasi ON
  if (includeNotes) {
    const notesPool = [];
    const seen = new Set();

    const scopedWeights = [...(weightLogs || [])]
      .filter((l) => l && l.note && String(l.note).trim())
      .filter((l) => rangeKey === 'last_run' || (l.dateKey && daysBetweenLocal(l.dateKey, todayKey) >= 0 && daysBetweenLocal(l.dateKey, todayKey) <= daysWindow))
      .sort((a, b) => String(b.dateKey || '').localeCompare(String(a.dateKey || '')));

    for (const l of scopedWeights.slice(0, 3)) {
      const txt = `${l.dateKey}: ${String(l.note).trim().replace(/\s+/g, ' ')}`;
      if (!seen.has(txt)) { seen.add(txt); notesPool.push(txt); }
    }

    for (const w of scopedWorkouts.filter((x) => x.notes && String(x.notes).trim()).slice(0, 3)) {
      const txt = `${w.dateKey} (${w.title}): ${String(w.notes).trim().replace(/\s+/g, ' ')}`;
      if (!seen.has(txt)) { seen.add(txt); notesPool.push(txt); }
    }

    lines.push(`Notes: ${notesPool.length > 0 ? notesPool.join(' | ').slice(0, 280) : '-'}`);
  }

  const taskLine = rangeKey === 'last_run'
    ? 'Task: Evaluasi pace/beban sesi lari terakhir & saran pemulihan/latihan 7 hari ke depan secara ringkas.'
    : 'Task: Evaluasi tren berat & saran penyesuaian 7 hari ke depan secara ringkas.';
  lines.push(taskLine);

  return lines.join('\n');
}
