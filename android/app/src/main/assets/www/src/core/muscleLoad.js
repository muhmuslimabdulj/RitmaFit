/**
 * RitmaFit — Perhitungan Peta Beban Otot 7 Hari Terakhir.
 * Menggunakan bobot otot primer (1.0) dan sekunder (0.45) dari sesi terlog.
 * Visualisasi bersifat edukatif estimasi beban latihan (bukan scan tubuh 3D medis).
 */

import { daysBetweenLocal, toLocalDateKey } from './units.js';

export const MUSCLE_GROUPS = [
  { id: 'dada', label: 'Dada', side: 'front' },
  { id: 'bahu', label: 'Bahu', side: 'both' },
  { id: 'lengan', label: 'Lengan', side: 'both' },
  { id: 'core', label: 'Core / Perut', side: 'front' },
  { id: 'punggung', label: 'Punggung', side: 'back' },
  { id: 'glute', label: 'Glute / Pinggul', side: 'back' },
  { id: 'paha', label: 'Paha', side: 'both' },
  { id: 'betis', label: 'Betis', side: 'both' },
];

/**
 * Hitung beban otot 7 hari terakhir per kelompok otot.
 * @param {Array} workouts
 * @param {Array} exercisesCatalog
 * @param {string} referenceDateKey
 */
export function calculateMuscleLoad7d(workouts = [], exercisesCatalog = [], referenceDateKey = toLocalDateKey()) {
  const byId = new Map((exercisesCatalog || []).map((ex) => [ex.id, ex]));
  const rawScore = {};
  const minutes = {};
  const sessions = {};

  for (const m of MUSCLE_GROUPS) {
    rawScore[m.id] = 0;
    minutes[m.id] = 0;
    sessions[m.id] = 0;
  }

  for (const w of workouts || []) {
    if (!w || !w.dateKey) continue;
    const gap = daysBetweenLocal(w.dateKey, referenceDateKey);
    if (gap < 0 || gap > 6) continue;

    const touchedThisSession = new Set();
    const items = Array.isArray(w.exercises) && w.exercises.length > 0
      ? w.exercises
      : w.exerciseId
        ? [{ id: w.exerciseId, durationSec: w.durationSec }]
        : [];

    if (items.length === 0 && (w.category === 'kardio' || w.type === 'run')) {
      // Aktivitas lari/kardio GPX impor umum
      const durMin = Math.max(0, Number(w.durationSec || 0) / 60);
      for (const [mId, weight] of [['paha', 0.9], ['betis', 1.0], ['glute', 0.65], ['core', 0.3]]) {
        rawScore[mId] += durMin * weight;
        minutes[mId] += durMin * weight;
        touchedThisSession.add(mId);
      }
    } else {
      for (const item of items) {
        const ex = byId.get(item.id || item.exerciseId);
        if (!ex) continue;
        const durMin = Math.max(0.5, Number(item.durationSec || 0) / 60);
        for (const pm of ex.primaryMuscles || []) {
          if (rawScore[pm] !== undefined) {
            rawScore[pm] += durMin * 1.0;
            minutes[pm] += durMin;
            touchedThisSession.add(pm);
          }
        }
        for (const sm of ex.secondaryMuscles || []) {
          if (rawScore[sm] !== undefined) {
            rawScore[sm] += durMin * 0.45;
            minutes[sm] += durMin * 0.45;
            touchedThisSession.add(sm);
          }
        }
      }
    }

    for (const mId of touchedThisSession) sessions[mId] += 1;
  }

  const maxScore = Math.max(15, ...Object.values(rawScore)); // minimal skala 15 agar sesi kecil tak langsung 100%
  const regions = {};
  let activeCount = 0;

  for (const m of MUSCLE_GROUPS) {
    const score = rawScore[m.id];
    const pct = score <= 0 ? 0 : Math.min(100, Math.round((score / maxScore) * 100));
    if (pct > 0) activeCount += 1;
    let level = 'istirahat';
    if (pct >= 70) level = 'tinggi';
    else if (pct >= 35) level = 'sedang';
    else if (pct > 0) level = 'ringan';
    regions[m.id] = {
      id: m.id,
      label: m.label,
      pct,
      level,
      minutes: Math.round(minutes[m.id]),
      sessions: sessions[m.id],
    };
  }

  const totalMinutes = Object.values(minutes).reduce((a, b) => a + b, 0);
  const balanceScore = Math.round((activeCount / MUSCLE_GROUPS.length) * 100);

  return {
    regions,
    activeCount,
    totalGroups: MUSCLE_GROUPS.length,
    balanceScore,
    totalWeightedMinutes: Math.round(totalMinutes),
  };
}
