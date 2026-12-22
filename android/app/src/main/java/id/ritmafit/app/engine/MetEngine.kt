package id.ritmafit.app.engine

import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSegment
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Mesin Kalkulasi Kalori Olahraga Deterministik (MET Engine).
 * Rumus standar: kkal = MET * beratAktifKg * (durasiDetik / 3600.0)
 * Selalu mengambil berat badan terbaru dari log pengguna, dengan dukungan override manual HR.
 */
object MetEngine {
    const val FORMULA_LABEL = "kkal = MET × berat_aktif_kg × (durasi_detik / 3600)"

    data class ActiveWeightResult(
        val weightKg: Double,
        val source: String, // "log" | "profile"
        val dateKey: String?
    )

    data class MetResult(
        val kcal: Int,
        val kcalExact: Double,
        val metKcalExact: Double,
        val metUsed: Double,
        val weightKgUsed: Double,
        val durationSec: Int,
        val source: String, // "met" | "hr_override"
        val formula: String
    )

    data class SessionMetResult(
        val kcal: Int,
        val kcalExact: Double,
        val metKcalExact: Double,
        val avgMet: Double,
        val weightKgUsed: Double,
        val totalDurationSec: Int,
        val source: String
    )

    fun getLatestWeightKg(weightLogs: List<WeightLog>, fallbackKg: Double = 70.0): ActiveWeightResult {
        val valid = weightLogs.filter { it.weightKg.isFinite() && it.weightKg in 15.0..400.0 }
        if (valid.isEmpty()) {
            val fb = if (fallbackKg.isFinite() && fallbackKg > 15.0) fallbackKg else 70.0
            return ActiveWeightResult(fb, "profile", null)
        }
        val latest = valid.maxWith(
            compareBy<WeightLog> { it.dateKey }.thenBy { it.timestampIso }
        )
        return ActiveWeightResult(latest.weightKg, "log", latest.dateKey)
    }

    fun calculateCalories(
        met: Double,
        weightKg: Double,
        durationSec: Int,
        hrOverrideKcal: Int? = null
    ): MetResult {
        val safeW = if (weightKg.isFinite() && weightKg > 0.0) weightKg else 0.0
        val safeDur = durationSec.coerceAtLeast(0)
        val safeMet = if (met.isFinite() && met > 0.0) met else 1.0
        val metKcal = safeMet * safeW * (safeDur / 3600.0)

        if (hrOverrideKcal != null && hrOverrideKcal >= 0) {
            return MetResult(
                kcal = hrOverrideKcal,
                kcalExact = hrOverrideKcal.toDouble(),
                metKcalExact = metKcal,
                metUsed = safeMet,
                weightKgUsed = safeW,
                durationSec = safeDur,
                source = "hr_override",
                formula = "Override manual / heart-rate monitor"
            )
        }

        val wStr = String.format(java.util.Locale.US, "%.2f", safeW)
        val mStr = String.format(java.util.Locale.US, "%.1f", safeMet)
        return MetResult(
            kcal = metKcal.roundToInt(),
            kcalExact = metKcal,
            metKcalExact = metKcal,
            metUsed = safeMet,
            weightKgUsed = safeW,
            durationSec = safeDur,
            source = "met",
            formula = "$mStr × $wStr kg × ($safeDur / 3600)"
        )
    }

    fun calculateSessionCalories(
        segments: List<WorkoutSegment>,
        weightKg: Double,
        hrOverrideKcal: Int? = null
    ): SessionMetResult {
        var totalDur = 0
        var totalExact = 0.0
        var weightedMetSum = 0.0
        val safeW = max(0.0, weightKg)

        for (seg in segments) {
            val dur = seg.durationSec.coerceAtLeast(0)
            val met = max(0.9, seg.met)
            totalDur += dur
            weightedMetSum += met * dur
            totalExact += met * safeW * (dur / 3600.0)
        }

        val avgMet = if (totalDur > 0) {
            ((weightedMetSum / totalDur) * 100.0).roundToInt() / 100.0
        } else 0.0

        val useOverride = hrOverrideKcal != null && hrOverrideKcal >= 0
        val finalExact = if (useOverride) hrOverrideKcal!!.toDouble() else totalExact

        return SessionMetResult(
            kcal = finalExact.roundToInt(),
            kcalExact = finalExact,
            metKcalExact = totalExact,
            avgMet = avgMet,
            weightKgUsed = safeW,
            totalDurationSec = totalDur,
            source = if (useOverride) "hr_override" else "met"
        )
    }

    fun estimateRunningMetBySpeedKmh(speedKmh: Double): Double {
        val s = max(0.0, speedKmh)
        return when {
            s < 3.2 -> 2.8
            s < 4.8 -> 3.5
            s < 6.4 -> 4.3
            s < 7.5 -> 6.0
            s < 8.5 -> 8.3
            s < 9.7 -> 9.0
            s < 11.3 -> 10.5
            s < 12.9 -> 11.5
            s < 14.5 -> 12.8
            else -> 14.5
        }
    }

    fun estimateRunCalories(
        distanceKm: Double,
        durationSec: Int,
        weightKg: Double,
        elevationGainM: Int = 0
    ): MetResult {
        val dist = max(0.0, distanceKm)
        val dur = durationSec.coerceAtLeast(0)
        if (dur <= 0 || weightKg <= 0.0) {
            return calculateCalories(3.5, weightKg, dur)
        }
        val speedKmh = dist / (dur / 3600.0)
        val baseMet = estimateRunningMetBySpeedKmh(speedKmh)
        val elevPerKm = if (dist > 0.1) max(0, elevationGainM) / dist else 0.0
        val elevBonus = min(2.0, (elevPerKm / 50.0) * 0.15)
        val finalMet = ((baseMet + elevBonus) * 100.0).roundToInt() / 100.0
        return calculateCalories(finalMet, weightKg, dur)
    }
}
