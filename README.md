<div align="center">
  <img src="android/app/src/main/res/drawable/ic_launcher.png" width="124" height="124" alt="RitmaFit Logo" />

  <h1>RitmaFit</h1>

  <p>
    <strong>Pendamping kebugaran native Android yang 100% offline-first, berbasis perhitungan ilmiah, dan tanpa pelacakan cloud.</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin" />
    <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white" alt="Jetpack Compose" />
    <img src="https://img.shields.io/badge/Offline--First-0%20Internet%20Permission-FF6A3D?style=for-the-badge" alt="Offline-First" />
    <img src="https://img.shields.io/badge/Version-2.5.0-1C1D24?style=for-the-badge" alt="Version 2.5.0" />
  </p>

  <p>
    <a href="#-download-apk-langsung-di-github">Download APK</a> •
    <a href="#-fitur-utama">Fitur Utama</a> •
    <a href="#-4-fokus-tujuan-berbasis-bukti">Fokus Tujuan</a> •
    <a href="#-arsitektur--teknologi">Teknologi</a> •
    <a href="#-build--unit-test-lokal">Build Lokal</a>
  </p>
</div>

---

## Ringkasan

**RitmaFit** adalah aplikasi kebugaran **full native Android** (Kotlin + Jetpack Compose + Material 3 + Room SQLite) dengan tampilan dark mode obsidian yang tenang dan fokus pada aksi nyata. Seluruh perhitungan—mulai dari estimasi TDEE, pembakaran energi berbasis MET, tren berat badan EMA, hingga saran latihan harian—berjalan sepenuhnya di perangkat tanpa akun cloud, tanpa API key, dan **tanpa izin `INTERNET`**.

---

## 📥 Download APK Langsung di GitHub

Setiap kali ada perubahan kode yang di-push ke repositori ini, **GitHub Actions** otomatis menjalankan seluruh unit test JVM dan membangun file APK terbaru. Anda dapat mengunduhnya langsung dari GitHub melalui dua cara:

### 1. Rilis Terbaru (Paling Praktis — 1 Klik)
1. Buka menu **Releases** di sisi kanan halaman repositori GitHub.
2. Pilih rilis **`latest`**.
3. Di bagian **Assets**, klik **`RitmaFit-latest.apk`** untuk mengunduh langsung ke ponsel Anda.

### 2. Build Spesifik dari Setiap Perubahan (Semua Branch & Pull Request)
1. Buka tab **Actions** di bagian atas repositori.
2. Pilih workflow **`Android Build & Release`** terbaru yang berstatus hijau (**✓**).
3. Gulir ke bagian bawah halaman (**Artifacts**) lalu klik **`RitmaFit-v2.5.0-<commit>`** untuk mengunduh APK dari commit tersebut.

> **Catatan Instalasi:**
> - Mendukung **Android 8.0 (API 26)** ke atas.
> - Jika Android menampilkan peringatan keamanan, izinkan *Install unknown apps* untuk browser/file manager yang digunakan.
> - Build menggunakan *debug keystore* yang konsisten sehingga versi baru dapat langsung ditimpa di atas versi lama tanpa menghapus data lokal.

---

## ✨ Fitur Utama

| Kategori | Kemampuan |
| --- | --- |
| **Coach Adaptif Harian** | Menyesuaikan rekomendasi latihan berdasarkan **Fokus Tujuan**, kondisi badan harian (*Bugar / Agak Lelah / Singkat*), peralatan yang dimiliki, pemulihan otot, serta status beban 7 hari terakhir. |
| **Timer Latihan Terpandu** | Pemutar sesi interval & kekuatan dengan ilustrasi pose statis ringan (20 gerakan katalog + 5 preset), *audio cue* offline (`ToneGenerator`), dan evaluasi **RPE 1 ketuk** pasca-latihan. |
| **Catat Lari / Jalan & Manual** | Pencatatan kardio (*Jogging / Lari* atau *Jalan Cepat*) dan latihan bebas dengan perhitungan kalori berbasis *Compendium of Physical Activities (MET)* serta opsi *override* kalori dari jam/HR monitor. |
| **Catat Nutrisi Fleksibel** | Input cepat kalori & protein, tombol tambah cepat, atau tempel ringkasan makanan teks bebas (`MealTextParser`) dengan target otomatis dari BMR *Mifflin-St Jeor* + tingkat aktivitas + adaptasi tren berat badan. |
| **Tren Berat EMA & Lingkar Pinggang** | Grafik interaktif berat badan dengan **EMA 7 & 14 hari** (memisahkan fluktuasi air harian dari progres nyata) serta grafik **Tren Lingkar Pinggang** untuk memantau komposisi tubuh. |
| **Peta Beban Otot** | Visualisasi kanvas tubuh depan & belakang yang menampilkan area otot yang baru dilatih sehingga distribusi latihan lebih seimbang. |
| **Pengingat Pintar Anti-Spam** | Penjadwalan notifikasi lokal via `AlarmManager` yang otomatis melewati pengingat jika target harian Anda sudah tercapai. |
| **Multi-Profil & Ekspor Terbuka** | Mendukung banyak profil lokal di satu perangkat, plus ekspor data kapan saja ke **GPX**, **TCX**, **CSV**, **JSON**, dan ringkasan teks terstruktur. |

---

## 🎯 4 Fokus Tujuan Berbasis Bukti

RitmaFit tidak menggunakan angka atau klaim berlebihan—setiap mode menyesuaikan target kalori, protein, dan jenis latihan sesuai kaidah fisiologi olahraga:

- **Seimbang** — Menjaga kebugaran menyeluruh, konsistensi kardio & kekuatan, serta kalori di sekitar pemeliharaan (*maintenance*).
- **Turun Berat** — Defisit kalori moderat yang terukur, protein cukup untuk mempertahankan massa otot, dan pemantauan tren berat 7–14 hari + lingkar pinggang.
- **Kekuatan** — Prioritas latihan kekuatan progresif, asupan protein optimal, dan pemulihan antar-kelompok otot.
- **Santai** — Fokus menjaga kebiasaan aktif secara ringan tanpa tekanan target agresif.

---

## 🛠 Arsitektur & Teknologi

- **Bahasa & UI:** Kotlin `2.0.21`, Jetpack Compose (BOM `2024.12.01`), Material Design 3, Canvas kustom.
- **Persistensi Lokal:** Room Database `2.6.1` + KSP dengan migrasi skema non-destruktif (DB v3).
- **Asinkron & Serialisasi:** Kotlin Coroutines, `StateFlow`, `kotlinx.serialization` `1.7.3`.
- **Privasi by Design:** **Nol izin `INTERNET`** di `AndroidManifest.xml` — seluruh data tersimpan 100% lokal di perangkat Anda.
- **Mesin Algoritma Murni (JVM-Testable):**
  - `MetEngine.kt` — Kalkulasi energi latihan berbasis MET & RPE.
  - `WeightTrendEngine.kt` — Perhitungan BMR (*Mifflin-St Jeor*), TDEE dasar sesuai tingkat aktivitas, dan kurva tren EMA 7/14 hari.
  - `TdeeAdaptiveEngine.kt` — Penyesuaian estimasi TDEE berdasarkan tren berat badan aktual.
  - `LoadAndPlateauEngine.kt` — Evaluasi beban latihan 7 hari & deteksi kejenuhan/stagnasi.
  - `RecommendationEngine.kt` — Penentuan saran latihan harian sesuai tujuan, kondisi badan, alat, dan kelelahan otot.
  - `MealTextParser.kt` — Pengurai ringkasan catatan makanan teks bebas menjadi kalori & protein.
  - `GpxTcxCodec.kt` & `SnapshotExporter.kt` — Ekspor GPX, TCX, CSV, JSON, dan ringkasan progres.

---

## 📂 Struktur Proyek

```text
.
├── .github/workflows/android.yml   # CI/CD otomatis: unit test, build APK, Artifact & Release latest
├── app/                            # Modul Gradle utama (build root & konsistensi signing APK)
├── android/                        # Sumber proyek Android Studio lengkap
│   └── app/src/
│       ├── main/java/id/ritmafit/app/
│       │   ├── audio/              # Audio cue offline (ToneCuePlayer)
│       │   ├── data/               # Room DB, DAO, Repository, katalog gerakan & preset
│       │   ├── engine/             # 9 engine kalkulasi murni (JVM-testable)
│       │   ├── model/              # Model domain @Serializable
│       │   ├── notifications/      # Pengingat pintar lokal (AlarmManager & BootReceiver)
│       │   └── ui/                 # Theme M3, Charts, BodyMap, CoachCard, 3 layar utama & sheets
│       └── test/java/id/ritmafit/app/  # 6 suite JVM unit test (21 test case)
└── web/                            # Arsip prototipe PWA sebelumnya (referensi)
```

---

## 💻 Build & Unit Test Lokal

Prasyarat: **JDK 17** dan **Android SDK (API 35)**.

```bash
# Jalankan seluruh unit test JVM
./gradlew :app:testDebugUnitTest

# Build APK Debug
./gradlew :app:assembleDebug
```

Hasil APK lokal berada di:
`app/build/outputs/apk/debug/app-debug.apk`

> Anda juga dapat membuka folder `android/` langsung melalui **Android Studio** untuk menjalankan atau melakukan *debugging* seperti proyek Android standar.
