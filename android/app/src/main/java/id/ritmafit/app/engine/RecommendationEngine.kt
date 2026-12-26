package id.ritmafit.app.engine

import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.DaySkipLog
import id.ritmafit.app.model.ExerciseCategory
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.IntakeLog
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

    data class WeeklyReviewSummary(
        val sessionsDone: Int,
        val sessionsGoal: Int,
        val weightDaysLogged: Int,
        val avgDailyIntakeKcal: Int?,
        val intakeDaysLogged: Int,
        val targetCalorieKcal: Int,
        val activeMuscleGroups: Int,
        val totalMuscleGroups: Int,
        val trend7dText: String,
        val takeaway: String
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
        val readinessScore: Int, // dipertahankan untuk kompatibilitas internal
        val todaySkip: DaySkipLog? = null,
        val previewExerciseNames: List<String> = emptyList(),
        val equipmentNeededLabel: String = "Tanpa alat",
        val loadStatusLabel: String = "Beban Aman",
        val goalStrategySummary: String = "",
        val weeklyReview: WeeklyReviewSummary? = null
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

    private fun estimatePresetMetrics(
        preset: RoutinePreset,
        scale: Double,
        activeWeightKg: Double,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): Pair<Int, Int> {
        val steps = ExerciseCatalog.buildAdaptedSessionSteps(preset, scale, hasDumbbell, hasJumpRope, hasTummyTrimmer)
        val durMin = max(1, (ExerciseCatalog.estimateStepsDurationSec(steps) / 60.0).roundToInt())
        val segs = steps.map { WorkoutSegment(it.exerciseId, it.name, it.met, it.workSec * if (it.unilateral) 2 else 1) }
        val kcal = MetEngine.calculateSessionCalories(segs, activeWeightKg).kcal
        return durMin to kcal
    }

    private fun presetAction(
        label: String,
        presetId: String,
        scale: Double,
        activeWeightKg: Double,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean
    ): CoachAction {
        val preset = ExerciseCatalog.findPreset(presetId)
        val (mins, kcal) = estimatePresetMetrics(preset, scale, activeWeightKg, hasDumbbell, hasJumpRope, hasTummyTrimmer)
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
        categoryFilter: ExerciseCategory? = null,
        hasDumbbell: Boolean = false,
        hasJumpRope: Boolean = false,
        hasTummyTrimmer: Boolean = false
    ): List<ExercisePick> {
        val allMatching = ExerciseCatalog.exercises.filter { ex ->
            !ExerciseCatalog.isGeneralSport(ex.id) &&
                (categoryFilter == null || ex.category == categoryFilter) &&
                (!preferLowImpact || ex.met <= 6.5)
        }
        val availMatching = allMatching.filter {
            ExerciseCatalog.isAvailableForEquipment(it, hasDumbbell, hasJumpRope, hasTummyTrimmer)
        }
        val candidates = availMatching.ifEmpty { allMatching }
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

    /**
     * Penjelasan ilmiah ringkas & transparan kenapa gerakan tertentu dipilih dalam sesi ini
     * (berdasarkan struktur sesi, beban otot 7 hari, tujuan latihan, dan adaptasi alat).
     */
    fun explainExerciseChoice(
        ex: ExerciseDef,
        muscleLoad: LoadAndPlateauEngine.MuscleLoadSummary,
        stepIndex: Int,
        totalSteps: Int,
        coachGoal: CoachGoal,
        wasAutoSwappedFrom: String? = null
    ): String {
        val swapPrefix = if (!wasAutoSwappedFrom.isNullOrBlank()) {
            "Diganti otomatis (tanpa alat) dari $wasAutoSwappedFrom. "
        } else ""
        if (stepIndex == 0 && (ex.category == ExerciseCategory.KARDIO || ex.category == ExerciseCategory.MOBILITAS)) {
            return "${swapPrefix}Pemanasan awal: naikkan suhu otot, aliran darah, dan siapkan sendi sebelum masuk gerakan inti."
        }
        if (stepIndex == totalSteps - 1 && totalSteps > 2 && ex.category == ExerciseCategory.MOBILITAS) {
            return "${swapPrefix}Pendinginan akhir: bantu turunkan detak jantung bertahap & cegah otot kaku besok."
        }
        val primLoads = ex.primaryMuscles.map { mg -> mg to (muscleLoad.regions[mg]?.pct ?: 0) }
        val weakest = primLoads.minByOrNull { it.second }
        val strongest = primLoads.maxByOrNull { it.second }
        return when {
            ex.category == ExerciseCategory.MOBILITAS ->
                "${swapPrefix}Pemulihan aktif: melenturkan ${ex.primaryMuscles.joinToString(" & ") { it.labelId }} tanpa menambah kelelahan."
            weakest != null && weakest.second < 25 ->
                "${swapPrefix}Otot ${weakest.first.labelId} baru ${weakest.second}% beban 7 hari terakhir — perlu diaktifkan agar kekuatan tubuh seimbang."
            coachGoal == CoachGoal.WEIGHT_LOSS && ex.met >= 7.0 ->
                "${swapPrefix}Intensitas tinggi (MET ${String.format(java.util.Locale.US, "%.1f", ex.met)}): bakar kalori lebih efisien untuk target turun berat."
            strongest != null && strongest.second >= 65 ->
                "${swapPrefix}Melatih ${strongest.first.labelId} (beban 7 hr sudah ${strongest.second}%) — jaga tempo santai atau bisa diganti ke gerakan otot lain."
            ex.category == ExerciseCategory.KEKUATAN ->
                "${swapPrefix}Penguatan ${ex.primaryMuscles.joinToString(" & ") { it.labelId }} untuk menjaga massa otot, metabolisme, dan postur."
            else ->
                "${swapPrefix}Kardio ritmis untuk daya tahan jantung & pembakaran energi (${ex.metNote})."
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
        notifEnabled: Boolean = true,
        hasDumbbell: Boolean = false,
        hasJumpRope: Boolean = false,
        hasTummyTrimmer: Boolean = false,
        weekIntakeLogs: List<IntakeLog> = emptyList()
    ): DailyGuidePlan {
        val wUnit = profile.weightUnit
        val dUnit = profile.distanceUnit
        val activeWeightKg = MetEngine.getLatestWeightKg(weightLogs, profile.startWeightKg).weightKg

        fun makePresetAction(label: String, presetId: String, scale: Double): CoachAction =
            presetAction(label, presetId, scale, activeWeightKg, hasDumbbell, hasJumpRope, hasTummyTrimmer)

        fun pickMuscles(
            targetMuscles: List<MuscleGroup>,
            preferLowImpact: Boolean,
            categoryFilter: ExerciseCategory? = null
        ): List<ExercisePick> = pickExercisesForMuscles(
            targetMuscles = targetMuscles,
            activeWeightKg = activeWeightKg,
            preferLowImpact = preferLowImpact,
            categoryFilter = categoryFilter,
            hasDumbbell = hasDumbbell,
            hasJumpRope = hasJumpRope,
            hasTummyTrimmer = hasTummyTrimmer
        )

        fun resolveEquipmentFriendlyPresetId(rawId: String): String = when {
            rawId == "rest" -> "preset-mobility-10"
            rawId == "preset-dumbbell-full" && !hasDumbbell -> "preset-rainy-day"
            rawId == "preset-jump-rope" && !hasJumpRope -> "preset-quick-10"
            else -> rawId
        }

        fun adaptedShort(preset: RoutinePreset): String =
            ExerciseCatalog.adaptedPresetShortName(preset, hasDumbbell, hasJumpRope, hasTummyTrimmer)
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

        // Status beban yang jujur & transparan (bukan skor HRV/medis)
        val loadStatusLabel = when {
            acwr.status == "high_risk" || consecutiveDays >= 5 || readiness == ReadinessLevel.TIRED || yesterdaySkip?.reason == SkipReason.SICK -> "Perlu Pemulihan"
            acwr.status == "caution" -> "Beban Mulai Padat"
            acwr.status == "optimal" -> "Beban Seimbang"
            weekSessionsCount == 0 -> "Siap Memulai"
            else -> "Beban Aman"
        }

        val goalStrategySummary = when (coachGoal) {
            CoachGoal.WEIGHT_LOSS -> "Fokus defisit kalori moderat, protein cukup, dan pantau tren berat 7–14 hari."
            CoachGoal.BALANCED -> "Fokus jaga berat stabil (maintenance), rotasi kardio & kekuatan, tanpa tekanan diet."
            CoachGoal.STRENGTH -> "Fokus penguatan otot yang belum terlatih minggu ini & kecukupan protein harian."
            CoachGoal.RECOVERY -> "Fokus pemulihan sendi, hidrasi cukup, dan gerak ringan tanpa beban berlebih."
        }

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
        val rawScheduledId = schedule.days.firstOrNull { it.dayIndex == todayIdx }?.presetId ?: "preset-quick-10"
        val scheduledPresetId = resolveEquipmentFriendlyPresetId(rawScheduledId)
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
                    severity = if (coachGoal == CoachGoal.RECOVERY) GapSeverity.INFO else GapSeverity.MEDIUM,
                    category = "Makan",
                    title = "Belum ada catatan makan hari ini",
                    detail = when (coachGoal) {
                        CoachGoal.WEIGHT_LOSS -> "Kuota defisitmu $calorieTargetKcal kkal. Tempel ringkasan kalori atau ketik angkanya saja (bisa diedit kapan saja)."
                        CoachGoal.STRENGTH -> "Target pemulihan otot $calorieTargetKcal kkal & ${proteinGoalG}g protein. Catat asupanmu agar energi cukup."
                        CoachGoal.RECOVERY -> "Tidak harus ketat; catat sebisanya untuk memastikan energi harianmu cukup (~$calorieTargetKcal kkal)."
                        CoachGoal.BALANCED -> "Zona maintenance harianmu ~$calorieTargetKcal kkal. Catat cepat untuk memantau keseimbangan energi."
                    },
                    fixLabel = "Catat Makan",
                    fixAction = CoachAction(ActionType.LOG_MEAL, "Catat Makan")
                )
            )
        } else {
            val overThreshold = when (coachGoal) {
                CoachGoal.WEIGHT_LOSS -> 150
                CoachGoal.BALANCED -> 250
                else -> Int.MAX_VALUE
            }
            if (overThreshold < Int.MAX_VALUE && todayIntakeKcal > calorieTargetKcal + overThreshold) {
                val over = todayIntakeKcal - calorieTargetKcal
                gaps.add(
                    GapItem(
                        id = "gap_meal_over",
                        severity = GapSeverity.INFO,
                        category = "Makan",
                        title = "Kalori hari ini +$over kkal di atas acuan",
                        detail = "Satu hari berlebih tidak merusak progres mingguan. Tidak perlu kompensasi ekstrem—cukup kembali normal di jadwal makan berikutnya.",
                        fixLabel = "Cek Makan",
                        fixAction = CoachAction(ActionType.LOG_MEAL, "Tambah/Edit")
                    )
                )
            } else if (coachGoal == CoachGoal.STRENGTH && todayMealsCount >= 2 && todayIntakeKcal < calorieTargetKcal - 400) {
                gaps.add(
                    GapItem(
                        id = "gap_energy_low_strength",
                        severity = GapSeverity.INFO,
                        category = "Energi",
                        title = "Asupan energi masih di bawah target kekuatan",
                        detail = "Baru $todayIntakeKcal / $calorieTargetKcal kkal. Pastikan energi dan protein tercukupi agar pemulihan otot optimal.",
                        fixLabel = "+ Makan",
                        fixAction = CoachAction(ActionType.LOG_MEAL, "Catat Makan")
                    )
                )
            }
            val proteinRatioThreshold = if (coachGoal == CoachGoal.STRENGTH) 0.6 else 0.5
            if (todayProteinG > 0.0 && todayProteinG < proteinGoalG * proteinRatioThreshold && todayIntakeKcal >= calorieTargetKcal * 0.55) {
                gaps.add(
                    GapItem(
                        id = "gap_protein_low",
                        severity = if (coachGoal == CoachGoal.STRENGTH) GapSeverity.MEDIUM else GapSeverity.INFO,
                        category = "Protein",
                        title = "Asupan protein masih rendah (${todayProteinG.roundToInt()}/${proteinGoalG}g)",
                        detail = if (coachGoal == CoachGoal.STRENGTH) {
                            "Otot butuh protein cukup untuk pemulihan setelah latihan kekuatan. Tambahkan telur, ayam, ikan, tahu, atau tempe."
                        } else {
                            "Protein membantu kenyang lebih lama dan menjaga massa otot. Tambahkan lauk tinggi protein di makan berikutnya."
                        },
                        fixLabel = "+ Makan",
                        fixAction = CoachAction(ActionType.LOG_MEAL, "Catat Makan")
                    )
                )
            }
        }

        if (todayWaterMl < effectiveWaterGoal / 2) {
            gaps.add(
                GapItem(
                    id = "gap_water",
                    severity = if (coachGoal == CoachGoal.RECOVERY) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Air",
                    title = "Minum air baru $todayWaterMl / $effectiveWaterGoal ml",
                    detail = "Cukup minum membantu fokus, pemulihan otot, dan mencegah rasa lapar palsu. Ketuk untuk tambah 1 gelas (+250 ml).",
                    fixLabel = "+250 ml",
                    fixAction = CoachAction(ActionType.LOG_WATER, "+250 ml")
                )
            )
        }

        if (!hasWeighedToday && coachGoal != CoachGoal.RECOVERY) {
            val weightGapSeverity = when {
                coachGoal == CoachGoal.WEIGHT_LOSS && missingWeightLogs > 0 -> GapSeverity.MEDIUM
                missingWeightLogs > 0 -> GapSeverity.INFO
                else -> null
            }
            if (weightGapSeverity != null) {
                gaps.add(
                    GapItem(
                        id = "gap_weight_today",
                        severity = weightGapSeverity,
                        category = "Berat",
                        title = if (coachGoal == CoachGoal.WEIGHT_LOSS) "Belum timbang hari ini" else "Catat berat minggu ini ($weekWeightDaysCount/${profile.weeklyWeightLogsGoal})",
                        detail = if (coachGoal == CoachGoal.WEIGHT_LOSS) {
                            "Kurang $missingWeightLogs catatan lagi minggu ini. Timbang pagi membantu menghitung tren rata-rata 7 hari yang lebih akurat."
                        } else {
                            "Tidak wajib setiap hari—catat berkala saja untuk memastikan berat tubuh tetap stabil."
                        },
                        fixLabel = "Catat Berat",
                        fixAction = CoachAction(ActionType.LOG_WEIGHT, "Catat Berat")
                    )
                )
            }
        }

        if (trend.latest?.noise?.isNoise == true) {
            gaps.add(
                GapItem(
                    id = "gap_fluid_noise",
                    severity = GapSeverity.INFO,
                    category = "Tren",
                    title = "Fluktuasi berat sesaat (kemungkinan cairan)",
                    detail = "Kenaikan mendadak dalam 1 hari biasanya akibat garam, karbo, atau pencernaan—bukan lemak baru. Tidak perlu mengubah pola makan secara ekstrem.",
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
                    fixAction = makePresetAction("Mulai Mobilitas 10m", "preset-mobility-10", 1.0)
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
                    fixAction = makePresetAction("Mulai Mobilitas 10m", "preset-mobility-10", 1.0)
                )
            )
        }

        // Deteksi plateau 14 hari HANYA relevan untuk mode Turun Berat (pada mode Seimbang/Kekuatan/Santai, berat stabil justru normal/positif)
        if (plateau.isPlateau && coachGoal == CoachGoal.WEIGHT_LOSS) {
            val cardioBoostId = if (hasJumpRope) "preset-jump-rope" else "preset-quick-10"
            val cardioBoostLabel = if (hasJumpRope) "Mulai Jump Rope" else "Mulai Quick 10 Min"
            gaps.add(
                GapItem(
                    id = "gap_plateau",
                    severity = GapSeverity.MEDIUM,
                    category = "Tren",
                    title = "Tren berat mendatar 2 minggu terakhir",
                    detail = plateau.suggestion ?: plateau.message,
                    fixLabel = "Tambah Kardio",
                    fixAction = makePresetAction(cardioBoostLabel, cardioBoostId, 1.0)
                )
            )
        }

        if (hasMuscleImbalance && topWeakGroups.isNotEmpty() && coachGoal != CoachGoal.RECOVERY) {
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

        if (missingSessions > 0 && todaySkip == null && coachGoal != CoachGoal.RECOVERY) {
            gaps.add(
                GapItem(
                    id = "gap_sessions",
                    severity = if (missingSessions >= 2) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Sesi",
                    title = "Kurang $missingSessions sesi latihan minggu ini",
                    detail = "Baru $weekSessionsCount dari target ${profile.weeklySessionsGoal} sesi. Cukup 10 menit sudah dihitung 1 sesi.",
                    fixLabel = "Quick 10m",
                    fixAction = makePresetAction("Mulai Quick 10 Min", "preset-quick-10", 1.0)
                )
            )
        }

        if (missingDistKm >= 1.5 && workouts.isNotEmpty() && todaySkip == null &&
            coachGoal != CoachGoal.RECOVERY && coachGoal != CoachGoal.STRENGTH
        ) {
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
                primaryAction = makePresetAction("Opsional: Peregangan 7 Menit", "preset-mobility-10", 0.75)
                recExercises = pickMuscles(
                    targetMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.CORE),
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
                primaryAction = makePresetAction("Lihat & Mulai Quick 10 Min", "preset-quick-10", 0.75)
                recExercises = listOf(
                    ExerciseCatalog.findById("jumping-jacks"),
                    ExerciseCatalog.findById("bodyweight-squat"),
                    ExerciseCatalog.findById("cat-cow")
                ).filterNotNull().map {
                    ExercisePick(it.id, it.name, it.met, "Ramah pemula tanpa alat", MetEngine.calculateCalories(it.met, activeWeightKg, 600).kcal)
                }
                reasons.add("Belum ada catatan latihan atau berat badan tersimpan.")
                reasons.add("Sesi tanpa alat versi Ringkas dipilih agar tubuh beradaptasi nyaman tanpa pegal berlebihan.")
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
                primaryAction = makePresetAction("Lihat & Mulai Mobilitas 10m", "preset-mobility-10", 1.0)
                recExercises = pickMuscles(
                    targetMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.GLUTE, MuscleGroup.CORE),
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
                        primaryAction = makePresetAction("Lihat & Mulai Mobilitas 10m", "preset-mobility-10", 0.75)
                        recExercises = pickMuscles(listOf(MuscleGroup.PUNGGUNG, MuscleGroup.CORE), preferLowImpact = true, categoryFilter = ExerciseCategory.MOBILITAS)
                        tomorrowPreview = "Kalau hari ini terasa nyaman, besok kita bisa mulai kembali ke sesi Quick 10 Menit."
                    }
                    reason == SkipReason.TIRED -> {
                        headline = "Mulai pelan setelah istirahat"
                        summary = "Kemarin badanmu lelah. Coach siapkan versi Ringkas supaya kamu bisa membangun ritme lagi tanpa kehabisan energi."
                        primaryAction = makePresetAction("Lihat & Mulai Quick 10 Ringkas", "preset-quick-10", 0.75)
                        recExercises = pickMuscles(listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG, MuscleGroup.PAHA), preferLowImpact = true)
                        tomorrowPreview = "Jika energi sudah kembali normal, besok kita lanjut ke durasi Standar."
                    }
                    reason == SkipReason.PLANNED_REST -> {
                        val schedPreset = ExerciseCatalog.findPreset(scheduledPresetId)
                        val schedLabel = adaptedShort(schedPreset)
                        headline = "Tenaga baru setelah istirahat: $schedLabel"
                        summary = "Kemarin kamu mengambil hari istirahat terjadwal. Hari ini tubuhmu lebih segar untuk menjalani sesi sesuai jadwal!"
                        primaryAction = makePresetAction("Lihat & Mulai $schedLabel", schedPreset.id, 1.0)
                        recExercises = pickMuscles(topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) }, preferLowImpact = false)
                        tomorrowPreview = "Setelah sesi hari ini, besok Coach akan rotasi fokus ke kelompok otot yang belum terlatih."
                    }
                    else -> {
                        headline = if (recentSkipCount >= 2) "Ayo nyalakan ritme lagi — cukup 8 menit!" else "Lanjut lagi dengan sesi praktis!"
                        summary = if (recentSkipCount >= 2) {
                            "Beberapa hari terakhir jadwalmu padat ($recentSkipCount hari skip). Tidak perlu mengejar ketinggalan sekaligus—mulai versi Ringkas 8 menit saja hari ini!"
                        } else {
                            "Kemarin kamu berhalangan (${reason?.labelId ?: "skip"}). Coach pilihkan sesi indoor ringkas tanpa alat supaya mudah langsung dijalankan hari ini."
                        }
                        primaryAction = makePresetAction("Lihat & Mulai Quick 10 Ringkas", "preset-quick-10", 0.75)
                        recExercises = pickMuscles(topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) }, preferLowImpact = false)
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
                val presetName = adaptedShort(ExerciseCatalog.findPreset(bestQuickId))
                headline = "Sesi padat ≤10 menit: $presetName"
                summary = "Waktumu terbatas hari ini. Ambil versi Ringkas supaya konsistensi tetap jalan tanpa merasa terbebani."
                primaryAction = makePresetAction("Lihat & Mulai $presetName Ringkas", bestQuickId, quickScale)
                recExercises = pickMuscles(
                    targetMuscles = topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) },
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
                primaryAction = makePresetAction("Lihat & Mulai Mobilitas Ringan", "preset-mobility-10", 1.0)
                recExercises = pickMuscles(
                    targetMuscles = listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG, MuscleGroup.PAHA),
                    preferLowImpact = true
                )
                reasons.add("Beban 7 hari berada di zona Waspada (ACWR ${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—"}).")
                reasons.add("Menahan lonjakan beban membantu mencegah nyeri otot & kelelahan.")
                tomorrowPreview = "Jika hari ini tetap ringan, beban latihan akan stabil dan besok lebih aman untuk latihan utama."
                next7DaysTip = "Pertahankan volume stabil 3–4 hari sebelum kembali menaikkan durasi/intensitas."
            }

            // Prioritas 5: Plateau 14 hari terdeteksi (HANYA untuk mode Turun Berat)
            plateau.isPlateau && coachGoal == CoachGoal.WEIGHT_LOSS -> {
                mode = CoachMode.PLATEAU_BOOST
                val pickId = when {
                    legsFresh && hasJumpRope -> "preset-jump-rope"
                    legsFresh -> "preset-quick-10"
                    else -> "preset-core-trimer"
                }
                val pickPreset = ExerciseCatalog.findPreset(pickId)
                val pickLabel = adaptedShort(pickPreset)
                val pickScale = if (acwr.status == "low") 1.25 else 1.0
                headline = "Dorong progres: $pickLabel"
                summary = "Tren berat 2 minggu terakhir cenderung mendatar. Tambahkan 1 dorongan interval terukur hari ini untuk menggerakkan tren kembali."
                primaryAction = makePresetAction("Lihat & Mulai $pickLabel", pickId, pickScale)
                recExercises = pickMuscles(
                    targetMuscles = if (legsFresh) listOf(MuscleGroup.BETIS, MuscleGroup.PAHA, MuscleGroup.CORE) else listOf(MuscleGroup.CORE, MuscleGroup.DADA, MuscleGroup.PUNGGUNG),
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
                val eligiblePresets = ExerciseCatalog.presets.filter { p ->
                    p.id != "preset-mobility-10" &&
                        (p.id != "preset-dumbbell-full" || hasDumbbell) &&
                        (p.id != "preset-jump-rope" || hasJumpRope)
                }
                val bestPreset = eligiblePresets
                    .maxByOrNull { p ->
                        val baseScore = presetScoreForWeakMuscles(p, topWeakGroups.toSet())
                        val repeatPenalty = if (p.id == yesterdayPresetId) 2 else 0
                        val goalBonus = if (coachGoal == CoachGoal.STRENGTH && p.category == ExerciseCategory.KEKUATAN) 3 else 0
                        baseScore + goalBonus - repeatPenalty
                    } ?: ExerciseCatalog.findPreset("preset-rainy-day")
                val bestLabel = adaptedShort(bestPreset)
                val weakLabels = topWeakGroups.take(2).joinToString(" & ") { it.labelId }
                headline = "Seimbangkan otot: $bestLabel"
                summary = "Otot $weakLabels masih jarang dilatih dalam 7 hari terakhir. Sesi ini membantu progres tubuhmu lebih merata."
                primaryAction = makePresetAction("Lihat & Mulai $bestLabel", bestPreset.id, 1.0)
                recExercises = pickMuscles(topWeakGroups, preferLowImpact = false)
                reasons.add("Otot terendah 7 hari: ${topWeakGroups.joinToString(", ") { "${it.labelId} ${muscleLoad.regions[it]?.pct ?: 0}%" }}.")
                if (strongestMuscle != null) reasons.add("Otot paling sering dilatih: ${strongestMuscle.group.labelId} (${strongestMuscle.pct}%).")
                if (coachGoal == CoachGoal.STRENGTH) reasons.add("Diutamakan kategori kekuatan sesuai tujuan \"Kekuatan\".")
                if (!hasDumbbell) reasons.add("Dipilih sesi tanpa alat karena Dumbbell tidak diaktifkan (bisa ubah alat kapan saja).")
                tomorrowPreview = "Setelah melatih $weakLabels hari ini, besok otot tersebut istirahat dan kita fokus kardio atau bagian tubuh lain."
                next7DaysTip = "Latih bergantian tubuh atas–core dan kaki supaya progres kekuatan merata dan minim pegal."
            }

            // Prioritas 7: Target jarak kardio tertinggal dan kaki masih segar (khusus Turun Berat / Seimbang)
            ((missingDistKm >= 2.0 && weekDistanceKm / max(1.0, profile.weeklyDistanceGoalKm) < 0.45 && legsFresh) &&
                coachGoal != CoachGoal.STRENGTH && coachGoal != CoachGoal.RECOVERY) ||
                (coachGoal == CoachGoal.WEIGHT_LOSS && legsFresh && yesterdayPresetId != "preset-jump-rope") -> {
                mode = CoachMode.DISTANCE_GAP
                val useCardioCircuit = coachGoal == CoachGoal.WEIGHT_LOSS && missingDistKm < 2.0
                if (useCardioCircuit) {
                    val circuitId = if (hasJumpRope) "preset-jump-rope" else "preset-quick-10"
                    val circuitName = if (hasJumpRope) "Jump Rope" else "Quick 10 Min"
                    headline = "Fokus bakar kalori: $circuitName"
                    summary = if (hasJumpRope) {
                        "Kaki masih segar dan beban tubuh aman. Interval skipping efektif membakar kalori dalam waktu singkat."
                    } else {
                        "Kaki masih segar dan beban tubuh aman. Sirkuit kardio tanpa alat ini efektif membakar kalori dengan cepat."
                    }
                    primaryAction = makePresetAction("Lihat & Mulai $circuitName", circuitId, 1.0)
                    reasons.add("Tujuan utama: \"Turun Berat\" dengan beban kaki yang masih segar ($legsPct%).")
                    reasons.add(if (hasJumpRope) "Skipping efisien membakar kalori dalam durasi singkat." else "Dipilih sirkuit kardio tanpa alat karena tali skipping tidak diaktifkan.")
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
                    ExerciseCatalog.findById(if (hasJumpRope) "jump-rope" else "high-knees")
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
                val presetLabel = adaptedShort(preset)
                headline = "Bangun kebiasaan: $presetLabel"
                summary = "Aktivitas minggu ini masih santai. Yuk selesaikan satu sesi hari ini agar kebiasaan tetap terjaga."
                primaryAction = makePresetAction("Lihat & Mulai $presetLabel", preset.id, 1.0)
                recExercises = pickMuscles(
                    topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA, MuscleGroup.BAHU) },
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
                    ExerciseCatalog.presets.firstOrNull {
                        it.id != yesterdayPresetId &&
                            it.id != "preset-mobility-10" &&
                            (it.id != "preset-dumbbell-full" || hasDumbbell) &&
                            (it.id != "preset-jump-rope" || hasJumpRope)
                    } ?: schedPreset
                } else schedPreset
                val finalLabel = adaptedShort(finalPreset)
                headline = if (hasWorkedOutToday) {
                    "Kerja bagus hari ini! Fokus istirahat"
                } else {
                    "Lanjutkan jadwal: $finalLabel"
                }
                summary = if (hasWorkedOutToday) {
                    "Kamu sudah berlatih hari ini. Lengkapi catatan makan & minum air, lalu istirahat cukup malam ini."
                } else {
                    "Beban latihan & progresmu seimbang. Ikuti jadwal hari ini untuk menjaga momentum terbaik."
                }
                primaryAction = if (hasWorkedOutToday) {
                    makePresetAction("Opsional: Peregangan 7 Menit", "preset-mobility-10", 0.75)
                } else {
                    makePresetAction("Lihat & Mulai $finalLabel", finalPreset.id, 1.0)
                }
                recExercises = pickMuscles(
                    topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG) },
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

        val weightStepTitle = when (coachGoal) {
            CoachGoal.WEIGHT_LOSS -> "Timbang berat badan pagi"
            CoachGoal.BALANCED -> "Catat berat (pantau stabilitas)"
            CoachGoal.STRENGTH -> "Catat berat & pantau energi"
            CoachGoal.RECOVERY -> "Catat berat (opsional)"
        }
        val weightStepEmptySub = when (coachGoal) {
            CoachGoal.WEIGHT_LOSS -> "Cukup 10 detik untuk melihat tren rata-rata 7 hari"
            CoachGoal.BALANCED -> "Opsional harian — cukup 3–5×/minggu untuk pantau berat stabil"
            CoachGoal.STRENGTH -> "Membantu memastikan asupan energimu cukup untuk otot"
            CoachGoal.RECOVERY -> "Tidak wajib setiap hari saat sedang fokus pemulihan"
        }

        val checklist = listOf(
            ChecklistStep(
                number = 1,
                title = weightStepTitle,
                subtitle = if (todayWeightLog != null) {
                    "Tercatat ${UnitFormatter.formatWeight(todayWeightLog.weightKg, wUnit)} • Bisa diedit jika salah"
                } else {
                    weightStepEmptySub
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
                title = if (coachGoal == CoachGoal.STRENGTH) "Catat makan & target protein" else "Catat makan & kalori harian",
                subtitle = if (todayMealsCount > 0) {
                    val pTxt = if (todayProteinG > 0.0) " • ${todayProteinG.roundToInt()}/${proteinGoalG}g protein" else ""
                    "$todayIntakeKcal / $calorieTargetKcal kkal$pTxt ($todayMealsCount catatan)"
                } else {
                    if (coachGoal == CoachGoal.STRENGTH) {
                        "Acuan $calorieTargetKcal kkal • Protein ${proteinGoalG}g • Tempel atau ketik angka"
                    } else {
                        "Acuan $calorieTargetKcal kkal • Tempel ringkasan atau ketik angka saja"
                    }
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

        // Ringkasan Evaluasi 7 Hari (data faktual, realistis, tanpa angka buatan)
        val dailyIntakeTotals = weekIntakeLogs.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.kcal } }
        val intakeDaysLogged = dailyIntakeTotals.size
        val avgDailyIntakeKcal = if (intakeDaysLogged >= 2) {
            (dailyIntakeTotals.values.sum().toDouble() / intakeDaysLogged).roundToInt()
        } else null
        val trend7dText = if (weightLogs.size >= 2) {
            "${UnitFormatter.formatSignedWeight(trend.delta7dEmaKg, wUnit)} (7 hr)"
        } else {
            "Belum cukup data"
        }
        val weeklyTakeaway = when {
            weekSessionsCount == 0 && intakeDaysLogged == 0 ->
                "Belum ada cukup data 7 hari terakhir. Mulai dari 1 sesi singkat & catat makan hari ini supaya evaluasi mingguan mulai terbentuk."
            coachGoal == CoachGoal.WEIGHT_LOSS && avgDailyIntakeKcal != null && avgDailyIntakeKcal > calorieTargetKcal + 200 ->
                "Rata-rata asupan 7 hari ($avgDailyIntakeKcal kkal) masih +${avgDailyIntakeKcal - calorieTargetKcal} kkal di atas acuan defisit. Fokus rapikan porsi 1 jadwal makan minggu ini."
            coachGoal == CoachGoal.STRENGTH && muscleLoad.activeCount < 4 && weekSessionsCount > 0 ->
                "Baru ${muscleLoad.activeCount}/${muscleLoad.totalGroups} kelompok otot terlatih 7 hari ini. Tambahkan variasi tubuh atas/core atau kaki agar seimbang."
            weekSessionsCount >= profile.weeklySessionsGoal ->
                "Target ${profile.weeklySessionsGoal} sesi/minggu sudah tercapai ($weekSessionsCount sesi). Pertahankan ritme dan pastikan tidur & pemulihan cukup."
            else ->
                "Sudah $weekSessionsCount/${profile.weeklySessionsGoal} sesi minggu ini dengan ${muscleLoad.activeCount}/${muscleLoad.totalGroups} kelompok otot aktif. Lanjutkan bertahap sesuai kondisi badan."
        }
        val weeklyReview = WeeklyReviewSummary(
            sessionsDone = weekSessionsCount,
            sessionsGoal = profile.weeklySessionsGoal,
            weightDaysLogged = weekWeightDaysCount,
            avgDailyIntakeKcal = avgDailyIntakeKcal,
            intakeDaysLogged = intakeDaysLogged,
            targetCalorieKcal = calorieTargetKcal,
            activeMuscleGroups = muscleLoad.activeCount,
            totalMuscleGroups = muscleLoad.totalGroups,
            trend7dText = trend7dText,
            takeaway = weeklyTakeaway
        )

        val previewSteps = primaryAction.presetId?.let { pid ->
            val p = ExerciseCatalog.findPreset(pid)
            ExerciseCatalog.buildAdaptedSessionSteps(p, primaryAction.scale, hasDumbbell, hasJumpRope, hasTummyTrimmer)
        }.orEmpty()
        val previewExerciseNames = when {
            previewSteps.isNotEmpty() -> previewSteps.map { it.name }.distinct()
            primaryAction.type == ActionType.LOG_RUN -> listOf("Jogging / Jalan Cepat")
            else -> emptyList()
        }
        val equipmentKeys = previewSteps.mapNotNull { step ->
            ExerciseCatalog.findById(step.exerciseId)?.let { ExerciseCatalog.requiredEquipmentKey(it) }
        }.distinct()
        val equipmentNeededLabel = when {
            primaryAction.type == ActionType.LOG_RUN -> "Sepatu lari / Tanpa alat"
            equipmentKeys.isEmpty() -> "Tanpa alat"
            else -> "Alat: " + equipmentKeys.joinToString(", ") {
                when (it) {
                    "dumbbell" -> "Dumbbell"
                    "jump_rope" -> "Tali Skipping"
                    "tummy_trimmer" -> "Tummy Trimmer"
                    else -> it
                }
            }
        }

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
            todaySkip = todaySkip,
            previewExerciseNames = previewExerciseNames,
            equipmentNeededLabel = equipmentNeededLabel,
            loadStatusLabel = loadStatusLabel,
            goalStrategySummary = goalStrategySummary,
            weeklyReview = weeklyReview
        )
    }
}
