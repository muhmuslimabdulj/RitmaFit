/**
 * RitmaFit — Generator dataset demo realistis (multi-profil) agar aplikasi langsung hidup saat pertama dibuka.
 * Pengguna dapat menghapus data demo kapan saja melalui tombol "Hapus Data Demo".
 */

import { addDaysToDateKey, combineLocalDateTime, toLocalDateKey } from '../core/units.js';
import { calculateSessionCalories, estimateRunCalories } from '../core/metEngine.js';
import { DEFAULT_WEEKLY_SCHEDULE, ROUTINE_PRESETS, buildSessionStepsFromPreset } from './exercises.js';

/**
 * Rute lari sintetis realistis (~3.2 km loop taman kota) untuk demo peta GPX.
 */
function buildSampleRunTrack(startIso) {
  const baseLat = -6.2185;
  const baseLon = 106.8025;
  const points = [];
  const totalPts = 44;
  const startMs = Date.parse(startIso);
  for (let i = 0; i <= totalPts; i++) {
    const theta = (i / totalPts) * Math.PI * 2;
    const wobble = Math.sin(theta * 3) * 0.0005;
    const lat = baseLat + Math.sin(theta) * (0.0046 + wobble);
    const lon = baseLon + Math.cos(theta) * (0.0042 - wobble * 0.5);
    const ele = 14 + Math.sin(theta * 2) * 3.5 + (i % 4 === 0 ? 1.0 : 0);
    const tMs = startMs + i * 32000; // ~23.5 menit total
    points.push({
      lat: Number(lat.toFixed(6)),
      lon: Number(lon.toFixed(6)),
      ele: Number(ele.toFixed(1)),
      time: new Date(tMs).toISOString(),
    });
  }
  return points;
}

export function createDemoDataset(todayKey = toLocalDateKey()) {
  const profile1 = {
    id: 'prof_raka',
    name: 'Raka Pratama',
    age: 29,
    sex: 'male',
    heightCm: 173,
    startWeightKg: 74.8,
    shortGoalKg: 70.0,
    longGoalKg: 65.0,
    baselineTdee: 2250,
    estimatedDailyIntakeKcal: 1850,
    weeklyWeightLogsGoal: 5,
    weeklySessionsGoal: 4,
    weeklyDistanceGoalKm: 12,
    weightUnit: 'kg',
    distanceUnit: 'km',
    isDemo: true,
    createdAt: combineLocalDateTime(addDaysToDateKey(todayKey, -30), '06:30'),
  };

  const profile2 = {
    id: 'prof_nadia',
    name: 'Nadia Kusuma',
    age: 27,
    sex: 'female',
    heightCm: 161,
    startWeightKg: 57.4,
    shortGoalKg: 55.0,
    longGoalKg: 54.0,
    baselineTdee: 1820,
    estimatedDailyIntakeKcal: 1680,
    weeklyWeightLogsGoal: 5,
    weeklySessionsGoal: 4,
    weeklyDistanceGoalKm: 8,
    weightUnit: 'kg',
    distanceUnit: 'km',
    isDemo: true,
    createdAt: combineLocalDateTime(addDaysToDateKey(todayKey, -24), '07:00'),
  };

  // Pola berat Raka 28 hari dengan penurunan sehat & beberapa fluktuasi retensi cairan nyata
  const rakaOffsets = [
    74.80, 74.65, 74.55, 74.40, 74.95, // hari 4: tinggi garam
    74.45, 74.20, 74.15, 74.00, 73.90,
    73.80, 74.35, // hari 11: belum BAB + makan malam karbo
    73.75, 73.60, 73.50, 73.40, 73.25,
    73.20, 73.10, 73.05, 72.90, 72.85,
    73.45, // hari 22: retensi akhir pekan
    72.80, 72.65, 72.55, 72.45, 73.10, // hari 27 (hari ini): lonjakan air garam/karbo -> badge edukatif langsung terlihat!
  ];

  const weightLogs = [];
  for (let i = 0; i < rakaOffsets.length; i++) {
    const dk = addDaysToDateKey(todayKey, -(rakaOffsets.length - 1 - i));
    const isSpike = i === 4 || i === 11 || i === 22 || i === 27;
    weightLogs.push({
      id: `demo_w_r_${i}`,
      profileId: profile1.id,
      dateKey: dk,
      timestamp: combineLocalDateTime(dk, isSpike ? '07:45' : '06:35'),
      weightKg: rakaOffsets[i],
      bowelMovement: !isSpike || i === 22,
      urinated: true,
      highSaltCarb: i === 4 || i === 22 || i === 27,
      note:
        i === 4
          ? 'Makan ramen malam sebelumnya'
          : i === 11
            ? 'Belum BAB pagi ini'
            : i === 22
              ? 'Makan bareng keluarga (asin)'
              : i === 27
                ? 'Semalam tinggi garam & karbo'
                : '',
      isDemo: true,
    });
  }

  // Log berat Nadia 14 hari
  const nadiaOffsets = [57.4, 57.3, 57.2, 57.15, 57.35, 57.05, 56.95, 56.9, 56.85, 56.8, 56.75, 56.7, 56.6, 56.55];
  for (let i = 0; i < nadiaOffsets.length; i++) {
    const dk = addDaysToDateKey(todayKey, -(nadiaOffsets.length - 1 - i));
    weightLogs.push({
      id: `demo_w_n_${i}`,
      profileId: profile2.id,
      dateKey: dk,
      timestamp: combineLocalDateTime(dk, '06:50'),
      weightKg: nadiaOffsets[i],
      bowelMovement: true,
      urinated: true,
      highSaltCarb: i === 4,
      note: i === 4 ? 'Kuliner akhir pekan' : '',
      isDemo: true,
    });
  }

  // Helper membuat sesi demo dari preset
  const makePresetSession = (id, profileId, daysAgo, presetId, scale, weightKg, rpe, note = '') => {
    const preset = ROUTINE_PRESETS.find((p) => p.id === presetId) || ROUTINE_PRESETS[0];
    const dk = addDaysToDateKey(todayKey, -daysAgo);
    const steps = buildSessionStepsFromPreset(preset, scale);
    const segments = steps.map((s) => ({
      id: s.exerciseId,
      exerciseId: s.exerciseId,
      name: s.name,
      met: s.met,
      durationSec: s.workSec,
    }));
    const cal = calculateSessionCalories(segments, weightKg);
    return {
      id,
      profileId,
      dateKey: dk,
      timestamp: combineLocalDateTime(dk, '18:10'),
      title: preset.name,
      type: 'workout',
      category: preset.category,
      presetId: preset.id,
      durationSec: cal.totalDurationSec,
      distanceKm: 0,
      elevationGainM: 0,
      kcal: cal.kcal,
      avgMet: cal.avgMet,
      weightKgUsed: weightKg,
      rpe,
      exercises: segments,
      notes: note,
      source: 'guided',
      isDemo: true,
    };
  };

  // Lari demo dengan GPX trackpoints
  const makeRunSession = (id, profileId, daysAgo, title, distanceKm, durationSec, weightKg, withTrack = false) => {
    const dk = addDaysToDateKey(todayKey, -daysAgo);
    const startIso = combineLocalDateTime(dk, '06:15');
    const cal = estimateRunCalories({ distanceKm, durationSec, weightKg, elevationGainM: withTrack ? 28 : 12 });
    return {
      id,
      profileId,
      dateKey: dk,
      timestamp: startIso,
      title,
      type: 'run',
      category: 'kardio',
      exerciseId: 'jogging-lari',
      durationSec,
      distanceKm,
      elevationGainM: withTrack ? 28 : 12,
      elevationLossM: withTrack ? 25 : 10,
      kcal: cal.kcal,
      avgMet: cal.metUsed,
      weightKgUsed: weightKg,
      rpe: 7,
      exercises: [{ id: 'jogging-lari', exerciseId: 'jogging-lari', name: 'Jogging / Lari', met: cal.metUsed, durationSec }],
      trackpoints: withTrack ? buildSampleRunTrack(startIso) : [],
      notes: withTrack ? 'Rute lari pagi (contoh data GPX lokal)' : 'Jogging santai sore',
      source: withTrack ? 'import_gpx' : 'manual',
      isDemo: true,
    };
  };

  const workouts = [
    // Raka: 26 hari histori untuk ACWR & Body Map hidup!
    makePresetSession('demo_s_r1', profile1.id, 25, 'preset-quick-10', 1.0, 74.5, 6),
    makeRunSession('demo_s_r2', profile1.id, 23, 'Jogging Pagi', 3.4, 1520, 74.4, false),
    makePresetSession('demo_s_r3', profile1.id, 21, 'preset-core-trimer', 1.1, 74.2, 6),
    makePresetSession('demo_s_r4', profile1.id, 19, 'preset-jump-rope', 1.0, 74.0, 7),
    makePresetSession('demo_s_r5', profile1.id, 16, 'preset-rainy-day', 1.0, 73.8, 7),
    makeRunSession('demo_s_r6', profile1.id, 14, 'Lari Akhir Pekan', 4.1, 1810, 73.6, false),
    makePresetSession('demo_s_r7', profile1.id, 12, 'preset-core-trimer', 1.15, 73.5, 7),
    makePresetSession('demo_s_r8', profile1.id, 10, 'preset-jump-rope', 1.2, 73.3, 8),
    makePresetSession('demo_s_r9', profile1.id, 8, 'preset-mobility-10', 1.0, 73.1, 3),
    // 7 hari terakhir (mengisi Body Map, Ring, dan ACWR)
    makeRunSession('demo_s_r10', profile1.id, 5, 'Lari Loop Taman', 3.22, 1408, 72.9, true),
    makePresetSession('demo_s_r11', profile1.id, 4, 'preset-core-trimer', 1.15, 72.8, 7, 'Fokus napas saat plank'),
    makePresetSession('demo_s_r12', profile1.id, 2, 'preset-jump-rope', 1.1, 72.6, 8, 'Skip mulus tanpa nyangkut'),
    makePresetSession('demo_s_r13', profile1.id, 1, 'preset-rainy-day', 0.95, 72.5, 6, 'Sesi sore dalam rumah'),

    // Nadia
    makePresetSession('demo_s_n1', profile2.id, 9, 'preset-mobility-10', 1.0, 57.0, 4),
    makePresetSession('demo_s_n2', profile2.id, 5, 'preset-core-trimer', 1.0, 56.8, 6),
    makeRunSession('demo_s_n3', profile2.id, 3, 'Jalan Cepat Sore', 2.8, 1780, 56.7, false),
    makePresetSession('demo_s_n4', profile2.id, 1, 'preset-quick-10', 1.0, 56.6, 6),
  ];

  // Log asupan opsional (Raka) agar TDEE adaptif menampilkan tingkat keyakinan Tinggi!
  const intakeLogs = [];
  for (let i = 0; i < 18; i++) {
    const dk = addDaysToDateKey(todayKey, -i);
    intakeLogs.push({
      id: `demo_i_r_${i}`,
      profileId: profile1.id,
      dateKey: dk,
      kcal: 1810 + ((i * 73) % 190) - 90,
      isDemo: true,
    });
  }

  const schedules = [
    { id: `sched_${profile1.id}`, profileId: profile1.id, days: DEFAULT_WEEKLY_SCHEDULE.map((d) => ({ ...d })) },
    { id: `sched_${profile2.id}`, profileId: profile2.id, days: DEFAULT_WEEKLY_SCHEDULE.map((d) => ({ ...d })) },
  ];

  return {
    version: 1,
    activeProfileId: profile1.id,
    hasDemoData: true,
    settings: {
      soundEnabled: true,
      adaptiveTdeeEnabled: true,
      noiseDetectionEnabled: true,
      autoSwitchSideSec: 3,
      showFormulaDetails: false,
    },
    profiles: [profile1, profile2],
    weightLogs,
    workouts,
    intakeLogs,
    schedules,
  };
}

export function createEmptyDataset(name = 'Profil Utama') {
  const todayKey = toLocalDateKey();
  const profile = {
    id: 'prof_default',
    name,
    age: 28,
    sex: 'male',
    heightCm: 170,
    startWeightKg: 70.0,
    shortGoalKg: 67.0,
    longGoalKg: 64.0,
    baselineTdee: 2100,
    estimatedDailyIntakeKcal: null,
    weeklyWeightLogsGoal: 5,
    weeklySessionsGoal: 4,
    weeklyDistanceGoalKm: 10,
    weightUnit: 'kg',
    distanceUnit: 'km',
    isDemo: false,
    createdAt: combineLocalDateTime(todayKey, '07:00'),
  };
  return {
    version: 1,
    activeProfileId: profile.id,
    hasDemoData: false,
    settings: {
      soundEnabled: true,
      adaptiveTdeeEnabled: true,
      noiseDetectionEnabled: true,
      autoSwitchSideSec: 3,
      showFormulaDetails: false,
    },
    profiles: [profile],
    weightLogs: [],
    workouts: [],
    intakeLogs: [],
    schedules: [{ id: `sched_${profile.id}`, profileId: profile.id, days: DEFAULT_WEEKLY_SCHEDULE.map((d) => ({ ...d })) }],
  };
}
