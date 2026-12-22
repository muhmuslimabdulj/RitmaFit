package id.ritmafit.app

import id.ritmafit.app.data.DemoDataSeeder
import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.engine.SnapshotExporter
import id.ritmafit.app.engine.SnapshotRange
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.DistanceUnit
import id.ritmafit.app.model.WeightUnit
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SnapshotExporterTest {

    @Test
    fun respectsPrivacyToggleRangesAndUnits() {
        val demo = DemoDataSeeder.createDemoPayload("2026-12-22")
        val raka = demo.profiles.first()
        val w = demo.weightLogs.filter { it.profileId == raka.id }
        val s = demo.workouts.filter { it.profileId == raka.id }
        val trend = WeightTrendEngine.analyze(w, detectNoise = true)
        val acwr = LoadAndPlateauEngine.calculateAcwr(s, "2026-12-22")

        // Default privacy OFF
        val off = SnapshotExporter.generate(
            range = SnapshotRange.D14,
            includeNotes = false,
            profile = raka,
            trend = trend,
            workouts = s,
            weightLogs = w,
            acwr = acwr,
            todayKey = "2026-12-22"
        )
        assertTrue(off.startsWith("[RITMAFIT SNAPSHOT | 14D | UNIT: kg, km, kcal]"))
        assertTrue(off.contains("Profile: 29y, 173cm, target 70.0kg -> 65.0kg"))
        assertTrue(off.contains("Last_Run: 3.22 km"))
        assertTrue(off.contains("Task: Evaluasi tren berat"))
        assertFalse(off.contains("Notes:"))
        assertFalse(off.contains("BAB:"))
        assertFalse(off.contains("Semalam tinggi garam"))

        // Privacy ON
        val on = SnapshotExporter.generate(
            range = SnapshotRange.D14,
            includeNotes = true,
            profile = raka,
            trend = trend,
            workouts = s,
            weightLogs = w,
            acwr = acwr,
            todayKey = "2026-12-22"
        )
        assertTrue(on.contains("Notes:"))
        assertTrue(on.contains("BAB:"))
        assertTrue(on.contains("Semalam tinggi garam"))

        // Last Run with lb/mi
        val lr = SnapshotExporter.generate(
            range = SnapshotRange.LAST_RUN,
            includeNotes = false,
            profile = raka.copy(weightUnit = WeightUnit.LB, distanceUnit = DistanceUnit.MI),
            trend = trend,
            workouts = s,
            weightLogs = w,
            acwr = acwr,
            todayKey = "2026-12-22"
        )
        assertTrue(lr.startsWith("[RITMAFIT SNAPSHOT | LAST_RUN | UNIT: lb, mi, kcal]"))
        assertTrue(lr.contains("Workout: 1 sessions,"))

        // Empty state
        val empty = SnapshotExporter.generate(
            range = SnapshotRange.D7,
            includeNotes = false,
            profile = raka,
            trend = WeightTrendEngine.analyze(emptyList()),
            workouts = emptyList(),
            weightLogs = emptyList(),
            acwr = LoadAndPlateauEngine.calculateAcwr(emptyList(), "2026-12-22"),
            todayKey = "2026-12-22"
        )
        assertTrue(empty.contains("Weight: latest - | EMA7 - | EMA14 - | delta_24h 0.00kg (no_data)"))
        assertTrue(empty.contains("Last_Run: none"))
        assertTrue(empty.contains("ACWR n/a (building_baseline)"))
    }
}
