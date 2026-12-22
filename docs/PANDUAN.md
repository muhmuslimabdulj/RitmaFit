# Panduan Menjalankan & Meng-compile APK RitmaFit

Seluruh fitur RitmaFit berjalan **100% lokal (offline-first)** tanpa server backend, tanpa login/OAuth, dan tanpa API key eksternal.

## 1. Menjalankan Web App / PWA Secara Lokal
Dari folder `RitmaFit/`:

```bash
# Menjalankan server statis lokal (Python 3 sudah umum terpasang)
npm run dev
# atau: python3 -m http.server 4173 --directory web
```

Buka `http://localhost:4173` di browser HP/desktop:
- **Install ke Home Screen (Android Chrome):** tekan menu titik tiga → **Tambahkan ke layar utama / Install app**.
- **Install ke Home Screen (iOS Safari):** tekan tombol **Bagikan (Share)** → **Tambah ke Layar Utama**.
- **Mode file tunggal tanpa server:** jalankan `npm run bundle`, lalu buka `dist/ritmafit-standalone.html` langsung di browser. (Catatan: Service Worker & `manifest` PWA hanya aktif jika diakses melalui `http://localhost` atau `https://`.)

## 2. Menjalankan Unit Test Algoritma
Menggunakan Node.js 22 native test runner (tanpa `npm install`):

```bash
npm test
```

Mencakup pengujian deterministik untuk:
- Rumus MET (`kkal = MET × berat_kg × (durasi_detik / 3600)`) & override heart-rate manual
- Pemilihan berat terbaru otomatis dari log
- Perhitungan EMA-7, EMA-14, SMA-7
- Deteksi lonjakan/retensi cairan (BAB, BAK, tinggi garam/karbo)
- Deteksi plateau 14 hari
- TDEE adaptif & mode nonaktif/reset
- Rasio beban ACWR & peta beban otot 7 hari
- Parser & generator GPX/TCX (termasuk file korup/kosong/tanpa timestamp), jarak Haversine, CSV, dan Backup/Restore JSON

## 3. Menyusun & Meng-compile APK Android (Kotlin WebView)

### Opsi A — Lokal dengan Android Studio / Gradle
1. Sinkronkan aset PWA terbaru ke dalam proyek Android:
   ```bash
   npm run sync-android
   ```
2. Pastikan sudah terpasang **JDK 17** dan **Android SDK (API 35)** (otomatis di Android Studio).
3. Buka folder `RitmaFit/android/` di **Android Studio**, tunggu Gradle sync selesai, lalu klik **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
4. Atau via terminal:
   ```bash
   cd android
   gradle assembleDebug
   ```
5. File APK hasil build tersedia di:
   `android/app/build/outputs/apk/debug/app-debug.apk`

> **Privasi OS-level:** `AndroidManifest.xml` RitmaFit **sengaja tidak meminta izin `INTERNET`**, sehingga aplikasi Android dipastikan tidak dapat mengirim data keluar perangkat.

### Opsi B — Otomatis lewat GitHub Actions CI/CD (Tanpa Android Studio Lokal)
Workflow sudah disiapkan di [`.github/workflows/build-apk.yml`](../.github/workflows/build-apk.yml):
1. Push folder `RitmaFit` ke repositori GitHub Anda.
2. Buka tab **Actions** → pilih **Build RitmaFit Debug APK**.
3. Workflow otomatis menjalankan `npm test`, `npm run sync-android`, lalu `gradle assembleDebug`.
4. Unduh artifact **`ritmafit-debug-apk`** langsung dari halaman run GitHub Actions.

## 4. Transparansi Algoritma & Kejujuran Non-Medis
- **Kalori MET:** estimasi rata-rata Compendium of Physical Activities. Gunakan kolom *Override Kalori HR* bila memiliki data monitor detak jantung.
- **EMA & Deteksi Fluktuasi:** lonjakan singkat akibat garam/karbo/isi cerna ditandai sebagai informasi edukatif (*bukan diagnosis medis*).
- **Peta Beban Otot:** visualisasi ilustratif 2D SVG dari log latihan 7 hari terakhir (*bukan scan tubuh 3D medis atau pengukuran lemak tubuh*).
- **TDEE Adaptif:** memakai aproksimasi `7700 kkal/kg` yang diredam oleh bobot kepercayaan jumlah sampel. Dapat dimatikan atau di-reset di menu **Pengaturan**.
