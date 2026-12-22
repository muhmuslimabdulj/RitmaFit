# RitmaFit

Aplikasi kebugaran **offline-first, multi-user lokal, tanpa API key, tanpa login/OAuth, dan tanpa ketergantungan AI cloud** dengan estetika dark mode obsidian bento beraksen oranye–ungu.

## Struktur Proyek
- `web/` — Aplikasi **PWA mobile-first** (HTML, CSS Vanilla, ES Modules, Service Worker cache-first, 20 ilustrasi SVG animasi gerakan, diagram SVG Peta Beban Otot depan/belakang, Web Audio API cues).
  - `src/core/` — Mesin algoritma murni & teruji (`units.js`, `metEngine.js`, `weightTrend.js`, `tdeeAdaptive.js`, `acwr.js`, `muscleLoad.js`, `gpxParser.js`, `promptSnapshot.js`, `storage.js`).
  - `src/data/` — Katalog 20 gerakan inti + 5 preset rutinitas + jadwal mingguan (`exercises.js`) & dataset demo multi-profil (`demoData.js`).
  - `src/audio/` — Sintesis audio cue offline berbasis Web Audio API (`cueAudio.js`).
  - `src/ui/` — Visual SVG gerakan (`exerciseSvgs.js`), peta beban otot (`bodyMap.js`), grafik SVG murni (`charts.js`).
- `android/` — Kerangka proyek **Android Kotlin WebView** (`WebViewAssetLoader`, tanpa izin `INTERNET`, file picker GPX/TCX/JSON, Share Sheet `@JavascriptInterface`, tema gelap penuh `#0B0C10`, referensi entitas SQLite/Room).
- `tests/` — Unit test algoritma lokal (`node --test`).
- `scripts/` — Pembangun bundle mandiri (`build-bundle.mjs`), sinkronisasi aset Android (`sync-android.mjs`), dan generator ikon PNG (`generate_icons.py`).
- `docs/` — [`PANDUAN.md`](docs/PANDUAN.md) & [`SCHEMA_ROOM_SQLITE.md`](docs/SCHEMA_ROOM_SQLITE.md).
- `.github/workflows/build-apk.yml` — Workflow CI/CD build Debug APK otomatis.

## Mulai Cepat
```bash
npm test             # Uji seluruh mesin algoritma lokal
npm run dev          # Jalankan PWA di http://localhost:4173
npm run bundle       # Buat file tunggal dist/ritmafit-standalone.html
npm run sync-android # Salin aset web/ ke android/app/src/main/assets/www/
```

## Unduh APK & Bundle Terbaru
Setiap `push` ke branch `main`, workflow [build-apk.yml](.github/workflows/build-apk.yml) otomatis menjalankan unit test, membangun APK Android (`RitmaFit-debug.apk`) serta bundle HTML (`ritmafit-standalone.html`), mengunggahnya sebagai **Actions Artifacts**, dan memperbarui halaman **Releases → `latest`** agar bisa langsung diunduh dari repositori.

Lihat panduan lengkap menjalankan & meng-compile APK di [`docs/PANDUAN.md`](docs/PANDUAN.md).
