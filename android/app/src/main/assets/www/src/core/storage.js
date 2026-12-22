/**
 * RitmaFit — Lapisan Penyimpanan Lokal-First (IndexedDB + Fallback localStorage).
 * Mendukung multi-profil, backup/restore JSON penuh, dan penanganan kuota penuh.
 *
 * Struktur object stores IndexedDB (setara tabel SQLite/Room di dokumentasi Android):
 *   - meta (key: 'appState')
 *   - profiles (keyPath: 'id')
 *   - weightLogs (keyPath: 'id', index: 'profileId')
 *   - workouts (keyPath: 'id', index: 'profileId')
 *   - intakeLogs (keyPath: 'id', index: 'profileId')
 *   - schedules (keyPath: 'id', index: 'profileId')
 */

export const DB_NAME = 'RitmaFitDB';
export const DB_VERSION = 1;
export const LS_BACKUP_KEY = 'ritmafit_local_db_v1';

const STORES = ['profiles', 'weightLogs', 'workouts', 'intakeLogs', 'schedules'];

let cachedDb = null;
let storageBackend = 'unknown';

export function getStorageBackend() {
  return storageBackend;
}

function isQuotaError(err) {
  if (!err) return false;
  return (
    err.name === 'QuotaExceededError' ||
    err.name === 'NS_ERROR_DOM_QUOTA_REACHED' ||
    err.code === 22 ||
    err.code === 1014 ||
    /quota/i.test(String(err.message || ''))
  );
}

function openIndexedDb() {
  return new Promise((resolve, reject) => {
    if (typeof indexedDB === 'undefined' || indexedDB === null) {
      return reject(new Error('IndexedDB tidak tersedia'));
    }
    try {
      const req = indexedDB.open(DB_NAME, DB_VERSION);
      req.onupgradeneeded = () => {
        const db = req.result;
        if (!db.objectStoreNames.contains('meta')) {
          db.createObjectStore('meta', { keyPath: 'key' });
        }
        for (const name of STORES) {
          if (!db.objectStoreNames.contains(name)) {
            const store = db.createObjectStore(name, { keyPath: 'id' });
            if (name !== 'profiles') {
              store.createIndex('profileId', 'profileId', { unique: false });
            }
          }
        }
      };
      req.onsuccess = () => resolve(req.result);
      req.onerror = () => reject(req.error || new Error('Gagal membuka IndexedDB'));
      req.onblocked = () => reject(new Error('IndexedDB sedang diblokir tab lain'));
    } catch (e) {
      reject(e);
    }
  });
}

function readAllFromStore(db, storeName) {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(storeName, 'readonly');
    const store = tx.objectStore(storeName);
    const req = store.getAll();
    req.onsuccess = () => resolve(req.result || []);
    req.onerror = () => reject(req.error);
  });
}

function readMeta(db) {
  return new Promise((resolve, reject) => {
    const tx = db.transaction('meta', 'readonly');
    const req = tx.objectStore('meta').get('appState');
    req.onsuccess = () => resolve(req.result?.value || null);
    req.onerror = () => reject(req.error);
  });
}

function writeSnapshotToIdb(db, snapshot) {
  return new Promise((resolve, reject) => {
    const tx = db.transaction(['meta', ...STORES], 'readwrite');
    tx.oncomplete = () => resolve({ ok: true, backend: 'indexeddb' });
    tx.onerror = () => reject(tx.error || new Error('Transaksi IndexedDB gagal'));
    tx.onabort = () => reject(tx.error || new Error('Transaksi IndexedDB dibatalkan'));

    tx.objectStore('meta').put({
      key: 'appState',
      value: {
        version: snapshot.version || 1,
        activeProfileId: snapshot.activeProfileId,
        hasDemoData: Boolean(snapshot.hasDemoData),
        settings: snapshot.settings || {},
        updatedAt: new Date().toISOString(),
      },
    });

    for (const storeName of STORES) {
      const store = tx.objectStore(storeName);
      store.clear();
      const items = Array.isArray(snapshot[storeName]) ? snapshot[storeName] : [];
      for (const item of items) {
        if (item && item.id) {
          store.put(item);
        }
      }
    }
  });
}

function loadFromLocalStorage() {
  try {
    if (typeof localStorage === 'undefined') return null;
    const raw = localStorage.getItem(LS_BACKUP_KEY);
    if (!raw) return null;
    const parsed = JSON.parse(raw);
    return validateSnapshot(parsed).ok ? parsed : null;
  } catch {
    return null;
  }
}

function saveToLocalStorage(snapshot) {
  try {
    if (typeof localStorage === 'undefined') {
      return { ok: false, errorCode: 'no_storage', message: 'Penyimpanan browser tidak tersedia.' };
    }
    localStorage.setItem(LS_BACKUP_KEY, JSON.stringify(snapshot));
    return { ok: true, backend: 'localstorage' };
  } catch (err) {
    if (isQuotaError(err)) {
      return {
        ok: false,
        errorCode: 'quota_exceeded',
        message: 'Kuota penyimpanan lokal penuh. Ekspor backup JSON dan hapus sesi GPX lama untuk mengosongkan ruang.',
      };
    }
    return {
      ok: false,
      errorCode: 'write_error',
      message: `Gagal menyimpan ke penyimpanan lokal: ${err?.message || 'tidak diketahui'}`,
    };
  }
}

/**
 * Muat database lokal (mencoba IndexedDB lebih dulu, lalu fallback localStorage).
 */
export async function loadDatabase() {
  try {
    if (!cachedDb) cachedDb = await openIndexedDb();
    const meta = await readMeta(cachedDb);
    if (meta) {
      const [profiles, weightLogs, workouts, intakeLogs, schedules] = await Promise.all(
        STORES.map((s) => readAllFromStore(cachedDb, s))
      );
      if (profiles.length > 0) {
        storageBackend = 'indexeddb';
        return {
          ok: true,
          backend: 'indexeddb',
          data: {
            version: meta.version || 1,
            activeProfileId: meta.activeProfileId || profiles[0].id,
            hasDemoData: Boolean(meta.hasDemoData),
            settings: meta.settings || {},
            profiles,
            weightLogs,
            workouts,
            intakeLogs,
            schedules,
          },
        };
      }
    }
    storageBackend = 'indexeddb';
  } catch {
    cachedDb = null;
    storageBackend = 'localstorage';
  }

  const lsData = loadFromLocalStorage();
  if (lsData) {
    if (storageBackend === 'unknown') storageBackend = 'localstorage';
    return { ok: true, backend: storageBackend, data: lsData };
  }

  return { ok: true, backend: storageBackend, data: null };
}

/**
 * Simpan snapshot database ke IndexedDB, dan fallback otomatis ke localStorage jika gagal.
 */
export async function saveDatabase(snapshot) {
  const clean = {
    version: snapshot.version || 1,
    activeProfileId: snapshot.activeProfileId,
    hasDemoData: Boolean(snapshot.hasDemoData),
    settings: snapshot.settings || {},
    profiles: Array.isArray(snapshot.profiles) ? snapshot.profiles : [],
    weightLogs: Array.isArray(snapshot.weightLogs) ? snapshot.weightLogs : [],
    workouts: Array.isArray(snapshot.workouts) ? snapshot.workouts : [],
    intakeLogs: Array.isArray(snapshot.intakeLogs) ? snapshot.intakeLogs : [],
    schedules: Array.isArray(snapshot.schedules) ? snapshot.schedules : [],
  };

  if (cachedDb || storageBackend === 'indexeddb') {
    try {
      if (!cachedDb) cachedDb = await openIndexedDb();
      const res = await writeSnapshotToIdb(cachedDb, clean);
      storageBackend = 'indexeddb';
      return res;
    } catch (err) {
      if (isQuotaError(err)) {
        return {
          ok: false,
          errorCode: 'quota_exceeded',
          message: 'Kuota IndexedDB penuh. Ekspor backup JSON terlebih dahulu dan kurangi log GPX berukuran besar.',
        };
      }
      // Jatuh ke localStorage bila IndexedDB mendadak tak dapat ditulis
      storageBackend = 'localstorage';
    }
  }

  return saveToLocalStorage(clean);
}

/**
 * Validasi struktur JSON backup untuk mencegah impor data korup.
 */
export function validateSnapshot(obj) {
  if (!obj || typeof obj !== 'object') {
    return { ok: false, message: 'Isi file bukan objek JSON RitmaFit yang valid.' };
  }
  if (!Array.isArray(obj.profiles) || obj.profiles.length === 0) {
    return { ok: false, message: 'Backup tidak memiliki daftar profil yang valid.' };
  }
  for (const p of obj.profiles) {
    if (!p || !p.id || !p.name) {
      return { ok: false, message: 'Ada profil tanpa ID atau nama di file backup.' };
    }
  }
  return {
    ok: true,
    stats: {
      profiles: obj.profiles.length,
      weightLogs: Array.isArray(obj.weightLogs) ? obj.weightLogs.length : 0,
      workouts: Array.isArray(obj.workouts) ? obj.workouts.length : 0,
      intakeLogs: Array.isArray(obj.intakeLogs) ? obj.intakeLogs.length : 0,
    },
  };
}

/**
 * Serialisasi database penuh ke string JSON backup terformat.
 */
export function serializeBackupJson(snapshot) {
  const payload = {
    app: 'RitmaFit',
    schemaVersion: 1,
    exportedAt: new Date().toISOString(),
    ...snapshot,
  };
  return JSON.stringify(payload, null, 2);
}

/**
 * Gabungkan backup JSON ke database aktif tanpa duplikasi ID (mode Merge) atau Ganti Penuh (mode Replace).
 */
export function parseAndPrepareRestore(jsonString, currentSnapshot, mode = 'replace') {
  let parsed;
  try {
    parsed = JSON.parse(String(jsonString || ''));
  } catch {
    return { ok: false, message: 'File JSON korup atau tidak dapat dibaca.' };
  }
  const check = validateSnapshot(parsed);
  if (!check.ok) return check;

  if (mode === 'replace') {
    return {
      ok: true,
      stats: check.stats,
      data: {
        version: 1,
        activeProfileId: parsed.activeProfileId || parsed.profiles[0].id,
        hasDemoData: Boolean(parsed.hasDemoData),
        settings: { ...(currentSnapshot?.settings || {}), ...(parsed.settings || {}) },
        profiles: parsed.profiles,
        weightLogs: Array.isArray(parsed.weightLogs) ? parsed.weightLogs : [],
        workouts: Array.isArray(parsed.workouts) ? parsed.workouts : [],
        intakeLogs: Array.isArray(parsed.intakeLogs) ? parsed.intakeLogs : [],
        schedules: Array.isArray(parsed.schedules) ? parsed.schedules : [],
      },
    };
  }

  // Merge by unique id
  const mergeById = (existing = [], incoming = []) => {
    const map = new Map();
    for (const item of existing) if (item?.id) map.set(item.id, item);
    for (const item of incoming) if (item?.id) map.set(item.id, item);
    return [...map.values()];
  };

  return {
    ok: true,
    stats: check.stats,
    data: {
      version: 1,
      activeProfileId: currentSnapshot?.activeProfileId || parsed.activeProfileId || parsed.profiles[0].id,
      hasDemoData: Boolean(currentSnapshot?.hasDemoData || parsed.hasDemoData),
      settings: { ...(currentSnapshot?.settings || {}), ...(parsed.settings || {}) },
      profiles: mergeById(currentSnapshot?.profiles, parsed.profiles),
      weightLogs: mergeById(currentSnapshot?.weightLogs, parsed.weightLogs),
      workouts: mergeById(currentSnapshot?.workouts, parsed.workouts),
      intakeLogs: mergeById(currentSnapshot?.intakeLogs, parsed.intakeLogs),
      schedules: mergeById(currentSnapshot?.schedules, parsed.schedules),
    },
  };
}

/**
 * Hitung perkiraan pemakaian penyimpanan lokal (KB).
 */
export function estimateStorageUsageKb(snapshot) {
  try {
    const bytes = new TextEncoder().encode(JSON.stringify(snapshot)).length;
    return Number((bytes / 1024).toFixed(1));
  } catch {
    return 0;
  }
}
