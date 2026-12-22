# RitmaFit (Native Android v2.0)

Aplikasi kebugaran **full native Android (Kotlin + Jetpack Compose + Material 3 + Room)** yang **offline-first, multi-user lokal, tanpa API key, tanpa login/OAuth, dan tanpa ketergantungan AI cloud**, dengan estetika dark mode obsidian bento beraksen oranye–ungu.

## Struktur Proyek
- `android/` — Proyek **full native Android** (Gradle Wrapper 8.8, AGP 8.6.1, Kotlin 2.0.21, Compose BOM 2024.12.01, Material 3, Room 2.6.1 + KSP, Coroutines, `kotlinx.serialization`, **tanpa izin `INTERNET`**).
  - `app/src/main/java/id/ritmafit/app/model/` — Model domain `@Serializable` (`Models.kt`).
  - `app/src/main/java/id/ritmafit/app/engine/` — Mesin algoritma murni JVM-testable:
    - `UnitFormatter.kt`, `MetEngine.kt`, `WeightTrendEngine.kt`, `TdeeAdaptiveEngine.kt`, `LoadAndPlateauEngine.kt`, `RecommendationEngine.kt`, `GpxTcxCodec.kt`, `SnapshotExporter.kt`.
  - `app/src/main/java/id/ritmafit/app/data/` — Room Database (`RitmaFitDatabase.kt`, `Entities.kt`, `RitmaFitDao.kt`, `RitmaFitRepository.kt`), katalog 20 gerakan + 5 preset (`ExerciseCatalog.kt`), dan seeder demo (`DemoDataSeeder.kt`).
  - `app/src/main/java/id/ritmafit/app/audio/` — Audio cue offline berbasis `ToneGenerator` (`ToneCuePlayer.kt`).
  - `app/src/main/java/id/ritmafit/app/ui/` — Theme Material 3 dark bento, Canvas grafik & cincin konsentris (`Charts.kt`), peta beban otot depan/belakang (`BodyMapCanvas.kt`), ilustrasi 20 gerakan statis super ringan (`ExercisePoseVisual.kt`), 3 layar utama (`TodayScreen.kt`, `TrainScreen.kt`, `HistoryExportScreen.kt`), `GuidedPlayerOverlay.kt`, dan `Sheets.kt`.
  - `app/src/test/java/id/ritmafit/app/` — JVM unit test (`MetEngineTest`, `WeightTrendEngineTest`, `GpxTcxCodecTest`, `SnapshotExporterTest`).
- `.github/workflows/android.yml` — CI/CD GitHub Actions otomatis menjalankan `./gradlew testDebugUnitTest` & `./gradlew assembleDebug`, mengunggah Artifact APK, dan memperbarui GitHub Release **`latest`**.
- `web/` — Versi PWA sebelumnya (disimpan sebagai arsip referensi; build APK Android kini 100% native Compose tanpa WebView).

## Perintah Build & Test
```bash
cd android
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Hasil APK: `android/app/build/outputs/apk/debug/app-debug.apk`.
Setiap `push` ke branch `main`, APK terbaru otomatis dipublikasikan di **Releases → `latest`**.
