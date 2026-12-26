package id.ritmafit.app.ui

import android.app.Application
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import id.ritmafit.app.audio.ToneCuePlayer
import id.ritmafit.app.data.DemoDataSeeder
import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.data.LocalDatabaseSnapshot
import id.ritmafit.app.data.RitmaFitDatabase
import id.ritmafit.app.data.RitmaFitRepository
import id.ritmafit.app.engine.GpxTcxCodec
import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.engine.MealTextParser
import id.ritmafit.app.engine.MetEngine
import id.ritmafit.app.engine.RecommendationEngine
import id.ritmafit.app.engine.SnapshotExporter
import id.ritmafit.app.engine.SnapshotRange
import id.ritmafit.app.engine.TdeeAdaptiveEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.ActivityLevel
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.CoachGoal
import id.ritmafit.app.model.DaySchedule
import id.ritmafit.app.model.DaySkipLog
import id.ritmafit.app.model.DistanceUnit
import id.ritmafit.app.model.ExerciseDef
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MealType
import id.ritmafit.app.model.MuscleGroup
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.ReadinessLevel
import id.ritmafit.app.model.RoutinePreset
import id.ritmafit.app.model.SavedMealTemplate
import id.ritmafit.app.model.SessionTimelineStep
import id.ritmafit.app.model.Sex
import id.ritmafit.app.model.SkipReason
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WaterLog
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WeightUnit
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import id.ritmafit.app.notifications.ReminderScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

enum class AppTab(val label: String) {
    TODAY("Hari Ini"),
    TRAIN("Latihan"),
    HISTORY("Riwayat & Ekspor")
}

@Immutable
data class DashboardMetrics(
    val profile: Profile,
    val todayKey: String,
    val weightLogs: List<WeightLog>,
    val workouts: List<WorkoutSession>,
    val intakeLogs: List<IntakeLog>,
    val waterLogs: List<WaterLog>,
    val waistLogs: List<WaistLog>,
    val schedule: WeeklySchedule,
    val latestWeight: MetEngine.ActiveWeightResult,
    val trend: WeightTrendEngine.TrendAnalysis,
    val tdee: TdeeAdaptiveEngine.TdeeResult,
    val acwr: LoadAndPlateauEngine.AcwrResult,
    val plateau: LoadAndPlateauEngine.PlateauResult,
    val muscleLoad: LoadAndPlateauEngine.MuscleLoadSummary,
    val dailyGuide: RecommendationEngine.DailyGuidePlan,
    val effectiveReadiness: ReadinessLevel,
    val weekWeightDaysCount: Int,
    val weekSessionsCount: Int,
    val weekDurationMin: Int,
    val weekKcal: Int,
    val weekDistanceKm: Double,
    val fourWeeksBurn: List<Pair<String, Int>>,
    val todayMeals: List<IntakeLog>,
    val yesterdayMeals: List<IntakeLog>,
    val todayIntakeKcal: Int,
    val todayProteinG: Double,
    val todayBurnKcal: Int,
    val baseCalorieTargetKcal: Int,
    val calorieTargetIsManual: Boolean,
    val calorieStrategy: MealTextParser.CalorieStrategyInfo,
    val dailyProteinGoalG: Int,
    val todayWaterMl: Int,
    val latestWaist: WaistLog?,
    val previousWaist: WaistLog?,
    val todayWeightLog: WeightLog?,
    val todayWorkouts: List<WorkoutSession>,
    val todayWaistLog: WaistLog?,
    val todaySkip: DaySkipLog?,
    val profileSkipLogs: List<DaySkipLog>
)

sealed class ActiveSheet {
    data class WeightEditor(val existing: WeightLog? = null) : ActiveSheet()
    data class MealEditor(val existing: IntakeLog? = null, val defaultMealType: MealType? = null) : ActiveSheet()
    data class WaistEditor(val existing: WaistLog? = null) : ActiveSheet()
    data class ExerciseDetail(val exercise: ExerciseDef) : ActiveSheet()
    data class SessionPreview(
        val title: String,
        val category: String,
        val presetId: String?,
        val initialScale: Double,
        val coachHeadline: String,
        val coachReasons: List<String>
    ) : ActiveSheet()
    data class ManualWorkout(
        val existing: WorkoutSession? = null,
        val runOnly: Boolean = false,
        val initialExerciseId: String? = null,
        val suggestedDurationMin: Int? = null,
        val suggestedDistanceKm: Double? = null
    ) : ActiveSheet()
    data class WorkoutFeedback(val session: WorkoutSession) : ActiveSheet()
    data object SkipWorkout : ActiveSheet()
    data class ProfileManager(val editing: Profile? = null, val creatingNew: Boolean = false) : ActiveSheet()
    data class BackupExport(val profileId: String? = null) : ActiveSheet()
    data object HelpGuide : ActiveSheet()
    data object Settings : ActiveSheet()
    data class ImportActivityPreview(val format: String, val session: WorkoutSession, val durationEstimated: Boolean) : ActiveSheet()
    data class ImportJsonPreview(val payload: BackupPayload) : ActiveSheet()
}

@Immutable
data class PlayerSegment(
    val phase: String, // "work" | "rest" | "switch"
    val exerciseId: String,
    val name: String,
    val met: Double,
    val durationSec: Int,
    val cue: String,
    val sideLabel: String? = null
)

@Immutable
data class PlayerState(
    val title: String,
    val category: String,
    val presetId: String?,
    val weightKg: Double,
    val timeline: List<PlayerSegment>,
    val index: Int,
    val remainingSec: Int,
    val paused: Boolean,
    val elapsedByExercise: List<WorkoutSegment>,
    val startedAtIso: String
) {
    val current: PlayerSegment get() = timeline[index]
    val next: PlayerSegment? get() = timeline.getOrNull(index + 1)
    val liveKcal: Int get() = MetEngine.calculateSessionCalories(elapsedByExercise, weightKg).kcal
    val totalElapsedSec: Int get() = elapsedByExercise.sumOf { it.durationSec }
}

data class ToastEvent(
    val message: String,
    val undoAction: (suspend () -> Unit)? = null
)

@Immutable
data class UiState(
    val loading: Boolean = true,
    val tab: AppTab = AppTab.TODAY,
    val snapshot: LocalDatabaseSnapshot? = null,
    val metrics: DashboardMetrics? = null,
    val activeSheet: ActiveSheet? = null,
    val selectedPresetId: String = "preset-jump-rope",
    val selectedScale: Double = 1.0,
    val bodyFront: Boolean = true,
    val selectedMuscle: MuscleGroup? = null,
    val showFormulaCard: Boolean = false,
    val showCoachReasons: Boolean = false,
    val trainSubView: Int = 0, // 0=Katalog, 1=Preset, 2=Jadwal
    val trainFilter: String = "semua",
    val trainSearch: String = "",
    val trainMuscleFilter: MuscleGroup? = null,
    val historySubView: Int = 0, // 0=Grafik, 1=Sesi, 2=Berat, 3=Makan, 4=Ekspor
    val historyRangeDays: Int = 30,
    val showSmaLine: Boolean = true,
    val chartSelectedIdx: Int? = null,
    val sessionFilter: String = "semua",
    val snapshotRange: SnapshotRange = SnapshotRange.D14,
    val snapshotIncludeNotes: Boolean = false
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val db = RitmaFitDatabase.getInstance(application)
    private val repo = RitmaFitRepository(db.dao())
    private val tonePlayer = ToneCuePlayer()

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _playerState = MutableStateFlow<PlayerState?>(null)
    val playerState: StateFlow<PlayerState?> = _playerState.asStateFlow()

    private val _toasts = MutableSharedFlow<ToastEvent>(extraBufferCapacity = 4)
    val toasts: SharedFlow<ToastEvent> = _toasts.asSharedFlow()

    private val _requestEnableNotifications = MutableSharedFlow<Unit>(extraBufferCapacity = 2)
    val requestEnableNotifications: SharedFlow<Unit> = _requestEnableNotifications.asSharedFlow()

    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            repo.observeSnapshot().collect { snap ->
                if (snap == null) return@collect
                val metrics = withContext(Dispatchers.Default) { computeMetrics(snap) }
                _uiState.update {
                    it.copy(
                        loading = false,
                        snapshot = snap,
                        metrics = metrics
                    )
                }
            }
        }
    }

    private fun computeMetrics(snap: LocalDatabaseSnapshot): DashboardMetrics {
        val profile = snap.profiles.firstOrNull { it.id == snap.activeProfileId } ?: snap.profiles.first()
        val today = UnitFormatter.todayDateKey()
        val yesterday = UnitFormatter.addDays(today, -1)
        val wLogs = snap.weightLogs.filter { it.profileId == profile.id }
        val workouts = snap.workouts.filter { it.profileId == profile.id }
        val intakes = snap.intakeLogs.filter { it.profileId == profile.id }
        val waterLogs = snap.waterLogs.filter { it.profileId == profile.id }
        val waistLogs = snap.waistLogs.filter { it.profileId == profile.id }.sortedByDescending { it.dateKey }
        val schedule = snap.schedules.firstOrNull { it.profileId == profile.id }
            ?: WeeklySchedule("sched_${profile.id}", profile.id, ExerciseCatalog.defaultScheduleDays)

        val latestW = MetEngine.getLatestWeightKg(wLogs, profile.startWeightKg)
        val trend = WeightTrendEngine.analyze(wLogs, snap.settings.noiseDetectionEnabled, profile.startWeightKg)
        val tdee = TdeeAdaptiveEngine.calculate(
            profile = profile,
            trendPoints = trend.points,
            workouts = workouts,
            intakeLogs = intakes,
            enabled = snap.settings.adaptiveTdeeEnabled
        )
        val acwr = LoadAndPlateauEngine.calculateAcwr(workouts, today)
        val plateau = LoadAndPlateauEngine.detectPlateau(trend.points, profile.shortGoalKg, profile.longGoalKg)
        val muscleLoad = LoadAndPlateauEngine.calculateMuscleLoad7d(workouts, ExerciseCatalog.exercises, today)

        val weekStart = UnitFormatter.addDays(today, -6)
        val weekWeightDays = wLogs.filter { UnitFormatter.daysBetween(weekStart, it.dateKey) >= 0 && UnitFormatter.daysBetween(it.dateKey, today) >= 0 }
            .map { it.dateKey }.toSet().size
        val weekWorkouts = workouts.filter { UnitFormatter.daysBetween(weekStart, it.dateKey) >= 0 && UnitFormatter.daysBetween(it.dateKey, today) >= 0 }
        val weekDurationMin = (weekWorkouts.sumOf { it.durationSec } / 60.0).roundToInt()
        val weekKcal = weekWorkouts.sumOf { it.kcal }
        val weekDistKm = weekWorkouts.sumOf { it.distanceKm }

        val bars = (3 downTo 0).map { i ->
            val start = UnitFormatter.addDays(today, -((i * 7 + 6).toLong()))
            val end = UnitFormatter.addDays(today, -((i * 7).toLong()))
            val kcal = workouts.filter { it.dateKey in start..end }.sumOf { it.kcal }
            val lbl = if (i == 0) "7 Hr Ini" else UnitFormatter.formatShortDateId(start)
            lbl to kcal
        }

        val effectiveReadiness = if (snap.settings.readinessDateKey == today) {
            snap.settings.readinessLevel
        } else {
            ReadinessLevel.READY
        }

        val todayMeals = intakes
            .filter { it.dateKey == today }
            .sortedWith(compareBy<IntakeLog> { it.mealType.ordinal }.thenBy { it.timestampIso })
        val yesterdayMeals = intakes.filter { it.dateKey == yesterday }
        val todayIntakeKcal = todayMeals.sumOf { it.kcal }
        val todayProteinG = todayMeals.mapNotNull { it.proteinG }.sum()
        val todayBurnKcal = workouts.filter { it.dateKey == today }.sumOf { it.kcal }
        val calorieStrategy = MealTextParser.computeCalorieStrategy(
            profile = profile,
            adaptiveTdee = tdee.adaptiveTdee,
            goal = snap.settings.coachGoal,
            activeWeightKg = latestW.weightKg,
            defaultDeficitKcal = snap.settings.defaultDeficitKcal
        )
        val baseTarget = calorieStrategy.targetKcal
        val isManualTarget = calorieStrategy.isManual
        val proteinGoalG = MealTextParser.computeDailyProteinGoalG(profile, latestW.weightKg, snap.settings.coachGoal)
        val todayWaterMl = waterLogs.firstOrNull { it.dateKey == today }?.amountMl ?: 0
        val latestWaist = waistLogs.firstOrNull()
        val prevWaist = waistLogs.getOrNull(1)
        val todayWeightLog = wLogs.filter { it.dateKey == today }.maxByOrNull { it.timestampIso }
        val todayWorkouts = workouts.filter { it.dateKey == today }.sortedByDescending { it.timestampIso }
        val todayWaistLog = waistLogs.firstOrNull { it.dateKey == today }
        val profileSkipLogs = snap.settings.skipLogs
            .filter { it.profileId == profile.id }
            .sortedByDescending { it.dateKey }
        val todaySkip = profileSkipLogs.firstOrNull { it.dateKey == today }
        val weekIntakes = intakes.filter {
            UnitFormatter.daysBetween(weekStart, it.dateKey) >= 0 && UnitFormatter.daysBetween(it.dateKey, today) >= 0
        }

        val dailyGuide = RecommendationEngine.buildDailyGuide(
            profile = profile,
            weightLogs = wLogs,
            workouts = workouts,
            trend = trend,
            tdee = tdee,
            acwr = acwr,
            plateau = plateau,
            muscleLoad = muscleLoad,
            schedule = schedule,
            todayKey = today,
            weekWeightDaysCount = weekWeightDays,
            weekSessionsCount = weekWorkouts.size,
            weekDistanceKm = weekDistKm,
            coachGoal = snap.settings.coachGoal,
            readiness = effectiveReadiness,
            todayIntakeKcal = todayIntakeKcal,
            todayMealsCount = todayMeals.size,
            calorieTargetKcal = baseTarget,
            todayProteinG = todayProteinG,
            proteinGoalG = proteinGoalG,
            todayWaterMl = todayWaterMl,
            waterGoalMl = profile.dailyWaterGoalMl,
            skipLogs = snap.settings.skipLogs,
            notifEnabled = snap.settings.notifEnabled,
            hasDumbbell = snap.settings.hasDumbbell,
            hasJumpRope = snap.settings.hasJumpRope,
            hasTummyTrimmer = snap.settings.hasTummyTrimmer,
            weekIntakeLogs = weekIntakes
        )

        return DashboardMetrics(
            profile = profile,
            todayKey = today,
            weightLogs = wLogs,
            workouts = workouts,
            intakeLogs = intakes,
            waterLogs = waterLogs,
            waistLogs = waistLogs,
            schedule = schedule,
            latestWeight = latestW,
            trend = trend,
            tdee = tdee,
            acwr = acwr,
            plateau = plateau,
            muscleLoad = muscleLoad,
            dailyGuide = dailyGuide,
            effectiveReadiness = effectiveReadiness,
            weekWeightDaysCount = weekWeightDays,
            weekSessionsCount = weekWorkouts.size,
            weekDurationMin = weekDurationMin,
            weekKcal = weekKcal,
            weekDistanceKm = weekDistKm,
            fourWeeksBurn = bars,
            todayMeals = todayMeals,
            yesterdayMeals = yesterdayMeals,
            todayIntakeKcal = todayIntakeKcal,
            todayProteinG = todayProteinG,
            todayBurnKcal = todayBurnKcal,
            baseCalorieTargetKcal = baseTarget,
            calorieTargetIsManual = isManualTarget,
            calorieStrategy = calorieStrategy,
            dailyProteinGoalG = proteinGoalG,
            todayWaterMl = todayWaterMl,
            latestWaist = latestWaist,
            previousWaist = prevWaist,
            todayWeightLog = todayWeightLog,
            todayWorkouts = todayWorkouts,
            todayWaistLog = todayWaistLog,
            todaySkip = todaySkip,
            profileSkipLogs = profileSkipLogs
        )
    }

    private fun emitToast(msg: String, undo: (suspend () -> Unit)? = null) {
        _toasts.tryEmit(ToastEvent(msg, undo))
    }

    // === Navigation & UI toggles ===
    fun selectTab(tab: AppTab) = _uiState.update { it.copy(tab = tab) }
    fun openSheet(sheet: ActiveSheet?) = _uiState.update { it.copy(activeSheet = sheet) }
    fun selectPreset(id: String) = _uiState.update { it.copy(selectedPresetId = id) }
    fun selectScale(scale: Double) = _uiState.update { it.copy(selectedScale = scale) }
    fun setBodySide(front: Boolean) = _uiState.update { it.copy(bodyFront = front) }
    fun toggleFormulaCard() = _uiState.update { it.copy(showFormulaCard = !it.showFormulaCard) }
    fun toggleCoachReasons() = _uiState.update { it.copy(showCoachReasons = !it.showCoachReasons) }
    fun toggleSimpleMode() = updateSettings { it.copy(simpleMode = !it.simpleMode) }
    fun openTrainPresets() = _uiState.update { it.copy(tab = AppTab.TRAIN, trainSubView = 1) }

    fun skipOnboarding() {
        updateSettings { it.copy(onboardingCompleted = true) }
    }

    fun completeOnboarding(
        name: String,
        age: Int,
        heightCm: Double,
        sex: Sex,
        activityLevel: ActivityLevel,
        currentWeightKg: Double,
        goalWeightKg: Double,
        coachGoal: CoachGoal,
        hasDumbbell: Boolean,
        hasJumpRope: Boolean,
        hasTummyTrimmer: Boolean,
        clearDemo: Boolean
    ) {
        val snap = _uiState.value.snapshot ?: return
        val curProfile = _uiState.value.metrics?.profile ?: return
        val cleanName = name.trim().ifBlank { curProfile.name }
        val safeAge = age.coerceIn(12, 100)
        val safeHeight = heightCm.coerceIn(110.0, 230.0)
        val safeCurrent = currentWeightKg.coerceIn(30.0, 250.0)
        val safeGoal = goalWeightKg.coerceIn(30.0, 250.0)
        val diff = safeCurrent - safeGoal
        val shortGoal = if (kotlin.math.abs(diff) > 4.0) {
            ((safeCurrent - diff * 0.45) * 10.0).roundToInt() / 10.0
        } else {
            safeGoal
        }
        val newBaseline = TdeeAdaptiveEngine.calculateBaselineTdee(
            safeCurrent, safeHeight, safeAge, sex, activityLevel
        )

        viewModelScope.launch {
            if (clearDemo && snap.hasDemoData) {
                repo.clearDemoData()
            }
            val updatedProfile = curProfile.copy(
                name = cleanName,
                age = safeAge,
                heightCm = safeHeight,
                sex = sex,
                activityLevel = activityLevel,
                startWeightKg = safeCurrent,
                shortGoalKg = shortGoal,
                longGoalKg = safeGoal,
                baselineTdee = newBaseline
            )
            repo.upsertProfile(updatedProfile, activate = true)

            val today = UnitFormatter.todayDateKey()
            val hasWeightToday = !clearDemo && _uiState.value.metrics?.todayWeightLog != null
            if (!hasWeightToday) {
                repo.upsertWeight(
                    WeightLog(
                        id = UnitFormatter.createId("w"),
                        profileId = updatedProfile.id,
                        dateKey = today,
                        timestampIso = UnitFormatter.nowIso(),
                        weightKg = ((safeCurrent * 1000.0).roundToInt() / 1000.0),
                        bowelMovement = true,
                        urinated = true,
                        note = "Berat awal"
                    )
                )
            }
            val nextSettings = snap.settings.copy(
                onboardingCompleted = true,
                coachGoal = coachGoal,
                hasDumbbell = hasDumbbell,
                hasJumpRope = hasJumpRope,
                hasTummyTrimmer = hasTummyTrimmer,
                simpleMode = true
            )
            repo.saveSettings(nextSettings)
            ReminderScheduler.syncAll(getApplication(), nextSettings)
            emitToast("Selamat datang, $cleanName! Target kalori awal: ~$newBaseline kkal/hr.")
        }
    }

    fun saveTodaySkip(reason: SkipReason, note: String) {
        val m = _uiState.value.metrics ?: return
        val prevSettings = _uiState.value.snapshot?.settings ?: AppSettings()
        val prevLogs = prevSettings.skipLogs
        val entry = DaySkipLog(
            profileId = m.profile.id,
            dateKey = m.todayKey,
            reason = reason,
            note = note.trim()
        )
        val updatedLogs = (prevLogs.filterNot { it.profileId == m.profile.id && it.dateKey == m.todayKey } + entry)
            .takeLast(90)
        val updatedSettings = prevSettings.copy(skipLogs = updatedLogs)
        viewModelScope.launch {
            repo.saveSettings(updatedSettings)
            ReminderScheduler.syncAll(getApplication(), updatedSettings)
            openSheet(null)
            emitToast("Izin/istirahat hari ini dicatat. Coach akan sesuaikan rencana besok.") {
                repo.saveSettings(prevSettings)
                ReminderScheduler.syncAll(getApplication(), prevSettings)
            }
        }
    }

    fun clearTodaySkip() {
        val m = _uiState.value.metrics ?: return
        val prevSettings = _uiState.value.snapshot?.settings ?: AppSettings()
        val updatedLogs = prevSettings.skipLogs.filterNot { it.profileId == m.profile.id && it.dateKey == m.todayKey }
        val updatedSettings = prevSettings.copy(skipLogs = updatedLogs)
        viewModelScope.launch {
            repo.saveSettings(updatedSettings)
            ReminderScheduler.syncAll(getApplication(), updatedSettings)
            openSheet(null)
            emitToast("Skip hari ini dibatalkan. Semangat latihan!") {
                repo.saveSettings(prevSettings)
                ReminderScheduler.syncAll(getApplication(), prevSettings)
            }
        }
    }

    fun deleteSkipLog(skip: DaySkipLog) {
        val prevSettings = _uiState.value.snapshot?.settings ?: AppSettings()
        val updatedLogs = prevSettings.skipLogs.filterNot { it.profileId == skip.profileId && it.dateKey == skip.dateKey }
        val updatedSettings = prevSettings.copy(skipLogs = updatedLogs)
        viewModelScope.launch {
            repo.saveSettings(updatedSettings)
            ReminderScheduler.syncAll(getApplication(), updatedSettings)
            emitToast("Catatan istirahat dihapus.") {
                repo.saveSettings(prevSettings)
                ReminderScheduler.syncAll(getApplication(), prevSettings)
            }
        }
    }

    fun saveFavoriteMeal(label: String, kcal: Int, proteinG: Double?) {
        val cleanLabel = label.trim()
        if (cleanLabel.isBlank() || kcal <= 0) return
        val prevSettings = _uiState.value.snapshot?.settings ?: AppSettings()
        val item = SavedMealTemplate(
            id = UnitFormatter.createId("fav"),
            label = cleanLabel,
            kcal = kcal.coerceIn(1, 5000),
            proteinG = proteinG?.coerceIn(0.1, 300.0)
        )
        val deduped = prevSettings.favoriteMeals.filterNot { it.label.equals(cleanLabel, ignoreCase = true) }
        val updated = prevSettings.copy(favoriteMeals = (listOf(item) + deduped).take(24))
        viewModelScope.launch {
            repo.saveSettings(updated)
            emitToast("\"$cleanLabel\" disimpan ke Menu Favoritku.")
        }
    }

    fun deleteFavoriteMeal(id: String) {
        val prevSettings = _uiState.value.snapshot?.settings ?: AppSettings()
        val updated = prevSettings.copy(favoriteMeals = prevSettings.favoriteMeals.filterNot { it.id == id })
        viewModelScope.launch {
            repo.saveSettings(updated)
            emitToast("Menu favorit dihapus.") { repo.saveSettings(prevSettings) }
        }
    }

    fun setCoachGoal(goal: CoachGoal) {
        updateSettings { it.copy(coachGoal = goal) }
    }

    fun setTodayReadiness(level: ReadinessLevel) {
        val today = UnitFormatter.todayDateKey()
        updateSettings { it.copy(readinessDateKey = today, readinessLevel = level) }
    }

    fun executeCoachAction(action: RecommendationEngine.CoachAction) {
        val m = _uiState.value.metrics
        when (action.type) {
            RecommendationEngine.ActionType.START_PRESET -> {
                val pId = action.presetId ?: return
                val preset = ExerciseCatalog.findPreset(pId)
                openPresetPreview(preset, action.scale)
            }
            RecommendationEngine.ActionType.OPEN_EXERCISE -> {
                val exId = action.exerciseId ?: return
                val ex = ExerciseCatalog.findById(exId) ?: return
                openSheet(ActiveSheet.ExerciseDetail(ex))
            }
            RecommendationEngine.ActionType.LOG_WEIGHT -> openSheet(ActiveSheet.WeightEditor(m?.todayWeightLog))
            RecommendationEngine.ActionType.EDIT_WEIGHT -> openSheet(ActiveSheet.WeightEditor(m?.todayWeightLog))
            RecommendationEngine.ActionType.LOG_MEAL -> openSheet(ActiveSheet.MealEditor())
            RecommendationEngine.ActionType.LOG_WATER -> {
                adjustWater(250)
                emitToast("+250 ml air minum dicatat!")
            }
            RecommendationEngine.ActionType.LOG_WAIST -> openSheet(ActiveSheet.WaistEditor(m?.todayWaistLog))
            RecommendationEngine.ActionType.LOG_RUN -> {
                val remKm = if (m != null) {
                    (m.profile.weeklyDistanceGoalKm - m.weekDistanceKm).coerceIn(1.5, 6.0)
                } else 3.0
                val roundedKm = (remKm * 2.0).roundToInt() / 2.0
                openSheet(
                    ActiveSheet.ManualWorkout(
                        runOnly = true,
                        suggestedDurationMin = action.estimatedMinutes.takeIf { it > 0 } ?: 25,
                        suggestedDistanceKm = roundedKm
                    )
                )
            }
            RecommendationEngine.ActionType.SKIP_WORKOUT -> openSheet(ActiveSheet.SkipWorkout)
            RecommendationEngine.ActionType.FILTER_MUSCLE -> {
                val mg = action.muscleGroup ?: return
                jumpToMuscleExercises(mg)
            }
            RecommendationEngine.ActionType.OPEN_SETTINGS -> openSheet(ActiveSheet.Settings)
            RecommendationEngine.ActionType.ENABLE_REMINDERS -> {
                _requestEnableNotifications.tryEmit(Unit)
            }
        }
    }

    fun openExerciseById(id: String) {
        val ex = ExerciseCatalog.findById(id) ?: return
        openSheet(ActiveSheet.ExerciseDetail(ex))
    }

    fun setTrainSubView(v: Int) = _uiState.update { it.copy(trainSubView = v) }
    fun setTrainFilter(f: String) = _uiState.update { it.copy(trainFilter = f) }
    fun setTrainSearch(q: String) = _uiState.update { it.copy(trainSearch = q) }
    fun clearMuscleFilter() = _uiState.update { it.copy(trainMuscleFilter = null) }
    fun setHistorySubView(v: Int) = _uiState.update { it.copy(historySubView = v, chartSelectedIdx = null) }
    fun setHistoryRangeDays(d: Int) = _uiState.update { it.copy(historyRangeDays = d, chartSelectedIdx = null) }
    fun toggleSmaLine() = _uiState.update { it.copy(showSmaLine = !it.showSmaLine) }
    fun selectChartPoint(i: Int) = _uiState.update { it.copy(chartSelectedIdx = i) }
    fun setSessionFilter(f: String) = _uiState.update { it.copy(sessionFilter = f) }
    fun setSnapshotRange(r: SnapshotRange) = _uiState.update { it.copy(snapshotRange = r) }
    fun toggleSnapshotIncludeNotes() = _uiState.update { it.copy(snapshotIncludeNotes = !it.snapshotIncludeNotes) }

    fun selectMuscle(mg: MuscleGroup) = _uiState.update { st ->
        val next = if (st.selectedMuscle == mg) null else mg
        val nextFront = when (mg) {
            MuscleGroup.PUNGGUNG, MuscleGroup.GLUTE -> false
            MuscleGroup.DADA, MuscleGroup.CORE -> true
            else -> st.bodyFront
        }
        st.copy(selectedMuscle = next, bodyFront = nextFront)
    }

    fun jumpToMuscleExercises(mg: MuscleGroup) = _uiState.update {
        it.copy(tab = AppTab.TRAIN, trainSubView = 0, trainFilter = "semua", trainMuscleFilter = mg)
    }

    fun notifyCopied() = emitToast("Ringkasan berhasil disalin")
    fun notifyMessage(msg: String) = emitToast(msg)

    fun buildSnapshotText(): String {
        val st = _uiState.value
        val m = st.metrics ?: return ""
        return SnapshotExporter.generate(
            range = st.snapshotRange,
            includeNotes = st.snapshotIncludeNotes,
            profile = m.profile,
            trend = m.trend,
            workouts = m.workouts,
            weightLogs = m.weightLogs,
            acwr = m.acwr,
            todayKey = m.todayKey,
            intakeLogs = m.intakeLogs,
            waterLogs = m.waterLogs,
            waistLogs = m.waistLogs,
            calorieTargetKcal = m.baseCalorieTargetKcal
        )
    }

    fun handleNotificationIntent(openSheet: String?, openTab: String?) {
        when (openTab) {
            "train" -> selectTab(AppTab.TRAIN)
            "history" -> selectTab(AppTab.HISTORY)
            "today" -> selectTab(AppTab.TODAY)
        }
        when (openSheet) {
            "weight" -> {
                selectTab(AppTab.TODAY)
                openSheet(ActiveSheet.WeightEditor())
            }
            "meal" -> {
                selectTab(AppTab.TODAY)
                openSheet(ActiveSheet.MealEditor())
            }
            "waist" -> {
                selectTab(AppTab.TODAY)
                openSheet(ActiveSheet.WaistEditor())
            }
        }
    }

    // === Weight CRUD + Undo ===
    fun saveWeight(
        existing: WeightLog?,
        weightKg: Double,
        dateKey: String,
        timeStr: String,
        bowelMovement: Boolean,
        urinated: Boolean,
        highSaltCarb: Boolean,
        note: String
    ) {
        val profile = _uiState.value.metrics?.profile ?: return
        viewModelScope.launch {
            val saved = if (existing != null) {
                existing.copy(
                    weightKg = ((weightKg * 1000.0).roundToInt() / 1000.0),
                    dateKey = dateKey,
                    timestampIso = UnitFormatter.combineLocalDateTimeIso(dateKey, timeStr),
                    bowelMovement = bowelMovement,
                    urinated = urinated,
                    highSaltCarb = highSaltCarb,
                    note = note.trim()
                )
            } else {
                WeightLog(
                    id = UnitFormatter.createId("w"),
                    profileId = profile.id,
                    dateKey = dateKey,
                    timestampIso = UnitFormatter.combineLocalDateTimeIso(dateKey, timeStr),
                    weightKg = ((weightKg * 1000.0).roundToInt() / 1000.0),
                    bowelMovement = bowelMovement,
                    urinated = urinated,
                    highSaltCarb = highSaltCarb,
                    note = note.trim()
                )
            }
            repo.upsertWeight(saved)
            openSheet(null)
            val label = UnitFormatter.formatWeight(saved.weightKg, profile.weightUnit)
            emitToast(
                if (existing != null) "Log berat diperbarui." else "Berat $label tersimpan."
            ) {
                if (existing != null) repo.upsertWeight(existing) else repo.deleteWeight(saved.id)
            }
        }
    }

    fun deleteWeight(log: WeightLog) {
        viewModelScope.launch {
            repo.deleteWeight(log.id)
            openSheet(null)
            emitToast("Log berat dihapus.") { repo.upsertWeight(log) }
        }
    }

    // === Workout CRUD + Undo ===
    fun saveManualWorkout(
        existing: WorkoutSession?,
        title: String,
        exerciseId: String,
        dateKey: String,
        durationMin: Int,
        distanceKm: Double,
        rpe: Int,
        hrOverrideKcal: Int?,
        notes: String
    ) {
        val m = _uiState.value.metrics ?: return
        val ex = ExerciseCatalog.findById(exerciseId) ?: ExerciseCatalog.exercises.first()
        val durSec = max(60, durationMin * 60)
        val isRunningActivity = ex.id == "jogging-lari" || ex.id == "brisk-walk"
        val cal = if (isRunningActivity && distanceKm > 0.0 && hrOverrideKcal == null) {
            MetEngine.estimateRunCalories(distanceKm, durSec, m.latestWeight.weightKg)
        } else {
            MetEngine.calculateCalories(ex.met, m.latestWeight.weightKg, durSec, hrOverrideKcal)
        }

        val item = WorkoutSession(
            id = existing?.id ?: UnitFormatter.createId("sess"),
            profileId = m.profile.id,
            dateKey = dateKey,
            timestampIso = existing?.timestampIso ?: UnitFormatter.combineLocalDateTimeIso(dateKey, UnitFormatter.toLocalTimeStr(UnitFormatter.nowIso())),
            title = title.trim().ifBlank { "Sesi Latihan" },
            type = if (isRunningActivity && distanceKm > 0.0) "run" else "workout",
            category = ex.category.name.lowercase(),
            exerciseId = ex.id,
            durationSec = durSec,
            distanceKm = distanceKm,
            elevationGainM = existing?.elevationGainM ?: 0,
            elevationLossM = existing?.elevationLossM ?: 0,
            kcal = cal.kcal,
            avgMet = cal.metUsed,
            weightKgUsed = m.latestWeight.weightKg,
            rpe = rpe.coerceIn(1, 10),
            hrOverrideKcal = hrOverrideKcal,
            exercises = listOf(WorkoutSegment(ex.id, ex.name, cal.metUsed, durSec)),
            trackpoints = existing?.trackpoints.orEmpty(),
            notes = notes.trim(),
            source = existing?.source ?: "manual"
        )
        viewModelScope.launch {
            repo.upsertWorkout(item)
            openSheet(null)
            emitToast(
                if (existing != null) "Sesi diperbarui." else "Sesi tersimpan (${item.kcal} kkal)."
            ) {
                if (existing != null) repo.upsertWorkout(existing) else repo.deleteWorkout(item.id)
            }
        }
    }

    fun deleteWorkout(session: WorkoutSession) {
        viewModelScope.launch {
            repo.deleteWorkout(session.id)
            openSheet(null)
            emitToast("Sesi latihan dihapus.") { repo.upsertWorkout(session) }
        }
    }

    // === Meal / Water / Waist CRUD + Undo ===
    fun saveMeal(
        existing: IntakeLog?,
        mealType: MealType,
        label: String,
        kcal: Int,
        proteinG: Double?,
        dateKey: String
    ) {
        val m = _uiState.value.metrics ?: return
        if (kcal <= 0) {
            emitToast("Masukkan jumlah kalori lebih dari 0.")
            return
        }
        val cleanDate = dateKey.trim().ifBlank { m.todayKey }
        val item = IntakeLog(
            id = existing?.id ?: UnitFormatter.createId("meal"),
            profileId = m.profile.id,
            dateKey = cleanDate,
            kcal = kcal.coerceIn(1, 8000),
            isDemo = false,
            mealType = mealType,
            label = label.trim(),
            proteinG = proteinG?.coerceIn(0.1, 400.0),
            timestampIso = existing?.timestampIso?.ifBlank { UnitFormatter.nowIso() } ?: UnitFormatter.nowIso()
        )
        viewModelScope.launch {
            repo.upsertIntake(item)
            openSheet(null)
            emitToast(
                if (existing != null) "Catatan makan diperbarui." else "${item.kcal} kkal tersimpan."
            ) {
                if (existing != null) repo.upsertIntake(existing) else repo.deleteIntake(item.id)
            }
        }
    }

    fun saveParsedMeals(items: List<MealTextParser.ParsedMealItem>, mealType: MealType, dateKey: String) {
        val m = _uiState.value.metrics ?: return
        if (items.isEmpty()) return
        val cleanDate = dateKey.trim().ifBlank { m.todayKey }
        val now = UnitFormatter.nowIso()
        val logs = items.mapIndexed { idx, p ->
            IntakeLog(
                id = UnitFormatter.createId("meal_$idx"),
                profileId = m.profile.id,
                dateKey = cleanDate,
                kcal = p.kcal.coerceIn(1, 8000),
                isDemo = false,
                mealType = mealType,
                label = p.label.trim(),
                proteinG = p.proteinG?.coerceIn(0.1, 400.0),
                timestampIso = now
            )
        }
        viewModelScope.launch {
            repo.upsertIntakes(logs)
            openSheet(null)
            emitToast("${logs.size} menu (${logs.sumOf { it.kcal }} kkal) tersimpan.") {
                logs.forEach { repo.deleteIntake(it.id) }
            }
        }
    }

    fun copyYesterdayMeals() {
        val m = _uiState.value.metrics ?: return
        if (m.yesterdayMeals.isEmpty()) return
        val now = UnitFormatter.nowIso()
        val copied = m.yesterdayMeals.mapIndexed { idx, src ->
            src.copy(
                id = UnitFormatter.createId("copy_$idx"),
                dateKey = m.todayKey,
                isDemo = false,
                timestampIso = now
            )
        }
        viewModelScope.launch {
            repo.upsertIntakes(copied)
            emitToast("Makan kemarin disalin (${copied.sumOf { it.kcal }} kkal).") {
                copied.forEach { repo.deleteIntake(it.id) }
            }
        }
    }

    fun deleteMeal(log: IntakeLog) {
        viewModelScope.launch {
            repo.deleteIntake(log.id)
            openSheet(null)
            emitToast("Catatan makan dihapus.") { repo.upsertIntake(log) }
        }
    }

    fun adjustWater(deltaMl: Int) {
        val m = _uiState.value.metrics ?: return
        val existing = m.waterLogs.firstOrNull { it.dateKey == m.todayKey }
        val nextAmount = ((existing?.amountMl ?: 0) + deltaMl).coerceIn(0, 10000)
        val item = WaterLog(
            id = existing?.id ?: UnitFormatter.createId("water"),
            profileId = m.profile.id,
            dateKey = m.todayKey,
            amountMl = nextAmount,
            isDemo = false
        )
        viewModelScope.launch {
            repo.upsertWater(item)
        }
    }

    fun saveWaist(existing: WaistLog?, waistCm: Double, dateKey: String, note: String) {
        val m = _uiState.value.metrics ?: return
        if (!waistCm.isFinite() || waistCm < 35.0 || waistCm > 220.0) {
            emitToast("Masukkan lingkar pinggang valid (35–220 cm).")
            return
        }
        val rounded = (waistCm * 10.0).roundToInt() / 10.0
        val item = WaistLog(
            id = existing?.id ?: UnitFormatter.createId("waist"),
            profileId = m.profile.id,
            dateKey = dateKey.trim().ifBlank { m.todayKey },
            waistCm = rounded,
            note = note.trim(),
            isDemo = false
        )
        viewModelScope.launch {
            repo.upsertWaist(item)
            openSheet(null)
            emitToast("Pinggang ${String.format(java.util.Locale.US, "%.1f", rounded)} cm tersimpan.") {
                if (existing != null) repo.upsertWaist(existing) else repo.deleteWaist(item.id)
            }
        }
    }

    fun deleteWaist(log: WaistLog) {
        viewModelScope.launch {
            repo.deleteWaist(log.id)
            emitToast("Catatan pinggang dihapus.") { repo.upsertWaist(log) }
        }
    }

    // === Profile & Settings ===
    fun switchProfile(id: String) {
        viewModelScope.launch {
            repo.saveActiveProfile(id)
            openSheet(null)
            val pName = _uiState.value.snapshot?.profiles?.firstOrNull { it.id == id }?.name.orEmpty()
            emitToast("Profil aktif: $pName")
        }
    }

    fun saveProfile(
        existing: Profile?,
        name: String,
        age: Int,
        sex: Sex,
        activityLevel: ActivityLevel,
        heightCm: Double,
        startKg: Double,
        cp1Kg: Double,
        cp2Kg: Double,
        baselineTdee: Int,
        estIntake: Int?
    ) {
        val cleanName = name.trim()
        if (cleanName.isBlank()) {
            emitToast("Nama profil wajib diisi.")
            return
        }
        val activeUnitW = _uiState.value.metrics?.profile?.weightUnit ?: WeightUnit.KG
        val activeUnitD = _uiState.value.metrics?.profile?.distanceUnit ?: DistanceUnit.KM
        val profile = existing?.copy(
            name = cleanName, age = age.coerceIn(10, 110), sex = sex,
            activityLevel = activityLevel,
            heightCm = heightCm.coerceIn(100.0, 240.0), startWeightKg = startKg,
            shortGoalKg = cp1Kg, longGoalKg = cp2Kg,
            baselineTdee = baselineTdee.coerceIn(1000, 6000),
            estimatedDailyIntakeKcal = estIntake
        ) ?: Profile(
            id = UnitFormatter.createId("prof"),
            name = cleanName, age = age.coerceIn(10, 110), sex = sex,
            activityLevel = activityLevel,
            heightCm = heightCm.coerceIn(100.0, 240.0), startWeightKg = startKg,
            shortGoalKg = cp1Kg, longGoalKg = cp2Kg,
            baselineTdee = baselineTdee.coerceIn(1000, 6000),
            estimatedDailyIntakeKcal = estIntake,
            weightUnit = activeUnitW, distanceUnit = activeUnitD,
            createdAtIso = UnitFormatter.nowIso()
        )
        viewModelScope.launch {
            repo.upsertProfile(profile, activate = existing == null)
            openSheet(if (existing != null) ActiveSheet.ProfileManager() else null)
            emitToast(if (existing != null) "Profil diperbarui." else "Profil $cleanName dibuat.")
        }
    }

    fun deleteProfile(id: String) {
        viewModelScope.launch {
            repo.deleteProfile(id)
            emitToast("Profil dihapus.")
        }
    }

    fun setWeightUnit(unit: WeightUnit) {
        val p = _uiState.value.metrics?.profile ?: return
        viewModelScope.launch { repo.upsertProfile(p.copy(weightUnit = unit)) }
    }

    fun setDistanceUnit(unit: DistanceUnit) {
        val p = _uiState.value.metrics?.profile ?: return
        viewModelScope.launch { repo.upsertProfile(p.copy(distanceUnit = unit)) }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val cur = _uiState.value.snapshot?.settings ?: AppSettings()
        val updated = transform(cur)
        viewModelScope.launch {
            repo.saveSettings(updated)
            ReminderScheduler.syncAll(getApplication(), updated)
        }
    }

    fun sendTestNotification() {
        val ok = ReminderScheduler.sendTestNotification(getApplication())
        emitToast(if (ok) "Tes notifikasi dikirim." else "Izinkan notifikasi dulu di perangkat.")
    }

    fun saveWeeklyGoals(
        wGoal: Int,
        sGoal: Int,
        dGoalKm: Double,
        estIntake: Int?,
        dailyCalorieTargetKcal: Int?,
        dailyProteinGoalG: Int?,
        dailyWaterGoalMl: Int
    ) {
        val p = _uiState.value.metrics?.profile ?: return
        viewModelScope.launch {
            repo.upsertProfile(
                p.copy(
                    weeklyWeightLogsGoal = wGoal.coerceIn(1, 7),
                    weeklySessionsGoal = sGoal.coerceIn(1, 14),
                    weeklyDistanceGoalKm = dGoalKm.coerceAtLeast(1.0),
                    estimatedDailyIntakeKcal = estIntake,
                    dailyCalorieTargetKcal = dailyCalorieTargetKcal?.coerceIn(900, 6000),
                    dailyProteinGoalG = dailyProteinGoalG?.coerceIn(30, 350),
                    dailyWaterGoalMl = dailyWaterGoalMl.coerceIn(500, 6000)
                )
            )
            emitToast("Target diperbarui.")
        }
    }

    fun resetBaselineTdee() {
        val m = _uiState.value.metrics ?: return
        val newBase = TdeeAdaptiveEngine.calculateBaselineTdee(
            m.latestWeight.weightKg,
            m.profile.heightCm,
            m.profile.age,
            m.profile.sex,
            m.profile.activityLevel
        )
        viewModelScope.launch {
            repo.upsertProfile(m.profile.copy(baselineTdee = newBase))
            emitToast("Baseline TDEE di-reset ke $newBase kkal (${m.profile.activityLevel.labelId}).")
        }
    }

    fun clearDemoData() {
        viewModelScope.launch {
            val prev = repo.clearDemoData()
            openSheet(null)
            emitToast("Data demo dihapus.") {
                repo.applyFullReplace(prev)
            }
        }
    }

    fun updateScheduleDay(dayIndex: Int, presetId: String) {
        val sched = _uiState.value.metrics?.schedule ?: return
        val updatedDays = sched.days.map {
            if (it.dayIndex == dayIndex) DaySchedule(dayIndex, presetId, it.note) else it
        }
        viewModelScope.launch {
            repo.upsertSchedule(sched.copy(days = updatedDays))
            emitToast("Jadwal ${UnitFormatter.DAY_NAMES_ID.getOrElse(dayIndex) { "" }} diperbarui.")
        }
    }

    // === Guided Session Player ===
    fun openPresetPreview(preset: RoutinePreset, scale: Double = 1.0) {
        val guide = _uiState.value.metrics?.dailyGuide
        val s = _uiState.value.snapshot?.settings
        val hasD = s?.hasDumbbell ?: false
        val hasJ = s?.hasJumpRope ?: false
        val hasT = s?.hasTummyTrimmer ?: false
        val adaptedTitle = ExerciseCatalog.adaptedPresetTitle(preset, hasD, hasJ, hasT)
        val adaptedDesc = ExerciseCatalog.adaptedPresetDescription(preset, hasD, hasJ, hasT)
        val isCoachPick = guide?.primaryAction?.presetId == preset.id
        openSheet(
            ActiveSheet.SessionPreview(
                title = adaptedTitle,
                category = preset.category.name.lowercase(),
                presetId = preset.id,
                initialScale = scale,
                coachHeadline = if (isCoachPick) guide?.headline.orEmpty() else adaptedDesc,
                coachReasons = if (isCoachPick && guide != null && guide.reasons.isNotEmpty()) {
                    guide.reasons
                } else {
                    listOf(
                        adaptedDesc,
                        "Gerakan otomatis disesuaikan dengan alat yang kamu miliki, dan bisa diubah sebelum mulai."
                    )
                }
            )
        )
    }

    fun startCustomSession(
        title: String,
        category: String,
        presetId: String?,
        steps: List<SessionTimelineStep>
    ) {
        if (steps.isEmpty()) return
        openSheet(null)
        startSession(title, category, steps, presetId)
    }

    fun startPreset(preset: RoutinePreset, scale: Double = 1.0) {
        val s = _uiState.value.snapshot?.settings
        val hasD = s?.hasDumbbell ?: false
        val hasJ = s?.hasJumpRope ?: false
        val hasT = s?.hasTummyTrimmer ?: false
        val steps = ExerciseCatalog.buildAdaptedSessionSteps(
            preset = preset,
            scale = scale,
            hasDumbbell = hasD,
            hasJumpRope = hasJ,
            hasTummyTrimmer = hasT
        )
        val title = ExerciseCatalog.adaptedPresetTitle(preset, hasD, hasJ, hasT)
        startSession(title, preset.category.name.lowercase(), steps, preset.id)
    }

    fun startSingleExercise(ex: ExerciseDef) {
        val steps = (1..3).map { i ->
            SessionTimelineStep(
                exerciseId = ex.id, name = ex.name, category = ex.category, met = ex.met,
                unilateral = ex.unilateral, workSec = ex.defaultWorkSec,
                restSec = if (i < 3) ex.defaultRestSec else 0, cue = ex.cue
            )
        }
        openSheet(null)
        startSession("${ex.name} (3 Set)", ex.category.name.lowercase(), steps, null)
    }

    private fun startSession(
        title: String,
        category: String,
        steps: List<SessionTimelineStep>,
        presetId: String?
    ) {
        val m = _uiState.value.metrics ?: return
        if (steps.isEmpty()) return
        val switchSec = _uiState.value.snapshot?.settings?.autoSwitchSideSec ?: 3
        val timeline = mutableListOf<PlayerSegment>()
        val firstStep = steps.first()
        timeline.add(
            PlayerSegment(
                phase = "prep",
                exerciseId = firstStep.exerciseId,
                name = "Bersiap: ${firstStep.name}",
                met = 1.5,
                durationSec = 5,
                cue = "Letakkan HP di posisi nyaman & ambil posisi awal."
            )
        )
        for (s in steps) {
            if (s.unilateral) {
                timeline.add(PlayerSegment("work", s.exerciseId, "${s.name} (Kiri)", s.met, max(10, s.workSec), s.cue, "Sisi Kiri"))
                timeline.add(PlayerSegment("switch", s.exerciseId, "Ganti ke Sisi Kanan", 1.5, switchSec, "Bersiap putar posisi tubuh.", "Transisi"))
                timeline.add(PlayerSegment("work", s.exerciseId, "${s.name} (Kanan)", s.met, max(10, s.workSec), s.cue, "Sisi Kanan"))
            } else {
                timeline.add(PlayerSegment("work", s.exerciseId, s.name, s.met, max(10, s.workSec), s.cue))
            }
            if (s.restSec > 0) {
                timeline.add(PlayerSegment("rest", s.exerciseId, "Istirahat & Atur Napas", 1.6, s.restSec, "Minum seteguk air jika perlu."))
            }
        }
        if (timeline.size > 1 && timeline.last().phase == "rest") timeline.removeAt(timeline.lastIndex)

        val player = PlayerState(
            title = title, category = category, presetId = presetId,
            weightKg = m.latestWeight.weightKg, timeline = timeline,
            index = 0, remainingSec = timeline.first().durationSec,
            paused = false, elapsedByExercise = emptyList(),
            startedAtIso = UnitFormatter.nowIso()
        )
        _playerState.value = player
        tonePlayer.play(ToneCuePlayer.CueKind.TICK, _uiState.value.snapshot?.settings?.soundEnabled ?: true)
        startTicker()
    }

    private fun startTicker() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val p = _playerState.value ?: break
                if (p.paused) continue
                val seg = p.current
                val nextElapsed = if (seg.phase == "work") {
                    val last = p.elapsedByExercise.lastOrNull()
                    if (last != null && last.exerciseId == seg.exerciseId) {
                        p.elapsedByExercise.dropLast(1) + last.copy(durationSec = last.durationSec + 1)
                    } else {
                        p.elapsedByExercise + WorkoutSegment(seg.exerciseId, seg.name, seg.met, 1)
                    }
                } else p.elapsedByExercise

                val nextRem = p.remainingSec - 1
                val soundOn = _uiState.value.snapshot?.settings?.soundEnabled ?: true
                if (nextRem in 1..3 && seg.phase != "switch") {
                    tonePlayer.play(ToneCuePlayer.CueKind.TICK, soundOn)
                }
                if (nextRem <= 0) {
                    _playerState.value = p.copy(elapsedByExercise = nextElapsed)
                    advanceSegment(1)
                } else {
                    _playerState.value = p.copy(remainingSec = nextRem, elapsedByExercise = nextElapsed)
                }
            }
        }
    }

    fun togglePlayerPause() = _playerState.update { p ->
        p?.copy(paused = !p.paused)
    }

    fun advanceSegment(delta: Int) {
        val p = _playerState.value ?: return
        val nextIdx = p.index + delta
        if (nextIdx < 0) {
            _playerState.value = p.copy(index = 0, remainingSec = p.timeline[0].durationSec)
        } else if (nextIdx >= p.timeline.size) {
            finishPlayer(discard = false)
        } else {
            val seg = p.timeline[nextIdx]
            val soundOn = _uiState.value.snapshot?.settings?.soundEnabled ?: true
            val kind = when (seg.phase) {
                "switch" -> ToneCuePlayer.CueKind.SWITCH_SIDE
                "rest" -> ToneCuePlayer.CueKind.REST
                else -> ToneCuePlayer.CueKind.START_WORK
            }
            tonePlayer.play(kind, soundOn)
            _playerState.value = p.copy(index = nextIdx, remainingSec = seg.durationSec)
        }
    }

    fun closePlayerWithGuard() {
        val p = _playerState.value ?: return
        finishPlayer(discard = p.totalElapsedSec < 10)
    }

    fun finishPlayer(discard: Boolean) {
        timerJob?.cancel()
        val p = _playerState.value ?: return
        _playerState.value = null
        if (discard || p.elapsedByExercise.isEmpty()) return

        val profileId = _uiState.value.metrics?.profile?.id ?: return
        tonePlayer.play(ToneCuePlayer.CueKind.COMPLETE, _uiState.value.snapshot?.settings?.soundEnabled ?: true)
        val cal = MetEngine.calculateSessionCalories(p.elapsedByExercise, p.weightKg)
        val session = WorkoutSession(
            id = UnitFormatter.createId("sess"),
            profileId = profileId,
            dateKey = UnitFormatter.todayDateKey(),
            timestampIso = p.startedAtIso,
            title = p.title,
            type = "workout",
            category = p.category,
            presetId = p.presetId,
            durationSec = cal.totalDurationSec,
            kcal = cal.kcal,
            avgMet = cal.avgMet,
            weightKgUsed = p.weightKg,
            rpe = (cal.avgMet * 0.78).roundToInt().coerceIn(4, 8),
            exercises = p.elapsedByExercise,
            notes = "Tercatat otomatis dari Guided Timer",
            source = "guided"
        )
        viewModelScope.launch {
            repo.upsertWorkout(session)
            openSheet(ActiveSheet.WorkoutFeedback(session))
        }
    }

    fun saveWorkoutFeedback(session: WorkoutSession, rpe: Int, note: String) {
        val safeRpe = rpe.coerceIn(1, 10)
        val cleanNote = note.trim().ifBlank { session.notes }
        val updated = session.copy(rpe = safeRpe, notes = cleanNote)
        viewModelScope.launch {
            repo.upsertWorkout(updated)
            openSheet(null)
            emitToast("Sesi tersimpan (${updated.kcal} kkal • RPE $safeRpe/10).") {
                repo.deleteWorkout(updated.id)
            }
        }
    }

    // === Import / Export ===
    fun handleImportedText(raw: String, mode: String) {
        val m = _uiState.value.metrics ?: return
        viewModelScope.launch {
            val result = withContext(Dispatchers.Default) {
                when (mode) {
                    "gpx" -> GpxTcxCodec.parseGpx(raw, m.latestWeight.weightKg, m.profile.id)
                    "tcx" -> GpxTcxCodec.parseTcx(raw, m.latestWeight.weightKg, m.profile.id)
                    else -> null
                }
            }
            if (mode == "json") {
                val parsed = withContext(Dispatchers.Default) { GpxTcxCodec.decodeBackupJson(raw) }
                parsed.onSuccess { payload ->
                    openSheet(ActiveSheet.ImportJsonPreview(payload))
                }.onFailure { err ->
                    emitToast(err.message ?: "File JSON tidak valid.")
                }
            } else if (result is GpxTcxCodec.ParseResult.Success) {
                openSheet(ActiveSheet.ImportActivityPreview(result.format, result.session, result.durationEstimated))
            } else if (result is GpxTcxCodec.ParseResult.Error) {
                emitToast(result.message)
            }
        }
    }

    fun confirmImportActivity(session: WorkoutSession) {
        viewModelScope.launch {
            repo.upsertWorkout(session)
            openSheet(null)
            setHistorySubView(1)
            emitToast("Rute \"${session.title}\" disimpan (${session.kcal} kkal).") {
                repo.deleteWorkout(session.id)
            }
        }
    }

    fun confirmRestoreJson(payload: BackupPayload, replaceAll: Boolean) {
        viewModelScope.launch {
            val prevBackup = repo.exportBackupPayload()
            val updatedSettings = if (replaceAll) {
                repo.applyFullReplace(payload, markOnboardingDone = true)
            } else {
                repo.mergeBackup(payload, activateImported = true)
            }
            ReminderScheduler.syncAll(getApplication(), updatedSettings)
            _uiState.update { it.copy(activeSheet = null) }
            val activeName = payload.profiles.firstOrNull { it.id == payload.activeProfileId }?.name
                ?: payload.profiles.firstOrNull()?.name.orEmpty()
            val msg = when {
                payload.backupScope == "profile" -> "Profil \"$activeName\" berhasil dipulihkan & diaktifkan."
                replaceAll -> "Backup dipulihkan penuh (${payload.profiles.size} profil)."
                else -> "Backup digabungkan (${payload.profiles.size} profil • aktif: $activeName)."
            }
            emitToast(msg) {
                val restoredPrev = repo.applyFullReplace(prevBackup)
                ReminderScheduler.syncAll(getApplication(), restoredPrev)
            }
        }
    }

    suspend fun buildBackupBundle(profileId: String?): Pair<String, String> = withContext(Dispatchers.IO) {
        val today = UnitFormatter.todayDateKey()
        val payload = if (profileId != null) {
            repo.exportProfileBackupPayload(profileId) ?: repo.exportBackupPayload()
        } else {
            repo.exportBackupPayload()
        }
        val targetName = payload.profiles.firstOrNull()?.name
        val filename = GpxTcxCodec.buildBackupFilename(payload.backupScope, targetName, today)
        filename to GpxTcxCodec.encodeBackupJson(payload)
    }

    suspend fun buildBackupJsonString(): String =
        GpxTcxCodec.encodeBackupJson(repo.exportBackupPayload())

    fun buildWeightsCsv(): String {
        val m = _uiState.value.metrics ?: return ""
        return GpxTcxCodec.exportWeightsCsv(m.trend.points, m.profile.name)
    }

    fun buildWorkoutsCsv(): String {
        val m = _uiState.value.metrics ?: return ""
        return GpxTcxCodec.exportWorkoutsCsv(m.workouts, m.profile.name)
    }

    fun buildIntakesCsv(): String {
        val m = _uiState.value.metrics ?: return ""
        return GpxTcxCodec.exportIntakesCsv(m.intakeLogs, m.profile.name)
    }

    fun buildSummaryCsv(): String {
        val m = _uiState.value.metrics ?: return ""
        return GpxTcxCodec.exportDailySummaryCsv(
            points = m.trend.points,
            workouts = m.workouts,
            intakes = m.intakeLogs,
            profileName = m.profile.name,
            waterLogs = m.waterLogs,
            waistLogs = m.waistLogs
        )
    }

    fun findLatestGpsRun(): WorkoutSession? =
        _uiState.value.metrics?.workouts
            ?.filter { it.trackpoints.size >= 2 }
            ?.maxByOrNull { it.dateKey }

    override fun onCleared() {
        timerJob?.cancel()
        tonePlayer.release()
        super.onCleared()
    }
}
