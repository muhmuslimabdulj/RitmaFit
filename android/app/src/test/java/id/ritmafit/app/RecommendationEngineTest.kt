package id.ritmafit.app

import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.engine.MealTextParser
import id.ritmafit.app.engine.RecommendationEngine
import id.ritmafit.app.engine.TdeeAdaptiveEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.DaySkipLog
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.ReadinessLevel
import id.ritmafit.app.model.SkipReason
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private val today = "2026-12-22"
    private val baseProfile = Profile(
        id = "p1", name = "Uji", age = 28, heightCm = 172.0,
        startWeightKg = 74.0, shortGoalKg = 70.0, longGoalKg = 65.0,
        baselineTdee = 2200, weeklyWeightLogsGoal = 5, weeklySessionsGoal = 4,
        weeklyDistanceGoalKm = 12.0
    )
    private val sched = WeeklySchedule("s1", "p1", ExerciseCatalog.defaultScheduleDays)

    @Test
    fun onboardingGuidesBrandNewUser() {
        val trend = WeightTrendEngine.analyze(emptyList())
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, emptyList(), emptyList(), emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(emptyList(), today)
        val plateau = LoadAndPlateauEngine.detectPlateau(emptyList(), 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(emptyList(), ExerciseCatalog.exercises, today)

        val plan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = emptyList(), workouts = emptyList(),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 0, weekSessionsCount = 0, weekDistanceKm = 0.0
        )

        assertEquals(RecommendationEngine.CoachMode.ONBOARDING, plan.mode)
        assertEquals("preset-quick-10", plan.primaryAction.presetId)
        assertEquals(0.75, plan.primaryAction.scale, 0.01)
        assertTrue(plan.recommendedExercises.isNotEmpty())
        assertFalse(plan.todayChecklist[0].done)
    }

    @Test
    fun highConsecutiveDaysAndTiredTriggerRecoveryMobility() {
        val workouts = (0..5).map { d ->
            val dk = UnitFormatter.addDays(today, -d.toLong())
            WorkoutSession(
                id = "w_$d", profileId = "p1", dateKey = dk, timestampIso = "${dk}T07:00:00Z",
                title = "Skip", type = "workout", category = "kardio",
                durationSec = 900, kcal = 180, avgMet = 10.0, weightKgUsed = 72.0, rpe = 8,
                exercises = listOf(WorkoutSegment("jump-rope", "Jump Rope", 10.0, 900))
            )
        }
        val streak = RecommendationEngine.countConsecutiveActiveDays(workouts, today)
        assertEquals(6, streak)

        val trend = WeightTrendEngine.analyze(emptyList())
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, emptyList(), workouts, emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(workouts, today)
        val plateau = LoadAndPlateauEngine.detectPlateau(emptyList(), 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(workouts, ExerciseCatalog.exercises, today)

        val plan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = emptyList(), workouts = workouts,
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 0, weekSessionsCount = 6, weekDistanceKm = 0.0,
            readiness = ReadinessLevel.READY
        )
        assertEquals(RecommendationEngine.CoachMode.RECOVERY_DELOAD, plan.mode)
        assertEquals("preset-mobility-10", plan.primaryAction.presetId)
        assertTrue(plan.gaps.any { it.severity == RecommendationEngine.GapSeverity.HIGH })
    }

    @Test
    fun muscleImbalanceRecommendsCoreAndUpperBodyAndChecklistAutoTicks() {
        // Berat tercatat hari ini, lari 2x (kaki tinggi, core/dada/punggung 0%)
        val wToday = WeightLog("wt", "p1", today, "${today}T06:30:00Z", 72.0)
        val run1 = WorkoutSession(
            id = "r1", profileId = "p1", dateKey = UnitFormatter.addDays(today, -2),
            timestampIso = "${today}T06:30:00Z", title = "Lari", type = "run", category = "kardio",
            durationSec = 2400, distanceKm = 5.0, kcal = 380, avgMet = 8.5, weightKgUsed = 72.0, rpe = 7,
            exercises = listOf(WorkoutSegment("jogging-lari", "Jogging / Lari", 8.5, 2400))
        )
        val run2 = run1.copy(id = "r2", dateKey = today)
        val workouts = listOf(run1, run2)
        val trend = WeightTrendEngine.analyze(listOf(wToday))
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, trend.points, workouts, emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(workouts, today)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(workouts, ExerciseCatalog.exercises, today)

        val plan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = listOf(wToday), workouts = workouts,
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 1, weekSessionsCount = 2, weekDistanceKm = 10.0,
            coachGoal = CoachGoal.STRENGTH,
            readiness = ReadinessLevel.READY
        )
        assertEquals(RecommendationEngine.CoachMode.MUSCLE_BALANCE, plan.mode)
        assertTrue(plan.gaps.any { it.id == "gap_muscle" })
        // Checklist step 1 & 2 auto-ticked!
        assertTrue(plan.todayChecklist[0].done)
        assertTrue(plan.todayChecklist[1].done)
        assertTrue(load.regions[MuscleGroup.DADA]!!.pct < 25)
    }

    @Test
    fun shortTimeReadinessSwitchesToQuick10Min() {
        val w = WeightLog("wt", "p1", today, "${today}T06:30:00Z", 72.0)
        val s = WorkoutSession(
            id = "s1", profileId = "p1", dateKey = UnitFormatter.addDays(today, -2),
            timestampIso = "${today}T06:30:00Z", title = "Quick", type = "workout", category = "kardio",
            durationSec = 600, kcal = 90, avgMet = 7.0, weightKgUsed = 72.0, rpe = 5
        )
        val trend = WeightTrendEngine.analyze(listOf(w))
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, trend.points, listOf(s), emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(listOf(s), today)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(listOf(s), ExerciseCatalog.exercises, today)

        val plan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = listOf(w), workouts = listOf(s),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 1, weekSessionsCount = 1, weekDistanceKm = 0.0,
            readiness = ReadinessLevel.SHORT_TIME
        )
        assertEquals(RecommendationEngine.CoachMode.QUICK_TIME, plan.mode)
        assertTrue(plan.primaryAction.estimatedMinutes <= 10)
    }

    @Test
    fun skippedTodayEntersRestModeAndAdaptsTomorrowPreview() {
        val w = WeightLog("wt", "p1", today, "${today}T06:30:00Z", 72.0)
        val skip = DaySkipLog(profileId = "p1", dateKey = today, reason = SkipReason.BUSY, note = "Lembur")
        val trend = WeightTrendEngine.analyze(listOf(w))
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, trend.points, emptyList(), emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(emptyList(), today)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(emptyList(), ExerciseCatalog.exercises, today)

        val plan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = listOf(w), workouts = emptyList(),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 1, weekSessionsCount = 0, weekDistanceKm = 0.0,
            todayIntakeKcal = 0, todayMealsCount = 0, calorieTargetKcal = 1800,
            todayWaterMl = 500, waterGoalMl = 2000,
            skipLogs = listOf(skip), notifEnabled = false
        )

        assertEquals(RecommendationEngine.CoachMode.SKIPPED_TODAY, plan.mode)
        assertEquals(skip, plan.todaySkip)
        assertEquals(4, plan.todayChecklist.size)
        // Step 1 (weight) and Step 2 (skipped workout) are done, Step 1 remains editable
        assertTrue(plan.todayChecklist[0].done)
        assertEquals(RecommendationEngine.ActionType.EDIT_WEIGHT, plan.todayChecklist[0].action?.type)
        assertTrue(plan.todayChecklist[1].done)
        // Step 3 (meals) and Step 4 (water) are not yet done
        assertFalse(plan.todayChecklist[2].done)
        assertFalse(plan.todayChecklist[3].done)
        // Tomorrow preview reflects SkipReason.BUSY hint
        assertEquals(SkipReason.BUSY.nextDayHint, plan.tomorrowPreview)
    }

    @Test
    fun yesterdaySkipTriggersDynamicComebackPlan() {
        val yesterday = UnitFormatter.addDays(today, -1)
        val w = WeightLog("wt", "p1", today, "${today}T06:30:00Z", 72.0)
        val prevWorkout = WorkoutSession(
            id = "s1", profileId = "p1", dateKey = UnitFormatter.addDays(today, -3),
            timestampIso = "${today}T06:30:00Z", title = "Quick", type = "workout", category = "kardio",
            durationSec = 600, kcal = 90, avgMet = 7.0, weightKgUsed = 72.0, rpe = 5
        )
        val trend = WeightTrendEngine.analyze(listOf(w))
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, trend.points, listOf(prevWorkout), emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(listOf(prevWorkout), today)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(listOf(prevWorkout), ExerciseCatalog.exercises, today)

        val sickSkip = DaySkipLog(profileId = "p1", dateKey = yesterday, reason = SkipReason.SICK)
        val sickPlan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = listOf(w), workouts = listOf(prevWorkout),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 1, weekSessionsCount = 1, weekDistanceKm = 0.0,
            skipLogs = listOf(sickSkip)
        )
        assertEquals(RecommendationEngine.CoachMode.COMEBACK_AFTER_SKIP, sickPlan.mode)
        assertEquals("preset-mobility-10", sickPlan.primaryAction.presetId)

        val busySkip = DaySkipLog(profileId = "p1", dateKey = yesterday, reason = SkipReason.BUSY)
        val busyPlan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = listOf(w), workouts = listOf(prevWorkout),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 1, weekSessionsCount = 1, weekDistanceKm = 0.0,
            skipLogs = listOf(busySkip)
        )
        assertEquals(RecommendationEngine.CoachMode.COMEBACK_AFTER_SKIP, busyPlan.mode)
        assertEquals("preset-quick-10", busyPlan.primaryAction.presetId)
    }

    @Test
    fun equipmentAwarenessAdaptsPresetsAndExplainsExercises() {
        val dbPreset = ExerciseCatalog.findPreset("preset-dumbbell-full")
        val noGearSteps = ExerciseCatalog.buildAdaptedSessionSteps(
            preset = dbPreset,
            scale = 1.0,
            hasDumbbell = false,
            hasJumpRope = false,
            hasTummyTrimmer = false
        )
        assertTrue(noGearSteps.isNotEmpty())
        noGearSteps.forEach { step ->
            val ex = ExerciseCatalog.findById(step.exerciseId)!!
            assertTrue(
                "Expected bodyweight replacement for ${ex.name}",
                ExerciseCatalog.requiredEquipmentKey(ex) == null
            )
        }

        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(emptyList(), ExerciseCatalog.exercises, today)
        val trend = WeightTrendEngine.analyze(emptyList())
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, emptyList(), emptyList(), emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(emptyList(), today)
        val plateau = LoadAndPlateauEngine.detectPlateau(emptyList(), 70.0, 65.0)
        val plan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = emptyList(), workouts = emptyList(),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 0, weekSessionsCount = 0, weekDistanceKm = 0.0,
            hasDumbbell = false, hasJumpRope = false, hasTummyTrimmer = false
        )
        assertEquals("Tanpa alat", plan.equipmentNeededLabel)
        assertTrue(plan.previewExerciseNames.isNotEmpty())

        val squat = ExerciseCatalog.findById("bodyweight-squat")!!
        val why = RecommendationEngine.explainExerciseChoice(
            ex = squat,
            muscleLoad = load,
            stepIndex = 1,
            totalSteps = 5,
            coachGoal = CoachGoal.BALANCED
        )
        assertTrue(why.contains("0%"))
    }

    @Test
    fun goalModesRespectScienceAndAvoidFakeWarnings() {
        // Strength mode: if weight is well above longGoalKg (74 > 65), should stay at maintenance/recomposition, NOT surplus
        val recomp = MealTextParser.computeCalorieStrategy(
            profile = baseProfile,
            adaptiveTdee = 2200,
            goal = CoachGoal.STRENGTH,
            activeWeightKg = 74.0
        )
        assertEquals(2200, recomp.targetKcal)
        assertTrue(recomp.modeBadge.contains("Rekomposisi"))

        // Strength mode: if weight is near/below goal (65 <= 65 + 1.5), allow lean +100 surplus
        val leanSurplus = MealTextParser.computeCalorieStrategy(
            profile = baseProfile,
            adaptiveTdee = 2200,
            goal = CoachGoal.STRENGTH,
            activeWeightKg = 65.5
        )
        assertEquals(2300, leanSurplus.targetKcal)

        // Balanced mode should NOT show plateau warning even when plateau.isPlateau == true
        val flatWeights = (0..15).map { d ->
            val dk = UnitFormatter.addDays(today, -d.toLong())
            WeightLog("w_$d", "p1", dk, "${dk}T06:30:00Z", 74.0)
        }
        val trend = WeightTrendEngine.analyze(flatWeights)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(emptyList(), ExerciseCatalog.exercises, today)
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, trend.points, emptyList(), emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(emptyList(), today)
        val weekIntakes = listOf(
            IntakeLog("m1", "p1", today, 1900),
            IntakeLog("m2", "p1", UnitFormatter.addDays(today, -1), 2100)
        )

        val balancedPlan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = flatWeights, workouts = emptyList(),
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 7, weekSessionsCount = 2, weekDistanceKm = 0.0,
            coachGoal = CoachGoal.BALANCED,
            weekIntakeLogs = weekIntakes
        )
        assertTrue(plateau.isPlateau)
        assertFalse(balancedPlan.gaps.any { it.id == "gap_plateau" })
        assertTrue(balancedPlan.mode != RecommendationEngine.CoachMode.PLATEAU_BOOST)
        assertEquals(2000, balancedPlan.weeklyReview?.avgDailyIntakeKcal)
        assertTrue(balancedPlan.loadStatusLabel.isNotBlank())
    }

    @Test
    fun muscleBalanceRespectsMissingDumbbellAndAdaptsTitles() {
        val wToday = WeightLog("wt", "p1", today, "${today}T06:30:00Z", 73.1)
        val run1 = WorkoutSession(
            id = "r1", profileId = "p1", dateKey = UnitFormatter.addDays(today, -1),
            timestampIso = "${today}T06:30:00Z", title = "Lari", type = "run", category = "kardio",
            durationSec = 2400, distanceKm = 5.0, kcal = 380, avgMet = 8.5, weightKgUsed = 73.1, rpe = 7,
            exercises = listOf(WorkoutSegment("jogging-lari", "Jogging / Lari", 8.5, 2400))
        )
        val workouts = listOf(run1)
        val trend = WeightTrendEngine.analyze(listOf(wToday))
        val tdee = TdeeAdaptiveEngine.calculate(baseProfile, trend.points, workouts, emptyList())
        val acwr = LoadAndPlateauEngine.calculateAcwr(workouts, today)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, 70.0, 65.0)
        val load = LoadAndPlateauEngine.calculateMuscleLoad7d(workouts, ExerciseCatalog.exercises, today)

        val noDumbbellPlan = RecommendationEngine.buildDailyGuide(
            profile = baseProfile, weightLogs = listOf(wToday), workouts = workouts,
            trend = trend, tdee = tdee, acwr = acwr, plateau = plateau, muscleLoad = load,
            schedule = sched, todayKey = today,
            weekWeightDaysCount = 1, weekSessionsCount = 1, weekDistanceKm = 5.0,
            coachGoal = CoachGoal.STRENGTH,
            readiness = ReadinessLevel.READY,
            hasDumbbell = false, hasJumpRope = false, hasTummyTrimmer = false
        )
        assertEquals(RecommendationEngine.CoachMode.MUSCLE_BALANCE, noDumbbellPlan.mode)
        assertTrue(noDumbbellPlan.primaryAction.presetId != "preset-dumbbell-full")
        assertFalse(noDumbbellPlan.headline.contains("Dumbbell", ignoreCase = true))
        assertFalse(noDumbbellPlan.primaryAction.buttonLabel.contains("Dumbbell", ignoreCase = true))
        assertEquals("Tanpa alat", noDumbbellPlan.equipmentNeededLabel)

        val dbPreset = ExerciseCatalog.findPreset("preset-dumbbell-full")
        assertEquals("Kekuatan Full Body (Tanpa Alat)", ExerciseCatalog.adaptedPresetTitle(dbPreset, false, false, false))
        assertEquals("Dumbbell Full Body", ExerciseCatalog.adaptedPresetTitle(dbPreset, true, false, false))
        assertEquals("Latihan Dumbbell", ExerciseCatalog.adaptedPresetShortName(dbPreset, true, false, false))
        assertEquals("Kekuatan Tanpa Alat", ExerciseCatalog.adaptedPresetShortName(dbPreset, false, false, false))

        val corePreset = ExerciseCatalog.findPreset("preset-core-trimer")
        assertEquals("Latihan Core & Postur", ExerciseCatalog.adaptedPresetTitle(corePreset, false, false, false))
        assertEquals("Core & Tummy Trimmer", ExerciseCatalog.adaptedPresetTitle(corePreset, false, false, true))
    }

    @Test
    fun allFortyExercisesHaveValidMotionAndSmartEquipmentSwaps() {
        assertEquals(40, ExerciseCatalog.exercises.size)
        val ids = ExerciseCatalog.exercises.map { it.id }.toSet()
        assertEquals(40, ids.size)

        // Every exercise must have explicit motion metadata (non-blank phase labels & hint) and finite pose coordinates
        ExerciseCatalog.exercises.forEach { ex ->
            val meta = id.ritmafit.app.ui.components.ExerciseMotionData.metaFor(ex.id)
            assertTrue("Expected phaseA for ${ex.id}", meta.phaseA.isNotBlank())
            assertTrue("Expected phaseB for ${ex.id}", meta.phaseB.isNotBlank())
            assertTrue("Expected guideHint for ${ex.id}", meta.guideHint.isNotBlank())

            listOf(0f, 0.25f, 0.5f, 0.75f, 0.99f).forEach { p ->
                val pose = id.ritmafit.app.ui.components.ExerciseMotionData.evaluatePose(ex.id, p)
                assertTrue("Head X finite for ${ex.id}", pose.head.x.isFinite())
                assertTrue("Head Y finite for ${ex.id}", pose.head.y.isFinite())
                assertTrue("FrontHand X finite for ${ex.id}", pose.frontHand.x.isFinite())
                assertTrue("FrontFoot Y finite for ${ex.id}", pose.frontFoot.y.isFinite())
            }
        }

        // Smart bodyweight replacements should map to our new calisthenics movements
        val shoulderRep = ExerciseCatalog.findSmartReplacement(
            ex = ExerciseCatalog.findById("dumbbell-shoulder-press")!!,
            hasDumbbell = false, hasJumpRope = false, hasTummyTrimmer = false
        )
        assertEquals("pike-push-up", shoulderRep.id)

        val tricepRep = ExerciseCatalog.findSmartReplacement(
            ex = ExerciseCatalog.findById("dumbbell-tricep-extension")!!,
            hasDumbbell = false, hasJumpRope = false, hasTummyTrimmer = false
        )
        assertEquals("chair-tricep-dip", tricepRep.id)

        // General sports must not appear in indoor auto-swap alternatives or preset steps
        val alts = ExerciseCatalog.sortedAlternativesFor("bodyweight-squat", false, false, false)
        assertTrue(alts.none { ExerciseCatalog.isGeneralSport(it.id) })

        val mobilityPreset = ExerciseCatalog.findPreset("preset-mobility-10")
        assertTrue(mobilityPreset.steps.any { it.exerciseId == "childs-pose" })
        assertTrue(mobilityPreset.steps.any { it.exerciseId == "bird-dog" })
    }
}
