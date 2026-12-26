package id.ritmafit.app.engine

import id.ritmafit.app.model.ActivityLevel
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.Sex
import id.ritmafit.app.model.WorkoutSession
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mesin Estimasi TDEE Adaptif Transparan (100% lokal & deterministik).
 * Memakai BMR Mifflin-St Jeor dan aproksimasi energi ~7700 kkal/kg terhadap delta EMA.
 */
object TdeeAdaptiveEngine {
    const val KCAL_PER_KG_APPROX = 7700.0

    data class TdeeResult(
        val enabled: Boolean,
        val adaptiveTdee: Int,
        val baselineTdee: Int,
        val rawEstimatedTdee: Int,
        val confidence: String, // "off" | "low" | "medium" | "high"
        val confidenceLabel: String,
        val sampleDays: Int,
        val intakeSource: String,
        val avgIntakeKcal: Int?,
        val avgExerciseKcal: Int,
        val energyBalancePerDay: Int,
        val emaDeltaKg: Double,
        val formulaText: String
    )

    fun calculateBmrMifflin(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        sex: Sex
    ): Int {
        val base = 10.0 * weightKg + 6.25 * heightCm - 5.0 * age
        val adj = when (sex) {
            Sex.MALE -> base + 5.0
            Sex.FEMALE -> base - 161.0
        }
        return adj.roundToInt()
    }

    fun calculateBaselineTdee(
        weightKg: Double,
        heightCm: Double,
        age: Int,
        sex: Sex,
        activityLevel: ActivityLevel = ActivityLevel.LIGHT
    ): Int {
        val bmr = calculateBmrMifflin(weightKg, heightCm, age, sex)
        return (bmr * activityLevel.multiplier).roundToInt().coerceIn(1200, 4500)
    }

    fun calculate(
        profile: Profile,
        trendPoints: List<WeightTrendEngine.TrendPoint>,
        workouts: List<WorkoutSession>,
        intakeLogs: List<IntakeLog>,
        enabled: Boolean = true,
        windowDays: Int = 21
    ): TdeeResult {
        val baseline = if (profile.baselineTdee > 800) {
            profile.baselineTdee
        } else {
            calculateBaselineTdee(
                profile.startWeightKg,
                profile.heightCm,
                profile.age,
                profile.sex,
                profile.activityLevel
            )
        }

        if (!enabled) {
            return TdeeResult(
                enabled = false,
                adaptiveTdee = baseline,
                baselineTdee = baseline,
                rawEstimatedTdee = baseline,
                confidence = "off",
                confidenceLabel = "Nonaktif",
                sampleDays = 0,
                intakeSource = "disabled",
                avgIntakeKcal = null,
                avgExerciseKcal = 0,
                energyBalancePerDay = 0,
                emaDeltaKg = 0.0,
                formulaText = "Mode adaptif dimatikan — menggunakan Baseline TDEE profil."
            )
        }

        if (trendPoints.size < 5) {
            return TdeeResult(
                enabled = true,
                adaptiveTdee = baseline,
                baselineTdee = baseline,
                rawEstimatedTdee = baseline,
                confidence = "low",
                confidenceLabel = "Data minim (<5 hr)",
                sampleDays = trendPoints.size,
                intakeSource = "baseline",
                avgIntakeKcal = profile.estimatedDailyIntakeKcal,
                avgExerciseKcal = 0,
                energyBalancePerDay = 0,
                emaDeltaKg = 0.0,
                formulaText = "Menunggu minimal 5 hari log berat. Memakai baseline $baseline kkal."
            )
        }

        val latest = trendPoints.last()
        var start = trendPoints.first()
        for (i in trendPoints.lastIndex downTo 0) {
            if (UnitFormatter.daysBetween(trendPoints[i].dateKey, latest.dateKey) >= windowDays - 1) {
                start = trendPoints[i]
                break
            }
        }

        val spanDays = max(1, UnitFormatter.daysBetween(start.dateKey, latest.dateKey))
        val emaDeltaKg = latest.ema7 - start.ema7
        val energyBalancePerDay = (emaDeltaKg * KCAL_PER_KG_APPROX) / spanDays

        val totalExercise = workouts.filter {
            val g = UnitFormatter.daysBetween(it.dateKey, latest.dateKey)
            g in 0..spanDays
        }.sumOf { it.kcal }
        val avgExercise = (totalExercise.toDouble() / spanDays).roundToInt()

        val windowIntakeByDay = intakeLogs.filter {
            val g = UnitFormatter.daysBetween(it.dateKey, latest.dateKey)
            g in 0..spanDays && it.kcal > 0
        }.groupBy { it.dateKey }.mapValues { (_, list) -> list.sumOf { it.kcal } }

        val (avgIntake, intakeSource) = when {
            windowIntakeByDay.size >= 3 -> (windowIntakeByDay.values.sum().toDouble() / windowIntakeByDay.size).roundToInt() to "intake_logs"
            profile.estimatedDailyIntakeKcal != null && profile.estimatedDailyIntakeKcal > 800 -> profile.estimatedDailyIntakeKcal to "profile_estimate"
            else -> baseline to "baseline_assumed"
        }

        val rawEstimated = (avgIntake - energyBalancePerDay).roundToInt()
        val clamped = rawEstimated.coerceIn(baseline - 650, baseline + 650)

        val (weight, confidence, confLabel) = when {
            spanDays >= 20 && trendPoints.size >= 14 -> {
                if (intakeSource == "intake_logs") Triple(0.75, "high", "Tinggi")
                else Triple(0.45, "medium", "Sedang (est. asupan)")
            }
            spanDays >= 11 && trendPoints.size >= 8 -> {
                Triple(if (intakeSource == "intake_logs") 0.55 else 0.35, "medium", "Sedang")
            }
            else -> Triple(0.22, "low", "Rendah (sampel pendek)")
        }

        val adaptive = (baseline * (1.0 - weight) + clamped * weight).roundToInt()
        val sign = if (emaDeltaKg >= 0) "+" else ""
        val formulaText =
            "($avgIntake − (($sign${String.format(java.util.Locale.US, "%.2f", emaDeltaKg)} kg × 7700) / $spanDays hr)) " +
                "= $rawEstimated → bobot ${(weight * 100).roundToInt()}% = $adaptive kkal"

        return TdeeResult(
            enabled = true,
            adaptiveTdee = adaptive,
            baselineTdee = baseline,
            rawEstimatedTdee = rawEstimated,
            confidence = confidence,
            confidenceLabel = confLabel,
            sampleDays = spanDays,
            intakeSource = intakeSource,
            avgIntakeKcal = avgIntake,
            avgExerciseKcal = avgExercise,
            energyBalancePerDay = energyBalancePerDay.roundToInt(),
            emaDeltaKg = ((emaDeltaKg * 1000.0).roundToInt() / 1000.0),
            formulaText = formulaText
        )
    }
}
