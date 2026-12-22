package id.ritmafit.app.engine

import id.ritmafit.app.model.WeightLog
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.round

/**
 * Filter Tren Berat Badan (EMA 7/14, SMA 7) dan Deteksi Fluktuasi / Retensi Cairan.
 * Bersifat deterministik lokal dan edukatif non-medis.
 */
object WeightTrendEngine {
    const val RETENTION_NOTICE = "Kemungkinan fluktuasi cairan/isi cerna — pantau tren EMA"
    const val DROP_NOTICE = "Penurunan tajam sesaat (kemungkinan dehidrasi/pengosongan cerna) — pantau tren EMA"

    data class NoiseFlag(
        val isNoise: Boolean,
        val type: String, // "none" | "normal" | "spike_up" | "drop_sharp"
        val reasons: List<String>,
        val deltaFromPrevKg: Double = 0.0,
        val deltaFromEmaKg: Double = 0.0,
        val label: String? = null
    )

    data class TrendPoint(
        val id: String,
        val dateKey: String,
        val timestampIso: String,
        val weightKg: Double,
        val bowelMovement: Boolean,
        val urinated: Boolean,
        val highSaltCarb: Boolean,
        val note: String,
        val entriesCount: Int,
        val ema7: Double,
        val ema14: Double,
        val sma7: Double,
        val noise: NoiseFlag
    )

    data class TrendAnalysis(
        val points: List<TrendPoint>,
        val latest: TrendPoint?,
        val previous: TrendPoint?,
        val latestRawKg: Double,
        val ema7: Double,
        val ema14: Double,
        val sma7: Double,
        val deltaDayKg: Double,
        val delta7dEmaKg: Double,
        val noiseCountLast14: Int
    )

    private fun round4(v: Double): Double = round(v * 10000.0) / 10000.0
    private fun round3(v: Double): Double = round(v * 1000.0) / 1000.0

    fun groupDailyWeights(weightLogs: List<WeightLog>): List<Pair<WeightLog, Int>> {
        val valid = weightLogs.filter { it.weightKg.isFinite() && it.weightKg in 15.0..400.0 }
        return valid.groupBy { it.dateKey }
            .toSortedMap()
            .values
            .map { entries ->
                val sorted = entries.sortedBy { it.timestampIso }
                sorted.last() to sorted.size
            }
    }

    fun computeEma(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val alpha = 2.0 / (max(1, period) + 1.0)
        val out = ArrayList<Double>(values.size)
        var prev = values[0]
        for (i in values.indices) {
            val v = values[i]
            val ema = if (i == 0) v else alpha * v + (1.0 - alpha) * prev
            out.add(round4(ema))
            prev = ema
        }
        return out
    }

    fun computeSma(values: List<Double>, period: Int): List<Double> {
        if (values.isEmpty()) return emptyList()
        val p = max(1, period)
        val out = ArrayList<Double>(values.size)
        for (i in values.indices) {
            val start = max(0, i - p + 1)
            var sum = 0.0
            for (j in start..i) sum += values[j]
            out.add(round4(sum / (i - start + 1)))
        }
        return out
    }

    fun detectPointNoise(
        current: WeightLog,
        prev: WeightLog?,
        prevEma7: Double?
    ): NoiseFlag {
        if (!current.weightKg.isFinite()) {
            return NoiseFlag(false, "none", emptyList())
        }
        val deltaPrev = if (prev != null) current.weightKg - prev.weightKg else 0.0
        val emaRef = prevEma7 ?: prev?.weightKg ?: current.weightKg
        val deltaEma = if (prevEma7 != null) current.weightKg - prevEma7 else 0.0
        val pctFromRef = if (emaRef > 0) (deltaEma / emaRef) * 100.0 else 0.0
        val pctFromPrev = if (prev != null && prev.weightKg > 0) (deltaPrev / prev.weightKg) * 100.0 else 0.0

        val reasons = mutableListOf<String>()
        if (current.highSaltCarb) reasons.add("Tinggi garam/karbo")
        if (!current.bowelMovement && deltaEma >= 0.3) reasons.add("Belum BAB")
        if (!current.urinated && deltaEma >= 0.35) reasons.add("Belum BAK")

        val sharpRise = (prev != null && (deltaPrev >= 0.55 || pctFromPrev >= 0.85)) ||
            (prevEma7 != null && (deltaEma >= 0.65 || pctFromRef >= 0.95))
        val contextualRise = (current.highSaltCarb && (deltaPrev >= 0.3 || deltaEma >= 0.35)) ||
            ((!current.bowelMovement || !current.urinated) && deltaPrev >= 0.45 && deltaEma >= 0.4)

        if (prev != null && (sharpRise || contextualRise)) {
            return NoiseFlag(
                isNoise = true,
                type = "spike_up",
                reasons = reasons,
                deltaFromPrevKg = round3(deltaPrev),
                deltaFromEmaKg = round3(deltaEma),
                label = RETENTION_NOTICE
            )
        }

        val sharpDrop = prev != null &&
            (deltaPrev <= -0.8 || pctFromPrev <= -1.2) &&
            prevEma7 != null && deltaEma <= -0.7

        if (sharpDrop) {
            return NoiseFlag(
                isNoise = true,
                type = "drop_sharp",
                reasons = listOf("Penurunan cepat >1% dari tren"),
                deltaFromPrevKg = round3(deltaPrev),
                deltaFromEmaKg = round3(deltaEma),
                label = DROP_NOTICE
            )
        }

        return NoiseFlag(
            isNoise = false,
            type = "normal",
            reasons = emptyList(),
            deltaFromPrevKg = round3(deltaPrev),
            deltaFromEmaKg = round3(deltaEma),
            label = null
        )
    }

    fun analyze(
        weightLogs: List<WeightLog>,
        detectNoise: Boolean = true,
        fallbackWeightKg: Double = 70.0
    ): TrendAnalysis {
        val daily = groupDailyWeights(weightLogs)
        if (daily.isEmpty()) {
            return TrendAnalysis(
                points = emptyList(),
                latest = null,
                previous = null,
                latestRawKg = fallbackWeightKg,
                ema7 = fallbackWeightKg,
                ema14 = fallbackWeightKg,
                sma7 = fallbackWeightKg,
                deltaDayKg = 0.0,
                delta7dEmaKg = 0.0,
                noiseCountLast14 = 0
            )
        }

        val weights = daily.map { it.first.weightKg }
        val ema7List = computeEma(weights, 7)
        val ema14List = computeEma(weights, 14)
        val sma7List = computeSma(weights, 7)

        val points = daily.mapIndexed { i, (log, count) ->
            val prevLog = if (i > 0) daily[i - 1].first else null
            val prevEma7 = if (i > 0) ema7List[i - 1] else log.weightKg
            val noise = if (detectNoise) {
                detectPointNoise(log, prevLog, prevEma7)
            } else {
                NoiseFlag(
                    isNoise = false,
                    type = "normal",
                    reasons = emptyList(),
                    deltaFromPrevKg = if (prevLog != null) round3(log.weightKg - prevLog.weightKg) else 0.0,
                    deltaFromEmaKg = round3(log.weightKg - prevEma7)
                )
            }
            TrendPoint(
                id = log.id,
                dateKey = log.dateKey,
                timestampIso = log.timestampIso,
                weightKg = log.weightKg,
                bowelMovement = log.bowelMovement,
                urinated = log.urinated,
                highSaltCarb = log.highSaltCarb,
                note = log.note,
                entriesCount = count,
                ema7 = ema7List[i],
                ema14 = ema14List[i],
                sma7 = sma7List[i],
                noise = noise
            )
        }

        val latest = points.last()
        val previous = if (points.size > 1) points[points.lastIndex - 1] else null

        var point7dAgo = points.first()
        for (i in points.lastIndex downTo 0) {
            if (UnitFormatter.daysBetween(points[i].dateKey, latest.dateKey) >= 7) {
                point7dAgo = points[i]
                break
            }
        }

        val noise14 = points.count {
            it.noise.isNoise && UnitFormatter.daysBetween(it.dateKey, latest.dateKey) <= 14
        }

        return TrendAnalysis(
            points = points,
            latest = latest,
            previous = previous,
            latestRawKg = latest.weightKg,
            ema7 = latest.ema7,
            ema14 = latest.ema14,
            sma7 = latest.sma7,
            deltaDayKg = if (previous != null) round3(latest.weightKg - previous.weightKg) else 0.0,
            delta7dEmaKg = round3(latest.ema7 - point7dAgo.ema7),
            noiseCountLast14 = noise14
        )
    }

    fun previewNoise(candidate: WeightLog, existingLogs: List<WeightLog>): NoiseFlag {
        val analysis = analyze(existingLogs, detectNoise = true)
        val latest = analysis.latest ?: return NoiseFlag(false, "normal", emptyList())
        val prevLog = WeightLog(
            id = latest.id,
            profileId = candidate.profileId,
            dateKey = latest.dateKey,
            timestampIso = latest.timestampIso,
            weightKg = latest.weightKg,
            bowelMovement = latest.bowelMovement,
            urinated = latest.urinated,
            highSaltCarb = latest.highSaltCarb
        )
        return detectPointNoise(candidate, prevLog, analysis.ema7)
    }
}
