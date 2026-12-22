/**
 * RitmaFit — Utility satuan (kg/lb, km/mi) dan helper tanggal lokal aman zona waktu.
 * Semua operasi tanggal menggunakan kalender lokal pengguna agar tidak bergeser saat pergantian hari/TZ.
 */

export const KG_TO_LB = 2.2046226218;
export const KM_TO_MI = 0.6213711922;

/**
 * Konversi berat dari kg ke satuan tampilan.
 * @param {number} kg
 * @param {'kg'|'lb'} unit
 */
export function fromKg(kg, unit = 'kg') {
  if (!Number.isFinite(kg)) return 0;
  return unit === 'lb' ? kg * KG_TO_LB : kg;
}

/**
 * Konversi berat dari satuan tampilan ke kg (internal storage selalu kg).
 * @param {number} value
 * @param {'kg'|'lb'} unit
 */
export function toKg(value, unit = 'kg') {
  if (!Number.isFinite(value)) return 0;
  return unit === 'lb' ? value / KG_TO_LB : value;
}

/**
 * Konversi jarak dari km ke satuan tampilan.
 * @param {number} km
 * @param {'km'|'mi'} unit
 */
export function fromKm(km, unit = 'km') {
  if (!Number.isFinite(km)) return 0;
  return unit === 'mi' ? km * KM_TO_MI : km;
}

/**
 * Konversi jarak dari satuan tampilan ke km (internal storage selalu km).
 * @param {number} value
 * @param {'km'|'mi'} unit
 */
export function toKm(value, unit = 'km') {
  if (!Number.isFinite(value)) return 0;
  return unit === 'mi' ? value / KM_TO_MI : value;
}

export function formatWeight(kg, unit = 'kg', decimals = 2) {
  if (!Number.isFinite(kg)) return '—';
  const val = fromKg(kg, unit);
  return `${val.toFixed(decimals)} ${unit}`;
}

export function formatWeightValue(kg, unit = 'kg', decimals = 2) {
  if (!Number.isFinite(kg)) return '—';
  return fromKg(kg, unit).toFixed(decimals);
}

export function formatSignedWeight(deltaKg, unit = 'kg', decimals = 2) {
  if (!Number.isFinite(deltaKg)) return '—';
  const val = fromKg(deltaKg, unit);
  const rounded = Math.abs(val) < 0.005 ? 0 : val;
  const sign = rounded > 0 ? '+' : rounded < 0 ? '−' : '';
  return `${sign}${Math.abs(rounded).toFixed(decimals)} ${unit}`;
}

export function formatDistance(km, unit = 'km', decimals = 2) {
  if (!Number.isFinite(km)) return '—';
  return `${fromKm(km, unit).toFixed(decimals)} ${unit}`;
}

export function formatPace(durationSec, distanceKm, unit = 'km') {
  if (!Number.isFinite(durationSec) || !Number.isFinite(distanceKm) || distanceKm <= 0.01) {
    return '—';
  }
  const dist = fromKm(distanceKm, unit);
  const secPerUnit = durationSec / dist;
  const mins = Math.floor(secPerUnit / 60);
  const secs = Math.round(secPerUnit % 60);
  const adjM = secs === 60 ? mins + 1 : mins;
  const adjS = secs === 60 ? 0 : secs;
  return `${adjM}:${String(adjS).padStart(2, '0')} /${unit}`;
}

export function formatDuration(totalSec) {
  if (!Number.isFinite(totalSec) || totalSec <= 0) return '0 dtk';
  const sec = Math.round(totalSec);
  const h = Math.floor(sec / 3600);
  const m = Math.floor((sec % 3600) / 60);
  const s = sec % 60;
  if (h > 0) return `${h}j ${m}m`;
  if (m > 0 && s > 0) return `${m}m ${s}d`;
  if (m > 0) return `${m} mnt`;
  return `${s} dtk`;
}

export function formatClock(totalSec) {
  const sec = Math.max(0, Math.round(Number(totalSec) || 0));
  const m = Math.floor(sec / 60);
  const s = sec % 60;
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`;
}

export function formatNumberId(num, decimals = 0) {
  if (!Number.isFinite(num)) return '—';
  return num.toLocaleString('id-ID', {
    minimumFractionDigits: decimals,
    maximumFractionDigits: decimals,
  });
}

/**
 * Menghasilkan kunci tanggal lokal YYYY-MM-DD dari Date atau ISO string.
 * Aman terhadap pergantian zona waktu karena memakai komponen lokal.
 */
export function toLocalDateKey(input = new Date()) {
  if (typeof input === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(input)) {
    return input;
  }
  const d = input instanceof Date ? input : new Date(input);
  if (Number.isNaN(d.getTime())) {
    const now = new Date();
    return `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`;
  }
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

/**
 * Menghasilkan jam lokal HH:mm dari Date atau ISO string.
 */
export function toLocalTimeStr(input = new Date()) {
  const d = input instanceof Date ? input : new Date(input);
  if (Number.isNaN(d.getTime())) return '07:00';
  return `${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

/**
 * Mengurai kunci tanggal YYYY-MM-DD menjadi epoch hari UTC (bebas DST) untuk selisih hari eksak.
 */
export function localDateKeyToDayNumber(dateKey) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(dateKey || ''));
  if (!m) return NaN;
  const utcMs = Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3]));
  return Math.floor(utcMs / 86400000);
}

/**
 * Selisih hari lokal (endKey - startKey).
 */
export function daysBetweenLocal(startKey, endKey) {
  const a = localDateKeyToDayNumber(startKey);
  const b = localDateKeyToDayNumber(endKey);
  if (!Number.isFinite(a) || !Number.isFinite(b)) return 0;
  return b - a;
}

/**
 * Menambahkan N hari ke kunci tanggal lokal YYYY-MM-DD.
 */
export function addDaysToDateKey(dateKey, deltaDays) {
  const dayNum = localDateKeyToDayNumber(dateKey);
  if (!Number.isFinite(dayNum)) return toLocalDateKey();
  const d = new Date((dayNum + deltaDays) * 86400000);
  return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, '0')}-${String(d.getUTCDate()).padStart(2, '0')}`;
}

/**
 * Membuat timestamp ISO lokal dari tanggal YYYY-MM-DD dan jam HH:mm tanpa pergeseran hari.
 */
export function combineLocalDateTime(dateKey, timeStr = '07:00') {
  const dm = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(dateKey || ''));
  const tm = /^(\d{2}):(\d{2})$/.exec(String(timeStr || '07:00'));
  const now = new Date();
  const y = dm ? Number(dm[1]) : now.getFullYear();
  const mo = dm ? Number(dm[2]) - 1 : now.getMonth();
  const day = dm ? Number(dm[3]) : now.getDate();
  const h = tm ? Number(tm[1]) : now.getHours();
  const min = tm ? Number(tm[2]) : now.getMinutes();
  return new Date(y, mo, day, h, min, 0, 0).toISOString();
}

/**
 * Mengembalikan label hari Indonesia pendek dari YYYY-MM-DD.
 */
export function formatShortDateId(dateKey) {
  const m = /^(\d{4})-(\d{2})-(\d{2})$/.exec(String(dateKey || ''));
  if (!m) return String(dateKey || '—');
  const months = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];
  return `${Number(m[3])} ${months[Number(m[2]) - 1] || ''}`;
}

/**
 * Indeks hari dalam minggu (0 = Senin, 6 = Minggu) dari Date atau YYYY-MM-DD.
 */
export function getWeekdayIndexMon0(input = new Date()) {
  let jsDay;
  if (typeof input === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(input)) {
    const [y, mo, d] = input.split('-').map(Number);
    jsDay = new Date(Date.UTC(y, mo - 1, d)).getUTCDay();
  } else {
    const dt = input instanceof Date ? input : new Date(input);
    jsDay = dt.getDay();
  }
  return (jsDay + 6) % 7;
}

export const DAY_NAMES_ID = ['Senin', 'Selasa', 'Rabu', 'Kamis', 'Jumat', 'Sabtu', 'Minggu'];
export const DAY_SHORT_ID = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min'];

/**
 * Parsing angka ramah koma/titik lokal Indonesia.
 */
export function parseNumberSafe(value, fallback = NaN) {
  if (typeof value === 'number') return Number.isFinite(value) ? value : fallback;
  if (value === null || value === undefined) return fallback;
  const cleaned = String(value).trim().replace(',', '.');
  if (!cleaned) return fallback;
  const n = Number(cleaned);
  return Number.isFinite(n) ? n : fallback;
}

/**
 * Escape teks untuk mencegah XSS saat render HTML string.
 */
export function escapeHtml(str) {
  return String(str ?? '')
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;')
    .replace(/'/g, '&#39;');
}

/**
 * Generator ID unik lokal tanpa ketergantungan server.
 */
export function createId(prefix = 'rf') {
  const rand = Math.random().toString(36).slice(2, 8);
  return `${prefix}_${Date.now().toString(36)}_${rand}`;
}

/**
 * Awal minggu (Senin) dalam format YYYY-MM-DD untuk tanggal tertentu.
 */
export function getWeekStartKey(input = new Date()) {
  const key = toLocalDateKey(input);
  const idx = getWeekdayIndexMon0(key);
  return addDaysToDateKey(key, -idx);
}
