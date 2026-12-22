# Skema Database Lokal RitmaFit (`IndexedDB` ↔ SQLite/Room)

RitmaFit menyimpan seluruh data secara lokal di perangkat dengan nama database **`RitmaFitDB` (versi 1)**. Jika `IndexedDB` tidak tersedia/diblokir, PWA otomatis jatuh ke fallback `localStorage` (`ritmafit_local_db_v1`).

Di bawah ini adalah pemetaan 1:1 menuju skema SQLite / Android Room (selaras dengan referensi Kotlin di [`SchemaReference.kt`](../android/app/src/main/java/id/ritmafit/app/data/SchemaReference.kt)).

```sql
CREATE TABLE meta (
  key TEXT PRIMARY KEY,
  value_json TEXT NOT NULL,
  updated_at TEXT NOT NULL
);

CREATE TABLE profiles (
  id TEXT PRIMARY KEY,
  name TEXT NOT NULL,
  age INTEGER NOT NULL,
  sex TEXT NOT NULL,                     -- 'male' | 'female' | 'other'
  height_cm REAL NOT NULL,
  start_weight_kg REAL NOT NULL,
  short_goal_kg REAL NOT NULL,
  long_goal_kg REAL NOT NULL,
  baseline_tdee INTEGER NOT NULL,
  estimated_daily_intake_kcal INTEGER,
  weekly_weight_logs_goal INTEGER DEFAULT 5,
  weekly_sessions_goal INTEGER DEFAULT 4,
  weekly_distance_goal_km REAL DEFAULT 10.0,
  weight_unit TEXT DEFAULT 'kg',         -- 'kg' | 'lb'
  distance_unit TEXT DEFAULT 'km',       -- 'km' | 'mi'
  created_at_iso TEXT NOT NULL
);

CREATE TABLE weight_logs (
  id TEXT PRIMARY KEY,
  profile_id TEXT NOT NULL,
  date_key TEXT NOT NULL,                -- YYYY-MM-DD (kalender lokal)
  timestamp_iso TEXT NOT NULL,
  weight_kg REAL NOT NULL,
  bowel_movement INTEGER NOT NULL,       -- 0/1 (Sudah BAB)
  urinated INTEGER NOT NULL,             -- 0/1 (Baru BAK)
  high_salt_carb INTEGER NOT NULL,       -- 0/1 (Retensi garam/karbo)
  note TEXT DEFAULT '',
  FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE
);
CREATE INDEX idx_weight_profile_date ON weight_logs(profile_id, date_key);

CREATE TABLE workouts (
  id TEXT PRIMARY KEY,
  profile_id TEXT NOT NULL,
  date_key TEXT NOT NULL,
  timestamp_iso TEXT NOT NULL,
  title TEXT NOT NULL,
  type TEXT NOT NULL,                    -- 'workout' | 'run'
  category TEXT NOT NULL,                -- 'kardio' | 'kekuatan' | 'mobilitas'
  preset_id TEXT,
  duration_sec INTEGER NOT NULL,
  distance_km REAL DEFAULT 0,
  elevation_gain_m INTEGER DEFAULT 0,
  kcal INTEGER NOT NULL,
  avg_met REAL NOT NULL,
  weight_kg_used REAL NOT NULL,
  rpe INTEGER,
  hr_override_kcal INTEGER,
  exercises_json TEXT DEFAULT '[]',
  trackpoints_json TEXT DEFAULT '[]',    -- Maks 250 titik GPS ter-downsample
  notes TEXT DEFAULT '',
  source TEXT DEFAULT 'guided',          -- 'guided' | 'manual' | 'import_gpx' | 'import_tcx'
  FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE
);
CREATE INDEX idx_workouts_profile_date ON workouts(profile_id, date_key);

CREATE TABLE intake_logs (
  id TEXT PRIMARY KEY,
  profile_id TEXT NOT NULL,
  date_key TEXT NOT NULL,
  kcal INTEGER NOT NULL,
  FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE
);
CREATE INDEX idx_intake_profile_date ON intake_logs(profile_id, date_key);

CREATE TABLE schedules (
  id TEXT PRIMARY KEY,
  profile_id TEXT NOT NULL UNIQUE,
  days_json TEXT NOT NULL,               -- Array 7 hari (0=Senin..6=Minggu)
  FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE CASCADE
);
```

## Catatan Desain
- Semua satuan internal disimpan dalam **kg** dan **km**; konversi ke `lb`/`mi` dilakukan murni pada lapisan tampilan agar riwayat tidak kehilangan presisi saat pengguna mengganti satuan.
- Kunci tanggal `date_key` memakai format kalender lokal (`YYYY-MM-DD`) sehingga pergantian zona waktu tidak menggeser log hari kemarin/besok.
