package id.ritmafit.app

import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSegment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MetEngineTest {

    @Test
    fun deterministicMetFormulaMatchesSpec() {
        val res = MetEngine.calculateCalories(met = 10.0, weightKg = 72.0, durationSec = 1800)
        assertEquals(360, res.kcal)
        assertEquals("met", res.source)

        val hrRes = MetEngine.calculateCalories(met = 10.0, weightKg = 72.0, durationSec = 1800, hrOverrideKcal = 415)
        assertEquals(415, hrRes.kcal)
        assertEquals("hr_override", hrRes.source)
        assertEquals(360.0, hrRes.metKcalExact, 0.01)
    }

    @Test
    fun latestWeightAlwaysPicksNewestLog() {
        val logs = listOf(
            WeightLog("1", "p", "2026-12-01", "2026-12-01T06:00:00Z", 74.5),
            WeightLog("2", "p", "2026-12-10", "2026-12-10T06:00:00Z", 72.1),
            WeightLog("3", "p", "2026-12-10", "2026-12-10T19:00:00Z", 72.4),
            WeightLog("4", "p", "2026-12-05", "2026-12-05T06:00:00Z", 73.0)
        )
        val latest = MetEngine.getLatestWeightKg(logs, fallbackKg = 75.0)
        assertEquals(72.4, latest.weightKg, 0.001)
        assertEquals("log", latest.source)

        val fallback = MetEngine.getLatestWeightKg(emptyList(), fallbackKg = 68.5)
        assertEquals(68.5, fallback.weightKg, 0.001)
        assertEquals("profile", fallback.source)
    }

    @Test
    fun multiSegmentSessionCaloriesAndRunMet() {
        val segs = listOf(
            WorkoutSegment("a", "A", 8.0, 900),
            WorkoutSegment("b", "B", 4.0, 900)
        )
        val sess = MetEngine.calculateSessionCalories(segs, weightKg = 70.0)
        assertEquals(210, sess.kcal)
        assertEquals(6.0, sess.avgMet, 0.01)
        assertEquals(1800, sess.totalDurationSec)

        val run = MetEngine.estimateRunCalories(distanceKm = 5.0, durationSec = 1800, weightKg = 70.0, elevationGainM = 50)
        assertTrue(run.kcal > 280)
    }
}
