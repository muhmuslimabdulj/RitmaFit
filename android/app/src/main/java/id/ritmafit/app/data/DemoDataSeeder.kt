package id.ritmafit.app.data

import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.DistanceUnit
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.Sex
import id.ritmafit.app.model.TrackPoint
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WeightUnit
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import java.time.Instant
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

object DemoDataSeeder {

    private fun sampleRunTrack(startIso: String): List<TrackPoint> {
        val baseLat = -6.2185
        val baseLon = 106.8025
        val startMs = runCatching { Instant.parse(startIso).toEpochMilli() }.getOrElse { System.currentTimeMillis() }
        val totalPts = 44
        return (0..totalPts).map { i ->
            val theta = (i.toDouble() / totalPts) * PI * 2.0
            val wobble = sin(theta * 3.0) * 0.0005
            val lat = baseLat + sin(theta) * (0.0046 + wobble)
            val lon = baseLon + cos(theta) * (0.0042 - wobble * 0.5)
            val ele = 14.0 + sin(theta * 2.0) * 3.5 + if (i % 4 == 0) 1.0 else 0.0
            TrackPoint(
                lat = ((lat * 1_000_000.0).roundToInt() / 1_000_000.0),
                lon = ((lon * 1_000_000.0).roundToInt() / 1_000_000.0),
                ele = ((ele * 10.0).roundToInt() / 10.0),
                timeIso = Instant.ofEpochMilli(startMs + i * 32_000L).toString()
            )
        }
    }

    fun createDemoPayload(todayKey: String = UnitFormatter.todayDateKey()): BackupPayload {
        val p1 = Profile(
            id = "prof_raka",
            name = "Raka Pratama",
            age = 29,
            sex = Sex.MALE,
            heightCm = 173.0,
            startWeightKg = 74.8,
            shortGoalKg = 70.0,
            longGoalKg = 65.0,
            baselineTdee = 2250,
            estimatedDailyIntakeKcal = 1850,
            weeklyWeightLogsGoal = 5,
            weeklySessionsGoal = 4,
            weeklyDistanceGoalKm = 12.0,
            weightUnit = WeightUnit.KG,
            distanceUnit = DistanceUnit.KM,
            isDemo = true,
            createdAtIso = UnitFormatter.combineLocalDateTimeIso(UnitFormatter.addDays(todayKey, -30), "06:30")
        )
        val p2 = Profile(
            id = "prof_nadia",
            name = "Nadia Kusuma",
            age = 27,
            sex = Sex.FEMALE,
            heightCm = 161.0,
            startWeightKg = 57.4,
            shortGoalKg = 55.0,
            longGoalKg = 54.0,
            baselineTdee = 1820,
            estimatedDailyIntakeKcal = 1680,
            weeklyWeightLogsGoal = 5,
            weeklySessionsGoal = 4,
            weeklyDistanceGoalKm = 8.0,
            weightUnit = WeightUnit.KG,
            distanceUnit = DistanceUnit.KM,
            isDemo = true,
            createdAtIso = UnitFormatter.combineLocalDateTimeIso(UnitFormatter.addDays(todayKey, -24), "07:00")
        )

        val rakaWeights = listOf(
            74.80, 74.65, 74.55, 74.40, 74.95,
            74.45, 74.20, 74.15, 74.00, 73.90,
            73.80, 74.35, 73.75, 73.60, 73.50,
            73.40, 73.25, 73.20, 73.10, 73.05,
            72.90, 72.85, 73.45, 72.80, 72.65,
            72.55, 72.45, 73.10
        )

        val weightLogs = mutableListOf<WeightLog>()
        rakaWeights.forEachIndexed { i, w ->
            val dk = UnitFormatter.addDays(todayKey, -(rakaWeights.size - 1 - i).toLong())
            val isSpike = i == 4 || i == 11 || i == 22 || i == 27
            weightLogs.add(
                WeightLog(
                    id = "demo_w_r_$i",
                    profileId = p1.id,
                    dateKey = dk,
                    timestampIso = UnitFormatter.combineLocalDateTimeIso(dk, if (isSpike) "07:45" else "06:35"),
                    weightKg = w,
                    bowelMovement = !isSpike || i == 22,
                    urinated = true,
                    highSaltCarb = i == 4 || i == 22 || i == 27,
                    note = when (i) {
                        4 -> "Makan ramen malam sebelumnya"
                        11 -> "Belum BAB pagi ini"
                        22 -> "Makan bareng keluarga (asin)"
                        27 -> "Semalam tinggi garam & karbo"
                        else -> ""
                    },
                    isDemo = true
                )
            )
        }

        val nadiaWeights = listOf(57.4, 57.3, 57.2, 57.15, 57.35, 57.05, 56.95, 56.9, 56.85, 56.8, 56.75, 56.7, 56.6, 56.55)
        nadiaWeights.forEachIndexed { i, w ->
            val dk = UnitFormatter.addDays(todayKey, -(nadiaWeights.size - 1 - i).toLong())
            weightLogs.add(
                WeightLog(
                    id = "demo_w_n_$i",
                    profileId = p2.id,
                    dateKey = dk,
                    timestampIso = UnitFormatter.combineLocalDateTimeIso(dk, "06:50"),
                    weightKg = w,
                    highSaltCarb = i == 4,
                    note = if (i == 4) "Kuliner akhir pekan" else "",
                    isDemo = true
                )
            )
        }

        fun makePresetSession(
            id: String, profileId: String, daysAgo: Long, presetId: String,
            scale: Double, weightKg: Double, rpe: Int, note: String = ""
        ): WorkoutSession {
            val preset = ExerciseCatalog.findPreset(presetId)
            val dk = UnitFormatter.addDays(todayKey, -daysAgo)
            val steps = ExerciseCatalog.buildSessionSteps(preset, scale)
            val segs = steps.map { WorkoutSegment(it.exerciseId, it.name, it.met, it.workSec) }
            val cal = MetEngine.calculateSessionCalories(segs, weightKg)
            return WorkoutSession(
                id = id, profileId = profileId, dateKey = dk,
                timestampIso = UnitFormatter.combineLocalDateTimeIso(dk, "18:10"),
                title = preset.name, type = "workout", category = preset.category.name.lowercase(),
                presetId = preset.id, durationSec = cal.totalDurationSec,
                kcal = cal.kcal, avgMet = cal.avgMet, weightKgUsed = weightKg, rpe = rpe,
                exercises = segs, notes = note, source = "guided", isDemo = true
            )
        }

        fun makeRun(
            id: String, profileId: String, daysAgo: Long, title: String,
            distanceKm: Double, durationSec: Int, weightKg: Double, withTrack: Boolean
        ): WorkoutSession {
            val dk = UnitFormatter.addDays(todayKey, -daysAgo)
            val startIso = UnitFormatter.combineLocalDateTimeIso(dk, "06:15")
            val elev = if (withTrack) 28 else 12
            val cal = MetEngine.estimateRunCalories(distanceKm, durationSec, weightKg, elev)
            return WorkoutSession(
                id = id, profileId = profileId, dateKey = dk, timestampIso = startIso,
                title = title, type = "run", category = "kardio", exerciseId = "jogging-lari",
                durationSec = durationSec, distanceKm = distanceKm,
                elevationGainM = elev, elevationLossM = if (withTrack) 25 else 10,
                kcal = cal.kcal, avgMet = cal.metUsed, weightKgUsed = weightKg, rpe = 7,
                exercises = listOf(WorkoutSegment("jogging-lari", "Jogging / Lari", cal.metUsed, durationSec)),
                trackpoints = if (withTrack) sampleRunTrack(startIso) else emptyList(),
                notes = if (withTrack) "Rute lari pagi (contoh data GPX lokal)" else "Jogging santai sore",
                source = if (withTrack) "import_gpx" else "manual",
                isDemo = true
            )
        }

        val workouts = listOf(
            makePresetSession("demo_s_r1", p1.id, 25, "preset-quick-10", 1.0, 74.5, 6),
            makeRun("demo_s_r2", p1.id, 23, "Jogging Pagi", 3.4, 1520, 74.4, false),
            makePresetSession("demo_s_r3", p1.id, 21, "preset-core-trimer", 1.1, 74.2, 6),
            makePresetSession("demo_s_r4", p1.id, 19, "preset-jump-rope", 1.0, 74.0, 7),
            makePresetSession("demo_s_r5", p1.id, 16, "preset-rainy-day", 1.0, 73.8, 7),
            makeRun("demo_s_r6", p1.id, 14, "Lari Akhir Pekan", 4.1, 1810, 73.6, false),
            makePresetSession("demo_s_r7", p1.id, 12, "preset-core-trimer", 1.15, 73.5, 7),
            makePresetSession("demo_s_r8", p1.id, 10, "preset-jump-rope", 1.2, 73.3, 8),
            makePresetSession("demo_s_r9", p1.id, 8, "preset-mobility-10", 1.0, 73.1, 3),
            makeRun("demo_s_r10", p1.id, 5, "Lari Loop Taman", 3.22, 1408, 72.9, true),
            makePresetSession("demo_s_r11", p1.id, 4, "preset-core-trimer", 1.15, 72.8, 7, "Fokus napas saat plank"),
            makePresetSession("demo_s_r12", p1.id, 2, "preset-jump-rope", 1.1, 72.6, 8, "Skip mulus tanpa nyangkut"),
            makePresetSession("demo_s_r13", p1.id, 1, "preset-rainy-day", 0.95, 72.5, 6, "Sesi sore dalam rumah"),
            makePresetSession("demo_s_n1", p2.id, 9, "preset-mobility-10", 1.0, 57.0, 4),
            makePresetSession("demo_s_n2", p2.id, 5, "preset-core-trimer", 1.0, 56.8, 6),
            makeRun("demo_s_n3", p2.id, 3, "Jalan Cepat Sore", 2.8, 1780, 56.7, false),
            makePresetSession("demo_s_n4", p2.id, 1, "preset-quick-10", 1.0, 56.6, 6)
        )

        val intakes = buildList {
            for (i in 0..17) {
                val dk = UnitFormatter.addDays(todayKey, -i.toLong())
                if (i == 0) {
                    add(IntakeLog("demo_i_r_0a", p1.id, dk, 420, true, id.ritmafit.app.model.MealType.BREAKFAST, "Oatmeal & telur rebus", 22.0, "${dk}T07:15:00Z"))
                    add(IntakeLog("demo_i_r_0b", p1.id, dk, 640, true, id.ritmafit.app.model.MealType.LUNCH, "Nasi ayam bakar", 38.0, "${dk}T12:30:00Z"))
                } else {
                    val base = 1810 + ((i * 73) % 190) - 90
                    add(IntakeLog("demo_i_r_${i}a", p1.id, dk, (base * 0.25).toInt(), true, id.ritmafit.app.model.MealType.BREAKFAST, "Sarapan protein", 20.0, "${dk}T07:20:00Z"))
                    add(IntakeLog("demo_i_r_${i}b", p1.id, dk, (base * 0.40).toInt(), true, id.ritmafit.app.model.MealType.LUNCH, "Makan siang", 36.0, "${dk}T12:30:00Z"))
                    add(IntakeLog("demo_i_r_${i}c", p1.id, dk, base - (base * 0.25).toInt() - (base * 0.40).toInt(), true, id.ritmafit.app.model.MealType.DINNER, "Makan malam", 28.0, "${dk}T19:00:00Z"))
                }
            }
        }

        val waterLogs = (0..6).map { i ->
            val dk = UnitFormatter.addDays(todayKey, -i.toLong())
            id.ritmafit.app.model.WaterLog(
                id = "demo_wt_r_$i",
                profileId = p1.id,
                dateKey = dk,
                amountMl = if (i == 0) 1250 else 1750 + (i % 3) * 250,
                isDemo = true
            )
        }

        val waistLogs = listOf(
            id.ritmafit.app.model.WaistLog("demo_ws_r_1", p1.id, UnitFormatter.addDays(todayKey, -14), 86.5, "Pengukuran awal", true),
            id.ritmafit.app.model.WaistLog("demo_ws_r_2", p1.id, UnitFormatter.addDays(todayKey, -7), 85.8, "", true),
            id.ritmafit.app.model.WaistLog("demo_ws_r_3", p1.id, todayKey, 85.1, "Pagi sebelum sarapan", true)
        )

        val schedules = listOf(
            WeeklySchedule("sched_${p1.id}", p1.id, ExerciseCatalog.defaultScheduleDays),
            WeeklySchedule("sched_${p2.id}", p2.id, ExerciseCatalog.defaultScheduleDays)
        )

        return BackupPayload(
            app = "RitmaFit",
            schemaVersion = 2,
            exportedAtIso = UnitFormatter.nowIso(),
            activeProfileId = p1.id,
            hasDemoData = true,
            settings = AppSettings(),
            profiles = listOf(p1, p2),
            weightLogs = weightLogs,
            workouts = workouts,
            intakeLogs = intakes,
            schedules = schedules,
            waterLogs = waterLogs,
            waistLogs = waistLogs
        )
    }

    fun createEmptyDefaultProfile(name: String = "Profil Utama"): Profile = Profile(
        id = "prof_default",
        name = name,
        age = 28,
        sex = Sex.MALE,
        heightCm = 170.0,
        startWeightKg = 70.0,
        shortGoalKg = 67.0,
        longGoalKg = 64.0,
        baselineTdee = 2100,
        createdAtIso = UnitFormatter.nowIso()
    )
}
