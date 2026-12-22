package id.ritmafit.app

import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.WeightLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WeightTrendEngineTest {

    @Test
    fun emaAndSmaComputeAccurately() {
        val ema7 = WeightTrendEngine.computeEma(listOf(70.0, 71.0, 69.0), period = 7)
        assertEquals(70.0, ema7[0], 0.0001)
        assertEquals(70.25, ema7[1], 0.0001)
        assertEquals(69.9375, ema7[2], 0.0001)

        val sma7 = WeightTrendEngine.computeSma(listOf(70.0, 71.0, 69.0), period = 7)
        assertEquals(70.0, sma7[2], 0.0001)
    }

    @Test
    fun retentionSpikeAndPlateauDetectedCorrectly() {
        val logs = listOf(
            WeightLog("1", "p", "2026-12-01", "2026-12-01T06:30:00Z", 72.0),
            WeightLog("2", "p", "2026-12-02", "2026-12-02T06:30:00Z", 71.9),
            WeightLog("3", "p", "2026-12-03", "2026-12-03T06:30:00Z", 71.85),
            WeightLog("4", "p", "2026-12-04", "2026-12-04T07:30:00Z", 72.65, bowelMovement = false, urinated = true, highSaltCarb = true)
        )
        val analysis = WeightTrendEngine.analyze(logs, detectNoise = true)
        assertTrue(analysis.latest!!.noise.isNoise)
        assertEquals("spike_up", analysis.latest!!.noise.type)
        assertEquals(WeightTrendEngine.RETENTION_NOTICE, analysis.latest!!.noise.label)
        assertTrue(analysis.latest!!.noise.reasons.contains("Tinggi garam/karbo"))

        val flatLogs = (1..16).map { d ->
            WeightLog(
                "f_$d", "p",
                "2026-12-${d.toString().padStart(2, '0')}",
                "2026-12-${d.toString().padStart(2, '0')}T06:30:00Z",
                73.0 + if (d % 2 == 0) 0.04 else -0.04
            )
        }
        val flatAnalysis = WeightTrendEngine.analyze(flatLogs)
        val plateau = LoadAndPlateauEngine.detectPlateau(flatAnalysis.points, shortGoalKg = 68.0, longGoalKg = 65.0)
        assertTrue(plateau.isPlateau)
        assertEquals("plateau", plateau.status)
    }
}
