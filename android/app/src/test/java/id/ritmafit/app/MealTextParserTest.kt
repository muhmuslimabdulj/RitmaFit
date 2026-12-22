package id.ritmafit.app

import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.engine.MealTextParser
import id.ritmafit.app.engine.SnapshotExporter
import id.ritmafit.app.engine.SnapshotRange
import id.ritmafit.app.engine.TdeeAdaptiveEngine
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MealType
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.Sex
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WaterLog
import id.ritmafit.app.model.WeightLog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MealTextParserTest {

    @Test
    fun parsesCommaSeparatedGeminiOutputAndSkipsTotals() {
        val raw = "Nasi goreng 520 kkal, telur ceplok 80 kkal, es teh manis 90 kkal"
        val items = MealTextParser.parse(raw)
        assertEquals(3, items.size)
        assertEquals(690, items.sumOf { it.kcal })
        assertEquals("Nasi goreng", items[0].label)
        assertEquals(520, items[0].kcal)

        val multi = """
            - Nasi putih (150g): 200 kal
            • **Ayam bakar dada** — 250 kcal (~32g protein)
            • Tempe goreng: 110 kkal, 6g protein
            Total: 560 kkal
        """.trimIndent()
        val parsed = MealTextParser.parse(multi)
        assertEquals(3, parsed.size)
        assertEquals(560, parsed.sumOf { it.kcal })
        assertEquals(32.0, parsed[1].proteinG!!, 0.01)
        assertEquals(6.0, parsed[2].proteinG!!, 0.01)
    }

    @Test
    fun parsesRangesThousandsAndBareNumbers() {
        val range = MealTextParser.parse("Soto ayam: 400-500 kkal")
        assertEquals(1, range.size)
        assertEquals(450, range[0].kcal)

        val thousand = MealTextParser.parse("Menu besar 1.250 kkal")
        assertEquals(1, thousand.size)
        assertEquals(1250, thousand[0].kcal)

        val bare = MealTextParser.parse("550")
        assertEquals(1, bare.size)
        assertEquals(550, bare[0].kcal)
        assertEquals("", bare[0].label)
    }

    @Test
    fun dailyCalorieAndProteinTargetsWorkProperly() {
        val p = Profile(id = "p1", name = "Uji", sex = Sex.MALE, baselineTdee = 2200)
        val (autoLoss, isManual1) = MealTextParser.computeDailyCalorieTarget(p, 2200, CoachGoal.WEIGHT_LOSS, 400)
        assertEquals(1800, autoLoss)
        assertFalse(isManual1)

        val (manual, isManual2) = MealTextParser.computeDailyCalorieTarget(
            p.copy(dailyCalorieTargetKcal = 1950), 2200, CoachGoal.WEIGHT_LOSS, 400
        )
        assertEquals(1950, manual)
        assertTrue(isManual2)

        assertEquals(112, MealTextParser.computeDailyProteinGoalG(p, 70.0, CoachGoal.WEIGHT_LOSS))
    }

    @Test
    fun tdeeAndSnapshotSumMultipleMealsPerDay() {
        val p = Profile(id = "p1", name = "Uji", baselineTdee = 2200)
        val weights = (0..14).map { i ->
            val dk = id.ritmafit.app.engine.UnitFormatter.addDays("2026-12-22", -(14 - i).toLong())
            WeightLog("w$i", "p1", dk, "${dk}T06:30:00Z", 72.0 - i * 0.05)
        }
        // 3 meals/day totaling 1800 kcal/day across 5 days
        val meals = (0..4).flatMap { d ->
            val dk = id.ritmafit.app.engine.UnitFormatter.addDays("2026-12-22", -d.toLong())
            listOf(
                IntakeLog("m_${d}a", "p1", dk, 500, mealType = MealType.BREAKFAST, proteinG = 25.0),
                IntakeLog("m_${d}b", "p1", dk, 700, mealType = MealType.LUNCH, proteinG = 40.0),
                IntakeLog("m_${d}c", "p1", dk, 600, mealType = MealType.DINNER, proteinG = 35.0)
            )
        }
        val trend = WeightTrendEngine.analyze(weights)
        val tdee = TdeeAdaptiveEngine.calculate(p, trend.points, emptyList(), meals, enabled = true)
        assertEquals("intake_logs", tdee.intakeSource)
        assertEquals(1800, tdee.avgIntakeKcal)

        val snap = SnapshotExporter.generate(
            range = SnapshotRange.D7,
            includeNotes = false,
            profile = p,
            trend = trend,
            workouts = emptyList(),
            weightLogs = weights,
            acwr = LoadAndPlateauEngine.calculateAcwr(emptyList(), "2026-12-22"),
            todayKey = "2026-12-22",
            intakeLogs = meals,
            waterLogs = listOf(WaterLog("wt1", "p1", "2026-12-22", 2000)),
            waistLogs = listOf(WaistLog("ws1", "p1", "2026-12-22", 84.5)),
            calorieTargetKcal = 1800
        )
        assertTrue(snap.contains("Intake: avg 1800 kcal/d (5d) | protein 100g/d | target 1800 kcal/d"))
        assertTrue(snap.contains("Water: avg 2000ml/d (1d)"))
        assertTrue(snap.contains("Waist: 84.5cm (2026-12-22)"))
    }
}
