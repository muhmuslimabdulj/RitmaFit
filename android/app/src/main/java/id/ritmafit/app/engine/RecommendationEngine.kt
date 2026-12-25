package id.ritmafit.app.engine

import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.DaySkipLog
import id.ritmafit.app.model.ExerciseCategory
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.ReadinessLevel
import id.ritmafit.app.model.RoutinePreset
import id.ritmafit.app.model.SkipReason
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Coach RitmaFit — Mesin Pembimbing Harian 100% Lokal & Deterministik (Tanpa AI Cloud).
 *
 * Menganalisis secara lintas-sinyal:
 * - Status pemula / data kosong
 * - Hari istirahat / skip latihan hari ini & adaptasi otomatis besok harinya
 * - Kondisi kesiapan harian ("Bugar" / "Agak Lelah" / "Singkat") & fokus tujuan pengguna
 * - Kelelahan / lonjakan beban (ACWR 7 vs 28 hari & hari latihan berturut-turut)
 * - Nutrisi (asupan kalori harian, protein) & hidrasi (air minum)
 * - Ketidakseimbangan beban otot 7 hari & deteksi plateau 14 hari
 * - Kekurangan target mingguan & status pengingat pintar
 */
object RecommendationEngine {

    enum class CoachMode(val badgeId: String) {
        ONBOARDING("Mulai Langkah 1"),
        SKIPPED_TODAY("Izin / Istirahat"),
        COMEBACK_AFTER_SKIP("Kembali Pelan"),
        RECOVERY_DELOAD("Pemulihan Ringan"),
        QUICK_TIME("Mode Singkat"),
        CAUTION_LIGHT("Latihan Ringan"),
        PLATEAU_BOOST("Dorong Progres"),
        MUSCLE_BALANCE("Seimbangkan Otot"),
        DISTANCE_GAP("Kejar Target Jarak"),
        BUILD_HABIT("Bangun Kebiasaan"),
        ON_TRACK("Ritme Optimal")
    }

    enum class ActionType {
        START_PRESET,
        OPEN_EXERCISE,
        LOG_WEIGHT,
        EDIT_WEIGHT,
        LOG_MEAL,
        LOG_WATER,
        LOG_WAIST,
        LOG_RUN,
        SKIP_WORKOUT,
        FILTER_MUSCLE,
        OPEN_SETTINGS,
        ENABLE_REMINDERS
    }

    enum class GapSeverity { HIGH, MEDIUM, INFO, GOOD }

    data class CoachAction(
        val type: ActionType,
        val buttonLabel: String,
        val presetId: String? = null,
        val scale: Double = 1.0,
        val exerciseId: String? = null,
        val muscleGroup: MuscleGroup? = null,
        val estimatedMinutes: Int = 0,
        val estimatedKcal: Int = 0
    )

    data class GapItem(
        val id: String,
        val severity: GapSeverity,
        val category: String,
        val title: String,
        val detail: String,
        val fixLabel: String? = null,
        val fixAction: CoachAction? = null
    )

    data class ExercisePick(
        val exerciseId: String,
        val name: String,
        val met: Double,
        val reason: String,
        val estimatedKcal10Min: Int
    )

    data class ChecklistStep(
        val number: Int,
        val title: String,
        val subtitle: String,
        val done: Boolean,
        val action: CoachAction? = null,
        val secondaryLabel: String? = null
    )

    data class DailyGuidePlan(
        val mode: CoachMode,
        val headline: String,
        val summary: String,
        val primaryAction: CoachAction,
        val gaps: List<GapItem>,
        val recommendedExercises: List<ExercisePick>,
        val todayChecklist: List<ChecklistStep>,
        val reasons: List<String>,
        val next7DaysTip: String,
        val tomorrowPreview: String,
        val consecutiveActiveDays: Int,
        val readinessScore: Int, // 0..100 estimasi sederhana deterministik
        val todaySkip: DaySkipLog? = null
    )

    fun countConsecutiveActiveDays(workouts: List<WorkoutSession>, todayKey: String): Int {
        val activeDates = workouts.map { it.dateKey }.toSet()
        // Jika hari ini belum latihan, mulai hitung dari kemarin agar streak tak langsung 0 di pagi hari
        val startOffset = if (activeDates.contains(todayKey)) 0L else 1L
        var streak = 0
        for (i in startOffset..60L) {
            val dk = UnitFormatter.addDays(todayKey, -i)
            if (activeDates.contains(dk)) streak += 1 else break
        }
        return streak
    }

    private fun estimatePresetMetrics(preset: RoutinePreset, scale: Double, activeWeightKg: Double): Pair<Int, Int> {
        val durMin = max(1, (ExerciseCatalog.estimatePresetDurationSec(preset, scale) / 60.0).roundToInt())
        val segs = ExerciseCatalog.buildSessionSteps(preset, scale)
            .map { WorkoutSegment(it.exerciseId, it.name, it.met, it.workSec * if (it.unilateral) 2 else 1) }
        val kcal = MetEngine.calculateSessionCalories(segs, activeWeightKg).kcal
        return durMin to kcal
    }

    private fun presetAction(label: String, presetId: String, scale: Double, activeWeightKg: Double): CoachAction {
        val preset = ExerciseCatalog.findPreset(presetId)
        val (mins, kcal) = estimatePresetMetrics(preset, scale, activeWeightKg)
        return CoachAction(
            type = ActionType.START_PRESET,
            buttonLabel = label,
            presetId = preset.id,
            scale = scale,
            estimatedMinutes = mins,
            estimatedKcal = kcal
        )
    }

    private fun presetScoreForWeakMuscles(preset: RoutinePreset, weakMuscles: Set<MuscleGroup>): Int {
        if (weakMuscles.isEmpty()) return 0
        var score = 0
        for (step in preset.steps) {
            val ex = ExerciseCatalog.findById(step.exerciseId) ?: continue
            score += ex.primaryMuscles.count { it in weakMuscles } * 3
            score += ex.secondaryMuscles.count { it in weakMuscles }
        }
        return score
    }

    private fun pickExercisesForMuscles(
        targetMuscles: List<MuscleGroup>,
        activeWeightKg: Double,
        preferLowImpact: Boolean,
        categoryFilter: ExerciseCategory? = null
    ): List<ExercisePick> {
        val candidates = ExerciseCatalog.exercises.filter { ex ->
            (categoryFilter == null || ex.category == categoryFilter) &&
                (!preferLowImpact || ex.met <= 6.5)
        }
        val scored = candidates.map { ex ->
            val primHits = ex.primaryMuscles.filter { it in targetMuscles }
            val secHits = ex.secondaryMuscles.filter { it in targetMuscles }
            val score = primHits.size * 4 + secHits.size * 2 + if (ex.indoor) 1 else 0
            Triple(ex, score, primHits.ifEmpty { secHits })
        }.filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(3)

        val fallback = if (scored.isEmpty()) {
            candidates.take(3).map { Triple(it, 1, it.primaryMuscles) }
        } else scored

        return fallback.map { (ex, _, matched) ->
            val kcal10 = MetEngine.calculateCalories(ex.met, activeWeightKg, 600).kcal
            val reason = when {
                categoryFilter == ExerciseCategory.MOBILITAS -> "Pemulihan sendi & rilekskan otot"
                matched.isNotEmpty() -> "Fokus ${matched.joinToString(" & ") { it.labelId }}"
                else -> "Efektif jaga kebugaran harian"
            }
            ExercisePick(ex.id, ex.name, ex.met, reason, kcal10)
        }
    }

    fun buildDailyGuide(
        profile: Profile,
        weightLogs: List<WeightLog>,
        workouts: List<WorkoutSession>,
        trend: WeightTrendEngine.TrendAnalysis,
        tdee: TdeeAdaptiveEngine.TdeeResult,
        acwr: LoadAndPlateauEngine.AcwrResult,
        plateau: LoadAndPlateauEngine.PlateauResult,
        muscleLoad: LoadAndPlateauEngine.MuscleLoadSummary,
        schedule: WeeklySchedule,
        todayKey: String = UnitFormatter.todayDateKey(),
        weekWeightDaysCount: Int,
        weekSessionsCount: Int,
        weekDistanceKm: Double,
        coachGoal: CoachGoal = CoachGoal.BALANCED,
        readiness: ReadinessLevel = ReadinessLevel.READY,
        todayIntakeKcal: Int = 0,
        todayMealsCount: Int = 0,
        calorieTargetKcal: Int = 1800,
        todayProteinG: Double = 0.0,
        proteinGoalG: Int = 100,
        todayWaterMl: Int = 0,
        waterGoalMl: Int = 2000,
        skipLogs: List<DaySkipLog> = emptyList(),
        notifEnabled: Boolean = true
    ): DailyGuidePlan {
        val wUnit = profile.weightUnit
        val dUnit = profile.distanceUnit
        val activeWeightKg = MetEngine.getLatestWeightKg(weightLogs, profile.startWeightKg).weightKg
        val todayWeightLog = weightLogs.filter { it.dateKey == todayKey }.maxByOrNull { it.timestampIso }
        val hasWeighedToday = todayWeightLog != null
        val todayWorkouts = workouts.filter { it.dateKey == todayKey }
        val hasWorkedOutToday = todayWorkouts.isNotEmpty()
        val yesterdayKey = UnitFormatter.addDays(todayKey, -1)
        val yesterdayPresetId = workouts.firstOrNull { it.dateKey == yesterdayKey }?.presetId
        val consecutiveDays = countConsecutiveActiveDays(workouts, todayKey)

        // Evaluasi skip / izin istirahat hari ini & kemarin
        val profileSkips = skipLogs.filter { it.profileId == profile.id }
        val todaySkip = profileSkips.firstOrNull { it.dateKey == todayKey }
        val yesterdaySkip = profileSkips.firstOrNull { it.dateKey == yesterdayKey }
        val recentSkipCount = profileSkips.count { UnitFormatter.daysBetween(it.dateKey, todayKey) in 1L..3L }

        // Skor kesiapan sederhana deterministik (bukan metrik medis/HRV!)
        var readinessScore = when (readiness) {
            ReadinessLevel.READY -> 82
            ReadinessLevel.TIRED -> 46
            ReadinessLevel.SHORT_TIME -> 74
        }
        when (acwr.status) {
            "high_risk" -> readinessScore -= 28
            "caution" -> readinessScore -= 14
            "optimal" -> readinessScore += 6
            "low" -> readinessScore += 4
        }
        if (consecutiveDays >= 5) readinessScore -= 15
        else if (consecutiveDays >= 3) readinessScore -= 5
        if (yesterdaySkip?.reason == SkipReason.SICK) readinessScore -= 18
        else if (yesterdaySkip?.reason == SkipReason.PLANNED_REST) readinessScore += 6
        readinessScore = readinessScore.coerceIn(20, 98)

        // Analisis otot terlemah & terkuat 7 hari
        val sortedMuscles = muscleLoad.regions.values.sortedBy { it.pct }
        val weakMuscles = sortedMuscles.filter { it.pct < 25 }
        val strongestMuscle = sortedMuscles.lastOrNull()
        val hasMuscleImbalance = (strongestMuscle?.pct ?: 0) >= 55 && weakMuscles.size >= 2
        val topWeakGroups = weakMuscles.take(3).map { it.group }

        // Kekurangan target mingguan
        val missingWeightLogs = max(0, profile.weeklyWeightLogsGoal - weekWeightDaysCount)
        val missingSessions = max(0, profile.weeklySessionsGoal - weekSessionsCount)
        val missingDistKm = max(0.0, profile.weeklyDistanceGoalKm - weekDistanceKm)
        val legsPct = max(
            muscleLoad.regions[MuscleGroup.PAHA]?.pct ?: 0,
            muscleLoad.regions[MuscleGroup.BETIS]?.pct ?: 0
        )
        val legsFresh = legsPct < 65
        val todayIdx = UnitFormatter.weekdayIndexMon0(todayKey)
        val scheduledPresetId = schedule.days.firstOrNull { it.dayIndex == todayIdx }?.presetId ?: "preset-quick-10"
        val effectiveWaterGoal = waterGoalMl.coerceAtLeast(500)

        // === 1. Bangun daftar KEKURANGAN / PERHATIAN PINTAR (Gaps) ===
        val gaps = mutableListOf<GapItem>()

        if (!notifEnabled) {
            gaps.add(
                GapItem(
                    id = "gap_notif",
                    severity = GapSeverity.INFO,
                    category = "Pengingat",
                    title = "Pengingat pintar belum aktif",
                    detail = "Aktifkan notifikasi supaya Coach mengingatkan hanya saat kamu lupa timbang, latihan, atau catat makan.",
                    fixLabel = "Aktifkan",
                    fixAction = CoachAction(ActionType.ENABLE_REMINDERS, "Aktifkan")
                )
            )
        }

        if (todayMealsCount == 0) {
            gaps.add(
                GapItem(
                    id = "gap_meal_today",
                    severity = GapSeverity.MEDIUM,
                    category = "Makan",
                    title = "Belum ada catatan makan hari ini",
                    detail = "Target harianmu $calorieTargetKcal kkal. Catat sarapan/makan siang (cukup 10 detik, bisa diedit kapan saja).",
                    fixLabel = "Catat Makan",
                    fixAction = CoachAction(ActionType.LOG_MEAL, "Catat Makan")
                )
            )
        } else if (todayIntakeKcal > calorieTargetKcal + 200) {
            val over = todayIntakeKcal - calorieTargetKcal
            gaps.add(
                GapItem(
                    id = "gap_meal_over",
                    severity = GapSeverity.INFO,
                    category = "Makan",
                    title = "Kalori hari ini +$over kkal di atas target",
                    detail = "Santai saja — tidak perlu merasa gagal. Imbangi dengan jalan santai 10–15 menit atau pilih makan ringan berikutnya.",
                    fixLabel = "Cek Makan",
                    fixAction = CoachAction(ActionType.LOG_MEAL, "Tambah/Edit")
                )
            )
        } else if (todayProteinG > 0.0 && todayProteinG < proteinGoalG * 0.5 && todayIntakeKcal >= calorieTargetKcal * 0.6) {
            gaps.add(
                GapItem(
                    id = "gap_protein_low",
                    severity = GapSeverity.INFO,
                    category = "Protein",
                    title = "Asupan protein masih rendah (${todayProteinG.roundToInt()}/${proteinGoalG}g)",
                    detail = "Tambahkan lauk tinggi protein (telur, ayam, tempe, ikan, atau tahu) di jadwal makan berikutnya agar kenyang lebih lama.",
                    fixLabel = "+ Makan",
                    fixAction = CoachAction(ActionType.LOG_MEAL, "Catat Makan")
                )
            )
        }

        if (todayWaterMl < effectiveWaterGoal / 2) {
            gaps.add(
                GapItem(
                    id = "gap_water",
                    severity = GapSeverity.INFO,
                    category = "Air",
                    title = "Minum air baru $todayWaterMl / $effectiveWaterGoal ml",
                    detail = "Cukup minum membantu metabolisme dan mencegah rasa lapar palsu. Ketuk untuk tambah 1 gelas (+250 ml).",
                    fixLabel = "+250 ml",
                    fixAction = CoachAction(ActionType.LOG_WATER, "+250 ml")
                )
            )
        }

        if (!hasWeighedToday) {
            gaps.add(
                GapItem(
                    id = "gap_weight_today",
                    severity = if (missingWeightLogs > 0) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Berat",
                    title = "Belum timbang hari ini",
                    detail = if (missingWeightLogs > 0) {
                        "Kurang $missingWeightLogs catatan lagi minggu ini. Timbang pagi membantu Coach melihat tren berat aslimu."
                    } else {
                        "Target timbang minggu ini sudah aman, tapi catat pagi tetap bikin grafik tren makin rapi."
                    },
                    fixLabel = "Catat Berat",
                    fixAction = CoachAction(ActionType.LOG_WEIGHT, "Catat Berat")
                )
            )
        }

        if (trend.latest?.noise?.isNoise == true) {
            gaps.add(
                GapItem(
                    id = "gap_fluid_noise",
                    severity = GapSeverity.INFO,
                    category = "Tren",
                    title = "Lonjakan berat sesaat (kemungkinan cairan)",
                    detail = "Kenaikan mendadak biasanya karena garam, karbo, atau pencernaan. Tidak perlu panik atau pangkas makan ekstrem.",
                    fixLabel = null
                )
            )
        }

        if (acwr.status == "high_risk" || consecutiveDays >= 5) {
            gaps.add(
                GapItem(
                    id = "gap_fatigue",
                    severity = GapSeverity.HIGH,
                    category = "Pemulihan",
                    title = "Tubuh butuh hari ringan / istirahat",
                    detail = buildString {
                        if (consecutiveDays >= 5) append("Kamu sudah aktif $consecutiveDays hari berturut-turut. ")
                        if (acwr.ratio != null) append("Beban latihan minggu ini cukup tinggi. ")
                        append("Pilih peregangan santai atau skip hari ini agar tubuh pulih maksimal.")
                    },
                    fixLabel = "Mobilitas",
                    fixAction = presetAction("Mulai Mobilitas 10m", "preset-mobility-10", 1.0, activeWeightKg)
                )
            )
        } else if (acwr.status == "caution") {
            gaps.add(
                GapItem(
                    id = "gap_caution",
                    severity = GapSeverity.MEDIUM,
                    category = "Beban",
                    title = "Beban latihan naik cukup cepat",
                    detail = "Hindari olahraga terlalu berat hari ini supaya otot tidak kaget atau pegal berlebihan.",
                    fixLabel = "Versi Ringan",
                    fixAction = presetAction("Mulai Mobilitas 10m", "preset-mobility-10", 1.0, activeWeightKg)
                )
            )
        }

        if (plateau.isPlateau) {
            gaps.add(
                GapItem(
                    id = "gap_plateau",
                    severity = GapSeverity.MEDIUM,
                    category = "Tren",
                    title = "Berat cenderung mendatar 2 minggu terakhir",
                    detail = plateau.suggestion ?: plateau.message,
                    fixLabel = "Tambah Kardio",
                    fixAction = presetAction("Mulai Jump Rope", "preset-jump-rope", 1.0, activeWeightKg)
                )
            )
        }

        if (hasMuscleImbalance && topWeakGroups.isNotEmpty()) {
            val weakStr = topWeakGroups.joinToString(", ") { "${it.labelId} (${muscleLoad.regions[it]?.pct ?: 0}%)" }
            gaps.add(
                GapItem(
                    id = "gap_muscle",
                    severity = GapSeverity.MEDIUM,
                    category = "Otot",
                    title = "Otot kurang terlatih minggu ini",
                    detail = "Masih rendah: $weakStr dibanding ${strongestMuscle?.group?.labelId} (${strongestMuscle?.pct ?: 0}%).",
                    fixLabel = "Lihat Gerakan",
                    fixAction = CoachAction(ActionType.FILTER_MUSCLE, "Lihat Gerakan", muscleGroup = topWeakGroups.first())
                )
            )
        }

        if (missingSessions > 0 && todaySkip == null) {
            gaps.add(
                GapItem(
                    id = "gap_sessions",
                    severity = if (missingSessions >= 2) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Sesi",
                    title = "Kurang $missingSessions sesi latihan minggu ini",
                    detail = "Baru $weekSessionsCount dari target ${profile.weeklySessionsGoal} sesi. Cukup 10 menit sudah dihitung 1 sesi!",
                    fixLabel = "Quick 10m",
                    fixAction = presetAction("Mulai Quick 10 Min", "preset-quick-10", 1.0, activeWeightKg)
                )
            )
        }

        if (missingDistKm >= 1.5 && workouts.isNotEmpty() && todaySkip == null) {
            val sugKm = missingDistKm.coerceAtMost(4.0)
            gaps.add(
                GapItem(
                    id = "gap_distance",
                    severity = if (weekDistanceKm / max(1.0, profile.weeklyDistanceGoalKm) < 0.4) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Kardio",
                    title = "Jarak lari/jalan kurang ${UnitFormatter.formatDistance(missingDistKm, dUnit, 1)}",
                    detail = "Baru ${UnitFormatter.formatDistance(weekDistanceKm, dUnit, 1)} dari target ${UnitFormatter.formatDistance(profile.weeklyDistanceGoalKm, dUnit, 0)}. Cukup ${UnitFormatter.formatDistance(sugKm, dUnit, 1)} ${if (legsFresh) "jogging santai" else "jalan santai"}.",
                    fixLabel = "Catat Lari",
                    fixAction = CoachAction(ActionType.LOG_RUN, "Catat Lari", exerciseId = if (legsFresh) "jogging-lari" else "brisk-walk")
                )
            )
        }

        // Jika hampir tidak ada kekurangan, beri apresiasi positif
        if (gaps.none { it.severity == GapSeverity.HIGH || it.severity == GapSeverity.MEDIUM }) {
            gaps.add(
                GapItem(
                    id = "gap_good",
                    severity = GapSeverity.GOOD,
                    category = "Progres",
                    title = "Ritmemu sangat sehat dan seimbang!",
                    detail = "Tidak ada tanda kelelahan berlebih. Teruskan kebiasaan kecil hari ini satu langkah demi satu langkah."
                )
            )
        }

        // === 2. Pilih Mode & Rencana Utama (Deterministic Priority Decision Tree) ===
        val reasons = mutableListOf<String>()
        val mode: CoachMode
        val headline: String
        val summary: String
        val primaryAction: CoachAction
        val recExercises: List<ExercisePick>
        val next7DaysTip: String
        val tomorrowPreview: String

        when {
            // Prioritas 0: User memilih Skip / Izin Istirahat hari ini
            todaySkip != null && !hasWorkedOutToday -> {
                mode = CoachMode.SKIPPED_TODAY
                headline = "Tidak apa-apa istirahat hari ini"
                summary = buildString {
                    append("Alasan tercatat: ${todaySkip.reason.labelId}.")
                    if (todaySkip.note.isNotBlank()) append(" (${todaySkip.note})")
                    append(" Pengingat latihan hari ini otomatis diredam, dan Coach sudah menyesuaikan rencanamu untuk besok.")
                }
                primaryAction = presetAction("Opsional: Peregangan 7 Menit", "preset-mobility-10", 0.75, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.CORE),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = true,
                    categoryFilter = ExerciseCategory.MOBILITAS
                )
                reasons.add("Kamu menandai hari ini sebagai istirahat/skip (${todaySkip.reason.labelId}).")
                reasons.add("Data istirahat ini disimpan untuk menyesuaikan intensitas besok agar kamu tidak kewalahan.")
                tomorrowPreview = todaySkip.reason.nextDayHint
                next7DaysTip = "Konsistensi jangka panjang bukan soal sempurna setiap hari, tapi berani lanjut lagi besok tanpa rasa bersalah."
            }

            // Prioritas 1: Onboarding total pemula / belum ada data
            weightLogs.isEmpty() && workouts.isEmpty() && profileSkips.isEmpty() -> {
                mode = CoachMode.ONBOARDING
                headline = "Yuk mulai pelan — cukup 10 menit hari ini!"
                summary = "Jangan khawatir soal angka rumit. Cukup ikuti 4 checklist di bawah: timbang pagi, gerak ringan 10 menit (atau skip jika sibuk), catat makan, dan minum air."
                primaryAction = presetAction("Mulai Quick 10 Min", "preset-quick-10", 0.75, activeWeightKg)
                recExercises = listOf(
                    ExerciseCatalog.findById("jumping-jacks"),
                    ExerciseCatalog.findById("bodyweight-squat"),
                    ExerciseCatalog.findById("cat-cow")
                ).filterNotNull().map {
                    ExercisePick(it.id, it.name, it.met, "Ramah pemula tanpa alat", MetEngine.calculateCalories(it.met, activeWeightKg, 600).kcal)
                }
                reasons.add("Belum ada catatan latihan atau berat badan tersimpan.")
                reasons.add("Versi Ringkas dipilih agar tubuh beradaptasi nyaman tanpa pegal berlebihan.")
                tomorrowPreview = "Setelah sesi pertama hari ini, besok Coach akan memantau otot mana yang perlu istirahat dan memilihkan sesi lanjutan yang pas."
                next7DaysTip = "Target minggu pertama: catat berat 4–5 kali pagi hari, catat makan sebisanya, dan selesaikan 3 sesi singkat (10 menit cukup!)."
            }

            // Prioritas 2: Kelelahan berat / ACWR tinggi / kondisi "Agak Lelah" / fokus Santai
            acwr.status == "high_risk" || consecutiveDays >= 5 || readiness == ReadinessLevel.TIRED || coachGoal == CoachGoal.RECOVERY -> {
                mode = CoachMode.RECOVERY_DELOAD
                headline = if (readiness == ReadinessLevel.TIRED) {
                    "Turunkan tempo: pilih pemulihan aktif"
                } else {
                    "Waktunya sesi ringan & jaga sendi"
                }
                summary = "Rekomendasi terbaik hari ini adalah Mobilitas 10 Menit agar otot cepat pulih tanpa memutus kebiasaan gerak harian."
                primaryAction = presetAction("Mulai Mobilitas 10 Menit", "preset-mobility-10", 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.GLUTE, MuscleGroup.CORE),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = true,
                    categoryFilter = ExerciseCategory.MOBILITAS
                ) + listOfNotNull(ExerciseCatalog.findById("glute-bridge")).map {
                    ExercisePick(it.id, it.name, it.met, "Aktivasi ringan ramah sendi", MetEngine.calculateCalories(it.met, activeWeightKg, 600).kcal)
                }
                if (acwr.ratio != null) reasons.add("Beban latihan 7 hari sedang tinggi (ACWR ${String.format(java.util.Locale.US, "%.2f", acwr.ratio)}).")
                if (consecutiveDays >= 5) reasons.add("Kamu sudah aktif $consecutiveDays hari beruntun tanpa hari ringan.")
                if (readiness == ReadinessLevel.TIRED) reasons.add("Kondisi harian diset ke \"Agak Lelah\".")
                if (coachGoal == CoachGoal.RECOVERY) reasons.add("Target latihan diset ke \"Santai\".")
                tomorrowPreview = "Jika hari ini kamu pemulihan dengan baik, besok tubuhmu siap kembali ke latihan utama dengan tenaga lebih penuh."
                next7DaysTip = "Selipkan 1–2 hari pemulihan/mobilitas setiap minggu supaya performa minggu depan naik dan bebas cedera."
            }

            // Prioritas 2.5: Evaluasi Dinamis Besok Setelah Skip!
            (yesterdaySkip != null || recentSkipCount >= 2) && !hasWorkedOutToday -> {
                mode = CoachMode.COMEBACK_AFTER_SKIP
                val reason = yesterdaySkip?.reason
                when {
                    reason == SkipReason.SICK -> {
                        headline = "Selamat kembali! Mulai super lembut"
                        summary = "Kemarin kamu istirahat karena kurang enak badan. Jangan langsung latihan berat—cukup Mobilitas 10 Menit untuk cek kenyamanan tubuh."
                        primaryAction = presetAction("Mulai Mobilitas 10 Menit", "preset-mobility-10", 0.75, activeWeightKg)
                        recExercises = pickExercisesForMuscles(listOf(MuscleGroup.PUNGGUNG, MuscleGroup.CORE), activeWeightKg, preferLowImpact = true, categoryFilter = ExerciseCategory.MOBILITAS)
                        tomorrowPreview = "Kalau hari ini terasa nyaman, besok kita bisa mulai kembali ke sesi Quick 10 Menit."
                    }
                    reason == SkipReason.TIRED -> {
                        headline = "Mulai pelan setelah istirahat"
                        summary = "Kemarin badanmu lelah. Coach siapkan versi Ringkas supaya kamu bisa membangun ritme lagi tanpa kehabisan energi."
                        primaryAction = presetAction("Mulai Quick 10 Ringkas", "preset-quick-10", 0.75, activeWeightKg)
                        recExercises = pickExercisesForMuscles(listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG, MuscleGroup.PAHA), activeWeightKg, preferLowImpact = true)
                        tomorrowPreview = "Jika energi sudah kembali normal, besok kita lanjut ke durasi Standar."
                    }
                    reason == SkipReason.PLANNED_REST -> {
                        val schedPreset = ExerciseCatalog.findPreset(scheduledPresetId)
                        headline = "Tenaga baru setelah istirahat: ${schedPreset.shortName}"
                        summary = "Kemarin kamu mengambil hari istirahat terjadwal. Hari ini tubuhmu lebih segar untuk menjalani sesi sesuai jadwal!"
                        primaryAction = presetAction("Mulai ${schedPreset.shortName}", schedPreset.id, 1.0, activeWeightKg)
                        recExercises = pickExercisesForMuscles(topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) }, activeWeightKg, preferLowImpact = false)
                        tomorrowPreview = "Setelah sesi hari ini, besok Coach akan rotasi fokus ke kelompok otot yang belum terlatih."
                    }
                    else -> {
                        headline = if (recentSkipCount >= 2) "Ayo nyalakan ritme lagi — cukup 8 menit!" else "Lanjut lagi dengan sesi praktis!"
                        summary = if (recentSkipCount >= 2) {
                            "Beberapa hari terakhir jadwalmu padat ($recentSkipCount hari skip). Tidak perlu mengejar ketinggalan sekaligus—mulai versi Ringkas 8 menit saja hari ini!"
                        } else {
                            "Kemarin kamu berhalangan (${reason?.labelId ?: "skip"}). Coach pilihkan sesi indoor ringkas supaya mudah langsung dijalankan hari ini."
                        }
                        primaryAction = presetAction("Mulai Quick 10 Ringkas", "preset-quick-10", 0.75, activeWeightKg)
                        recExercises = pickExercisesForMuscles(topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) }, activeWeightKg, preferLowImpact = false)
                        tomorrowPreview = "Cukup tuntaskan sesi ringkas hari ini, besok kita bisa naikkan pelan-pelan ke versi Standar."
                    }
                }
                if (yesterdaySkip != null) reasons.add("Evaluasi dinamis dari catatan skip kemarin: ${yesterdaySkip.reason.labelId}.")
                if (recentSkipCount >= 2) reasons.add("Terdeteksi $recentSkipCount hari skip dalam 3 hari terakhir — durasi dipangkas agar ringan dimulai.")
                next7DaysTip = "Setelah hari sibuk/skip, trik terbaik adalah langsung mulai sesi <10 menit supaya kebiasaan tidak putus."
            }

            // Prioritas 3: Mode waktu singkat
            readiness == ReadinessLevel.SHORT_TIME -> {
                mode = CoachMode.QUICK_TIME
                val bestQuickId = if (topWeakGroups.any { it == MuscleGroup.CORE }) "preset-core-trimer" else "preset-quick-10"
                val quickScale = 0.75
                val presetName = ExerciseCatalog.findPreset(bestQuickId).shortName
                headline = "Sesi padat ≤10 menit: $presetName"
                summary = "Waktumu terbatas hari ini. Ambil versi Ringkas supaya konsistensi tetap jalan tanpa merasa terbebani."
                primaryAction = presetAction("Mulai $presetName Ringkas", bestQuickId, quickScale, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) },
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = acwr.status == "caution"
                )
                reasons.add("Kondisi harian diset ke \"Singkat\".")
                reasons.add("Versi Ringkas dirancang ≤10 menit namun tetap efektif membakar kalori.")
                tomorrowPreview = "Besok kalau waktumu lebih luang, pilih kondisi \"Bugar\" agar Coach siapkan durasi Standar."
                next7DaysTip = "Sesi 8–10 menit yang konsisten jauh lebih efektif menjaga tren dibanding menunggu jadwal kosong 1 jam."
            }

            // Prioritas 4: ACWR Waspada (1.3–1.5)
            acwr.status == "caution" -> {
                mode = CoachMode.CAUTION_LIGHT
                headline = "Jaga intensitas tetap moderat"
                summary = "Beban latihan minggu ini sedang naik cepat. Pilih mobilitas ringan atau jalan santai agar tubuh beradaptasi dengan aman."
                primaryAction = presetAction("Mulai Mobilitas Ringan", "preset-mobility-10", 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG, MuscleGroup.PAHA),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = true
                )
                reasons.add("Beban 7 hari berada di zona Waspada (ACWR ${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—"}).")
                reasons.add("Menahan lonjakan beban membantu mencegah nyeri otot & kelelahan.")
                tomorrowPreview = "Jika hari ini tetap ringan, beban latihan akan stabil dan besok lebih aman untuk latihan utama."
                next7DaysTip = "Pertahankan volume stabil 3–4 hari sebelum kembali menaikkan durasi/intensitas."
            }

            // Prioritas 5: Plateau 14 hari terdeteksi (aman menaikkan stimulus)
            plateau.isPlateau && coachGoal != CoachGoal.STRENGTH -> {
                mode = CoachMode.PLATEAU_BOOST
                val pickId = if (legsFresh) "preset-jump-rope" else "preset-core-trimer"
                val pickPreset = ExerciseCatalog.findPreset(pickId)
                val pickScale = if (acwr.status == "low") 1.25 else 1.0
                headline = "Dorong progres: ${pickPreset.shortName}"
                summary = "Tren berat 2 minggu terakhir cenderung mendatar. Tambahkan 1 dorongan interval terukur hari ini untuk menggerakkan tren kembali."
                primaryAction = presetAction("Mulai ${pickPreset.shortName}", pickId, pickScale, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = if (legsFresh) listOf(MuscleGroup.BETIS, MuscleGroup.PAHA, MuscleGroup.CORE) else listOf(MuscleGroup.CORE, MuscleGroup.DADA, MuscleGroup.PUNGGUNG),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = false
                )
                reasons.add("Tren berat 14 hari relatif stagnan (${String.format(java.util.Locale.US, "%.2f", plateau.ema14ChangeKg)} kg).")
                reasons.add("Kondisi beban tubuh aman untuk menerima tambahan stimulus hari ini.")
                tomorrowPreview = "Besok kita evaluasi berat pagi & imbangi dengan latihan otot berbeda agar progres tetap lancar."
                next7DaysTip = "Tambah +5–10 mnt kardio ringan atau +1 sesi kekuatan minggu ini, lalu evaluasi ulang 2 minggu ke depan."
            }

            // Prioritas 6: Ketidakseimbangan beban otot atau fokus Kekuatan
            (hasMuscleImbalance || coachGoal == CoachGoal.STRENGTH) && topWeakGroups.isNotEmpty() -> {
                mode = CoachMode.MUSCLE_BALANCE
                val bestPreset = ExerciseCatalog.presets
                    .filter { it.id != "preset-mobility-10" }
                    .maxByOrNull { p ->
                        val baseScore = presetScoreForWeakMuscles(p, topWeakGroups.toSet())
                        val repeatPenalty = if (p.id == yesterdayPresetId) 2 else 0
                        val goalBonus = if (coachGoal == CoachGoal.STRENGTH && p.category == ExerciseCategory.KEKUATAN) 3 else 0
                        baseScore + goalBonus - repeatPenalty
                    } ?: ExerciseCatalog.findPreset("preset-core-trimer")
                val weakLabels = topWeakGroups.take(2).joinToString(" & ") { it.labelId }
                headline = "Seimbangkan otot: ${bestPreset.shortName}"
                summary = "Otot $weakLabels masih jarang dilatih dalam 7 hari terakhir. Sesi ini membantu progres tubuhmu lebih merata."
                primaryAction = presetAction("Mulai ${bestPreset.shortName}", bestPreset.id, 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(topWeakGroups, activeWeightKg, preferLowImpact = false)
                reasons.add("Otot terendah 7 hari: ${topWeakGroups.joinToString(", ") { "${it.labelId} ${muscleLoad.regions[it]?.pct ?: 0}%" }}.")
                if (strongestMuscle != null) reasons.add("Otot paling sering dilatih: ${strongestMuscle.group.labelId} (${strongestMuscle.pct}%).")
                if (coachGoal == CoachGoal.STRENGTH) reasons.add("Diutamakan kategori kekuatan sesuai tujuan \"Kekuatan\".")
                tomorrowPreview = "Setelah melatih $weakLabels hari ini, besok otot tersebut istirahat dan kita fokus kardio atau bagian tubuh lain."
                next7DaysTip = "Latih bergantian tubuh atas–core dan kaki supaya progres kekuatan merata dan minim pegal."
            }

            // Prioritas 7: Target jarak kardio tertinggal dan kaki masih segar (atau fokus Turun Berat)
            (missingDistKm >= 2.0 && weekDistanceKm / max(1.0, profile.weeklyDistanceGoalKm) < 0.45 && legsFresh) ||
                (coachGoal == CoachGoal.WEIGHT_LOSS && legsFresh && yesterdayPresetId != "preset-jump-rope") -> {
                mode = CoachMode.DISTANCE_GAP
                val useSkip = coachGoal == CoachGoal.WEIGHT_LOSS && missingDistKm < 2.0
                if (useSkip) {
                    headline = "Fokus bakar kalori: Jump Rope"
                    summary = "Kaki masih segar dan beban tubuh aman. Interval skipping efektif membakar kalori dalam waktu singkat."
                    primaryAction = presetAction("Mulai Jump Rope", "preset-jump-rope", 1.0, activeWeightKg)
                    reasons.add("Tujuan utama: \"Turun Berat\" dengan kaki yang masih segar ($legsPct%).")
                    reasons.add("Skipping efisien membakar kalori dalam durasi singkat.")
                } else {
                    val recKm = missingDistKm.coerceIn(1.5, 4.0)
                    val estSec = (recKm * 430).roundToInt()
                    val estRunKcal = MetEngine.estimateRunCalories(recKm, estSec, activeWeightKg).kcal
                    headline = "Kejar jarak: ${UnitFormatter.formatDistance(recKm, dUnit, 1)} jogging / jalan cepat"
                    summary = "Target jarak minggu ini baru ${UnitFormatter.formatDistance(weekDistanceKm, dUnit, 1)}/${UnitFormatter.formatDistance(profile.weeklyDistanceGoalKm, dUnit, 0)} dan kakimu siap untuk sesi kardio."
                    primaryAction = CoachAction(
                        type = ActionType.LOG_RUN,
                        buttonLabel = "Catat Lari / Jalan",
                        exerciseId = "jogging-lari",
                        estimatedMinutes = max(10, estSec / 60),
                        estimatedKcal = estRunKcal
                    )
                    reasons.add("Sisa target jarak 7 hari: ${UnitFormatter.formatDistance(missingDistKm, dUnit, 1)}.")
                    reasons.add("Beban paha/betis masih aman ($legsPct%).")
                }
                recExercises = listOfNotNull(
                    ExerciseCatalog.findById("jogging-lari"),
                    ExerciseCatalog.findById("brisk-walk"),
                    ExerciseCatalog.findById("jump-rope")
                ).map {
                    ExercisePick(it.id, it.name, it.met, if (it.id == "brisk-walk") "Opsi ramah sendi" else "Pembakaran kardio tinggi", MetEngine.calculateCalories(it.met, activeWeightKg, 600).kcal)
                }
                tomorrowPreview = "Setelah sesi kaki/kardio hari ini, besok Coach akan sarankan latihan tubuh atas atau core agar kakimu pulih."
                next7DaysTip = "Kombinasikan 2 sesi lari/jalan cepat dengan 2 sesi kekuatan inti agar kebugaran jantung & otot sama-sama terjaga."
            }

            // Prioritas 8: Volume masih rendah / bangun kebiasaan
            acwr.status == "low" || missingSessions >= 2 -> {
                mode = CoachMode.BUILD_HABIT
                val preset = ExerciseCatalog.findPreset(scheduledPresetId)
                headline = "Bangun kebiasaan: ${preset.shortName}"
                summary = "Aktivitas minggu ini masih santai. Yuk selesaikan satu sesi hari ini agar kebiasaan tetap terjaga."
                primaryAction = presetAction("Mulai ${preset.shortName}", preset.id, 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA, MuscleGroup.BAHU) },
                    activeWeightKg,
                    preferLowImpact = false
                )
                if (missingSessions > 0) reasons.add("Masih kurang $missingSessions sesi dari target mingguan (${profile.weeklySessionsGoal}).")
                if (acwr.status == "low") reasons.add("Ruang aktivitas minggu ini masih aman untuk ditambah bertahap.")
                tomorrowPreview = "Selesaikan sesi hari ini untuk menjaga streak, besok kita sesuaikan intensitas sesuai rasa badanmu."
                next7DaysTip = "Fokus menyelesaikan minimal ${profile.weeklySessionsGoal} sesi minggu ini sebelum menambah durasi lebih lama."
            }

            // Prioritas 9: On-track!
            else -> {
                mode = CoachMode.ON_TRACK
                val schedPreset = ExerciseCatalog.findPreset(scheduledPresetId)
                val finalPreset = if (schedPreset.id == yesterdayPresetId) {
                    ExerciseCatalog.presets.firstOrNull { it.id != yesterdayPresetId && it.id != "preset-mobility-10" } ?: schedPreset
                } else schedPreset
                headline = if (hasWorkedOutToday) {
                    "Kerja bagus hari ini! Fokus istirahat"
                } else {
                    "Lanjutkan jadwal: ${finalPreset.shortName}"
                }
                summary = if (hasWorkedOutToday) {
                    "Kamu sudah berlatih hari ini. Lengkapi catatan makan & minum air, lalu istirahat cukup malam ini."
                } else {
                    "Beban latihan & progresmu seimbang. Ikuti jadwal hari ini untuk menjaga momentum terbaik."
                }
                primaryAction = if (hasWorkedOutToday) {
                    presetAction("Opsional: Peregangan 7 Menit", "preset-mobility-10", 0.75, activeWeightKg)
                } else {
                    presetAction("Mulai ${finalPreset.shortName}", finalPreset.id, 1.0, activeWeightKg)
                }
                recExercises = pickExercisesForMuscles(
                    topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG) },
                    activeWeightKg,
                    preferLowImpact = hasWorkedOutToday
                )
                reasons.add("Beban latihan seimbang dan tidak ada tanda kelelahan berlebih.")
                reasons.add("Dipilih mengikuti jadwal ${UnitFormatter.DAY_NAMES_ID.getOrElse(todayIdx) { "hari ini" }}.")
                tomorrowPreview = if (hasWorkedOutToday) {
                    "Besok Coach akan merotasi latihan ke fokus otot yang berbeda agar hasil makin optimal."
                } else {
                    "Tuntaskan jadwal hari ini, lalu besok kita lanjut menjaga konsistensi mingguan."
                }
                next7DaysTip = "Ritmemu sangat baik! Pertahankan jadwal rutin dan timbang konsisten di jam yang sama setiap pagi."
            }
        }

        // === 3. Checklist 4 Langkah Harian Lengkap (Auto-tick & Bisa Diubah Kapan Saja!) ===
        val workoutStepTitle = when {
            hasWorkedOutToday -> "Latihan hari ini selesai"
            todaySkip != null -> "Hari istirahat tercatat"
            mode == CoachMode.RECOVERY_DELOAD -> "Pemulihan / peregangan ringan"
            else -> "Latihan utama hari ini (atau Skip)"
        }
        val workoutStepSubtitle = when {
            hasWorkedOutToday -> {
                val totalMin = (todayWorkouts.sumOf { it.durationSec } / 60.0).roundToInt().coerceAtLeast(1)
                val totalKcal = todayWorkouts.sumOf { it.kcal }
                "${todayWorkouts.size} sesi • $totalMin mnt • $totalKcal kkal ✓"
            }
            todaySkip != null -> "${todaySkip.reason.labelId} • Ketuk untuk ubah/batal"
            else -> "${primaryAction.buttonLabel} • Bisa di-skip kalau berhalangan"
        }
        val workoutStepAction = when {
            hasWorkedOutToday -> null
            todaySkip != null -> CoachAction(ActionType.SKIP_WORKOUT, "Ubah")
            else -> primaryAction
        }

        val checklist = listOf(
            ChecklistStep(
                number = 1,
                title = "Timbang berat badan pagi",
                subtitle = if (todayWeightLog != null) {
                    "Tercatat ${UnitFormatter.formatWeight(todayWeightLog.weightKg, wUnit)} • Bisa diedit jika salah"
                } else {
                    "Cukup 10 detik untuk melihat arah tren beratmu"
                },
                done = hasWeighedToday,
                action = if (hasWeighedToday) CoachAction(ActionType.EDIT_WEIGHT, "Ubah") else CoachAction(ActionType.LOG_WEIGHT, "Catat")
            ),
            ChecklistStep(
                number = 2,
                title = workoutStepTitle,
                subtitle = workoutStepSubtitle,
                done = hasWorkedOutToday || todaySkip != null,
                action = workoutStepAction
            ),
            ChecklistStep(
                number = 3,
                title = "Catat makan & kalori harian",
                subtitle = if (todayMealsCount > 0) {
                    val pTxt = if (todayProteinG > 0.0) " • ${todayProteinG.roundToInt()}g protein" else ""
                    "$todayIntakeKcal / $calorieTargetKcal kkal$pTxt ($todayMealsCount catatan)"
                } else {
                    "Target $calorieTargetKcal kkal • Ketik cepat atau tempel teks"
                },
                done = todayMealsCount > 0,
                action = CoachAction(ActionType.LOG_MEAL, if (todayMealsCount > 0) "+ Tambah" else "Catat")
            ),
            ChecklistStep(
                number = 4,
                title = "Target minum air harian",
                subtitle = if (todayWaterMl >= effectiveWaterGoal) {
                    "$todayWaterMl / $effectiveWaterGoal ml • Target tercapai ✓"
                } else {
                    "$todayWaterMl / $effectiveWaterGoal ml • Kurang ${effectiveWaterGoal - todayWaterMl} ml"
                },
                done = todayWaterMl >= effectiveWaterGoal,
                action = CoachAction(ActionType.LOG_WATER, "+250 ml")
            )
        )

        return DailyGuidePlan(
            mode = mode,
            headline = headline,
            summary = summary,
            primaryAction = primaryAction,
            gaps = gaps.take(5),
            recommendedExercises = recExercises,
            todayChecklist = checklist,
            reasons = reasons,
            next7DaysTip = next7DaysTip,
            tomorrowPreview = tomorrowPreview,
            consecutiveActiveDays = consecutiveDays,
            readinessScore = readinessScore,
            todaySkip = todaySkip
        )
    }
}
