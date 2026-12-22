/**
 * RitmaFit — Aplikasi Kebugaran Offline-First, Multi-User Lokal, Tanpa API Key & Tanpa Login.
 * Seluruh logika bisnis berada di ./core/*.js agar transparan & teruji unit.
 */

import {
  DAY_NAMES_ID,
  addDaysToDateKey,
  combineLocalDateTime,
  createId,
  daysBetweenLocal,
  escapeHtml,
  formatClock,
  formatDistance,
  formatDuration,
  formatNumberId,
  formatPace,
  formatShortDateId,
  formatSignedWeight,
  formatWeight,
  formatWeightValue,
  fromKg,
  fromKm,
  getWeekStartKey,
  getWeekdayIndexMon0,
  parseNumberSafe,
  toKg,
  toKm,
  toLocalDateKey,
  toLocalTimeStr,
} from './core/units.js';
import {
  MET_FORMULA_LABEL,
  calculateMetCalories,
  calculateSessionCalories,
  estimateRunCalories,
  getLatestWeightKg,
} from './core/metEngine.js';
import { analyzeWeightTrend, previewNoiseForInput } from './core/weightTrend.js';
import { calculateAdaptiveTdee, calculateMifflinBmr } from './core/tdeeAdaptive.js';
import { calculateAcwr } from './core/acwr.js';
import { MUSCLE_GROUPS, calculateMuscleLoad7d } from './core/muscleLoad.js';
import {
  exportDailySummaryCsv,
  exportWeightsCsv,
  exportWorkoutsCsv,
  generateGpx,
  generateTcx,
  parseGpx,
  parseTcx,
  projectTrackToSvgPath,
} from './core/gpxParser.js';
import { generatePromptSnapshot } from './core/promptSnapshot.js';
import {
  estimateStorageUsageKb,
  getStorageBackend,
  loadDatabase,
  parseAndPrepareRestore,
  saveDatabase,
  serializeBackupJson,
} from './core/storage.js';
import {
  DEFAULT_WEEKLY_SCHEDULE,
  EXERCISES,
  EXERCISE_MAP,
  ROUTINE_PRESETS,
  buildSessionStepsFromPreset,
  estimatePresetDurationSec,
} from './data/exercises.js';
import { createDemoDataset, createEmptyDataset } from './data/demoData.js';
import { playCue, unlockAudio } from './audio/cueAudio.js';
import { getExerciseSvg } from './ui/exerciseSvgs.js';
import { renderBodyMapSvg } from './ui/bodyMap.js';
import {
  renderConcentricRingsSvg,
  renderSegmentedBar,
  renderWeeklyBurnChartSvg,
  renderWeightTrendChartSvg,
} from './ui/charts.js';

// === SVG ICONS ===
const ICON = {
  home: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M3 10.5L12 3l9 7.5"/><path d="M5 10v9a1 1 0 0 0 1 1h12a1 1 0 0 0 1-1v-9"/></svg>`,
  workout: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M6.5 6.5v11M17.5 6.5v11M3 9v6M21 9v6M6.5 12h11"/></svg>`,
  history: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.9" stroke-linecap="round" stroke-linejoin="round"><path d="M3 17l6-6 4 4 8-8"/><path d="M17 7h4v4"/></svg>`,
  settings: `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 0 0 .33 1.82l.06.06a2 2 0 1 1-2.83 2.83l-.06-.06a1.65 1.65 0 0 0-1.82-.33 1.65 1.65 0 0 0-1 1.51V21a2 2 0 1 1-4 0v-.09a1.65 1.65 0 0 0-1-1.51 1.65 1.65 0 0 0-1.82.33l-.06.06a2 2 0 1 1-2.83-2.83l.06-.06a1.65 1.65 0 0 0 .33-1.82 1.65 1.65 0 0 0-1.51-1H3a2 2 0 1 1 0-4h.09a1.65 1.65 0 0 0 1.51-1 1.65 1.65 0 0 0-.33-1.82l-.06-.06a2 2 0 1 1 2.83-2.83l.06.06a1.65 1.65 0 0 0 1.82.33h.01a1.65 1.65 0 0 0 1-1.51V3a2 2 0 1 1 4 0v.09a1.65 1.65 0 0 0 1 1.51h.01a1.65 1.65 0 0 0 1.82-.33l.06-.06a2 2 0 1 1 2.83 2.83l-.06.06a1.65 1.65 0 0 0-.33 1.82v.01a1.65 1.65 0 0 0 1.51 1H21a2 2 0 1 1 0 4h-.09a1.65 1.65 0 0 0-1.51 1z"/></svg>`,
  plus: `<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>`,
  play: `<svg width="18" height="18" viewBox="0 0 24 24" fill="currentColor"><path d="M7 4.8v14.4L19 12z"/></svg>`,
  pause: `<svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor"><rect x="6" y="4" width="4.5" height="16" rx="1.5"/><rect x="13.5" y="4" width="4.5" height="16" rx="1.5"/></svg>`,
  prev: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M15 18l-6-6 6-6"/></svg>`,
  next: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M9 18l6-6-6-6"/></svg>`,
  close: `<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M18 6L6 18M6 6l12 12"/></svg>`,
  soundOn: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 5L6 9H2v6h4l5 4V5z"/><path d="M15.54 8.46a5 5 0 0 1 0 7.07"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14"/></svg>`,
  soundOff: `<svg width="19" height="19" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M11 5L6 9H2v6h4l5 4V5z"/><path d="M23 9l-6 6M17 9l6 6"/></svg>`,
  warn: `<svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" style="flex-shrink:0;margin-top:1px"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"/><line x1="12" y1="9" x2="12" y2="13"/><line x1="12" y1="17" x2="12.01" y2="17"/></svg>`,
  brand: `<svg width="22" height="22" viewBox="0 0 32 32" fill="none"><circle cx="16" cy="16" r="11" stroke="#FF6A1A" stroke-width="2.6" stroke-dasharray="50 20" transform="rotate(-80 16 16)"/><path d="M9 17h3.2l2.1-5.5 3.1 9.5 2.4-4H23" stroke="#A855F7" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round"/></svg>`,
};

// === APPLICATION STATE ===
const state = {
  db: null,
  tab: 'today', // 'today' | 'train' | 'history'
  selectedPresetId: 'preset-jump-rope',
  selectedScale: 1.0, // 0.75 | 1.0 | 1.25 | 1.5
  bodySide: 'front',
  selectedMuscle: null,
  showFormulaCard: false,
  trainFilter: 'semua',
  trainSearch: '',
  trainMuscleFilter: null,
  trainSubView: 'katalog', // 'katalog' | 'preset' | 'jadwal'
  historySubView: 'grafik', // 'grafik' | 'sesi' | 'berat' | 'ekspor'
  historyRangeDays: 30, // 14 | 30 | 90 | 0 (semua)
  promptRange: '14d', // '7d' | '14d' | '30d' | 'last_run'
  promptIncludeNotes: false, // privasi: default OFF
  chartSelectedIdx: null,
  showSmaLine: true,
  sessionFilter: 'semua',
  modal: null, // { type, payload }
  toast: null, // { message, undoFn }
  player: null, // active guided session state
  pendingImport: null, // parsed gpx/tcx/json before confirm
  fileImportMode: 'gpx',
};

let toastTimer = null;
let playerTickTimer = null;

// === PERSISTENCE HELPERS ===
async function persistDb() {
  if (!state.db) return true;
  const res = await saveDatabase(state.db);
  if (!res.ok) {
    showToast(res.message || 'Gagal menyimpan data lokal.', null, 6000);
    return false;
  }
  return true;
}

function getActiveProfile() {
  if (!state.db?.profiles?.length) return null;
  return state.db.profiles.find((p) => p.id === state.db.activeProfileId) || state.db.profiles[0];
}

function getProfileWeights(profileId) {
  return (state.db?.weightLogs || []).filter((l) => l.profileId === profileId);
}

function getProfileWorkouts(profileId) {
  return (state.db?.workouts || []).filter((w) => w.profileId === profileId);
}

function getProfileIntakes(profileId) {
  return (state.db?.intakeLogs || []).filter((i) => i.profileId === profileId);
}

function getProfileSchedule(profileId) {
  const existing = (state.db?.schedules || []).find((s) => s.profileId === profileId);
  if (existing && Array.isArray(existing.days) && existing.days.length === 7) return existing;
  return { id: `sched_${profileId}`, profileId, days: DEFAULT_WEEKLY_SCHEDULE.map((d) => ({ ...d })) };
}

function computeDashboardContext() {
  const profile = getActiveProfile();
  const todayKey = toLocalDateKey();
  const wUnit = profile?.weightUnit || 'kg';
  const dUnit = profile?.distanceUnit || 'km';
  const weightLogs = getProfileWeights(profile.id);
  const workouts = getProfileWorkouts(profile.id);
  const intakeLogs = getProfileIntakes(profile.id);
  const settings = state.db.settings || {};

  const latestWeight = getLatestWeightKg(weightLogs, profile.startWeightKg || 70);
  const trend = analyzeWeightTrend(weightLogs, {
    detectNoise: settings.noiseDetectionEnabled !== false,
    shortGoalKg: profile.shortGoalKg,
    longGoalKg: profile.longGoalKg,
    fallbackWeightKg: profile.startWeightKg || 70,
  });

  const tdee = calculateAdaptiveTdee({
    profile,
    trendPoints: trend.points,
    workouts,
    intakeLogs,
    enabled: settings.adaptiveTdeeEnabled !== false,
  });

  const acwr = calculateAcwr(workouts, todayKey);
  const muscleLoad = calculateMuscleLoad7d(workouts, EXERCISES, todayKey);

  // Metrik 7 hari terakhir (selaras dengan Peta Beban Otot 7 Hari & EMA-7)
  const weekStart = addDaysToDateKey(todayKey, -6);
  const weekWeightDays = new Set();
  for (const l of weightLogs) {
    if (l.dateKey && daysBetweenLocal(weekStart, l.dateKey) >= 0 && daysBetweenLocal(l.dateKey, todayKey) >= 0) {
      weekWeightDays.add(l.dateKey);
    }
  }
  const weekWorkouts = workouts.filter(
    (w) => w.dateKey && daysBetweenLocal(weekStart, w.dateKey) >= 0 && daysBetweenLocal(w.dateKey, todayKey) >= 0
  );
  const weekKcal = weekWorkouts.reduce((acc, w) => acc + (Number(w.kcal) || 0), 0);
  const weekDistanceKm = weekWorkouts.reduce((acc, w) => acc + (Number(w.distanceKm) || 0), 0);
  const weekDurationMin = Math.round(weekWorkouts.reduce((acc, w) => acc + (Number(w.durationSec) || 0), 0) / 60);

  return {
    profile,
    todayKey,
    wUnit,
    dUnit,
    weightLogs,
    workouts,
    intakeLogs,
    latestWeight,
    trend,
    tdee,
    acwr,
    muscleLoad,
    weekWeightCount: weekWeightDays.size,
    weekSessionsCount: weekWorkouts.length,
    weekKcal: Math.round(weekKcal),
    weekDistanceKm,
    weekDurationMin,
    schedule: getProfileSchedule(profile.id),
  };
}

// === TOAST / UNDO ===
function showToast(message, undoFn = null, ms = 4800) {
  if (toastTimer) clearTimeout(toastTimer);
  state.toast = { message, undoFn };
  renderToast();
  toastTimer = setTimeout(() => {
    state.toast = null;
    renderToast();
  }, ms);
}

function renderToast() {
  const old = document.getElementById('toast-box');
  if (old) old.remove();
  if (!state.toast) return;
  const el = document.createElement('div');
  el.id = 'toast-box';
  el.className = 'toast';
  el.setAttribute('role', 'status');
  el.innerHTML = `
    <span>${escapeHtml(state.toast.message)}</span>
    ${state.toast.undoFn ? `<button type="button" id="toast-undo-btn">Urungkan</button>` : ''}
  `;
  document.body.appendChild(el);
  if (state.toast.undoFn) {
    el.querySelector('#toast-undo-btn')?.addEventListener('click', () => {
      const fn = state.toast?.undoFn;
      state.toast = null;
      if (toastTimer) clearTimeout(toastTimer);
      renderToast();
      if (fn) fn();
    });
  }
}

// === EXPORT / NATIVE SHARE HELPER ===
async function copyTextWithFallback(text) {
  if (typeof navigator !== 'undefined' && navigator.clipboard && typeof navigator.clipboard.writeText === 'function') {
    try {
      await navigator.clipboard.writeText(text);
      return true;
    } catch {
      // Lanjut ke fallback textarea (WebView lama / konteks non-secure)
    }
  }
  try {
    const ta = document.createElement('textarea');
    ta.value = text;
    ta.setAttribute('readonly', '');
    ta.style.position = 'fixed';
    ta.style.top = '-9999px';
    ta.style.left = '-9999px';
    ta.style.opacity = '0';
    document.body.appendChild(ta);
    ta.focus();
    ta.select();
    ta.setSelectionRange(0, text.length);
    const ok = document.execCommand('copy');
    ta.remove();
    return Boolean(ok);
  } catch {
    return false;
  }
}

function exportTextFile(filename, content, mimeType = 'text/plain;charset=utf-8') {
  // Dukungan Android WebView JavascriptInterface untuk Share Sheet
  if (typeof window !== 'undefined' && window.RitmaFitNative && typeof window.RitmaFitNative.shareText === 'function') {
    try {
      window.RitmaFitNative.shareText(filename, content, mimeType);
      showToast(`Membagikan ${filename}…`);
      return;
    } catch {
      // Fallback ke download browser biasa
    }
  }
  try {
    const blob = new Blob([content], { type: mimeType });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    setTimeout(() => {
      URL.revokeObjectURL(url);
      a.remove();
    }, 350);
    showToast(`File ${filename} berhasil diekspor.`);
  } catch {
    showToast('Gagal mengekspor file di browser ini.');
  }
}

// === RENDERING HELPERS ===
function initialsOf(name) {
  const parts = String(name || 'RF').trim().split(/\s+/);
  return ((parts[0]?.[0] || '') + (parts[1]?.[0] || parts[0]?.[1] || '')).toUpperCase() || 'RF';
}

function renderTopBar(ctx) {
  const backendLbl = getStorageBackend() === 'indexeddb' ? 'IndexedDB' : 'localStorage';
  return `
    <header class="top-bar">
      <div class="brand-group">
        <div class="brand-mark">${ICON.brand}</div>
        <div>
          <h1 class="brand-title">RitmaFit</h1>
          <div class="offline-sub"><span class="offline-dot"></span><span>Offline • ${backendLbl}</span></div>
        </div>
      </div>
      <div class="top-actions">
        <button type="button" class="profile-chip" data-action="open-profiles" aria-label="Ganti profil lokal">
          <span class="profile-avatar">${escapeHtml(initialsOf(ctx.profile.name))}</span>
          <span class="profile-name">${escapeHtml(ctx.profile.name)}</span>
        </button>
        <button type="button" class="icon-btn" data-action="open-settings" aria-label="Pengaturan &amp; transparansi rumus">
          ${ICON.settings}
        </button>
      </div>
    </header>
    ${state.db.hasDemoData ? `
      <div class="demo-banner">
        <span>Data contoh aktif agar grafik &amp; peta otot langsung terlihat.</span>
        <button type="button" data-action="clear-demo">Hapus Demo</button>
      </div>
    ` : ''}
  `;
}

function renderBottomNav() {
  const tabs = [
    { id: 'today', label: 'Hari Ini', icon: ICON.home },
    { id: 'train', label: 'Latihan', icon: ICON.workout },
    { id: 'history', label: 'Riwayat & Ekspor', icon: ICON.history },
  ];
  return `
    <nav class="bottom-nav" aria-label="Navigasi utama">
      <div class="bottom-nav-inner">
        ${tabs.map((t) => `
          <button type="button" class="nav-tab ${state.tab === t.id ? 'active' : ''}" data-action="switch-tab" data-tab="${t.id}" aria-current="${state.tab === t.id ? 'page' : 'false'}">
            ${t.icon}
            <span>${t.label}</span>
          </button>
        `).join('')}
      </div>
    </nav>
  `;
}

// === TAB 1: HARI INI ===
function renderTodayTab(ctx) {
  const { profile, trend, wUnit, dUnit, muscleLoad, acwr, tdee } = ctx;
  const activeWeightKg = trend.latest ? trend.ema7 : ctx.latestWeight.weightKg;
  const shortGoal = Number(profile.shortGoalKg) || 70;
  const longGoal = Number(profile.longGoalKg) || 65;
  const gapShort = activeWeightKg - shortGoal;
  const gapLong = activeWeightKg - longGoal;
  const startKg = Number(profile.startWeightKg) || activeWeightKg;
  const totalSpan = Math.max(0.5, Math.abs(startKg - longGoal));
  const doneSpan = Math.max(0, Math.min(totalSpan, Math.abs(startKg - activeWeightKg)));
  const checkpointRatio = startKg > longGoal
    ? Math.max(0, Math.min(1, (startKg - activeWeightKg) / totalSpan))
    : startKg < longGoal
      ? Math.max(0, Math.min(1, (activeWeightKg - startKg) / totalSpan))
      : doneSpan / totalSpan;

  const latestNoise = trend.latest?.noise;
  const showNoiseAlert = state.db.settings?.noiseDetectionEnabled !== false && latestNoise?.isNoise;

  // Multi-ring progress (3 rings konsentris khas gambar referensi)
  const wGoal = Math.max(1, Number(profile.weeklyWeightLogsGoal) || 5);
  const sGoal = Math.max(1, Number(profile.weeklySessionsGoal) || 4);
  const dGoal = Math.max(1, Number(profile.weeklyDistanceGoalKm) || 10);
  const wPct = Math.min(100, Math.round((ctx.weekWeightCount / wGoal) * 100));
  const sPct = Math.min(100, Math.round((ctx.weekSessionsCount / sGoal) * 100));
  const dPct = Math.min(100, Math.round((ctx.weekDistanceKm / dGoal) * 100));
  const avgRingPct = Math.round((wPct + sPct + dPct) / 3);

  const ringsSvg = renderConcentricRingsSvg([
    { pct: sPct, color: '#FF6A1A', track: 'rgba(255,106,26,0.14)' },
    { pct: wPct, color: '#A855F7', track: 'rgba(168,85,247,0.14)' },
    { pct: dPct, color: '#6E7BFF', track: 'rgba(110,123,255,0.14)' },
  ]);

  // Selected Preset Card
  const preset = ROUTINE_PRESETS.find((p) => p.id === state.selectedPresetId) || ROUTINE_PRESETS[0];
  const presetSteps = buildSessionStepsFromPreset(preset, state.selectedScale);
  const estDurSec = estimatePresetDurationSec(preset, state.selectedScale);
  const estWorkSegs = presetSteps.map((s) => ({ met: s.met, durationSec: s.workSec }));
  const estCal = calculateSessionCalories(estWorkSegs, ctx.latestWeight.weightKg);

  // Body map selected muscle detail
  const selMuscle = state.selectedMuscle ? muscleLoad.regions[state.selectedMuscle] : null;
  const acwrRatioDisplay = acwr.ratio !== null ? acwr.ratio.toFixed(2) : '—';
  const acwrBarRatio = acwr.ratio !== null ? Math.min(1, acwr.ratio / 1.8) : 0.25;

  return `
    <div class="bento-grid dashboard-grid">
      <div class="bento-col">
        <!-- Hero EMA Weight Card (inspirasi kartu 36 DAYS) -->
        <section class="card card-indigo" aria-label="Berat rata-rata 7 hari EMA">
          <div class="card-header" style="margin-bottom:4px;">
            <div>
              <p class="card-eyebrow">Berat 7 Hari (EMA)</p>
              <p class="card-sub">${trend.latest ? `Log terbaru ${formatWeight(trend.latestRawKg, wUnit)} • ${formatShortDateId(trend.latest.dateKey)}` : 'Belum ada timbangan tercatat'}</p>
            </div>
            <button type="button" class="hero-quick-btn" data-action="open-weight-sheet">
              ${ICON.plus}<span>Catat Berat</span>
            </button>
          </div>
          <div class="hero-value-row">
            <span class="hero-big tabular">${formatWeightValue(activeWeightKg, wUnit, 2)}</span>
            <span class="hero-unit">${wUnit}</span>
          </div>
          <div class="hero-meta-row">
            <span class="metric-pill ${trend.delta7dEmaKg <= 0 ? 'good' : 'warn'}">
              ${formatSignedWeight(trend.delta7dEmaKg, wUnit)} / 7 hr EMA
            </span>
            <span class="metric-pill purple">EMA-14: ${formatWeight(trend.ema14, wUnit)}</span>
            ${trend.previous ? `<span class="metric-pill">Δ hari: ${formatSignedWeight(trend.deltaDayKg, wUnit)}</span>` : ''}
          </div>
          ${showNoiseAlert ? `
            <div class="noise-alert" role="note">
              ${ICON.warn}
              <div>
                <strong>${escapeHtml(latestNoise.label)}</strong>
                ${latestNoise.reasons.length ? `<div style="opacity:.82;margin-top:2px;">Konteks: ${escapeHtml(latestNoise.reasons.join(' • '))}</div>` : ''}
              </div>
            </div>
          ` : ''}
        </section>

        <!-- Checkpoint & Kalori 7 Hari -->
        <div class="dual-row">
          <section class="card" aria-label="Jarak ke checkpoint">
            <p class="card-eyebrow">Ke Checkpoint</p>
            <div class="mini-stat-value tabular">
              ${formatWeightValue(Math.abs(gapShort), wUnit, 1)}<span class="mini-stat-unit">${wUnit}</span>
            </div>
            <p class="card-sub" style="margin-top:4px;white-space:nowrap;">
              CP1: <strong>${formatWeight(shortGoal, wUnit, 1)}</strong><br>
              CP2: ${formatWeight(longGoal, wUnit, 1)} ${gapLong > 0 ? `(−${formatWeightValue(gapLong, wUnit, 1)})` : '✓'}
            </p>
            ${renderSegmentedBar({ valueRatio: checkpointRatio, segments: 12 })}
          </section>

          <section class="card card-warm" aria-label="Kalori terbakar 7 hari terakhir">
            <p class="card-eyebrow">Kalori 7 Hari</p>
            <div class="mini-stat-value tabular">
              ${formatNumberId(ctx.weekKcal)}<span class="mini-stat-unit">kkal</span>
            </div>
            <p class="card-sub" style="margin-top:6px;">
              ${ctx.weekSessionsCount} sesi • ${ctx.weekDurationMin} mnt<br>
              Berat aktif: <strong>${formatWeight(ctx.latestWeight.weightKg, wUnit, 1)}</strong>
            </p>
            <div style="margin-top:10px;">
              <button type="button" class="mini-action-btn" data-action="open-manual-workout" style="width:100%;min-height:34px;">+ Log Aktivitas / Lari</button>
            </div>
          </section>
        </div>

        <!-- Multi-Ring Progress Card (referensi center phone Accountability) -->
        <section class="card" aria-label="Akuntabilitas 7 hari terakhir">
          <div class="card-header">
            <div>
              <p class="card-eyebrow">Akuntabilitas</p>
              <h2 class="card-title">Progres 7 Hari Terakhir</h2>
            </div>
            <span class="metric-pill orange tabular">${avgRingPct}% rata-rata</span>
          </div>
          <div class="rings-stats">
            <div>
              <div class="ring-stat-num tabular">${ctx.weekSessionsCount}<span class="ring-stat-den">/${sGoal}</span></div>
              <div class="ring-stat-lbl"><span class="dot-swatch" style="background:#FF6A1A"></span>Sesi (${sPct}%)</div>
            </div>
            <div>
              <div class="ring-stat-num tabular">${ctx.weekWeightCount}<span class="ring-stat-den">/${wGoal}</span></div>
              <div class="ring-stat-lbl"><span class="dot-swatch" style="background:#A855F7"></span>Log Berat (${wPct}%)</div>
            </div>
            <div>
              <div class="ring-stat-num tabular">${fromKm(ctx.weekDistanceKm, dUnit).toFixed(1)}<span class="ring-stat-den">/${fromKm(dGoal, dUnit).toFixed(0)}</span></div>
              <div class="ring-stat-lbl"><span class="dot-swatch" style="background:#6E7BFF"></span>${dUnit} (${dPct}%)</div>
            </div>
          </div>
          <div class="rings-wrap">
            ${ringsSvg}
            <div class="rings-center">
              <span class="rings-center-pct tabular">${avgRingPct}%</span>
              <span class="rings-center-lbl">mingguan</span>
            </div>
          </div>
        </section>

        <!-- Quick Preset & Primary Orange CTA (referensi Smart Strength) -->
        <section class="card card-warm" aria-label="Mulai rutinitas cepat">
          <div class="card-header" style="margin-bottom:6px;">
            <div>
              <p class="card-eyebrow">Preset Cepat</p>
              <h2 class="card-title">${escapeHtml(preset.name)}</h2>
            </div>
            <span class="metric-pill purple">${escapeHtml(preset.badge)}</span>
          </div>
          <p class="card-sub">${escapeHtml(preset.description)}</p>
          <div class="chip-row">
            ${ROUTINE_PRESETS.slice(0, 4).map((p) => `
              <button type="button" class="chip ${p.id === preset.id ? 'active' : ''}" data-action="select-preset" data-id="${p.id}">
                ${escapeHtml(p.shortName)}
              </button>
            `).join('')}
          </div>
          <p class="card-eyebrow" style="margin:6px 0 7px;">Skala Durasi Interval</p>
          <div class="duration-grid">
            ${[[0.75, 'Ringkas'], [1.0, 'Standar'], [1.25, 'Ekstra'], [1.5, 'Penuh']].map(([sc, lbl]) => `
              <button type="button" class="dur-pill ${state.selectedScale === sc ? 'active' : ''}" data-action="select-scale" data-scale="${sc}">
                ${lbl}
              </button>
            `).join('')}
          </div>
          <div class="preset-meta">
            <span>${presetSteps.length} segmen • ±${formatDuration(estDurSec)}</span>
            <span class="tabular" style="color:var(--orange-bright);font-weight:600;">±${estCal.kcal} kkal (MET)</span>
          </div>
          <button type="button" class="btn-primary" data-action="start-preset" data-id="${preset.id}">
            ${ICON.play}<span>Mulai Sesi</span>
          </button>
        </section>
      </div>

      <div class="bento-col">
        <!-- Interactive Body Map / Muscle Load Card (referensi Smart BodyScan diadaptasi jujur) -->
        <section class="card card-indigo" aria-label="Peta beban otot 7 hari">
          <div class="card-header">
            <div>
              <p class="card-eyebrow">Peta Beban Latihan</p>
              <h2 class="card-title">Beban Otot 7 Hari</h2>
            </div>
            <div class="seg-toggle" role="group" aria-label="Pilih sisi tubuh">
              <button type="button" class="${state.bodySide === 'front' ? 'active' : ''}" data-action="body-side" data-side="front">Depan</button>
              <button type="button" class="${state.bodySide === 'back' ? 'active' : ''}" data-action="body-side" data-side="back">Belakang</button>
            </div>
          </div>

          <div class="bodymap-stats">
            <div>
              <div class="bm-stat-val tabular">${muscleLoad.activeCount}/${muscleLoad.totalGroups}</div>
              <div class="bm-stat-lbl">Kelompok Otot Aktif</div>
            </div>
            <div>
              <div class="bm-stat-val tabular">${muscleLoad.balanceScore}<span style="font-size:.95rem;color:var(--text-muted)">/100</span></div>
              <div class="bm-stat-lbl">Cakupan Latihan</div>
            </div>
          </div>

          <div class="bm-stage">
            ${renderBodyMapSvg({ regions: muscleLoad.regions, side: state.bodySide, selectedMuscle: state.selectedMuscle })}
          </div>

          <div class="bm-legend">
            <span><span class="dot-swatch" style="background:#2A2E3F"></span>Istirahat</span>
            <span><span class="dot-swatch" style="background:rgba(124,92,255,0.65)"></span>Ringan–Sedang</span>
            <span><span class="dot-swatch" style="background:#FF6A1A"></span>Tinggi</span>
          </div>

          <div class="chip-row" style="justify-content:center;margin-top:10px;">
            ${MUSCLE_GROUPS.map((m) => `
              <button type="button" class="chip ${state.selectedMuscle === m.id ? 'active' : ''}" style="min-height:30px;padding:4px 10px;font-size:0.72rem;" data-action="select-muscle" data-muscle="${m.id}">
                ${escapeHtml(m.label)} ${muscleLoad.regions[m.id]?.pct || 0}%
              </button>
            `).join('')}
          </div>

          ${selMuscle ? `
            <div class="bm-detail">
              <div>
                <strong>${escapeHtml(selMuscle.label)}</strong> — Beban ${selMuscle.pct}% (${escapeHtml(selMuscle.level)})<br>
                <span style="color:var(--text-muted);font-size:0.73rem;">${selMuscle.sessions} sesi • ±${selMuscle.minutes} menit tertimbang</span>
              </div>
              <button type="button" class="mini-action-btn" data-action="filter-by-muscle" data-muscle="${selMuscle.id}" style="color:var(--orange-bright);">Lihat Gerakan</button>
            </div>
          ` : ''}

          <p class="disclaimer-note">Visualisasi ilustratif berbasis log latihan 7 hari terakhir (bukan scan tubuh 3D medis atau estimasi lemak tubuh).</p>
        </section>

        <!-- Analisis Algoritma Lokal Transparan: TDEE Adaptif, Plateau & ACWR -->
        <section class="card" aria-label="Analisis algoritma lokal">
          <div class="card-header">
            <div>
              <p class="card-eyebrow">Analisis Lokal Transparan</p>
              <h2 class="card-title">Beban &amp; TDEE Adaptif</h2>
            </div>
            <button type="button" class="mini-action-btn" data-action="toggle-formula-card">
              ${state.showFormulaCard ? 'Tutup Rumus' : 'Cek Rumus'}
            </button>
          </div>

          <div class="dual-row" style="margin-bottom:8px;">
            <div>
              <div class="card-eyebrow">TDEE Adaptif</div>
              <div class="bm-stat-val tabular" style="margin-top:4px;">${tdee.adaptiveTdee} <span style="font-size:.78rem;color:var(--text-muted)">kkal</span></div>
              <span class="metric-pill ${tdee.confidence === 'high' ? 'good' : tdee.confidence === 'off' ? '' : 'purple'}" style="margin-top:5px;">
                ${escapeHtml(tdee.confidenceLabel)}
              </span>
            </div>
            <div>
              <div class="card-eyebrow">ACWR (7h vs 28h)</div>
              <div class="bm-stat-val tabular" style="margin-top:4px;">${acwrRatioDisplay}</div>
              <span class="metric-pill ${acwr.status === 'high_risk' ? 'danger' : acwr.status === 'caution' ? 'warn' : acwr.status === 'optimal' ? 'good' : 'purple'}" style="margin-top:5px;">
                ${escapeHtml(acwr.label)}
              </span>
            </div>
          </div>

          ${renderSegmentedBar({ valueRatio: acwrBarRatio, segments: 12, labelLeft: '0.0 Pemulihan', labelRight: '1.8 Deload' })}
          <p class="card-sub" style="margin-top:8px;">${escapeHtml(acwr.advice)}</p>

          ${ctx.trend.plateau.isPlateau ? `
            <div class="noise-alert" style="background:rgba(124,92,255,0.12);border-color:rgba(124,92,255,0.32);color:#DDD6FE;">
              ${ICON.warn}
              <div>
                <strong>Plateau 14 Hari Terdeteksi</strong><br>
                ${escapeHtml(ctx.trend.plateau.message)}
                ${ctx.trend.plateau.suggestion ? `<div style="margin-top:4px;color:#fff;">Saran terukur: ${escapeHtml(ctx.trend.plateau.suggestion)}</div>` : ''}
              </div>
            </div>
          ` : `
            <div class="metric-line" style="margin-top:8px;font-size:0.78rem;color:var(--text-secondary);">
              <span>Status Tren 14 Hari</span>
              <span style="text-align:right;color:var(--text-primary);">${escapeHtml(ctx.trend.plateau.status === 'progressing' ? 'Bergerak sesuai arah' : ctx.trend.plateau.status === 'near_target' ? 'Dekat target' : 'Membangun data')}</span>
            </div>
          `}

          ${state.showFormulaCard ? `
            <div class="formula-box">
              <div><strong>MET:</strong> ${escapeHtml(MET_FORMULA_LABEL)}</div>
              <div style="margin-top:6px;"><strong>TDEE Adaptif:</strong> ${escapeHtml(tdee.formulaText)}</div>
              <div style="margin-top:6px;"><strong>ACWR:</strong> ${escapeHtml(acwr.formula)} (7h: ${acwr.acuteLoad7d} • 28h avg: ${acwr.chronicWeeklyAvg})</div>
            </div>
          ` : ''}
        </section>
      </div>
    </div>
  `;
}

// === TAB 2: LATIHAN ===
function renderTrainTab(ctx) {
  const { schedule } = ctx;
  const todayIdx = getWeekdayIndexMon0(ctx.todayKey);
  const q = state.trainSearch.trim().toLowerCase();

  const filteredExercises = EXERCISES.filter((ex) => {
    if (state.trainFilter === 'kardio' && ex.category !== 'kardio') return false;
    if (state.trainFilter === 'kekuatan' && ex.category !== 'kekuatan') return false;
    if (state.trainFilter === 'mobilitas' && ex.category !== 'mobilitas') return false;
    if (state.trainFilter === 'hujan' && !ex.rainyDay) return false;
    if (state.trainMuscleFilter) {
      const hit = ex.primaryMuscles.includes(state.trainMuscleFilter) || ex.secondaryMuscles.includes(state.trainMuscleFilter);
      if (!hit) return false;
    }
    if (q) {
      const hay = `${ex.name} ${ex.category} ${ex.equipment} ${ex.primaryMuscles.join(' ')}`.toLowerCase();
      if (!hay.includes(q)) return false;
    }
    return true;
  });

  const subTabs = `
    <div class="chip-row" style="margin:0 0 12px;">
      <button type="button" class="chip ${state.trainSubView === 'katalog' ? 'active' : ''}" data-action="train-sub" data-sub="katalog">Katalog (20)</button>
      <button type="button" class="chip ${state.trainSubView === 'preset' ? 'active' : ''}" data-action="train-sub" data-sub="preset">Rutinitas Siap</button>
      <button type="button" class="chip ${state.trainSubView === 'jadwal' ? 'active' : ''}" data-action="train-sub" data-sub="jadwal">Jadwal Mingguan</button>
    </div>
  `;

  if (state.trainSubView === 'preset') {
    return `
      ${subTabs}
      <div class="bento-col">
        ${ROUTINE_PRESETS.map((p) => {
          const steps = buildSessionStepsFromPreset(p, 1.0);
          const dur = estimatePresetDurationSec(p, 1.0);
          const cal = calculateSessionCalories(steps.map((s) => ({ met: s.met, durationSec: s.workSec })), ctx.latestWeight.weightKg);
          return `
            <section class="card">
              <div class="card-header">
                <div>
                  <p class="card-eyebrow">${escapeHtml(p.badge)} • ${steps.length} gerakan</p>
                  <h2 class="card-title">${escapeHtml(p.name)}</h2>
                </div>
                <span class="metric-pill orange tabular">±${cal.kcal} kkal</span>
              </div>
              <p class="card-sub">${escapeHtml(p.description)}</p>
              <div class="preset-meta">
                <span>Estimasi ±${formatDuration(dur)}</span>
                <span>${p.rainyDay ? 'Indoor / Hujan OK' : 'Outdoor'}</span>
              </div>
              <button type="button" class="btn-primary" data-action="start-preset" data-id="${p.id}">
                ${ICON.play}<span>Mulai ${escapeHtml(p.shortName)}</span>
              </button>
            </section>
          `;
        }).join('')}
      </div>
    `;
  }

  if (state.trainSubView === 'jadwal') {
    return `
      ${subTabs}
      <section class="card">
        <div class="card-header">
          <div>
            <p class="card-eyebrow">Rutinitas Berulang Lokal</p>
            <h2 class="card-title">Jadwal Senin–Minggu</h2>
          </div>
        </div>
        <div class="schedule-list">
          ${schedule.days.map((d, i) => {
            const p = ROUTINE_PRESETS.find((pr) => pr.id === d.presetId) || ROUTINE_PRESETS[0];
            return `
              <div class="schedule-row ${i === todayIdx ? 'today' : ''}">
                <div style="min-width:0;">
                  <strong style="font-size:0.88rem;">${DAY_NAMES_ID[i]} ${i === todayIdx ? '<span class="metric-pill orange" style="padding:2px 7px;font-size:0.65rem;margin-left:4px;">Hari Ini</span>' : ''}</strong>
                  <div style="font-size:0.73rem;color:var(--text-muted);">${escapeHtml(p.shortName)}</div>
                </div>
                <div style="display:flex;align-items:center;gap:6px;">
                  <select class="schedule-select" data-action="update-schedule" data-day="${i}" aria-label="Rutinitas ${DAY_NAMES_ID[i]}">
                    ${ROUTINE_PRESETS.map((pr) => `<option value="${pr.id}" ${pr.id === d.presetId ? 'selected' : ''}>${escapeHtml(pr.shortName)}</option>`).join('')}
                  </select>
                  <button type="button" class="mini-action-btn" data-action="start-preset" data-id="${d.presetId}" aria-label="Mulai jadwal ${DAY_NAMES_ID[i]}" style="color:var(--orange-bright);">▶</button>
                </div>
              </div>
            `;
          }).join('')}
        </div>
      </section>
    `;
  }

  return `
    ${subTabs}
    <input type="search" id="train-search-input" class="search-input" placeholder="Cari gerakan (mis. Skipping, Plank, Squat)…" value="${escapeHtml(state.trainSearch)}" aria-label="Cari gerakan">
    <div class="chip-row" style="margin-top:0;">
      ${[['semua', 'Semua (20)'], ['kardio', 'Kardio'], ['kekuatan', 'Kekuatan & Core'], ['mobilitas', 'Mobilitas'], ['hujan', 'Indoor Hujan']].map(([k, lbl]) => `
        <button type="button" class="chip ${state.trainFilter === k ? 'active' : ''}" data-action="train-filter" data-filter="${k}">${lbl}</button>
      `).join('')}
      ${state.trainMuscleFilter ? `
        <button type="button" class="chip active-purple" data-action="clear-muscle-filter">Otot: ${escapeHtml(state.trainMuscleFilter)} ✕</button>
      ` : ''}
    </div>

    ${filteredExercises.length === 0 ? `
      <div class="card empty-state">
        <h4>Tidak ada gerakan yang cocok</h4>
        <p>Ubah kata kunci pencarian atau reset filter otot.</p>
      </div>
    ` : `
      <div class="exercise-grid">
        ${filteredExercises.map((ex) => {
          const est10 = calculateMetCalories({ met: ex.met, weightKg: ctx.latestWeight.weightKg, durationSec: 600 }).kcal;
          return `
            <button type="button" class="ex-card" data-action="open-exercise" data-id="${ex.id}">
              <div class="ex-thumb">${getExerciseSvg(ex.id)}</div>
              <div class="ex-info">
                <p class="ex-name">${escapeHtml(ex.name)}</p>
                <div class="ex-meta">
                  <span class="metric-pill purple" style="padding:2px 8px;font-size:0.68rem;">MET ${ex.met.toFixed(1)}</span>
                  <span>~${est10} kkal/10m</span>
                  ${ex.unilateral ? `<span style="color:var(--orange-bright);">Ki/Ka</span>` : ''}
                </div>
                <div style="font-size:0.71rem;color:var(--text-muted);margin-top:4px;">
                  ${ex.primaryMuscles.join(', ')} • ${escapeHtml(ex.difficulty)}
                </div>
              </div>
            </button>
          `;
        }).join('')}
      </div>
    `}
    <div class="section-spacer"></div>
    <button type="button" class="btn-secondary" data-action="open-manual-workout">${ICON.plus}<span>Catat Sesi / Lari Manual</span></button>
  `;
}

// === TAB 3: RIWAYAT & EKSPOR ===
function renderHistoryTab(ctx) {
  const { trend, wUnit, dUnit, workouts, weightLogs } = ctx;
  const subTabs = `
    <div class="chip-row" style="margin:0 0 12px;">
      <button type="button" class="chip ${state.historySubView === 'grafik' ? 'active' : ''}" data-action="history-sub" data-sub="grafik">Grafik Tren</button>
      <button type="button" class="chip ${state.historySubView === 'sesi' ? 'active' : ''}" data-action="history-sub" data-sub="sesi">Sesi &amp; Lari (${workouts.length})</button>
      <button type="button" class="chip ${state.historySubView === 'berat' ? 'active' : ''}" data-action="history-sub" data-sub="berat">Log Berat (${weightLogs.length})</button>
      <button type="button" class="chip ${state.historySubView === 'ekspor' ? 'active' : ''}" data-action="history-sub" data-sub="ekspor">Impor / Ekspor</button>
    </div>
  `;

  if (state.historySubView === 'grafik') {
    const allPts = trend.points;
    const filteredPts = state.historyRangeDays > 0 && allPts.length > 0
      ? allPts.filter((p) => daysBetweenLocal(p.dateKey, allPts[allPts.length - 1].dateKey) <= state.historyRangeDays)
      : allPts;
    const selPt = state.chartSelectedIdx !== null ? filteredPts[state.chartSelectedIdx] : filteredPts[filteredPts.length - 1];

    // 4 minggu kalori
    const weekStartNow = getWeekStartKey(ctx.todayKey);
    const weeks = [];
    for (let i = 3; i >= 0; i--) {
      const ws = addDaysToDateKey(weekStartNow, -i * 7);
      const we = addDaysToDateKey(ws, 6);
      const kcal = workouts
        .filter((w) => w.dateKey >= ws && w.dateKey <= we)
        .reduce((a, w) => a + (Number(w.kcal) || 0), 0);
      weeks.push({ label: i === 0 ? 'Minggu Ini' : formatShortDateId(ws), kcal });
    }

    return `
      ${subTabs}
      <div class="bento-col">
        <section class="card card-indigo">
          <div class="card-header">
            <div>
              <p class="card-eyebrow">Tren Berat Badan</p>
              <h2 class="card-title">Kurva EMA-7, EMA-14 &amp; SMA-7</h2>
            </div>
          </div>
          <div class="chip-row" style="margin:0 0 8px;">
            ${[[14, '14H'], [30, '30H'], [90, '90H'], [0, 'Semua']].map(([d, lbl]) => `
              <button type="button" class="chip ${state.historyRangeDays === d ? 'active' : ''}" style="min-height:30px;padding:4px 11px;font-size:0.73rem;" data-action="chart-range" data-days="${d}">${lbl}</button>
            `).join('')}
            <button type="button" class="chip ${state.showSmaLine ? 'active-purple' : ''}" style="min-height:30px;padding:4px 11px;font-size:0.73rem;" data-action="toggle-sma">SMA-7</button>
          </div>
          ${renderWeightTrendChartSvg({
            points: filteredPts,
            unit: wUnit,
            shortGoalKg: ctx.profile.shortGoalKg,
            longGoalKg: ctx.profile.longGoalKg,
            showSma: state.showSmaLine,
            selectedIdx: state.chartSelectedIdx,
          })}
          <div class="chart-legend">
            <span><span class="dot-swatch" style="background:#FF7A2F"></span>EMA-7</span>
            <span><span class="dot-swatch" style="background:#9B7BFF"></span>EMA-14</span>
            <span><span class="dot-swatch" style="background:rgba(255,255,255,0.4)"></span>SMA-7</span>
            <span><span class="dot-swatch" style="background:#FBBF24"></span>Fluktuasi</span>
          </div>
          ${selPt ? `
            <div class="chart-tooltip">
              <strong>${formatShortDateId(selPt.dateKey)}</strong>
              <span>Mentah: <strong>${formatWeight(selPt.weightKg, wUnit)}</strong></span>
              <span>EMA-7: <strong style="color:var(--orange-bright)">${formatWeight(selPt.ema7, wUnit)}</strong></span>
              <span>EMA-14: <strong style="color:#C4B5FD">${formatWeight(selPt.ema14, wUnit)}</strong></span>
              ${selPt.noise?.isNoise ? `<span class="metric-pill warn" style="padding:2px 8px;font-size:0.7rem;">Fluktuasi: ${escapeHtml(selPt.noise.reasons.join(', ') || 'lonjakan')}</span>` : ''}
            </div>
          ` : ''}
        </section>

        <section class="card">
          <div class="card-header">
            <div>
              <p class="card-eyebrow">Energi Tercatat</p>
              <h2 class="card-title">Kalori Terbakar 4 Minggu</h2>
            </div>
          </div>
          ${renderWeeklyBurnChartSvg(weeks)}
        </section>
      </div>
    `;
  }

  if (state.historySubView === 'sesi') {
    const sorted = [...workouts]
      .filter((w) => state.sessionFilter === 'semua' || w.category === state.sessionFilter || (state.sessionFilter === 'run' && w.type === 'run'))
      .sort((a, b) => String(b.dateKey).localeCompare(String(a.dateKey)) || String(b.timestamp || '').localeCompare(String(a.timestamp || '')));

    return `
      ${subTabs}
      <div class="chip-row" style="margin-top:0;">
        ${[['semua', 'Semua'], ['run', 'Lari/GPX'], ['kardio', 'Kardio'], ['kekuatan', 'Kekuatan'], ['mobilitas', 'Mobilitas']].map(([k, lbl]) => `
          <button type="button" class="chip ${state.sessionFilter === k ? 'active' : ''}" data-action="session-filter" data-filter="${k}">${lbl}</button>
        `).join('')}
        <button type="button" class="chip active-purple" data-action="open-manual-workout">+ Catat Baru</button>
      </div>

      ${sorted.length === 0 ? `
        <div class="card empty-state">
          <h4>Belum ada sesi latihan</h4>
          <p>Mulai dari tab Latihan atau impor file GPX/TCX lari Anda.</p>
        </div>
      ` : `
        <div class="log-list">
          ${sorted.map((w) => {
            const route = Array.isArray(w.trackpoints) && w.trackpoints.length >= 2
              ? projectTrackToSvgPath(w.trackpoints, 112, 52, 6)
              : null;
            return `
              <article class="log-item">
                <div class="log-item-top">
                  <div style="min-width:0;flex:1;">
                    <h3 class="log-title">${escapeHtml(w.title)}</h3>
                    <div class="log-sub">
                      ${formatShortDateId(w.dateKey)} • ${formatDuration(w.durationSec)} • <strong style="color:var(--orange-bright)">${Math.round(w.kcal || 0)} kkal</strong>
                      ${w.distanceKm > 0 ? ` • ${formatDistance(w.distanceKm, dUnit)} (${formatPace(w.durationSec, w.distanceKm, dUnit)})` : ''}
                      ${w.elevationGainM > 0 ? ` • ↑${w.elevationGainM}m` : ''}
                    </div>
                  </div>
                  ${route ? `
                    <svg class="route-mini-svg" viewBox="0 0 112 52" aria-label="Rute GPS">
                      <path d="${route.d}" fill="none" stroke="#FF7A2F" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                      <circle cx="${route.start[0]}" cy="${route.start[1]}" r="2.5" fill="#34D399"/>
                      <circle cx="${route.end[0]}" cy="${route.end[1]}" r="2.5" fill="#A855F7"/>
                    </svg>
                  ` : ''}
                </div>
                ${w.notes ? `<div style="font-size:0.76rem;color:var(--text-secondary);">${escapeHtml(w.notes)}</div>` : ''}
                <div class="log-actions">
                  <span class="metric-pill" style="padding:2px 8px;font-size:0.68rem;">MET ${Number(w.avgMet || 0).toFixed(1)}</span>
                  ${w.rpe ? `<span class="metric-pill purple" style="padding:2px 8px;font-size:0.68rem;">RPE ${w.rpe}</span>` : ''}
                  ${route ? `<button type="button" class="mini-action-btn" data-action="export-gpx" data-id="${w.id}">GPX</button>` : ''}
                  <button type="button" class="mini-action-btn" data-action="export-tcx" data-id="${w.id}">TCX</button>
                  <button type="button" class="mini-action-btn" data-action="edit-workout" data-id="${w.id}">Edit</button>
                  <button type="button" class="mini-action-btn del" data-action="delete-workout" data-id="${w.id}">Hapus</button>
                </div>
              </article>
            `;
          }).join('')}
        </div>
      `}
    `;
  }

  if (state.historySubView === 'berat') {
    const noiseMap = new Map(trend.points.map((p) => [p.dateKey, p.noise]));
    const sorted = [...weightLogs].sort((a, b) => String(b.dateKey).localeCompare(String(a.dateKey)) || String(b.timestamp || '').localeCompare(String(a.timestamp || '')));
    return `
      ${subTabs}
      <button type="button" class="btn-primary" data-action="open-weight-sheet" style="margin-bottom:12px;">${ICON.plus}<span>Catat Berat Badan Baru</span></button>
      ${sorted.length === 0 ? `
        <div class="card empty-state">
          <h4>Belum ada log berat badan</h4>
          <p>Catat timbangan pertama untuk menghitung tren EMA 7/14 hari.</p>
        </div>
      ` : `
        <div class="log-list">
          ${sorted.map((l) => {
            const nz = noiseMap.get(l.dateKey);
            return `
              <article class="log-item">
                <div class="log-item-top">
                  <div>
                    <h3 class="log-title tabular">${formatWeight(l.weightKg, wUnit, 2)}</h3>
                    <div class="log-sub">${formatShortDateId(l.dateKey)} • ${toLocalTimeStr(l.timestamp)}</div>
                  </div>
                  <div class="log-actions">
                    <button type="button" class="mini-action-btn" data-action="edit-weight" data-id="${l.id}">Edit</button>
                    <button type="button" class="mini-action-btn del" data-action="delete-weight" data-id="${l.id}">Hapus</button>
                  </div>
                </div>
                <div class="log-actions">
                  ${l.bowelMovement ? `<span class="metric-pill good" style="padding:2px 8px;font-size:0.68rem;">Sudah BAB</span>` : ''}
                  ${l.urinated ? `<span class="metric-pill purple" style="padding:2px 8px;font-size:0.68rem;">Baru BAK</span>` : ''}
                  ${l.highSaltCarb ? `<span class="metric-pill warn" style="padding:2px 8px;font-size:0.68rem;">Tinggi Garam/Karbo</span>` : ''}
                  ${nz?.isNoise ? `<span class="metric-pill warn" style="padding:2px 8px;font-size:0.68rem;">Fluktuasi cairan</span>` : ''}
                </div>
                ${l.note ? `<div style="font-size:0.76rem;color:var(--text-secondary);">${escapeHtml(l.note)}</div>` : ''}
              </article>
            `;
          }).join('')}
        </div>
      `}
    `;
  }

  // Sub-tab: Impor / Ekspor
  const usageKb = estimateStorageUsageKb(state.db);
  const snapshotText = generatePromptSnapshot({
    rangeKey: state.promptRange,
    includeNotes: Boolean(state.promptIncludeNotes),
    profile: ctx.profile,
    trend: ctx.trend,
    workouts: ctx.workouts,
    weightLogs: ctx.weightLogs,
    acwr: ctx.acwr,
    todayKey: ctx.todayKey,
  });
  return `
    ${subTabs}
    <div class="bento-col">
      <section class="card card-warm" aria-label="Salin Ringkasan Prompt">
        <div class="card-header" style="margin-bottom:6px;">
          <div>
            <p class="card-eyebrow">Copy-to-Chat (100% Lokal)</p>
            <h2 class="card-title">Salin Ringkasan Prompt</h2>
          </div>
          <span class="metric-pill purple">Deterministik</span>
        </div>
        <p class="card-sub">Salin snapshot terstruktur untuk ditempel manual ke chat AI tanpa koneksi API otomatis.</p>
        <div class="chip-row" role="group" aria-label="Rentang ringkasan prompt">
          ${[['7d', '7 Hari'], ['14d', '14 Hari'], ['30d', '30 Hari'], ['last_run', 'Sesi Lari Terakhir']].map(([rk, lbl]) => `
            <button type="button" class="chip ${state.promptRange === rk ? 'active' : ''}" data-action="prompt-range" data-range="${rk}">${lbl}</button>
          `).join('')}
        </div>
        <div class="toggle-line" style="padding:8px 0;border-bottom:none;">
          <span style="font-size:0.82rem;color:var(--text-secondary);">Sertakan catatan pribadi</span>
          <button type="button" class="switch ${state.promptIncludeNotes ? 'on' : ''}" data-action="toggle-prompt-notes" role="switch" aria-checked="${state.promptIncludeNotes ? 'true' : 'false'}" aria-label="Sertakan catatan pribadi"></button>
        </div>
        <pre id="prompt-snapshot-preview" class="snapshot-pre">${escapeHtml(snapshotText)}</pre>
        <button type="button" class="btn-primary" data-action="copy-prompt-snapshot">
          <span>Salin Ringkasan Prompt</span>
        </button>
      </section>

      <section class="card card-indigo">
        <div class="card-header">
          <div>
            <p class="card-eyebrow">Aktivitas Lari &amp; GPS</p>
            <h2 class="card-title">Impor GPX &amp; TCX</h2>
          </div>
        </div>
        <p class="card-sub" style="margin-bottom:12px;">File diproses 100% di perangkat Anda: jarak Haversine, pace, elevasi naik, dan estimasi kalori MET dihitung memakai berat aktif terbaru (${formatWeight(ctx.latestWeight.weightKg, wUnit)}).</p>
        <div class="io-grid">
          <button type="button" class="io-btn" data-action="trigger-import" data-mode="gpx">
            <strong>Impor GPX</strong>
            <span>Pilih file .gpx rute lari/jalan</span>
          </button>
          <button type="button" class="io-btn" data-action="trigger-import" data-mode="tcx">
            <strong>Impor TCX</strong>
            <span>Pilih file .tcx aktivitas</span>
          </button>
        </div>
      </section>

      <section class="card">
        <div class="card-header">
          <div>
            <p class="card-eyebrow">Standar Terbuka</p>
            <h2 class="card-title">Ekspor Data CSV &amp; GPX/TCX</h2>
          </div>
        </div>
        <div class="io-grid">
          <button type="button" class="io-btn" data-action="export-csv-weights">
            <strong>CSV Log Berat</strong>
            <span>Raw, EMA-7/14, SMA, flag retensi</span>
          </button>
          <button type="button" class="io-btn" data-action="export-csv-workouts">
            <strong>CSV Sesi Latihan</strong>
            <span>Durasi, MET, kalori, jarak, RPE</span>
          </button>
          <button type="button" class="io-btn" data-action="export-csv-summary">
            <strong>CSV Ringkasan Harian</strong>
            <span>Gabungan berat, sesi &amp; asupan</span>
          </button>
          <button type="button" class="io-btn" data-action="export-latest-gpx">
            <strong>Ekspor GPX Terbaru</strong>
            <span>Sesi lari dengan rute GPS</span>
          </button>
        </div>
      </section>

      <section class="card card-warm">
        <div class="card-header">
          <div>
            <p class="card-eyebrow">Backup Penuh Multi-Profil</p>
            <h2 class="card-title">Cadangan &amp; Pulihkan JSON</h2>
          </div>
          <span class="metric-pill tabular">${usageKb} KB</span>
        </div>
        <p class="card-sub" style="margin-bottom:12px;">Seluruh profil, log berat, sesi latihan, asupan, dan jadwal dapat dicadangkan ke satu file JSON portabel.</p>
        <div class="io-grid">
          <button type="button" class="io-btn" data-action="export-json-backup">
            <strong>Backup JSON</strong>
            <span>Unduh semua data lokal</span>
          </button>
          <button type="button" class="io-btn" data-action="trigger-import" data-mode="json">
            <strong>Restore JSON</strong>
            <span>Gabung atau ganti database</span>
          </button>
        </div>
      </section>
    </div>
  `;
}

// === MODALS & SHEETS ===
function renderModal(ctx) {
  if (!state.modal) return '';
  const { type, payload } = state.modal;

  const wrap = (title, body) => `
    <div class="overlay" data-action="overlay-close">
      <div class="sheet" role="dialog" aria-modal="true" aria-label="${escapeHtml(title)}">
        <div class="sheet-handle"></div>
        <div class="sheet-header">
          <h2 class="sheet-title">${escapeHtml(title)}</h2>
          <button type="button" class="icon-btn" data-action="close-modal" aria-label="Tutup">${ICON.close}</button>
        </div>
        ${body}
      </div>
    </div>
  `;

  if (type === 'weight') {
    const existing = payload?.entry || null;
    const wUnit = ctx.wUnit;
    const stepFine = wUnit === 'lb' ? 0.1 : 0.05;
    const stepBig = wUnit === 'lb' ? 1.0 : 0.5;
    const valKg = payload?.draftKg ?? (existing ? existing.weightKg : ctx.latestWeight.weightKg);
    const displayVal = fromKg(valKg, wUnit).toFixed(2);
    const dateKey = payload?.dateKey ?? (existing ? existing.dateKey : ctx.todayKey);
    const timeStr = payload?.timeStr ?? (existing ? toLocalTimeStr(existing.timestamp) : toLocalTimeStr(new Date()));
    const bm = payload?.bowelMovement ?? (existing ? Boolean(existing.bowelMovement) : true);
    const ur = payload?.urinated ?? (existing ? Boolean(existing.urinated) : true);
    const hs = payload?.highSaltCarb ?? (existing ? Boolean(existing.highSaltCarb) : false);
    const note = payload?.note ?? (existing ? existing.note || '' : '');

    const previewNoise = !existing
      ? previewNoiseForInput(
          { dateKey, weightKg: valKg, bowelMovement: bm, urinated: ur, highSaltCarb: hs },
          ctx.weightLogs
        )
      : null;

    return wrap(existing ? 'Edit Log Berat Badan' : 'Catat Berat Cepat', `
      <div class="weight-display">
        <input id="w-input-val" class="weight-input-big" type="number" step="${stepFine}" inputmode="decimal" value="${displayVal}" aria-label="Berat badan dalam ${wUnit}">
        <span class="hero-unit">${wUnit}</span>
      </div>
      <div class="stepper-row">
        <button type="button" class="step-btn" data-action="w-step" data-delta="${-stepBig}">−${stepBig}</button>
        <button type="button" class="step-btn" data-action="w-step" data-delta="${-stepFine}">−${stepFine}</button>
        <button type="button" class="step-btn" data-action="w-step" data-delta="${stepFine}">+${stepFine}</button>
        <button type="button" class="step-btn" data-action="w-step" data-delta="${stepBig}">+${stepBig}</button>
      </div>
      <div class="field-row">
        <div class="field">
          <label for="w-date">Tanggal</label>
          <input id="w-date" type="date" value="${dateKey}">
        </div>
        <div class="field">
          <label for="w-time">Jam</label>
          <input id="w-time" type="time" value="${timeStr}">
        </div>
      </div>
      <div class="card-eyebrow" style="margin-bottom:6px;">Konteks Cepat (Deteksi Fluktuasi)</div>
      <div class="chip-row" style="margin:0 0 12px;">
        <button type="button" class="chip ${bm ? 'active-purple' : ''}" data-action="w-toggle" data-field="bowelMovement">${bm ? '✓ ' : ''}Sudah BAB</button>
        <button type="button" class="chip ${ur ? 'active-purple' : ''}" data-action="w-toggle" data-field="urinated">${ur ? '✓ ' : ''}Baru BAK</button>
        <button type="button" class="chip ${hs ? 'active' : ''}" data-action="w-toggle" data-field="highSaltCarb">${hs ? '✓ ' : ''}Tinggi Garam/Karbo</button>
      </div>
      ${previewNoise?.isNoise ? `
        <div class="noise-alert" style="margin:0 0 12px;">
          ${ICON.warn}
          <div>${escapeHtml(previewNoise.label)}</div>
        </div>
      ` : ''}
      <div class="field">
        <label for="w-note">Catatan (opsional)</label>
        <input id="w-note" type="text" placeholder="mis. bangun pagi, setelah lari…" value="${escapeHtml(note)}">
      </div>
      <button type="button" class="btn-primary" data-action="save-weight">${existing ? 'Simpan Perubahan' : 'Simpan Berat Badan'}</button>
    `);
  }

  if (type === 'exercise') {
    const ex = EXERCISE_MAP.get(payload.exerciseId);
    if (!ex) return '';
    const kcalWork = calculateMetCalories({
      met: ex.met,
      weightKg: ctx.latestWeight.weightKg,
      durationSec: ex.defaultWorkSec,
    });
    const kcal10 = calculateMetCalories({
      met: ex.met,
      weightKg: ctx.latestWeight.weightKg,
      durationSec: 600,
    });
    return wrap(ex.name, `
      <div class="ex-thumb" style="width:100%;height:152px;margin-bottom:12px;">
        ${getExerciseSvg(ex.id)}
      </div>
      <div class="chip-row" style="margin:0 0 10px;">
        <span class="metric-pill purple">MET ${ex.met.toFixed(1)}</span>
        <span class="metric-pill orange">~${kcal10.kcal} kkal / 10 mnt</span>
        <span class="metric-pill">${escapeHtml(ex.difficulty)}</span>
        ${ex.unilateral ? `<span class="metric-pill good">Auto-switch Kiri/Kanan</span>` : ''}
      </div>
      <p class="card-sub" style="margin-bottom:10px;"><strong>Peralatan:</strong> ${escapeHtml(ex.equipment)}<br><strong>Otot Utama:</strong> ${escapeHtml(ex.primaryMuscles.join(', '))}${ex.secondaryMuscles.length ? ` • Sekunder: ${escapeHtml(ex.secondaryMuscles.join(', '))}` : ''}</p>
      <div class="card-eyebrow" style="margin-bottom:6px;">Langkah Singkat</div>
      <ol style="margin:0 0 12px;padding-left:18px;font-size:0.84rem;color:var(--text-primary);line-height:1.55;">
        ${ex.steps.map((st) => `<li>${escapeHtml(st)}</li>`).join('')}
      </ol>
      <div class="formula-box" style="margin-bottom:14px;">
        <strong>Cue:</strong> ${escapeHtml(ex.cue)}<br>
        <strong>Rumus MET:</strong> ${escapeHtml(kcalWork.formula)} ≈ ${kcalWork.kcal} kkal/set (${ex.defaultWorkSec} dtk)
      </div>
      <button type="button" class="btn-primary" data-action="start-single-exercise" data-id="${ex.id}">
        ${ICON.play}<span>Mulai Guided Timer (3 Set)</span>
      </button>
    `);
  }

  if (type === 'manual_workout') {
    const existing = payload?.workout || null;
    const dUnit = ctx.dUnit;
    const selExId = existing?.exerciseId || 'jogging-lari';
    const durMin = existing ? Math.round((existing.durationSec || 600) / 60) : 25;
    const distVal = existing?.distanceKm ? fromKm(existing.distanceKm, dUnit).toFixed(2) : '';
    const rpeVal = existing?.rpe || 6;
    const hrOverride = existing?.hrOverrideKcal ?? '';
    return wrap(existing ? 'Edit Sesi / Aktivitas' : 'Catat Sesi / Lari Manual', `
      <div class="field">
        <label for="mw-title">Judul Sesi</label>
        <input id="mw-title" type="text" value="${escapeHtml(existing?.title || 'Jogging Sore')}" placeholder="mis. Lari Pagi / Skipping">
      </div>
      <div class="field-row">
        <div class="field">
          <label for="mw-ex">Gerakan Dasar (MET otomatis)</label>
          <select id="mw-ex">
            ${EXERCISES.map((ex) => `<option value="${ex.id}" ${ex.id === selExId ? 'selected' : ''}>${escapeHtml(ex.name)} (MET ${ex.met})</option>`).join('')}
          </select>
        </div>
        <div class="field">
          <label for="mw-date">Tanggal</label>
          <input id="mw-date" type="date" value="${existing?.dateKey || ctx.todayKey}">
        </div>
      </div>
      <div class="field-row">
        <div class="field">
          <label for="mw-dur">Durasi (menit)</label>
          <input id="mw-dur" type="number" min="1" step="1" value="${durMin}">
        </div>
        <div class="field">
          <label for="mw-dist">Jarak (${dUnit}, opsional)</label>
          <input id="mw-dist" type="number" step="0.01" min="0" value="${distVal}" placeholder="mis. 3.5">
        </div>
      </div>
      <div class="field-row">
        <div class="field">
          <label for="mw-rpe">RPE / Intensitas (1–10)</label>
          <input id="mw-rpe" type="number" min="1" max="10" value="${rpeVal}">
        </div>
        <div class="field">
          <label for="mw-hr">Override Kalori HR (opsional)</label>
          <input id="mw-hr" type="number" min="0" value="${hrOverride}" placeholder="Otomatis MET">
        </div>
      </div>
      <div class="field">
        <label for="mw-note">Catatan</label>
        <input id="mw-note" type="text" value="${escapeHtml(existing?.notes || '')}" placeholder="opsional">
      </div>
      <p class="disclaimer-note" style="margin-bottom:12px;">Menggunakan berat terbaru Anda (${formatWeight(ctx.latestWeight.weightKg, ctx.wUnit)}). Jika diisi, kalori override HR akan menggantikan estimasi MET.</p>
      <button type="button" class="btn-primary" data-action="save-manual-workout">${existing ? 'Simpan Perubahan' : 'Simpan Sesi'}</button>
    `);
  }

  if (type === 'profiles') {
    const profiles = state.db.profiles || [];
    const editing = payload?.editing || null;
    if (editing) {
      const p = editing === 'new' ? {
        name: '', age: 28, sex: 'male', heightCm: 170, startWeightKg: 70, shortGoalKg: 67, longGoalKg: 64, baselineTdee: 2150, estimatedDailyIntakeKcal: '',
      } : editing;
      const wUnit = ctx.wUnit;
      return wrap(editing === 'new' ? 'Tambah Profil Lokal Baru' : 'Edit Profil', `
        <div class="field">
          <label for="pf-name">Nama Profil</label>
          <input id="pf-name" type="text" value="${escapeHtml(p.name)}" placeholder="mis. Budi / Ibu / Adik">
        </div>
        <div class="field-row">
          <div class="field">
            <label for="pf-age">Usia (tahun)</label>
            <input id="pf-age" type="number" min="10" max="110" value="${p.age || 28}">
          </div>
          <div class="field">
            <label for="pf-sex">Jenis Kelamin (utk BMR)</label>
            <select id="pf-sex">
              <option value="male" ${p.sex === 'male' ? 'selected' : ''}>Pria</option>
              <option value="female" ${p.sex === 'female' ? 'selected' : ''}>Wanita</option>
              <option value="other" ${p.sex === 'other' ? 'selected' : ''}>Lainnya</option>
            </select>
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label for="pf-height">Tinggi (cm)</label>
            <input id="pf-height" type="number" min="100" max="240" value="${p.heightCm || 170}">
          </div>
          <div class="field">
            <label for="pf-start">Berat Awal (${wUnit})</label>
            <input id="pf-start" type="number" step="0.1" value="${fromKg(p.startWeightKg || 70, wUnit).toFixed(1)}">
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label for="pf-cp1">Target Pendek (${wUnit})</label>
            <input id="pf-cp1" type="number" step="0.1" value="${fromKg(p.shortGoalKg || 67, wUnit).toFixed(1)}">
          </div>
          <div class="field">
            <label for="pf-cp2">Target Panjang (${wUnit})</label>
            <input id="pf-cp2" type="number" step="0.1" value="${fromKg(p.longGoalKg || 64, wUnit).toFixed(1)}">
          </div>
        </div>
        <div class="field-row">
          <div class="field">
            <label for="pf-tdee">Baseline TDEE (kkal)</label>
            <input id="pf-tdee" type="number" min="1000" max="6000" value="${p.baselineTdee || 2150}">
          </div>
          <div class="field">
            <label for="pf-intake">Estimasi Asupan/Hari (ops.)</label>
            <input id="pf-intake" type="number" min="800" max="6000" value="${p.estimatedDailyIntakeKcal || ''}" placeholder="mis. 1800">
          </div>
        </div>
        <button type="button" class="btn-primary" data-action="save-profile">Simpan Profil</button>
      `);
    }

    return wrap('Profil Multi-User Lokal', `
      <p class="card-sub" style="margin-bottom:12px;">Tanpa akun atau password — setiap profil menyimpan log berat, sesi latihan, jadwal, dan target sendiri di perangkat ini.</p>
      <div class="log-list" style="margin-bottom:14px;">
        ${profiles.map((p) => {
          const isAct = p.id === ctx.profile.id;
          return `
            <div class="log-item" style="${isAct ? 'border-color:rgba(255,106,26,0.48);background:rgba(255,106,26,0.08);' : ''}">
              <div class="log-item-top" style="align-items:center;">
                <div style="display:flex;align-items:center;gap:10px;min-width:0;">
                  <span class="profile-avatar">${escapeHtml(initialsOf(p.name))}</span>
                  <div style="min-width:0;">
                    <h3 class="log-title">${escapeHtml(p.name)}</h3>
                    <div class="log-sub">CP1: ${formatWeight(p.shortGoalKg, p.weightUnit || 'kg', 1)} • Baseline ${p.baselineTdee} kkal</div>
                  </div>
                </div>
                <div class="log-actions">
                  ${!isAct ? `<button type="button" class="mini-action-btn" data-action="switch-profile" data-id="${p.id}" style="color:var(--orange-bright);">Aktifkan</button>` : `<span class="metric-pill orange" style="padding:2px 8px;font-size:0.68rem;">Aktif</span>`}
                  <button type="button" class="mini-action-btn" data-action="edit-profile" data-id="${p.id}">Edit</button>
                  ${profiles.length > 1 ? `<button type="button" class="mini-action-btn del" data-action="delete-profile" data-id="${p.id}">Hapus</button>` : ''}
                </div>
              </div>
            </div>
          `;
        }).join('')}
      </div>
      <button type="button" class="btn-primary" data-action="new-profile">${ICON.plus}<span>Tambah Profil Lokal Baru</span></button>
    `);
  }

  if (type === 'settings') {
    const p = ctx.profile;
    const s = state.db.settings || {};
    const bmr = calculateMifflinBmr({ weightKg: ctx.latestWeight.weightKg, heightCm: p.heightCm, age: p.age, sex: p.sex });
    return wrap('Pengaturan &amp; Transparansi', `
      <div class="card-eyebrow">Satuan Tampilan</div>
      <div class="toggle-line">
        <span>Satuan Berat Badan</span>
        <div class="seg-toggle">
          <button type="button" class="${p.weightUnit !== 'lb' ? 'active' : ''}" data-action="set-unit" data-kind="weight" data-val="kg">kg</button>
          <button type="button" class="${p.weightUnit === 'lb' ? 'active' : ''}" data-action="set-unit" data-kind="weight" data-val="lb">lb</button>
        </div>
      </div>
      <div class="toggle-line">
        <span>Satuan Jarak &amp; Pace</span>
        <div class="seg-toggle">
          <button type="button" class="${p.distanceUnit !== 'mi' ? 'active' : ''}" data-action="set-unit" data-kind="distance" data-val="km">km</button>
          <button type="button" class="${p.distanceUnit === 'mi' ? 'active' : ''}" data-action="set-unit" data-kind="distance" data-val="mi">mi</button>
        </div>
      </div>

      <div class="card-eyebrow" style="margin-top:14px;">Kontrol Algoritma &amp; Audio</div>
      <div class="toggle-line">
        <span>Suara Cue Timer (Web Audio API)</span>
        <button type="button" class="switch ${s.soundEnabled !== false ? 'on' : ''}" data-action="toggle-setting" data-key="soundEnabled" aria-label="Toggle suara cue"></button>
      </div>
      <div class="toggle-line">
        <span>TDEE Adaptif Otomatis</span>
        <button type="button" class="switch ${s.adaptiveTdeeEnabled !== false ? 'on' : ''}" data-action="toggle-setting" data-key="adaptiveTdeeEnabled" aria-label="Toggle TDEE adaptif"></button>
      </div>
      <div class="toggle-line">
        <span>Deteksi Fluktuasi / Retensi Cairan</span>
        <button type="button" class="switch ${s.noiseDetectionEnabled !== false ? 'on' : ''}" data-action="toggle-setting" data-key="noiseDetectionEnabled" aria-label="Toggle deteksi fluktuasi"></button>
      </div>

      <div class="field-row" style="margin-top:12px;">
        <div class="field">
          <label for="st-wgoal">Target Log Berat / Minggu</label>
          <input id="st-wgoal" type="number" min="1" max="7" value="${p.weeklyWeightLogsGoal || 5}">
        </div>
        <div class="field">
          <label for="st-sgoal">Target Sesi / Minggu</label>
          <input id="st-sgoal" type="number" min="1" max="14" value="${p.weeklySessionsGoal || 4}">
        </div>
      </div>
      <div class="field-row">
        <div class="field">
          <label for="st-dgoal">Target Jarak (${ctx.dUnit}/minggu)</label>
          <input id="st-dgoal" type="number" step="0.5" min="1" value="${fromKm(p.weeklyDistanceGoalKm || 10, ctx.dUnit).toFixed(1)}">
        </div>
        <div class="field">
          <label for="st-intake">Asupan Harian Est. (kkal)</label>
          <input id="st-intake" type="number" min="800" max="6000" value="${p.estimatedDailyIntakeKcal || ''}" placeholder="opsional">
        </div>
      </div>
      <button type="button" class="btn-secondary" data-action="save-goals" style="margin-bottom:12px;">Simpan Target Mingguan</button>

      <div class="formula-box" style="margin-bottom:12px;">
        <div><strong>Kejujuran Algoritmik (100% Lokal):</strong></div>
        <div>• Kalori: ${escapeHtml(MET_FORMULA_LABEL)}</div>
        <div>• BMR Mifflin-St Jeor saat ini: ${bmr} kkal/hr</div>
        <div>• Baseline TDEE profil: ${p.baselineTdee} kkal/hr</div>
        <div>• EMA-7: α = 2/(7+1) = 0.25 | EMA-14: α = 2/15 ≈ 0.133</div>
        <div>• Penyimpanan: ${getStorageBackend()} (${estimateStorageUsageKb(state.db)} KB)</div>
      </div>

      <div class="io-grid">
        <button type="button" class="btn-secondary" data-action="reset-tdee">Reset Baseline TDEE</button>
        <button type="button" class="btn-danger" data-action="clear-demo">Hapus Data Demo</button>
      </div>
    `);
  }

  if (type === 'import_preview' && state.pendingImport) {
    const imp = state.pendingImport;
    if (imp.kind === 'json') {
      return wrap('Konfirmasi Restore JSON', `
        <p class="card-sub" style="margin-bottom:12px;">File JSON valid ditemukan:</p>
        <div class="formula-box" style="margin-bottom:14px;">
          Profil: ${imp.stats.profiles} • Log Berat: ${imp.stats.weightLogs} • Sesi: ${imp.stats.workouts} • Asupan: ${imp.stats.intakeLogs}
        </div>
        <div class="io-grid">
          <button type="button" class="btn-secondary" data-action="confirm-restore-json" data-mode="merge">Gabungkan (Merge)</button>
          <button type="button" class="btn-primary" data-action="confirm-restore-json" data-mode="replace">Ganti Penuh</button>
        </div>
      `);
    }

    const d = imp.data;
    const route = d.trackpoints?.length >= 2 ? projectTrackToSvgPath(d.trackpoints, 280, 96, 8) : null;
    return wrap(`Pratinjau Impor ${imp.format.toUpperCase()}`, `
      <h3 style="margin:0 0 8px;font-size:1rem;">${escapeHtml(d.title)}</h3>
      ${route ? `
        <svg viewBox="0 0 280 96" style="width:100%;height:auto;border-radius:14px;background:#0D0F16;border:1px solid rgba(124,92,255,0.28);margin-bottom:12px;">
          <path d="${route.d}" fill="none" stroke="#FF7A2F" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round"/>
          <circle cx="${route.start[0]}" cy="${route.start[1]}" r="4" fill="#34D399"/>
          <circle cx="${route.end[0]}" cy="${route.end[1]}" r="4" fill="#A855F7"/>
        </svg>
      ` : ''}
      <div class="metric-line"><span>Tanggal</span><strong>${formatShortDateId(d.dateKey)}</strong></div>
      <div class="metric-line"><span>Jarak</span><strong>${formatDistance(d.distanceKm, ctx.dUnit)}</strong></div>
      <div class="metric-line"><span>Durasi</span><strong>${formatDuration(d.durationSec)}${d.durationEstimated ? ' (est.)' : ''}</strong></div>
      <div class="metric-line"><span>Pace Rata-Rata</span><strong>${formatPace(d.durationSec, d.distanceKm, ctx.dUnit)}</strong></div>
      <div class="metric-line"><span>Elevasi Naik</span><strong>↑ ${d.elevationGainM} m</strong></div>
      <div class="metric-line"><span>Estimasi Kalori (MET ${d.avgMet})</span><strong style="color:var(--orange-bright)">${d.kcal} kkal</strong></div>
      <div class="section-spacer"></div>
      <button type="button" class="btn-primary" data-action="confirm-import-activity">Simpan ke Riwayat Latihan</button>
    `);
  }

  return '';
}

// === GUIDED SESSION PLAYER ===
function startGuidedSession(title, category, steps, presetId = null) {
  unlockAudio();
  const ctx = computeDashboardContext();
  if (!steps || steps.length === 0) return;

  // Expand unilateral exercises into Kiri + Kanan automatically
  const timeline = [];
  for (const s of steps) {
    if (s.unilateral) {
      const half = Math.max(10, Math.round(s.workSec));
      timeline.push({
        phase: 'work',
        exerciseId: s.exerciseId,
        name: `${s.name} (Kiri)`,
        met: s.met,
        durationSec: half,
        cue: s.cue,
        sideLabel: 'Sisi Kiri',
      });
      timeline.push({
        phase: 'switch',
        exerciseId: s.exerciseId,
        name: 'Ganti ke Sisi Kanan',
        met: 1.5,
        durationSec: state.db.settings?.autoSwitchSideSec || 3,
        cue: 'Bersiap putar posisi tubuh.',
        sideLabel: 'Transisi',
      });
      timeline.push({
        phase: 'work',
        exerciseId: s.exerciseId,
        name: `${s.name} (Kanan)`,
        met: s.met,
        durationSec: half,
        cue: s.cue,
        sideLabel: 'Sisi Kanan',
      });
    } else {
      timeline.push({
        phase: 'work',
        exerciseId: s.exerciseId,
        name: s.name,
        met: s.met,
        durationSec: s.workSec,
        cue: s.cue,
        sideLabel: null,
      });
    }
    if (s.restSec > 0) {
      timeline.push({
        phase: 'rest',
        exerciseId: s.exerciseId,
        name: 'Istirahat & Atur Napas',
        met: 1.6,
        durationSec: s.restSec,
        cue: 'Minum seteguk air jika perlu.',
        sideLabel: null,
      });
    }
  }
  // Hapus rest terakhir
  if (timeline.length > 1 && timeline[timeline.length - 1].phase === 'rest') {
    timeline.pop();
  }

  state.player = {
    title,
    category,
    presetId,
    weightKg: ctx.latestWeight.weightKg,
    timeline,
    idx: 0,
    remainingSec: timeline[0].durationSec,
    paused: false,
    elapsedByExercise: [], // { id, exerciseId, name, met, durationSec }
    startedAtIso: new Date().toISOString(),
  };
  playCue('start_work', state.db.settings?.soundEnabled !== false);
  startPlayerLoop();
  renderApp();
}

function stopPlayerLoop() {
  if (playerTickTimer) {
    clearInterval(playerTickTimer);
    playerTickTimer = null;
  }
}

function startPlayerLoop() {
  stopPlayerLoop();
  playerTickTimer = setInterval(() => {
    const p = state.player;
    if (!p || p.paused) return;
    const seg = p.timeline[p.idx];
    if (!seg) {
      completeGuidedSession();
      return;
    }

    // Catat 1 detik berjalan untuk kalkulasi MET real-time
    if (seg.phase === 'work') {
      const last = p.elapsedByExercise[p.elapsedByExercise.length - 1];
      if (last && last.exerciseId === seg.exerciseId) {
        last.durationSec += 1;
      } else {
        p.elapsedByExercise.push({
          id: seg.exerciseId,
          exerciseId: seg.exerciseId,
          name: seg.name,
          met: seg.met,
          durationSec: 1,
        });
      }
    }

    p.remainingSec -= 1;
    const soundOn = state.db.settings?.soundEnabled !== false;
    if (p.remainingSec > 0 && p.remainingSec <= 3 && seg.phase !== 'switch') {
      playCue('tick', soundOn);
    }

    if (p.remainingSec <= 0) {
      advancePlayerSegment(1);
    } else {
      updatePlayerDomOnly();
    }
  }, 1000);
}

function advancePlayerSegment(delta) {
  const p = state.player;
  if (!p) return;
  const nextIdx = p.idx + delta;
  if (nextIdx < 0) {
    p.idx = 0;
    p.remainingSec = p.timeline[0].durationSec;
  } else if (nextIdx >= p.timeline.length) {
    completeGuidedSession();
    return;
  } else {
    p.idx = nextIdx;
    p.remainingSec = p.timeline[nextIdx].durationSec;
    const seg = p.timeline[nextIdx];
    const soundOn = state.db.settings?.soundEnabled !== false;
    if (seg.phase === 'switch') playCue('switch_side', soundOn);
    else if (seg.phase === 'rest') playCue('rest', soundOn);
    else playCue('start_work', soundOn);
  }
  renderPlayerOverlay();
}

async function completeGuidedSession(discard = false) {
  const p = state.player;
  stopPlayerLoop();
  state.player = null;
  if (!p || discard || p.elapsedByExercise.length === 0) {
    renderPlayerOverlay();
    return;
  }

  playCue('complete', state.db.settings?.soundEnabled !== false);
  const cal = calculateSessionCalories(p.elapsedByExercise, p.weightKg);
  const newWorkout = {
    id: createId('sess'),
    profileId: getActiveProfile().id,
    dateKey: toLocalDateKey(),
    timestamp: p.startedAtIso,
    title: p.title,
    type: 'workout',
    category: p.category || 'kardio',
    presetId: p.presetId,
    durationSec: cal.totalDurationSec,
    distanceKm: 0,
    elevationGainM: 0,
    kcal: cal.kcal,
    avgMet: cal.avgMet,
    weightKgUsed: p.weightKg,
    rpe: Math.max(4, Math.min(8, Math.round(cal.avgMet * 0.78))),
    exercises: p.elapsedByExercise,
    notes: 'Tercatat otomatis dari Guided Timer',
    source: 'guided',
  };

  state.db.workouts.push(newWorkout);
  await persistDb();
  renderApp();
  showToast(`Sesi selesai! +${newWorkout.kcal} kkal tersimpan.`, async () => {
    state.db.workouts = state.db.workouts.filter((w) => w.id !== newWorkout.id);
    await persistDb();
    renderApp();
  });
}

function updatePlayerDomOnly() {
  const p = state.player;
  if (!p) return;
  const seg = p.timeline[p.idx];
  const clockEl = document.getElementById('pl-clock');
  const ringEl = document.getElementById('pl-ring');
  const kcalEl = document.getElementById('pl-kcal');
  if (clockEl) clockEl.textContent = formatClock(p.remainingSec);
  if (ringEl && seg) {
    const circ = 2 * Math.PI * 80;
    const ratio = Math.max(0, Math.min(1, p.remainingSec / Math.max(1, seg.durationSec)));
    ringEl.setAttribute('stroke-dashoffset', (circ * (1 - ratio)).toFixed(2));
  }
  if (kcalEl) {
    const cal = calculateSessionCalories(p.elapsedByExercise, p.weightKg);
    kcalEl.textContent = `${cal.kcal} kkal • ${p.idx + 1}/${p.timeline.length}`;
  }
}

function renderPlayerOverlay() {
  const old = document.getElementById('player-root');
  if (old) old.remove();
  const p = state.player;
  if (!p) return;

  const seg = p.timeline[p.idx];
  const nextSeg = p.timeline[p.idx + 1];
  const progressPct = Math.round(((p.idx) / p.timeline.length) * 100);
  const circ = 2 * Math.PI * 80;
  const ratio = Math.max(0, Math.min(1, p.remainingSec / Math.max(1, seg.durationSec)));
  const cal = calculateSessionCalories(p.elapsedByExercise, p.weightKg);
  const soundOn = state.db.settings?.soundEnabled !== false;
  const ringColor = seg.phase === 'work' ? '#FF6A1A' : seg.phase === 'switch' ? '#FBBF24' : '#7C5CFF';

  const el = document.createElement('div');
  el.id = 'player-root';
  el.className = `player-overlay ${seg.phase === 'work' ? 'phase-work' : ''}`;
  el.innerHTML = `
    <div class="player-inner">
      <div style="display:flex;align-items:center;justify-content:space-between;gap:10px;">
        <button type="button" class="icon-btn" data-player="close" aria-label="Tutup sesi">${ICON.close}</button>
        <div style="text-align:center;min-width:0;">
          <div style="font-size:0.74rem;color:var(--text-muted);">${escapeHtml(p.title)}</div>
          <div style="font-size:0.86rem;font-weight:600;" id="pl-kcal">${cal.kcal} kkal • ${p.idx + 1}/${p.timeline.length}</div>
        </div>
        <button type="button" class="icon-btn" data-player="sound" aria-label="Mute/Unmute suara">${soundOn ? ICON.soundOn : ICON.soundOff}</button>
      </div>

      <div class="player-progress-bar"><div class="player-progress-fill" style="width:${progressPct}%"></div></div>

      <div class="player-stage" style="margin-top:6px;">
        <span class="player-phase-badge ${seg.phase === 'rest' ? 'rest' : ''}">
          ${seg.phase === 'work' ? (seg.sideLabel ? `KERJA • ${seg.sideLabel}` : 'KERJA') : seg.phase === 'switch' ? 'GANTI SISI' : 'ISTIRAHAT'}
        </span>
        <div class="player-visual-box">${getExerciseSvg(seg.exerciseId)}</div>
        <div class="player-timer-wrap">
          <svg viewBox="0 0 184 184">
            <circle cx="92" cy="92" r="80" fill="none" stroke="rgba(255,255,255,0.08)" stroke-width="11"/>
            <circle id="pl-ring" cx="92" cy="92" r="80" fill="none" stroke="${ringColor}" stroke-width="11"
              stroke-linecap="round" stroke-dasharray="${circ.toFixed(2)}" stroke-dashoffset="${(circ * (1 - ratio)).toFixed(2)}"
              transform="rotate(-90 92 92)"/>
          </svg>
          <div style="display:flex;flex-direction:column;align-items:center;">
            <div id="pl-clock" class="player-clock tabular">${formatClock(p.remainingSec)}</div>
            <span class="player-clock-label">tersisa</span>
          </div>
        </div>
        <h2 style="margin:4px 0 2px;font-size:1.3rem;font-weight:650;letter-spacing:-0.02em;">${escapeHtml(seg.name)}</h2>
        <p style="margin:0;color:var(--text-secondary);font-size:0.84rem;max-width:340px;">${escapeHtml(seg.cue || '')}</p>
        ${nextSeg ? `<div class="metric-pill" style="margin-top:6px;">Berikutnya: ${escapeHtml(nextSeg.name)} (${nextSeg.durationSec} dtk)</div>` : ''}
      </div>

      <div style="display:flex;flex-direction:column;gap:10px;margin-top:auto;">
        <div class="player-controls">
          <button type="button" class="player-circle-btn" data-player="prev" aria-label="Segmen sebelumnya">${ICON.prev}</button>
          <button type="button" class="btn-primary" data-player="toggle">${p.paused ? `${ICON.play}<span>Lanjutkan</span>` : `${ICON.pause}<span>Jeda</span>`}</button>
          <button type="button" class="player-circle-btn" data-player="next" aria-label="Lewati segmen">${ICON.next}</button>
        </div>
        <button type="button" class="btn-secondary" data-player="finish">Selesai &amp; Simpan Log</button>
      </div>
    </div>
  `;
  document.body.appendChild(el);

  el.addEventListener('click', (ev) => {
    const btn = ev.target.closest('[data-player]');
    if (!btn) return;
    const act = btn.dataset.player;
    if (act === 'toggle') {
      p.paused = !p.paused;
      unlockAudio();
      renderPlayerOverlay();
    } else if (act === 'prev') {
      advancePlayerSegment(-1);
    } else if (act === 'next') {
      advancePlayerSegment(1);
    } else if (act === 'sound') {
      state.db.settings.soundEnabled = !(state.db.settings.soundEnabled !== false);
      persistDb();
      renderPlayerOverlay();
    } else if (act === 'finish') {
      completeGuidedSession(false);
    } else if (act === 'close') {
      const totalElapsedSec = p.elapsedByExercise.reduce((sum, x) => sum + (Number(x.durationSec) || 0), 0);
      completeGuidedSession(totalElapsedSec < 10);
    }
  });
}

// === MAIN RENDER ===
function renderApp() {
  if (!state.db) return;
  const ctx = computeDashboardContext();
  const main = document.getElementById('main-content');
  if (!main) return;

  let content = '';
  if (state.tab === 'today') content = renderTodayTab(ctx);
  else if (state.tab === 'train') content = renderTrainTab(ctx);
  else content = renderHistoryTab(ctx);

  main.innerHTML = renderTopBar(ctx) + content + renderBottomNav() + renderModal(ctx);
  renderPlayerOverlay();
  renderToast();

  // Re-bind search input live filtering without losing focus
  const searchEl = document.getElementById('train-search-input');
  if (searchEl) {
    searchEl.addEventListener('input', (e) => {
      const pos = e.target.selectionStart;
      state.trainSearch = e.target.value;
      renderApp();
      const ref = document.getElementById('train-search-input');
      if (ref) {
        ref.focus();
        try { ref.setSelectionRange(pos, pos); } catch {}
      }
    });
  }

  // Re-bind weight input preview sync
  const wValEl = document.getElementById('w-input-val');
  if (wValEl && state.modal?.type === 'weight') {
    wValEl.addEventListener('change', (e) => {
      const n = parseNumberSafe(e.target.value);
      if (Number.isFinite(n) && n > 10) {
        state.modal.payload.draftKg = toKg(n, ctx.wUnit);
      }
    });
  }
}

// === EVENT DELEGATION ===
function bindGlobalEvents() {
  document.addEventListener('click', async (ev) => {
    const chartDot = ev.target.closest('.chart-hit');
    if (chartDot) {
      state.chartSelectedIdx = Number(chartDot.dataset.idx);
      renderApp();
      return;
    }

    const region = ev.target.closest('.bm-region');
    if (region) {
      const mId = region.dataset.muscle;
      state.selectedMuscle = state.selectedMuscle === mId ? null : mId;
      renderApp();
      return;
    }

    const target = ev.target.closest('[data-action]');
    if (!target) return;
    const action = target.dataset.action;

    if (action === 'overlay-close' && ev.target !== target) return;

    const ctx = computeDashboardContext();

    switch (action) {
      case 'switch-tab':
        state.tab = target.dataset.tab;
        window.scrollTo({ top: 0, behavior: 'instant' });
        renderApp();
        break;
      case 'select-preset':
        state.selectedPresetId = target.dataset.id;
        renderApp();
        break;
      case 'select-scale':
        state.selectedScale = Number(target.dataset.scale) || 1;
        renderApp();
        break;
      case 'start-preset': {
        const preset = ROUTINE_PRESETS.find((p) => p.id === target.dataset.id);
        if (preset) {
          const scale = state.tab === 'today' ? state.selectedScale : 1.0;
          startGuidedSession(preset.name, preset.category, buildSessionStepsFromPreset(preset, scale), preset.id);
        }
        break;
      }
      case 'start-single-exercise': {
        const ex = EXERCISE_MAP.get(target.dataset.id);
        if (ex) {
          state.modal = null;
          const sets = [1, 2, 3].map((i) => ({
            exerciseId: ex.id,
            name: ex.name,
            category: ex.category,
            met: ex.met,
            unilateral: ex.unilateral,
            workSec: ex.defaultWorkSec,
            restSec: i < 3 ? ex.defaultRestSec : 0,
            cue: ex.cue,
          }));
          startGuidedSession(`${ex.name} (3 Set)`, ex.category, sets, null);
        }
        break;
      }
      case 'body-side':
        state.bodySide = target.dataset.side;
        renderApp();
        break;
      case 'select-muscle': {
        const mId = target.dataset.muscle;
        state.selectedMuscle = state.selectedMuscle === mId ? null : mId;
        // Putar sisi otomatis jika otot khusus belakang/depan
        if (mId === 'punggung' || mId === 'glute') state.bodySide = 'back';
        else if (mId === 'dada' || mId === 'core') state.bodySide = 'front';
        renderApp();
        break;
      }
      case 'filter-by-muscle':
        state.trainMuscleFilter = target.dataset.muscle;
        state.trainFilter = 'semua';
        state.trainSubView = 'katalog';
        state.tab = 'train';
        window.scrollTo({ top: 0 });
        renderApp();
        break;
      case 'clear-muscle-filter':
        state.trainMuscleFilter = null;
        renderApp();
        break;
      case 'toggle-formula-card':
        state.showFormulaCard = !state.showFormulaCard;
        renderApp();
        break;
      case 'train-sub':
        state.trainSubView = target.dataset.sub;
        renderApp();
        break;
      case 'train-filter':
        state.trainFilter = target.dataset.filter;
        renderApp();
        break;
      case 'history-sub':
        state.historySubView = target.dataset.sub;
        state.chartSelectedIdx = null;
        renderApp();
        break;
      case 'chart-range':
        state.historyRangeDays = Number(target.dataset.days);
        state.chartSelectedIdx = null;
        renderApp();
        break;
      case 'toggle-sma':
        state.showSmaLine = !state.showSmaLine;
        renderApp();
        break;
      case 'session-filter':
        state.sessionFilter = target.dataset.filter;
        renderApp();
        break;
      case 'open-exercise':
        state.modal = { type: 'exercise', payload: { exerciseId: target.dataset.id } };
        renderApp();
        break;
      case 'open-weight-sheet':
        state.modal = {
          type: 'weight',
          payload: {
            draftKg: ctx.latestWeight.weightKg,
            dateKey: ctx.todayKey,
            timeStr: toLocalTimeStr(new Date()),
            bowelMovement: true,
            urinated: true,
            highSaltCarb: false,
            note: '',
          },
        };
        renderApp();
        break;
      case 'edit-weight': {
        const entry = state.db.weightLogs.find((l) => l.id === target.dataset.id);
        if (entry) {
          state.modal = {
            type: 'weight',
            payload: {
              entry,
              draftKg: entry.weightKg,
              dateKey: entry.dateKey,
              timeStr: toLocalTimeStr(entry.timestamp),
              bowelMovement: Boolean(entry.bowelMovement),
              urinated: Boolean(entry.urinated),
              highSaltCarb: Boolean(entry.highSaltCarb),
              note: entry.note || '',
            },
          };
          renderApp();
        }
        break;
      }
      case 'w-step': {
        if (state.modal?.type !== 'weight') break;
        const inp = document.getElementById('w-input-val');
        const curDisplay = inp ? parseNumberSafe(inp.value, fromKg(state.modal.payload.draftKg, ctx.wUnit)) : fromKg(state.modal.payload.draftKg, ctx.wUnit);
        const delta = Number(target.dataset.delta);
        const nextDisplay = Math.max(20, Math.min(700, curDisplay + delta));
        state.modal.payload.draftKg = toKg(nextDisplay, ctx.wUnit);
        state.modal.payload.dateKey = document.getElementById('w-date')?.value || state.modal.payload.dateKey;
        state.modal.payload.timeStr = document.getElementById('w-time')?.value || state.modal.payload.timeStr;
        state.modal.payload.note = document.getElementById('w-note')?.value ?? state.modal.payload.note;
        renderApp();
        break;
      }
      case 'w-toggle': {
        if (state.modal?.type !== 'weight') break;
        const field = target.dataset.field;
        const inp = document.getElementById('w-input-val');
        if (inp) state.modal.payload.draftKg = toKg(parseNumberSafe(inp.value, fromKg(state.modal.payload.draftKg, ctx.wUnit)), ctx.wUnit);
        state.modal.payload.dateKey = document.getElementById('w-date')?.value || state.modal.payload.dateKey;
        state.modal.payload.timeStr = document.getElementById('w-time')?.value || state.modal.payload.timeStr;
        state.modal.payload.note = document.getElementById('w-note')?.value ?? state.modal.payload.note;
        state.modal.payload[field] = !state.modal.payload[field];
        renderApp();
        break;
      }
      case 'save-weight': {
        const valDisplay = parseNumberSafe(document.getElementById('w-input-val')?.value);
        const valKg = toKg(valDisplay, ctx.wUnit);
        if (!Number.isFinite(valKg) || valKg < 20 || valKg > 350) {
          showToast('Masukkan berat badan yang valid.');
          return;
        }
        const dateKey = document.getElementById('w-date')?.value || ctx.todayKey;
        const timeStr = document.getElementById('w-time')?.value || '07:00';
        const note = (document.getElementById('w-note')?.value || '').trim();
        const pld = state.modal.payload;
        if (pld.entry) {
          const prev = { ...pld.entry };
          Object.assign(pld.entry, {
            weightKg: Number(valKg.toFixed(3)),
            dateKey,
            timestamp: combineLocalDateTime(dateKey, timeStr),
            bowelMovement: Boolean(pld.bowelMovement),
            urinated: Boolean(pld.urinated),
            highSaltCarb: Boolean(pld.highSaltCarb),
            note,
          });
          state.modal = null;
          await persistDb();
          renderApp();
          showToast('Log berat diperbarui.', async () => {
            Object.assign(pld.entry, prev);
            await persistDb();
            renderApp();
          });
        } else {
          const item = {
            id: createId('w'),
            profileId: ctx.profile.id,
            dateKey,
            timestamp: combineLocalDateTime(dateKey, timeStr),
            weightKg: Number(valKg.toFixed(3)),
            bowelMovement: Boolean(pld.bowelMovement),
            urinated: Boolean(pld.urinated),
            highSaltCarb: Boolean(pld.highSaltCarb),
            note,
          };
          state.db.weightLogs.push(item);
          state.modal = null;
          await persistDb();
          renderApp();
          showToast(`Berat ${formatWeight(item.weightKg, ctx.wUnit)} tersimpan.`, async () => {
            state.db.weightLogs = state.db.weightLogs.filter((l) => l.id !== item.id);
            await persistDb();
            renderApp();
          });
        }
        break;
      }
      case 'delete-weight': {
        const idx = state.db.weightLogs.findIndex((l) => l.id === target.dataset.id);
        if (idx === -1) break;
        const removed = state.db.weightLogs.splice(idx, 1)[0];
        await persistDb();
        renderApp();
        showToast('Log berat dihapus.', async () => {
          state.db.weightLogs.splice(idx, 0, removed);
          await persistDb();
          renderApp();
        });
        break;
      }
      case 'open-manual-workout':
        state.modal = { type: 'manual_workout', payload: {} };
        renderApp();
        break;
      case 'edit-workout': {
        const w = state.db.workouts.find((x) => x.id === target.dataset.id);
        if (w) {
          state.modal = { type: 'manual_workout', payload: { workout: w } };
          renderApp();
        }
        break;
      }
      case 'save-manual-workout': {
        const title = (document.getElementById('mw-title')?.value || '').trim() || 'Sesi Latihan';
        const exId = document.getElementById('mw-ex')?.value || 'jogging-lari';
        const ex = EXERCISE_MAP.get(exId) || EXERCISES[0];
        const dateKey = document.getElementById('mw-date')?.value || ctx.todayKey;
        const durMin = Math.max(1, parseNumberSafe(document.getElementById('mw-dur')?.value, 15));
        const durSec = Math.round(durMin * 60);
        const distInput = parseNumberSafe(document.getElementById('mw-dist')?.value, 0);
        const distanceKm = distInput > 0 ? Number(toKm(distInput, ctx.dUnit).toFixed(3)) : 0;
        const rpe = Math.max(1, Math.min(10, Math.round(parseNumberSafe(document.getElementById('mw-rpe')?.value, 6))));
        const hrRaw = document.getElementById('mw-hr')?.value;
        const hrOverrideKcal = hrRaw !== '' && Number.isFinite(Number(hrRaw)) ? Number(hrRaw) : null;
        const notes = (document.getElementById('mw-note')?.value || '').trim();

        const cal = distanceKm > 0 && hrOverrideKcal === null
          ? estimateRunCalories({ distanceKm, durationSec: durSec, weightKg: ctx.latestWeight.weightKg })
          : calculateMetCalories({ met: ex.met, weightKg: ctx.latestWeight.weightKg, durationSec: durSec, hrOverrideKcal });

        const existing = state.modal?.payload?.workout;
        if (existing) {
          Object.assign(existing, {
            title,
            dateKey,
            exerciseId: ex.id,
            category: ex.category,
            type: distanceKm > 0 ? 'run' : 'workout',
            durationSec: durSec,
            distanceKm,
            rpe,
            hrOverrideKcal,
            kcal: cal.kcal,
            avgMet: cal.metUsed,
            weightKgUsed: ctx.latestWeight.weightKg,
            notes,
            exercises: [{ id: ex.id, exerciseId: ex.id, name: ex.name, met: cal.metUsed, durationSec: durSec }],
          });
          state.modal = null;
          await persistDb();
          renderApp();
          showToast('Sesi diperbarui.');
        } else {
          const item = {
            id: createId('sess'),
            profileId: ctx.profile.id,
            dateKey,
            timestamp: combineLocalDateTime(dateKey, toLocalTimeStr(new Date())),
            title,
            type: distanceKm > 0 ? 'run' : 'workout',
            category: ex.category,
            exerciseId: ex.id,
            durationSec: durSec,
            distanceKm,
            elevationGainM: 0,
            rpe,
            hrOverrideKcal,
            kcal: cal.kcal,
            avgMet: cal.metUsed,
            weightKgUsed: ctx.latestWeight.weightKg,
            notes,
            exercises: [{ id: ex.id, exerciseId: ex.id, name: ex.name, met: cal.metUsed, durationSec: durSec }],
            source: 'manual',
          };
          state.db.workouts.push(item);
          state.modal = null;
          await persistDb();
          renderApp();
          showToast(`Sesi tersimpan (${item.kcal} kkal).`, async () => {
            state.db.workouts = state.db.workouts.filter((w) => w.id !== item.id);
            await persistDb();
            renderApp();
          });
        }
        break;
      }
      case 'delete-workout': {
        const idx = state.db.workouts.findIndex((w) => w.id === target.dataset.id);
        if (idx === -1) break;
        const removed = state.db.workouts.splice(idx, 1)[0];
        await persistDb();
        renderApp();
        showToast('Sesi latihan dihapus.', async () => {
          state.db.workouts.splice(idx, 0, removed);
          await persistDb();
          renderApp();
        });
        break;
      }
      case 'open-profiles':
        state.modal = { type: 'profiles', payload: {} };
        renderApp();
        break;
      case 'switch-profile':
        state.db.activeProfileId = target.dataset.id;
        state.modal = null;
        await persistDb();
        renderApp();
        showToast(`Profil diganti ke ${getActiveProfile().name}.`);
        break;
      case 'new-profile':
        state.modal = { type: 'profiles', payload: { editing: 'new' } };
        renderApp();
        break;
      case 'edit-profile': {
        const prof = state.db.profiles.find((p) => p.id === target.dataset.id);
        if (prof) {
          state.modal = { type: 'profiles', payload: { editing: prof } };
          renderApp();
        }
        break;
      }
      case 'save-profile': {
        const name = (document.getElementById('pf-name')?.value || '').trim();
        if (!name) {
          showToast('Nama profil wajib diisi.');
          return;
        }
        const age = Math.max(10, parseNumberSafe(document.getElementById('pf-age')?.value, 28));
        const sex = document.getElementById('pf-sex')?.value || 'male';
        const heightCm = Math.max(100, parseNumberSafe(document.getElementById('pf-height')?.value, 170));
        const startKg = toKg(parseNumberSafe(document.getElementById('pf-start')?.value, 70), ctx.wUnit);
        const cp1Kg = toKg(parseNumberSafe(document.getElementById('pf-cp1')?.value, 67), ctx.wUnit);
        const cp2Kg = toKg(parseNumberSafe(document.getElementById('pf-cp2')?.value, 64), ctx.wUnit);
        const baselineTdee = Math.max(1000, Math.round(parseNumberSafe(document.getElementById('pf-tdee')?.value, 2150)));
        const intakeRaw = document.getElementById('pf-intake')?.value;
        const estimatedDailyIntakeKcal = intakeRaw ? Math.round(Number(intakeRaw)) : null;

        const editing = state.modal.payload.editing;
        if (editing === 'new') {
          const newProf = {
            id: createId('prof'),
            name,
            age,
            sex,
            heightCm,
            startWeightKg: Number(startKg.toFixed(2)),
            shortGoalKg: Number(cp1Kg.toFixed(2)),
            longGoalKg: Number(cp2Kg.toFixed(2)),
            baselineTdee,
            estimatedDailyIntakeKcal,
            weeklyWeightLogsGoal: 5,
            weeklySessionsGoal: 4,
            weeklyDistanceGoalKm: 10,
            weightUnit: ctx.wUnit,
            distanceUnit: ctx.dUnit,
            createdAt: new Date().toISOString(),
          };
          state.db.profiles.push(newProf);
          state.db.activeProfileId = newProf.id;
          state.db.schedules.push({ id: `sched_${newProf.id}`, profileId: newProf.id, days: DEFAULT_WEEKLY_SCHEDULE.map((d) => ({ ...d })) });
          state.modal = null;
          await persistDb();
          renderApp();
          showToast(`Profil ${name} dibuat & diaktifkan.`);
        } else {
          Object.assign(editing, {
            name, age, sex, heightCm,
            startWeightKg: Number(startKg.toFixed(2)),
            shortGoalKg: Number(cp1Kg.toFixed(2)),
            longGoalKg: Number(cp2Kg.toFixed(2)),
            baselineTdee,
            estimatedDailyIntakeKcal,
          });
          state.modal = { type: 'profiles', payload: {} };
          await persistDb();
          renderApp();
          showToast('Profil disimpan.');
        }
        break;
      }
      case 'delete-profile': {
        const id = target.dataset.id;
        if (state.db.profiles.length <= 1) return;
        state.db.profiles = state.db.profiles.filter((p) => p.id !== id);
        state.db.weightLogs = state.db.weightLogs.filter((l) => l.profileId !== id);
        state.db.workouts = state.db.workouts.filter((w) => w.profileId !== id);
        state.db.intakeLogs = state.db.intakeLogs.filter((i) => i.profileId !== id);
        state.db.schedules = state.db.schedules.filter((s) => s.profileId !== id);
        if (state.db.activeProfileId === id) {
          state.db.activeProfileId = state.db.profiles[0].id;
        }
        await persistDb();
        renderApp();
        showToast('Profil lokal dihapus.');
        break;
      }
      case 'open-settings':
        state.modal = { type: 'settings', payload: {} };
        renderApp();
        break;
      case 'set-unit': {
        const prof = getActiveProfile();
        if (target.dataset.kind === 'weight') prof.weightUnit = target.dataset.val;
        else prof.distanceUnit = target.dataset.val;
        await persistDb();
        renderApp();
        break;
      }
      case 'toggle-setting': {
        const k = target.dataset.key;
        state.db.settings[k] = !(state.db.settings[k] !== false);
        await persistDb();
        renderApp();
        break;
      }
      case 'save-goals': {
        const prof = getActiveProfile();
        prof.weeklyWeightLogsGoal = Math.max(1, Math.min(7, Math.round(parseNumberSafe(document.getElementById('st-wgoal')?.value, 5))));
        prof.weeklySessionsGoal = Math.max(1, Math.min(14, Math.round(parseNumberSafe(document.getElementById('st-sgoal')?.value, 4))));
        const dIn = Math.max(1, parseNumberSafe(document.getElementById('st-dgoal')?.value, 10));
        prof.weeklyDistanceGoalKm = Number(toKm(dIn, ctx.dUnit).toFixed(2));
        const inRaw = document.getElementById('st-intake')?.value;
        prof.estimatedDailyIntakeKcal = inRaw ? Math.round(Number(inRaw)) : null;
        await persistDb();
        renderApp();
        showToast('Target mingguan diperbarui.');
        break;
      }
      case 'reset-tdee': {
        const prof = getActiveProfile();
        const bmr = calculateMifflinBmr({
          weightKg: ctx.latestWeight.weightKg,
          heightCm: prof.heightCm,
          age: prof.age,
          sex: prof.sex,
        });
        prof.baselineTdee = Math.round(bmr * 1.42);
        await persistDb();
        renderApp();
        showToast(`Baseline TDEE di-reset ke ${prof.baselineTdee} kkal (BMR × 1.42).`);
        break;
      }
      case 'clear-demo': {
        const prevSnapshot = JSON.parse(JSON.stringify(state.db));
        state.db.weightLogs = state.db.weightLogs.filter((l) => !l.isDemo);
        state.db.workouts = state.db.workouts.filter((w) => !w.isDemo);
        state.db.intakeLogs = state.db.intakeLogs.filter((i) => !i.isDemo);
        state.db.hasDemoData = false;
        const nonDemoProfiles = state.db.profiles.filter((p) => !p.isDemo);
        if (nonDemoProfiles.length > 0) {
          state.db.profiles = nonDemoProfiles;
          state.db.activeProfileId = nonDemoProfiles[0].id;
        } else {
          state.db = createEmptyDataset('Profil Utama');
        }
        state.modal = null;
        await persistDb();
        renderApp();
        showToast('Data demo dihapus. Siap untuk data asli Anda!', async () => {
          state.db = prevSnapshot;
          await persistDb();
          renderApp();
        }, 6500);
        break;
      }
      case 'trigger-import': {
        const mode = target.dataset.mode;
        state.fileImportMode = mode;
        const input = document.getElementById('hidden-file-input');
        if (input) {
          input.value = '';
          input.accept = mode === 'gpx' ? '.gpx,application/gpx+xml,text/xml' : mode === 'tcx' ? '.tcx,text/xml' : '.json,application/json';
          input.click();
        }
        break;
      }
      case 'confirm-import-activity': {
        if (!state.pendingImport?.data) break;
        const item = {
          ...state.pendingImport.data,
          id: createId('imp'),
          profileId: ctx.profile.id,
        };
        state.db.workouts.push(item);
        state.pendingImport = null;
        state.modal = null;
        state.historySubView = 'sesi';
        await persistDb();
        renderApp();
        showToast(`Rute "${item.title}" berhasil diimpor (${item.kcal} kkal).`);
        break;
      }
      case 'confirm-restore-json': {
        const mode = target.dataset.mode;
        const res = parseAndPrepareRestore(state.pendingImport.rawText, state.db, mode);
        if (!res.ok) {
          showToast(res.message);
          return;
        }
        state.db = res.data;
        state.pendingImport = null;
        state.modal = null;
        await persistDb();
        renderApp();
        showToast(`Restore JSON (${mode === 'merge' ? 'gabung' : 'ganti penuh'}) berhasil.`);
        break;
      }
      case 'export-gpx': {
        const w = state.db.workouts.find((x) => x.id === target.dataset.id);
        if (w) exportTextFile(`ritmafit_${w.dateKey}_${w.id}.gpx`, generateGpx(w), 'application/gpx+xml');
        break;
      }
      case 'export-latest-gpx': {
        const withTrack = ctx.workouts
          .filter((w) => Array.isArray(w.trackpoints) && w.trackpoints.length >= 2)
          .sort((a, b) => String(b.dateKey).localeCompare(String(a.dateKey)));
        if (withTrack.length === 0) {
          showToast('Belum ada sesi lari dengan rute GPS untuk diekspor.');
          return;
        }
        const w = withTrack[0];
        exportTextFile(`ritmafit_${w.dateKey}.gpx`, generateGpx(w), 'application/gpx+xml');
        break;
      }
      case 'export-tcx': {
        const w = state.db.workouts.find((x) => x.id === target.dataset.id);
        if (w) exportTextFile(`ritmafit_${w.dateKey}_${w.id}.tcx`, generateTcx(w), 'application/vnd.garmin.tcx+xml');
        break;
      }
      case 'export-csv-weights':
        exportTextFile(`ritmafit_berat_${ctx.todayKey}.csv`, exportWeightsCsv(ctx.trend.points, ctx.profile.name), 'text/csv;charset=utf-8');
        break;
      case 'export-csv-workouts':
        exportTextFile(`ritmafit_sesi_${ctx.todayKey}.csv`, exportWorkoutsCsv(ctx.workouts, ctx.profile.name), 'text/csv;charset=utf-8');
        break;
      case 'export-csv-summary':
        exportTextFile(`ritmafit_ringkasan_${ctx.todayKey}.csv`, exportDailySummaryCsv(ctx.trend.points, ctx.workouts, ctx.intakeLogs, ctx.profile.name), 'text/csv;charset=utf-8');
        break;
      case 'export-json-backup':
        exportTextFile(`ritmafit_backup_${ctx.todayKey}.json`, serializeBackupJson(state.db), 'application/json');
        break;
      case 'prompt-range':
        state.promptRange = target.dataset.range || '14d';
        renderApp();
        break;
      case 'toggle-prompt-notes':
        state.promptIncludeNotes = !state.promptIncludeNotes;
        renderApp();
        break;
      case 'copy-prompt-snapshot': {
        const text = generatePromptSnapshot({
          rangeKey: state.promptRange,
          includeNotes: Boolean(state.promptIncludeNotes),
          profile: ctx.profile,
          trend: ctx.trend,
          workouts: ctx.workouts,
          weightLogs: ctx.weightLogs,
          acwr: ctx.acwr,
          todayKey: ctx.todayKey,
        });
        const ok = await copyTextWithFallback(text);
        if (ok) {
          showToast('Ringkasan berhasil disalin');
        } else {
          showToast('Gagal menyalin otomatis. Pilih teks di kotak pratinjau lalu salin manual.', null, 5500);
        }
        break;
      }
      case 'close-modal':
      case 'overlay-close':
        state.modal = null;
        state.pendingImport = null;
        renderApp();
        break;
    }
  });

  // Schedule dropdown change
  document.addEventListener('change', async (ev) => {
    const sel = ev.target.closest('[data-action="update-schedule"]');
    if (sel) {
      const dayIdx = Number(sel.dataset.day);
      const prof = getActiveProfile();
      let sched = state.db.schedules.find((s) => s.profileId === prof.id);
      if (!sched) {
        sched = { id: `sched_${prof.id}`, profileId: prof.id, days: DEFAULT_WEEKLY_SCHEDULE.map((d) => ({ ...d })) };
        state.db.schedules.push(sched);
      }
      sched.days[dayIdx].presetId = sel.value;
      await persistDb();
      showToast(`Jadwal ${DAY_NAMES_ID[dayIdx]} diperbarui.`);
      renderApp();
      return;
    }

    if (ev.target.id === 'hidden-file-input') {
      const file = ev.target.files?.[0];
      if (!file) return;
      const text = await file.text();
      const ctx = computeDashboardContext();
      if (state.fileImportMode === 'gpx') {
        const res = parseGpx(text, { weightKg: ctx.latestWeight.weightKg });
        if (!res.ok) {
          showToast(res.message, null, 5500);
          return;
        }
        state.pendingImport = { kind: 'activity', format: 'gpx', data: res.data };
        state.modal = { type: 'import_preview', payload: {} };
        renderApp();
      } else if (state.fileImportMode === 'tcx') {
        const res = parseTcx(text, { weightKg: ctx.latestWeight.weightKg });
        if (!res.ok) {
          showToast(res.message, null, 5500);
          return;
        }
        state.pendingImport = { kind: 'activity', format: 'tcx', data: res.data };
        state.modal = { type: 'import_preview', payload: {} };
        renderApp();
      } else if (state.fileImportMode === 'json') {
        const check = parseAndPrepareRestore(text, state.db, 'merge');
        if (!check.ok) {
          showToast(check.message, null, 5500);
          return;
        }
        state.pendingImport = { kind: 'json', rawText: text, stats: check.stats };
        state.modal = { type: 'import_preview', payload: {} };
        renderApp();
      }
    }
  });
}

// === SERVICE WORKER & BOOTSTRAP ===
function registerSw() {
  if ('serviceWorker' in navigator && window.location.protocol !== 'file:') {
    navigator.serviceWorker.register('./sw.js').catch(() => {});
  }
}

async function boot() {
  bindGlobalEvents();
  const loaded = await loadDatabase();
  if (loaded.data && loaded.data.profiles?.length > 0) {
    state.db = loaded.data;
  } else {
    state.db = createDemoDataset();
    await saveDatabase(state.db);
  }
  renderApp();
  registerSw();
}

boot();
