import test from 'node:test';
import assert from 'node:assert/strict';

import {
  calculateMetCalories,
  calculateSessionCalories,
  estimateRunCalories,
  getLatestWeightKg,
} from '../web/src/core/metEngine.js';
import {
  RETENTION_NOTICE_TEXT,
  analyzeWeightTrend,
  computeEMA,
  computeSMA,
} from '../web/src/core/weightTrend.js';
import { calculateAdaptiveTdee, calculateMifflinBmr } from '../web/src/core/tdeeAdaptive.js';
import { calculateAcwr } from '../web/src/core/acwr.js';
import { calculateMuscleLoad7d } from '../web/src/core/muscleLoad.js';
import {
  exportDailySummaryCsv,
  exportWeightsCsv,
  generateGpx,
  generateTcx,
  haversineDistanceM,
  parseGpx,
  parseTcx,
} from '../web/src/core/gpxParser.js';
import { generatePromptSnapshot } from '../web/src/core/promptSnapshot.js';
import { parseAndPrepareRestore, serializeBackupJson } from '../web/src/core/storage.js';
import { EXERCISES } from '../web/src/data/exercises.js';
import { createDemoDataset } from '../web/src/data/demoData.js';
import { daysBetweenLocal, fromKg, toKg } from '../web/src/core/units.js';

test('Rumus MET deterministik: kkal = MET * berat_kg * (durasi_detik / 3600)', () => {
  // 10 MET * 72 kg * 30 menit (1800 dtk) = 360 kkal
  const res = calculateMetCalories({ met: 10, weightKg: 72, durationSec: 1800 });
  assert.equal(res.kcal, 360);
  assert.equal(res.source, 'met');

  // Override HR manual harus menggantikan estimasi MET
  const hrRes = calculateMetCalories({ met: 10, weightKg: 72, durationSec: 1800, hrOverrideKcal: 412 });
  assert.equal(hrRes.kcal, 412);
  assert.equal(hrRes.source, 'hr_override');
  assert.equal(Math.round(hrRes.metKcalExact), 360);
});

test('getLatestWeightKg selalu mengambil berat terbaru valid dari log', () => {
  const latest = getLatestWeightKg([
    { dateKey: '2026-12-01', timestamp: '2026-12-01T06:00:00Z', weightKg: 74.5 },
    { dateKey: '2026-12-10', timestamp: '2026-12-10T06:00:00Z', weightKg: 72.1 },
    { dateKey: '2026-12-10', timestamp: '2026-12-10T18:00:00Z', weightKg: 72.4 },
    { dateKey: '2026-12-05', timestamp: '2026-12-05T06:00:00Z', weightKg: 73.2 },
  ], 75);
  assert.equal(latest.weightKg, 72.4);
  assert.equal(latest.source, 'log');

  const empty = getLatestWeightKg([], 68.5);
  assert.equal(empty.weightKg, 68.5);
  assert.equal(empty.source, 'profile');
});

test('calculateSessionCalories menghitung multi-segmen dengan tepat', () => {
  const res = calculateSessionCalories([
    { met: 8, durationSec: 900 },  // 8 * 70 * 0.25 = 140
    { met: 4, durationSec: 900 },  // 4 * 70 * 0.25 = 70
  ], 70);
  assert.equal(res.kcal, 210);
  assert.equal(res.totalDurationSec, 1800);
  assert.equal(res.avgMet, 6);
});

test('EMA-7, EMA-14, dan SMA-7 menghitung deret secara matematis tepat', () => {
  const pts = [
    { dateKey: '2026-12-01', weightKg: 70 },
    { dateKey: '2026-12-02', weightKg: 71 },
    { dateKey: '2026-12-03', weightKg: 69 },
  ];
  // alpha7 = 2/8 = 0.25
  // ema0 = 70; ema1 = 0.25*71 + 0.75*70 = 70.25; ema2 = 0.25*69 + 0.75*70.25 = 69.9375
  const ema7 = computeEMA(pts, 7);
  assert.equal(ema7[0], 70);
  assert.equal(ema7[1], 70.25);
  assert.equal(ema7[2], 69.9375);

  const sma7 = computeSMA(pts, 7);
  assert.equal(sma7[2], 70);
});

test('Deteksi lonjakan/retensi cairan memunculkan label edukatif non-medis', () => {
  const logs = [
    { id: '1', dateKey: '2026-12-01', timestamp: '2026-12-01T06:30:00Z', weightKg: 72.0, bowelMovement: true, urinated: true, highSaltCarb: false },
    { id: '2', dateKey: '2026-12-02', timestamp: '2026-12-02T06:30:00Z', weightKg: 71.9, bowelMovement: true, urinated: true, highSaltCarb: false },
    { id: '3', dateKey: '2026-12-03', timestamp: '2026-12-03T06:30:00Z', weightKg: 71.85, bowelMovement: true, urinated: true, highSaltCarb: false },
    { id: '4', dateKey: '2026-12-04', timestamp: '2026-12-04T07:10:00Z', weightKg: 72.65, bowelMovement: false, urinated: true, highSaltCarb: true },
  ];
  const analysis = analyzeWeightTrend(logs, { detectNoise: true });
  assert.equal(analysis.latest.noise.isNoise, true);
  assert.equal(analysis.latest.noise.type, 'spike_up');
  assert.equal(analysis.latest.noise.label, RETENTION_NOTICE_TEXT);
  assert.ok(analysis.latest.noise.reasons.includes('Tinggi garam/karbo'));
});

test('Deteksi plateau 14 hari mendeteksi tren stagnan saat masih jauh dari target', () => {
  const logs = [];
  for (let i = 0; i < 16; i++) {
    logs.push({
      id: `p_${i}`,
      dateKey: `2026-12-${String(i + 1).padStart(2, '0')}`,
      timestamp: `2026-12-${String(i + 1).padStart(2, '0')}T06:30:00Z`,
      weightKg: 73.0 + (i % 2 === 0 ? 0.05 : -0.05),
      bowelMovement: true,
      urinated: true,
      highSaltCarb: false,
    });
  }
  const analysis = analyzeWeightTrend(logs, { shortGoalKg: 68.0, longGoalKg: 65.0 });
  assert.equal(analysis.plateau.isPlateau, true);
  assert.equal(analysis.plateau.status, 'plateau');
  assert.ok(analysis.plateau.suggestion.length > 10);
});

test('TDEE Adaptif, BMR Mifflin-St Jeor, ACWR, dan Muscle Load 7 hari', () => {
  const bmr = calculateMifflinBmr({ weightKg: 73, heightCm: 173, age: 29, sex: 'male' });
  assert.equal(bmr, 1671);

  const demo = createDemoDataset('2026-12-22');
  const raka = demo.profiles[0];
  const rakaW = demo.weightLogs.filter((l) => l.profileId === raka.id);
  const rakaS = demo.workouts.filter((w) => w.profileId === raka.id);
  const rakaI = demo.intakeLogs.filter((i) => i.profileId === raka.id);
  const trend = analyzeWeightTrend(rakaW, { shortGoalKg: raka.shortGoalKg });

  const tdeeOff = calculateAdaptiveTdee({ profile: raka, trendPoints: trend.points, enabled: false });
  assert.equal(tdeeOff.enabled, false);
  assert.equal(tdeeOff.adaptiveTdee, raka.baselineTdee);

  const tdeeOn = calculateAdaptiveTdee({ profile: raka, trendPoints: trend.points, workouts: rakaS, intakeLogs: rakaI, enabled: true });
  assert.equal(tdeeOn.confidence, 'high');
  assert.ok(tdeeOn.adaptiveTdee > 1500 && tdeeOn.adaptiveTdee < 3500);

  const acwr = calculateAcwr(rakaS, '2026-12-22');
  assert.ok(acwr.ratio !== null && acwr.ratio > 0);

  const load = calculateMuscleLoad7d(rakaS, EXERCISES, '2026-12-22');
  assert.ok(load.activeCount >= 4);
  assert.equal(EXERCISES.length, 20);
});

test('GPX parser: jarak Haversine, elevasi, durasi, kalori, dan round-trip GPX/TCX', () => {
  // ~1.11 km per 0.01 deg latitude
  const approxM = haversineDistanceM(-6.20, 106.80, -6.21, 106.80);
  assert.ok(approxM > 1100 && approxM < 1120);

  const sampleGpx = `<?xml version="1.0" encoding="UTF-8"?>
  <gpx version="1.1" creator="Test">
    <trk>
      <name>Lari Pagi GBK</name>
      <trkseg>
        <trkpt lat="-6.2180" lon="106.8020"><ele>10.0</ele><time>2026-12-20T06:00:00Z</time></trkpt>
        <trkpt lat="-6.2230" lon="106.8020"><ele>16.0</ele><time>2026-12-20T06:04:00Z</time></trkpt>
        <trkpt lat="-6.2280" lon="106.8020"><ele>14.0</ele><time>2026-12-20T06:08:00Z</time></trkpt>
      </trkseg>
    </trk>
  </gpx>`;

  const parsed = parseGpx(sampleGpx, { weightKg: 70 });
  assert.equal(parsed.ok, true);
  assert.equal(parsed.data.title, 'Lari Pagi GBK');
  assert.ok(parsed.data.distanceKm > 1.0 && parsed.data.distanceKm < 1.2);
  assert.equal(parsed.data.durationSec, 480);
  assert.equal(parsed.data.elevationGainM, 6);
  assert.ok(parsed.data.kcal > 50);

  // Round-trip GPX & TCX export
  const exportedGpx = generateGpx(parsed.data);
  const reparsedGpx = parseGpx(exportedGpx, { weightKg: 70 });
  assert.equal(reparsedGpx.ok, true);
  assert.equal(reparsedGpx.data.pointCount, 3);

  const exportedTcx = generateTcx(parsed.data);
  const reparsedTcx = parseTcx(exportedTcx, { weightKg: 70 });
  assert.equal(reparsedTcx.ok, true);
  assert.ok(reparsedTcx.data.distanceKm > 1.0);
});

test('Edge cases GPX/TCX korup, kosong, dan tanpa timestamp', () => {
  assert.equal(parseGpx('').ok, false);
  assert.equal(parseGpx('<html>bukan gpx</html>').ok, false);
  assert.equal(parseGpx('<gpx><trk><trkseg></trkseg></trk></gpx>').ok, false);
  assert.equal(parseGpx('<gpx><trkpt invalid="1"/></gpx>').ok, false);

  const noTime = parseGpx('<gpx><trkpt lat="-6.20" lon="106.80"/><trkpt lat="-6.21" lon="106.80"/></gpx>', { weightKg: 70 });
  assert.equal(noTime.ok, true);
  assert.equal(noTime.data.durationEstimated, true);
  assert.ok(noTime.data.durationSec > 0);
});

test('CSV export, konversi satuan, selisih hari TZ-safe, dan JSON backup/restore', () => {
  assert.ok(Math.abs(toKg(fromKg(72.5, 'lb'), 'lb') - 72.5) < 0.001);
  assert.equal(daysBetweenLocal('2026-12-20', '2026-12-22'), 2);

  const demo = createDemoDataset('2026-12-22');
  const trend = analyzeWeightTrend(demo.weightLogs.filter((l) => l.profileId === 'prof_raka'));
  const csvW = exportWeightsCsv(trend.points, 'Raka');
  assert.ok(csvW.includes('ema_7_hari_kg'));
  const csvSum = exportDailySummaryCsv(trend.points, demo.workouts.filter((w) => w.profileId === 'prof_raka'), [], 'Raka');
  assert.ok(csvSum.includes('kalori_latihan_kkal'));

  const json = serializeBackupJson(demo);
  const restored = parseAndPrepareRestore(json, demo, 'replace');
  assert.equal(restored.ok, true);
  assert.equal(restored.stats.profiles, 2);

  const badJson = parseAndPrepareRestore('{rusak', demo, 'merge');
  assert.equal(badJson.ok, false);

  const runCal = estimateRunCalories({ distanceKm: 5, durationSec: 1800, weightKg: 70, elevationGainM: 50 });
  assert.ok(runCal.kcal > 280);
});

test('generatePromptSnapshot: format deterministik, toggle privasi OFF/ON, rentang, satuan, dan empty state', () => {
  const demo = createDemoDataset('2026-12-22');
  const raka = demo.profiles[0];
  const rakaW = demo.weightLogs.filter((l) => l.profileId === raka.id);
  const rakaS = demo.workouts.filter((w) => w.profileId === raka.id);
  const trend = analyzeWeightTrend(rakaW, { shortGoalKg: raka.shortGoalKg, longGoalKg: raka.longGoalKg });
  const acwr = calculateAcwr(rakaS, '2026-12-22');

  // Default OFF: tidak boleh ada baris Notes maupun status sensitif BAB/BAK/garam/catatan bebas
  const snapOff = generatePromptSnapshot({
    rangeKey: '14d',
    includeNotes: false,
    profile: raka,
    trend,
    workouts: rakaS,
    weightLogs: rakaW,
    acwr,
    todayKey: '2026-12-22',
  });
  assert.ok(snapOff.startsWith('[RITMAFIT SNAPSHOT | 14D | UNIT: kg, km, kcal]'));
  assert.ok(snapOff.includes('Profile: 29y, 173cm, target 70.0kg -> 65.0kg'));
  assert.ok(snapOff.includes('Weight: latest'));
  assert.ok(snapOff.includes('Last_Run: 3.22 km'));
  assert.ok(snapOff.includes('Task: Evaluasi tren berat'));
  assert.equal(snapOff.includes('Notes:'), false);
  assert.equal(snapOff.includes('BAB:'), false);
  assert.equal(snapOff.includes('Semalam tinggi garam'), false);

  // ON: menyertakan status detail & baris Notes
  const snapOn = generatePromptSnapshot({
    rangeKey: '14d',
    includeNotes: true,
    profile: raka,
    trend,
    workouts: rakaS,
    weightLogs: rakaW,
    acwr,
    todayKey: '2026-12-22',
  });
  assert.ok(snapOn.includes('BAB:'));
  assert.ok(snapOn.includes('Notes:'));
  assert.ok(snapOn.includes('Semalam tinggi garam'));

  // Rentang 7D / 30D / LAST_RUN dan satuan lb, mi
  const snapLastRun = generatePromptSnapshot({
    rangeKey: 'last_run',
    includeNotes: false,
    profile: { ...raka, weightUnit: 'lb', distanceUnit: 'mi' },
    trend,
    workouts: rakaS,
    weightLogs: rakaW,
    acwr,
    todayKey: '2026-12-22',
  });
  assert.ok(snapLastRun.startsWith('[RITMAFIT SNAPSHOT | LAST_RUN | UNIT: lb, mi, kcal]'));
  assert.ok(snapLastRun.includes('Workout: 1 sessions,'));
  assert.ok(snapLastRun.includes('mi, '));

  // Empty state tanpa log berat maupun lari
  const snapEmpty = generatePromptSnapshot({
    rangeKey: '7d',
    includeNotes: false,
    profile: raka,
    trend: { latest: null },
    workouts: [],
    weightLogs: [],
    acwr: { ratio: null, status: 'building' },
    todayKey: '2026-12-22',
  });
  assert.ok(snapEmpty.startsWith('[RITMAFIT SNAPSHOT | 7D | UNIT: kg, km, kcal]'));
  assert.ok(snapEmpty.includes('Weight: latest - | EMA7 - | EMA14 - | delta_24h 0.00kg (no_data)'));
  assert.ok(snapEmpty.includes('Last_Run: none'));
  assert.ok(snapEmpty.includes('ACWR n/a (building_baseline)'));
});

