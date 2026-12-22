package id.ritmafit.app.engine

import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.WorkoutSession
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mesin gabungan:
 * 1. ACWR ringan (7 hari vs rata-rata mingguan 28 hari) untuk pengingat deload / istirahat.
 * 2. Deteksi plateau EMA 14 hari + saran terukur.
 * 3. Perhitungan Peta Beban Otot 7 Hari lintas 8 kelompok otot.
 */
object LoadAndPlateauEngine {

    data class AcwrResult(
        val ratio: Double?,
        val status: String, // "building" | "low" | "optimal" | "caution" | "high_risk"
        val label: String,
        val advice: String,
        val acuteLoad7d: Int,
        val chronicWeeklyAvg: Int,
        val sessions7d: Int,
        val sessions28d: Int,
        val formula: String
    )

    data class PlateauResult(
        val isPlateau: Boolean,
        val status: String, // "insufficient_data" | "near_target" | "building" | "plateau" | "progressing"
        val message: String,
        val suggestion: String?,
        val ema14ChangeKg: Double,
        val spanDays: Int
    )

    data class MuscleLoadItem(
        val group: MuscleGroup,
        val pct: Int,
        val level: String, // "istirahat" | "ringan" | "sedang" | "tinggi"
        val minutes: Int,
        val sessions: Int
    )

    data class MuscleLoadSummary(
        val regions: Map<MuscleGroup, MuscleLoadItem>,
        val activeCount: Int,
        val totalGroups: Int,
        val balanceScore: Int
    )

    fun sessionLoad(workout: WorkoutSession): Double {
        val durationMin = max(0.0, workout.durationSec / 60.0)
        if (durationMin <= 0.0) return 0.0
        val rpe = workout.rpe?.takeIf { it in 1..10 }
            ?: (workout.avgMet * 0.72).roundToInt().coerceIn(2, 9)
        return durationMin * rpe
    }

    fun calculateAcwr(
        workouts: List<WorkoutSession>,
        referenceDateKey: String = UnitFormatter.todayDateKey()
    ): AcwrResult {
        var acute7 = 0.0
        var chronic28 = 0.0
        var s7 = 0
        var s28 = 0
        var oldestGap = 0

        for (w in workouts) {
            val gap = UnitFormatter.daysBetween(w.dateKey, referenceDateKey)
            if (gap !in 0..27) continue
            val load = sessionLoad(w)
            chronic28 += load
            s28 += 1
            if (gap > oldestGap) oldestGap = gap
            if (gap <= 6) {
                acute7 += load
                s7 += 1
            }
        }

        val chronicWeeklyAvg = chronic28 / 4.0
        if (chronicWeeklyAvg < 20.0 || s28 < 4 || oldestGap < 13) {
            return AcwrResult(
                ratio = null,
                status = "building",
                label = "Membangun Baseline",
                advice = "Catat sesi rutin selama 2–4 minggu agar rasio beban ACWR akurat.",
                acuteLoad7d = acute7.roundToInt(),
                chronicWeeklyAvg = chronicWeeklyAvg.roundToInt(),
                sessions7d = s7,
                sessions28d = s28,
                formula = "Beban = durasi_mnt × RPE • Rasio = 7 hr ÷ rata-rata 28 hr"
            )
        }

        val ratio = ((acute7 / chronicWeeklyAvg) * 100.0).roundToInt() / 100.0
        val (status, label, advice) = when {
            ratio < 0.8 -> Triple(
                "low",
                "Ringan / Pemulihan",
                "Volume minggu ini lebih rendah dari biasanya. Cocok untuk pemulihan aktif."
            )
            ratio > 1.5 -> Triple(
                "high_risk",
                "Lonjakan Tinggi • Deload",
                "Beban melonjak >50% dari rata-rata 28 hari. Pertimbangkan istirahat atau sesi mobilitas ringan."
            )
            ratio > 1.3 -> Triple(
                "caution",
                "Waspada Tinggi",
                "Intensitas meningkat cepat. Pastikan tidur & hidrasi cukup sebelum menambah durasi."
            )
            else -> Triple(
                "optimal",
                "Zona Optimal",
                "Beban latihan mingguan seimbang dengan kebiasaan 4 minggu terakhir."
            )
        }

        return AcwrResult(
            ratio = ratio,
            status = status,
            label = label,
            advice = advice,
            acuteLoad7d = acute7.roundToInt(),
            chronicWeeklyAvg = chronicWeeklyAvg.roundToInt(),
            sessions7d = s7,
            sessions28d = s28,
            formula = "${acute7.roundToInt()} ÷ ${chronicWeeklyAvg.roundToInt()} = ${String.format(java.util.Locale.US, "%.2f", ratio)}"
        )
    }

    fun detectPlateau(
        points: List<WeightTrendEngine.TrendPoint>,
        shortGoalKg: Double?,
        longGoalKg: Double?
    ): PlateauResult {
        if (points.size < 7) {
            return PlateauResult(
                isPlateau = false,
                status = "insufficient_data",
                message = "Butuh minimal 7 hari data berat untuk menilai tren plateau.",
                suggestion = null,
                ema14ChangeKg = 0.0,
                spanDays = points.size
            )
        }
        val latest = points.last()
        var base = points.first()
        for (i in points.lastIndex downTo 0) {
            if (UnitFormatter.daysBetween(points[i].dateKey, latest.dateKey) >= 13) {
                base = points[i]
                break
            }
        }
        val span = max(1, UnitFormatter.daysBetween(base.dateKey, latest.dateKey))
        val ema14Delta = latest.ema14 - base.ema14
        val target = shortGoalKg ?: longGoalKg ?: latest.ema7
        val gapToTarget = target - latest.ema7

        if (abs(gapToTarget) <= 0.4) {
            return PlateauResult(
                isPlateau = false,
                status = "near_target",
                message = "Berat EMA sudah dekat zona target. Pertahankan konsistensi latihan.",
                suggestion = null,
                ema14ChangeKg = ((ema14Delta * 1000.0).roundToInt() / 1000.0),
                spanDays = span
            )
        }

        if (span < 10) {
            return PlateauResult(
                isPlateau = false,
                status = "building",
                message = "Rentang tren $span hari. Lanjutkan log hingga ≥14 hari untuk deteksi plateau stabil.",
                suggestion = null,
                ema14ChangeKg = ((ema14Delta * 1000.0).roundToInt() / 1000.0),
                spanDays = span
            )
        }

        val losingGoal = gapToTarget < -0.4
        val stalled = (losingGoal && ema14Delta >= -0.22) || (!losingGoal && ema14Delta <= 0.22)
        val roundedDelta = (ema14Delta * 1000.0).roundToInt() / 1000.0

        return if (stalled) {
            val sign = if (ema14Delta >= 0) "+" else ""
            PlateauResult(
                isPlateau = true,
                status = "plateau",
                message = "Tren EMA 14 hari relatif stagnan ($sign${String.format(java.util.Locale.US, "%.2f", ema14Delta)} kg dalam $span hr).",
                suggestion = if (losingGoal) {
                    "Pertimbangkan +5–10 menit kardio ringan per sesi atau +1 sesi kekuatan minggu ini."
                } else {
                    "Pertimbangkan +1 sesi kekuatan bertahap & periksa kecukupan asupan harian."
                },
                ema14ChangeKg = roundedDelta,
                spanDays = span
            )
        } else {
            val weeklyRate = (ema14Delta / span) * 7.0
            val sign = if (weeklyRate >= 0) "+" else ""
            PlateauResult(
                isPlateau = false,
                status = "progressing",
                message = "Tren bergerak searah target ($sign${String.format(java.util.Locale.US, "%.2f", weeklyRate)} kg/minggu berbasis EMA-14).",
                suggestion = null,
                ema14ChangeKg = roundedDelta,
                spanDays = span
            )
        }
    }

    fun calculateMuscleLoad7d(
        workouts: List<WorkoutSession>,
        catalog: List<ExerciseDef>,
        referenceDateKey: String = UnitFormatter.todayDateKey()
    ): MuscleLoadSummary {
        val byId = catalog.associateBy { it.id }
        val raw = MuscleGroup.entries.associateWith { 0.0 }.toMutableMap()
        val mins = MuscleGroup.entries.associateWith { 0.0 }.toMutableMap()
        val sess = MuscleGroup.entries.associateWith { 0 }.toMutableMap()

        for (w in workouts) {
            val gap = UnitFormatter.daysBetween(w.dateKey, referenceDateKey)
            if (gap !in 0..6) continue
            val touched = mutableSetOf<MuscleGroup>()

            if (w.exercises.isEmpty() && (w.type == "run" || w.category == "kardio")) {
                val durMin = max(0.0, w.durationSec / 60.0)
                val fallbackWeights = listOf(
                    MuscleGroup.PAHA to 0.9,
                    MuscleGroup.BETIS to 1.0,
                    MuscleGroup.GLUTE to 0.65,
                    MuscleGroup.CORE to 0.3
                )
                for ((mg, wt) in fallbackWeights) {
                    raw[mg] = (raw[mg] ?: 0.0) + durMin * wt
                    mins[mg] = (mins[mg] ?: 0.0) + durMin * wt
                    touched.add(mg)
                }
            } else {
                val segments = if (w.exercises.isNotEmpty()) {
                    w.exercises.map { it.exerciseId to it.durationSec }
                } else if (w.exerciseId != null) {
                    listOf(w.exerciseId to w.durationSec)
                } else emptyList()

                for ((exId, durSec) in segments) {
                    val ex = byId[exId] ?: continue
                    val durMin = max(0.5, durSec / 60.0)
                    for (pm in ex.primaryMuscles) {
                        raw[pm] = (raw[pm] ?: 0.0) + durMin
                        mins[pm] = (mins[pm] ?: 0.0) + durMin
                        touched.add(pm)
                    }
                    for (sm in ex.secondaryMuscles) {
                        raw[sm] = (raw[sm] ?: 0.0) + durMin * 0.45
                        mins[sm] = (mins[sm] ?: 0.0) + durMin * 0.45
                        touched.add(sm)
                    }
                }
            }

            for (mg in touched) {
                sess[mg] = (sess[mg] ?: 0) + 1
            }
        }

        val maxScore = max(15.0, raw.values.maxOrNull() ?: 15.0)
        var active = 0
        val regions = MuscleGroup.entries.associateWith { mg ->
            val score = raw[mg] ?: 0.0
            val pct = if (score <= 0.0) 0 else min(100, ((score / maxScore) * 100.0).roundToInt())
            if (pct > 0) active += 1
            val lvl = when {
                pct >= 70 -> "tinggi"
                pct >= 35 -> "sedang"
                pct > 0 -> "ringan"
                else -> "istirahat"
            }
            MuscleLoadItem(
                group = mg,
                pct = pct,
                level = lvl,
                minutes = (mins[mg] ?: 0.0).roundToInt(),
                sessions = sess[mg] ?: 0
            )
        }

        val balance = ((active.toDouble() / MuscleGroup.entries.size) * 100.0).roundToInt()
        return MuscleLoadSummary(regions, active, MuscleGroup.entries.size, balance)
    }
}
