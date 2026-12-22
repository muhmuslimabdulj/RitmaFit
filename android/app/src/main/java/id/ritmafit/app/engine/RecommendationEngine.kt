package id.ritmafit.app.engine

import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.ExerciseCategory
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.ReadinessLevel
import id.ritmafit.app.model.RoutinePreset
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Asisten RitmaFit — Mesin Rekomendasi Cerdas 100% Lokal & Deterministik (Tanpa AI Cloud).
 *
 * Menganalisis secara lintas-sinyal:
 * - Status onboarding / data kosong
 * - Kondisi kesiapan harian ("Bugar" / "Agak Lelah" / "Singkat") & fokus tujuan pengguna
 * - Kelelahan / lonjakan beban (ACWR 7 vs 28 hari & hari latihan berturut-turut)
 * - Ketidakseimbangan beban otot 7 hari (otot terlantar vs otot terlalu tinggi)
 * - Deteksi plateau EMA 14 hari
 * - Kekurangan target mingguan (log berat, jumlah sesi, jarak km/mi)
 * - Fluktuasi cairan / retensi & kelengkapan estimasi asupan TDEE
 */
object RecommendationEngine {

    enum class CoachMode(val badgeId: String) {
        ONBOARDING("Mulai Langkah 1"),
        RECOVERY_DELOAD("Pemulihan / Deload"),
        QUICK_TIME("Mode Singkat"),
        CAUTION_LIGHT("Latihan Ringan"),
        PLATEAU_BOOST("Dorong Plateau"),
        MUSCLE_BALANCE("Seimbangkan Otot"),
        DISTANCE_GAP("Kejar Target Jarak"),
        BUILD_HABIT("Bangun Ritme"),
        ON_TRACK("Ritme Optimal")
    }

    enum class ActionType {
        START_PRESET,
        OPEN_EXERCISE,
        LOG_WEIGHT,
        LOG_RUN,
        FILTER_MUSCLE,
        OPEN_SETTINGS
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
        val action: CoachAction? = null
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
        val consecutiveActiveDays: Int,
        val readinessScore: Int // 0..100 estimasi sederhana deterministik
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
        readiness: ReadinessLevel = ReadinessLevel.READY
    ): DailyGuidePlan {
        val wUnit = profile.weightUnit
        val dUnit = profile.distanceUnit
        val activeWeightKg = MetEngine.getLatestWeightKg(weightLogs, profile.startWeightKg).weightKg
        val hasWeighedToday = weightLogs.any { it.dateKey == todayKey }
        val hasWorkedOutToday = workouts.any { it.dateKey == todayKey }
        val yesterdayKey = UnitFormatter.addDays(todayKey, -1)
        val yesterdayPresetId = workouts.firstOrNull { it.dateKey == yesterdayKey }?.presetId
        val consecutiveDays = countConsecutiveActiveDays(workouts, todayKey)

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

        // === 1. Bangun daftar KEKURANGAN (Gaps) ===
        val gaps = mutableListOf<GapItem>()

        if (!hasWeighedToday) {
            gaps.add(
                GapItem(
                    id = "gap_weight_today",
                    severity = if (missingWeightLogs > 0) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Berat",
                    title = "Belum catat berat hari ini",
                    detail = if (missingWeightLogs > 0) {
                        "Target 7 hari kurang $missingWeightLogs log lagi. Timbang pagi agar EMA-7 stabil."
                    } else {
                        "Target log mingguan tercapai, tapi catat pagi tetap menjaga kurva EMA rapi."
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
                    title = "Fluktuasi cairan terdeteksi",
                    detail = "Kenaikan sesaat biasanya karena garam/karbo/isi cerna. Jangan pangkas makan ekstrem — patok EMA-7.",
                    fixLabel = null
                )
            )
        }

        if (acwr.status == "high_risk" || consecutiveDays >= 5) {
            gaps.add(
                GapItem(
                    id = "gap_fatigue",
                    severity = GapSeverity.HIGH,
                    category = "Beban",
                    title = "Risiko kelelahan • Perlu deload",
                    detail = buildString {
                        if (acwr.ratio != null) append("ACWR ${String.format(java.util.Locale.US, "%.2f", acwr.ratio)} (>1.50). ")
                        if (consecutiveDays >= 5) append("Sudah latihan $consecutiveDays hari beruntun. ")
                        append("Utamakan istirahat atau mobilitas ringan hari ini.")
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
                    title = "Beban latihan naik cepat",
                    detail = "ACWR ${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—"}. Hindari lompatan intensitas tinggi hari ini.",
                    fixLabel = "Versi Ringkas",
                    fixAction = presetAction("Mulai Mobilitas 10m", "preset-mobility-10", 1.0, activeWeightKg)
                )
            )
        }

        if (plateau.isPlateau) {
            gaps.add(
                GapItem(
                    id = "gap_plateau",
                    severity = GapSeverity.MEDIUM,
                    category = "Plateau",
                    title = "Tren berat EMA-14 stagnan",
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
                    title = "Otot kurang terlatih 7 hari",
                    detail = "Masih rendah: $weakStr dibanding ${strongestMuscle?.group?.labelId} (${strongestMuscle?.pct ?: 0}%).",
                    fixLabel = "Lihat Gerakan",
                    fixAction = CoachAction(ActionType.FILTER_MUSCLE, "Lihat Gerakan", muscleGroup = topWeakGroups.first())
                )
            )
        }

        if (missingSessions > 0) {
            gaps.add(
                GapItem(
                    id = "gap_sessions",
                    severity = if (missingSessions >= 2) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Sesi",
                    title = "Kurang $missingSessions sesi latihan",
                    detail = "Baru $weekSessionsCount/${profile.weeklySessionsGoal} sesi dalam 7 hari terakhir.",
                    fixLabel = "Quick 10m",
                    fixAction = presetAction("Mulai Quick 10 Min", "preset-quick-10", 1.0, activeWeightKg)
                )
            )
        }

        if (missingDistKm >= 1.5 && workouts.isNotEmpty()) {
            val sugKm = missingDistKm.coerceAtMost(4.0)
            gaps.add(
                GapItem(
                    id = "gap_distance",
                    severity = if (weekDistanceKm / max(1.0, profile.weeklyDistanceGoalKm) < 0.4) GapSeverity.MEDIUM else GapSeverity.INFO,
                    category = "Kardio",
                    title = "Jarak kurang ${UnitFormatter.formatDistance(missingDistKm, dUnit, 1)}",
                    detail = "Baru ${UnitFormatter.formatDistance(weekDistanceKm, dUnit, 1)} dari target ${UnitFormatter.formatDistance(profile.weeklyDistanceGoalKm, dUnit, 0)}. Cukup ${UnitFormatter.formatDistance(sugKm, dUnit, 1)} ${if (legsFresh) "jogging" else "jalan santai"}.",
                    fixLabel = "Log Lari",
                    fixAction = CoachAction(ActionType.LOG_RUN, "Catat Lari", exerciseId = if (legsFresh) "jogging-lari" else "brisk-walk")
                )
            )
        }

        if (tdee.intakeSource == "baseline_assumed" && weightLogs.size >= 5) {
            gaps.add(
                GapItem(
                    id = "gap_intake",
                    severity = GapSeverity.INFO,
                    category = "Asupan",
                    title = "Estimasi asupan belum diisi",
                    detail = "TDEE adaptif masih memakai asumsi baseline ${tdee.baselineTdee} kkal. Isi estimasi asupan di Pengaturan agar lebih tajam.",
                    fixLabel = "Pengaturan",
                    fixAction = CoachAction(ActionType.OPEN_SETTINGS, "Pengaturan")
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
                    title = "Kondisi mingguan seimbang!",
                    detail = "Tidak ada lonjakan kelelahan atau kekurangan besar. Pertahankan konsistensi hari ini."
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

        when {
            // Prioritas 1: Onboarding total pemula / belum ada data
            weightLogs.isEmpty() && workouts.isEmpty() -> {
                mode = CoachMode.ONBOARDING
                headline = "Mulai pelan & konsisten hari ini"
                summary = "Belum ada catatan latihan atau berat badan. Cukup mulai dengan langkah kecil 10 menit supaya ritme terbentuk."
                primaryAction = presetAction("Mulai Quick 10 Min", "preset-quick-10", 0.75, activeWeightKg)
                recExercises = listOf(
                    ExerciseCatalog.findById("jumping-jacks"),
                    ExerciseCatalog.findById("bodyweight-squat"),
                    ExerciseCatalog.findById("cat-cow")
                ).filterNotNull().map {
                    ExercisePick(it.id, it.name, it.met, "Ramah pemula tanpa alat", MetEngine.calculateCalories(it.met, activeWeightKg, 600).kcal)
                }
                reasons.add("Belum ada log berat maupun sesi latihan tersimpan.")
                reasons.add("Skala Ringkas dipilih agar risiko pegal berlebih tetap rendah.")
                next7DaysTip = "Target minggu pertama: catat berat 4–5 kali pagi hari dan selesaikan 3 sesi singkat (10 menit cukup!)."
            }

            // Prioritas 2: Kelelahan berat / ACWR tinggi / kondisi "Agak Lelah" / fokus Santai
            acwr.status == "high_risk" || consecutiveDays >= 5 || readiness == ReadinessLevel.TIRED || coachGoal == CoachGoal.RECOVERY -> {
                mode = CoachMode.RECOVERY_DELOAD
                headline = if (readiness == ReadinessLevel.TIRED) {
                    "Turunkan tempo: pilih pemulihan aktif"
                } else {
                    "Waktunya deload & jaga sendi hari ini"
                }
                summary = "Rekomendasi terbaik hari ini adalah Mobilitas 10 Menit agar otot pulih tanpa memutus kebiasaan gerak harian."
                primaryAction = presetAction("Mulai Mobilitas 10 Menit", "preset-mobility-10", 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = listOf(MuscleGroup.PUNGGUNG, MuscleGroup.GLUTE, MuscleGroup.CORE),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = true,
                    categoryFilter = ExerciseCategory.MOBILITAS
                ) + listOfNotNull(ExerciseCatalog.findById("glute-bridge")).map {
                    ExercisePick(it.id, it.name, it.met, "Aktivasi ringan ramah sendi", MetEngine.calculateCalories(it.met, activeWeightKg, 600).kcal)
                }
                if (acwr.ratio != null) reasons.add("ACWR saat ini ${String.format(java.util.Locale.US, "%.2f", acwr.ratio)} (${acwr.label}).")
                if (consecutiveDays >= 5) reasons.add("Kamu sudah aktif $consecutiveDays hari beruntun tanpa hari ringan.")
                if (readiness == ReadinessLevel.TIRED) reasons.add("Kondisi harian diset ke \"Agak Lelah\".")
                if (coachGoal == CoachGoal.RECOVERY) reasons.add("Target latihan diset ke \"Santai\".")
                next7DaysTip = "Selipkan 1–2 hari pemulihan/mobilitas setiap minggu supaya performa minggu depan naik dan bebas cedera."
            }

            // Prioritas 3: Mode waktu singkat
            readiness == ReadinessLevel.SHORT_TIME -> {
                mode = CoachMode.QUICK_TIME
                val bestQuickId = if (topWeakGroups.any { it == MuscleGroup.CORE }) "preset-core-trimer" else "preset-quick-10"
                val quickScale = if (bestQuickId == "preset-core-trimer") 0.75 else 0.75
                val presetName = ExerciseCatalog.findPreset(bestQuickId).shortName
                headline = "Sesi padat ≤10 menit: $presetName"
                summary = "Waktumu terbatas hari ini. Ambil versi Ringkas supaya konsistensi tetap jalan tanpa melewatkan latihan."
                primaryAction = presetAction("Mulai $presetName Ringkas", bestQuickId, quickScale, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA) },
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = acwr.status == "caution"
                )
                reasons.add("Kondisi harian diset ke \"Singkat\".")
                reasons.add("Preset Ringkas dirancang ≤10 menit dengan efisiensi MET optimal.")
                next7DaysTip = "Sesi 8–10 menit yang konsisten jauh lebih efektif menjaga tren dibanding menunggu jadwal kosong 1 jam."
            }

            // Prioritas 4: ACWR Waspada (1.3–1.5)
            acwr.status == "caution" -> {
                mode = CoachMode.CAUTION_LIGHT
                headline = "Jaga intensitas tetap moderat"
                summary = "Beban minggu ini sedang naik cepat. Pilih versi Ringkas mobilitas atau jalan cepat agar tubuh tetap adaptif."
                primaryAction = presetAction("Mulai Mobilitas Ringan", "preset-mobility-10", 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG, MuscleGroup.PAHA),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = true
                )
                reasons.add("ACWR ${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—"} berada di zona Waspada (1.3–1.5).")
                reasons.add("Menahan lonjakan beban membantu mencegah nyeri otot & kelelahan.")
                next7DaysTip = "Pertahankan volume stabil 3–4 hari sebelum kembali menaikkan durasi/intensitas."
            }

            // Prioritas 5: Plateau 14 hari terdeteksi (aman menaikkan stimulus)
            plateau.isPlateau && coachGoal != CoachGoal.STRENGTH -> {
                mode = CoachMode.PLATEAU_BOOST
                val pickId = if (legsFresh) "preset-jump-rope" else "preset-core-trimer"
                val pickPreset = ExerciseCatalog.findPreset(pickId)
                val pickScale = if (acwr.status == "low") 1.25 else 1.0
                headline = "Dorong plateau: ${pickPreset.shortName}"
                summary = "Tren EMA-14 relatif stagnan. Tambahkan 1 dorongan interval terukur hari ini untuk menggerakkan tren kembali."
                primaryAction = presetAction("Mulai ${pickPreset.shortName}", pickId, pickScale, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    targetMuscles = if (legsFresh) listOf(MuscleGroup.BETIS, MuscleGroup.PAHA, MuscleGroup.CORE) else listOf(MuscleGroup.CORE, MuscleGroup.DADA, MuscleGroup.PUNGGUNG),
                    activeWeightKg = activeWeightKg,
                    preferLowImpact = false
                )
                reasons.add("EMA-14 stagnan (${String.format(java.util.Locale.US, "%.2f", plateau.ema14ChangeKg)} kg dalam ${plateau.spanDays} hr).")
                reasons.add("ACWR aman (${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "baseline"}), siap menerima tambahan stimulus.")
                next7DaysTip = "Tambah +5–10 mnt kardio ringan atau +1 sesi kekuatan minggu ini, lalu evaluasi ulang EMA 14 hari ke depan."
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
                summary = "Otot $weakLabels masih tertinggal dalam 7 hari terakhir. Sesi ini menutup celah beban ototmu secara merata."
                primaryAction = presetAction("Mulai ${bestPreset.shortName}", bestPreset.id, 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(topWeakGroups, activeWeightKg, preferLowImpact = false)
                reasons.add("Otot terendah 7 hari: ${topWeakGroups.joinToString(", ") { "${it.labelId} ${muscleLoad.regions[it]?.pct ?: 0}%" }}.")
                if (strongestMuscle != null) reasons.add("Otot tertinggi: ${strongestMuscle.group.labelId} (${strongestMuscle.pct}%).")
                if (coachGoal == CoachGoal.STRENGTH) reasons.add("Diutamakan kategori kekuatan sesuai fokus \"Kekuatan\".")
                next7DaysTip = "Latih bergantian tubuh atas–core dan kaki supaya progres kekuatan merata dan minim risiko cedera."
            }

            // Prioritas 7: Target jarak kardio tertinggal dan kaki masih segar (atau fokus Turun Berat)
            (missingDistKm >= 2.0 && weekDistanceKm / max(1.0, profile.weeklyDistanceGoalKm) < 0.45 && legsFresh) ||
                (coachGoal == CoachGoal.WEIGHT_LOSS && legsFresh && yesterdayPresetId != "preset-jump-rope") -> {
                mode = CoachMode.DISTANCE_GAP
                val useSkip = coachGoal == CoachGoal.WEIGHT_LOSS && missingDistKm < 2.0
                if (useSkip) {
                    headline = "Fokus bakar kalori: Jump Rope"
                    summary = "Kaki masih segar dan ACWR aman. Interval skipping adalah opsi kardio MET tertinggi untuk bantu defisit energi."
                    primaryAction = presetAction("Mulai Jump Rope", "preset-jump-rope", 1.0, activeWeightKg)
                    reasons.add("Target latihan: \"Turun Berat\" dengan kaki segar (${legsPct}% beban).")
                    reasons.add("Skipping MET 10.0 efisien membakar kalori dalam waktu singkat.")
                } else {
                    val recKm = missingDistKm.coerceIn(1.5, 4.0)
                    val estSec = (recKm * 430).roundToInt() // ~7:10/km jogging santai
                    val estRunKcal = MetEngine.estimateRunCalories(recKm, estSec, activeWeightKg).kcal
                    headline = "Kejar jarak: ${UnitFormatter.formatDistance(recKm, dUnit, 1)} jogging / brisk walk"
                    summary = "Target jarak mingguanmu baru ${UnitFormatter.formatDistance(weekDistanceKm, dUnit, 1)}/${UnitFormatter.formatDistance(profile.weeklyDistanceGoalKm, dUnit, 0)} dan kaki cukup segar untuk sesi luar/treadmill."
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
                next7DaysTip = "Kombinasikan 2 sesi lari/jalan cepat dengan 2 sesi kekuatan inti agar kebugaran jantung & massa otot sama-sama terjaga."
            }

            // Prioritas 8: Volume masih rendah / bangun kebiasaan
            acwr.status == "low" || missingSessions >= 2 -> {
                mode = CoachMode.BUILD_HABIT
                val preset = ExerciseCatalog.findPreset(scheduledPresetId)
                headline = "Bangun ritme: ${preset.shortName}"
                summary = "Volume latihan 7 hari ini masih ringan. Mulai sesi standar hari ini agar kebiasaan tetap konsisten."
                primaryAction = presetAction("Mulai ${preset.shortName}", preset.id, 1.0, activeWeightKg)
                recExercises = pickExercisesForMuscles(
                    topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PAHA, MuscleGroup.BAHU) },
                    activeWeightKg,
                    preferLowImpact = false
                )
                if (missingSessions > 0) reasons.add("Masih kurang $missingSessions sesi dari target mingguan (${profile.weeklySessionsGoal}).")
                if (acwr.status == "low") reasons.add("ACWR ${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "—"} menunjukkan ruang aman menaikkan aktivitas.")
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
                    "Kerja bagus hari ini! Fokus pemulihan"
                } else {
                    "Lanjutkan jadwal: ${finalPreset.shortName}"
                }
                summary = if (hasWorkedOutToday) {
                    "Kamu sudah berlatih hari ini. Jika masih ingin bergerak ringan, cukup peregangan mobilitas atau jalan santai."
                } else {
                    "Beban latihan & progresmu seimbang. Ikuti jadwal hari ini untuk menjaga momentum terbaik."
                }
                primaryAction = if (hasWorkedOutToday) {
                    presetAction("Peregangan 10 Menit", "preset-mobility-10", 0.75, activeWeightKg)
                } else {
                    presetAction("Mulai ${finalPreset.shortName}", finalPreset.id, 1.0, activeWeightKg)
                }
                recExercises = pickExercisesForMuscles(
                    topWeakGroups.ifEmpty { listOf(MuscleGroup.CORE, MuscleGroup.PUNGGUNG) },
                    activeWeightKg,
                    preferLowImpact = hasWorkedOutToday
                )
                reasons.add("ACWR seimbang (${acwr.ratio?.let { String.format(java.util.Locale.US, "%.2f", it) } ?: "optimal"}) dan tidak ada plateau aktif.")
                reasons.add("Dipilih mengikuti jadwal ${UnitFormatter.DAY_NAMES_ID.getOrElse(todayIdx) { "hari ini" }}.")
                next7DaysTip = "Ritmemu sangat baik! Pertahankan jadwal rutin dan timbang konsisten di jam yang sama setiap pagi."
            }
        }

        // === 3. Checklist 3 Langkah Hari Ini (Auto-tick dari data asli!) ===
        val checklist = listOf(
            ChecklistStep(
                number = 1,
                title = "Catat berat badan pagi",
                subtitle = if (hasWeighedToday) "Sudah tercatat hari ini (${UnitFormatter.formatWeight(trend.latestRawKg, wUnit)})" else "Supaya tren EMA-7 akurat",
                done = hasWeighedToday,
                action = if (!hasWeighedToday) CoachAction(ActionType.LOG_WEIGHT, "Catat") else null
            ),
            ChecklistStep(
                number = 2,
                title = if (mode == CoachMode.RECOVERY_DELOAD) "Pemulihan / mobilitas ringan" else "Selesaikan sesi utama hari ini",
                subtitle = if (hasWorkedOutToday) "Sesi hari ini sudah tersimpan ✓" else primaryAction.buttonLabel,
                done = hasWorkedOutToday,
                action = if (!hasWorkedOutToday) primaryAction else null
            ),
            ChecklistStep(
                number = 3,
                title = when {
                    trend.latest?.noise?.isNoise == true -> "Pantau hidrasi (abaikan lonjakan sesaat)"
                    tdee.intakeSource == "baseline_assumed" -> "Isi estimasi asupan harian (opsional)"
                    else -> "Tinjau ringkasan & istirahat cukup"
                },
                subtitle = when {
                    trend.latest?.noise?.isNoise == true -> "Tren EMA lebih jujur dari angka tunggal"
                    tdee.intakeSource == "baseline_assumed" -> "Bantu TDEE adaptif makin akurat"
                    else -> "Target tidur 7–8 jam untuk pemulihan optimal"
                },
                done = hasWeighedToday && hasWorkedOutToday && tdee.intakeSource != "baseline_assumed",
                action = if (tdee.intakeSource == "baseline_assumed") CoachAction(ActionType.OPEN_SETTINGS, "Atur") else null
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
            consecutiveActiveDays = consecutiveDays,
            readinessScore = readinessScore
        )
    }
}
