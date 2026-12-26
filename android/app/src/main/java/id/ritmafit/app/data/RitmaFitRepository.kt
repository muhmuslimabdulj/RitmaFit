package id.ritmafit.app.data

import id.ritmafit.app.engine.GpxTcxCodec
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WaterLog
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSession
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

@Immutable
data class LocalDatabaseSnapshot(
    val activeProfileId: String,
    val hasDemoData: Boolean,
    val settings: AppSettings,
    val profiles: List<Profile>,
    val weightLogs: List<WeightLog>,
    val workouts: List<WorkoutSession>,
    val intakeLogs: List<IntakeLog>,
    val schedules: List<WeeklySchedule>,
    val waterLogs: List<WaterLog> = emptyList(),
    val waistLogs: List<WaistLog> = emptyList()
)

/**
 * Repository lokal RitmaFit. Seluruh operasi I/O database dibungkus di Dispatchers.IO.
 */
class RitmaFitRepository(private val dao: RitmaFitDao) {

    fun observeSnapshot(): Flow<LocalDatabaseSnapshot?> = combine(
        dao.observeMeta(),
        dao.observeProfiles(),
        dao.observeAllWeights(),
        dao.observeAllWorkouts(),
        dao.observeAllIntakes(),
        dao.observeAllSchedules(),
        dao.observeAllWater(),
        dao.observeAllWaist()
    ) { arr ->
        val meta = arr[0] as AppMetaEntity?
        @Suppress("UNCHECKED_CAST")
        val profs = (arr[1] as List<ProfileEntity>).map { it.toDomain() }
        if (meta == null || profs.isEmpty()) return@combine null
        @Suppress("UNCHECKED_CAST")
        val weights = (arr[2] as List<WeightLogEntity>).map { it.toDomain() }
        @Suppress("UNCHECKED_CAST")
        val workouts = (arr[3] as List<WorkoutSessionEntity>).map { it.toDomain() }
        @Suppress("UNCHECKED_CAST")
        val intakes = (arr[4] as List<IntakeLogEntity>).map { it.toDomain() }
        @Suppress("UNCHECKED_CAST")
        val schedules = (arr[5] as List<WeeklyScheduleEntity>).map { it.toDomain() }
        @Suppress("UNCHECKED_CAST")
        val water = (arr[6] as List<WaterLogEntity>).map { it.toDomain() }
        @Suppress("UNCHECKED_CAST")
        val waist = (arr[7] as List<WaistLogEntity>).map { it.toDomain() }
        val activeId = profs.firstOrNull { it.id == meta.activeProfileId }?.id ?: profs.first().id
        LocalDatabaseSnapshot(
            activeProfileId = activeId,
            hasDemoData = meta.hasDemoData,
            settings = meta.decodeSettings(),
            profiles = profs,
            weightLogs = weights,
            workouts = workouts,
            intakeLogs = intakes,
            schedules = schedules,
            waterLogs = water,
            waistLogs = waist
        )
    }.distinctUntilChanged().flowOn(Dispatchers.IO)

    suspend fun getSnapshotOnce(): LocalDatabaseSnapshot? = withContext(Dispatchers.IO) {
        val meta = dao.getMeta() ?: return@withContext null
        val profs = dao.getAllProfiles().map { it.toDomain() }
        if (profs.isEmpty()) return@withContext null
        val activeId = profs.firstOrNull { it.id == meta.activeProfileId }?.id ?: profs.first().id
        LocalDatabaseSnapshot(
            activeProfileId = activeId,
            hasDemoData = meta.hasDemoData,
            settings = meta.decodeSettings(),
            profiles = profs,
            weightLogs = dao.getAllWeights().map { it.toDomain() },
            workouts = dao.getAllWorkouts().map { it.toDomain() },
            intakeLogs = dao.getAllIntakes().map { it.toDomain() },
            schedules = dao.getAllSchedules().map { it.toDomain() },
            waterLogs = dao.getAllWater().map { it.toDomain() },
            waistLogs = dao.getAllWaist().map { it.toDomain() }
        )
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existing = dao.getAllProfiles()
        if (existing.isEmpty()) {
            val demo = DemoDataSeeder.createDemoPayload()
            applyFullReplace(demo)
        }
    }

    private fun ensureSchedulesForProfiles(
        profiles: List<Profile>,
        schedules: List<WeeklySchedule>
    ): List<WeeklySchedule> {
        val byProfile = schedules.associateBy { it.profileId }.toMutableMap()
        profiles.forEach { p ->
            if (!byProfile.containsKey(p.id)) {
                byProfile[p.id] = WeeklySchedule("sched_${p.id}", p.id, ExerciseCatalog.defaultScheduleDays)
            }
        }
        return byProfile.values.toList()
    }

    suspend fun applyFullReplace(
        payload: BackupPayload,
        markOnboardingDone: Boolean = false
    ): AppSettings = withContext(Dispatchers.IO) {
        val nextSettings = if (markOnboardingDone) {
            payload.settings.copy(onboardingCompleted = true)
        } else {
            payload.settings
        }
        val safeActiveId = payload.activeProfileId
            .takeIf { id -> payload.profiles.any { it.id == id } }
            ?: payload.profiles.first().id
        val normalizedSchedules = ensureSchedulesForProfiles(payload.profiles, payload.schedules)
        val meta = AppMetaEntity(
            activeProfileId = safeActiveId,
            hasDemoData = payload.hasDemoData && payload.profiles.any { it.isDemo },
            settingsJson = GpxTcxCodec.json.encodeToString(nextSettings),
            updatedAtIso = UnitFormatter.nowIso()
        )
        dao.replaceAllData(
            meta = meta,
            profiles = payload.profiles.map { it.toEntity() },
            weights = payload.weightLogs.map { it.toEntity() },
            workouts = payload.workouts.map { it.toEntity() },
            intakes = payload.intakeLogs.map { it.toEntity() },
            schedules = normalizedSchedules.map { it.toEntity() },
            waterLogs = payload.waterLogs.map { it.toEntity() },
            waistLogs = payload.waistLogs.map { it.toEntity() }
        )
        nextSettings
    }

    suspend fun mergeBackup(
        payload: BackupPayload,
        activateImported: Boolean = true
    ): AppSettings = withContext(Dispatchers.IO) {
        val curMeta = dao.getMeta()
        val curSettings = curMeta?.decodeSettings() ?: AppSettings()
        val existingProfiles = dao.getAllProfiles()
        val importedHasReal = payload.profiles.any { !it.isDemo }
        val onlyDemoLocally = existingProfiles.isNotEmpty() && existingProfiles.all { it.isDemo }
        val clearDemoBeforeMerge = onlyDemoLocally && importedHasReal

        val importedProfileIds = payload.profiles.map { it.id }.toSet()
        val mergedSkipLogs = buildList {
            // Keep local skipLogs for other profiles or dates not present in payload
            val incomingKeys = payload.settings.skipLogs.map { "${it.profileId}|${it.dateKey}" }.toSet()
            curSettings.skipLogs
                .filter { !(clearDemoBeforeMerge && it.profileId !in importedProfileIds) }
                .filter { "${it.profileId}|${it.dateKey}" !in incomingKeys }
                .forEach { add(it) }
            addAll(payload.settings.skipLogs)
        }.takeLast(120)

        val mergedFavorites = buildList {
            val seen = mutableSetOf<String>()
            (payload.settings.favoriteMeals + curSettings.favoriteMeals).forEach { fav ->
                val key = fav.label.trim().lowercase()
                if (key.isNotBlank() && seen.add(key)) add(fav)
            }
        }.take(24)

        val adoptPreferences = clearDemoBeforeMerge || payload.backupScope == "profile"
        val mergedSettings = if (adoptPreferences) {
            curSettings.copy(
                coachGoal = payload.settings.coachGoal,
                defaultDeficitKcal = payload.settings.defaultDeficitKcal,
                hasDumbbell = payload.settings.hasDumbbell || curSettings.hasDumbbell,
                hasJumpRope = payload.settings.hasJumpRope || curSettings.hasJumpRope,
                hasTummyTrimmer = payload.settings.hasTummyTrimmer || curSettings.hasTummyTrimmer,
                adaptiveTdeeEnabled = payload.settings.adaptiveTdeeEnabled,
                noiseDetectionEnabled = payload.settings.noiseDetectionEnabled,
                onboardingCompleted = true,
                skipLogs = mergedSkipLogs,
                favoriteMeals = mergedFavorites
            )
        } else {
            curSettings.copy(
                onboardingCompleted = true,
                skipLogs = mergedSkipLogs,
                favoriteMeals = mergedFavorites
            )
        }

        val targetActiveId = when {
            activateImported -> payload.activeProfileId
                .takeIf { id -> payload.profiles.any { it.id == id } }
                ?: payload.profiles.first().id
            curMeta != null && curMeta.activeProfileId.isNotBlank() -> curMeta.activeProfileId
            else -> payload.profiles.first().id
        }

        val hasDemoAfter = if (clearDemoBeforeMerge) {
            payload.profiles.any { it.isDemo }
        } else {
            (curMeta?.hasDemoData ?: false) || payload.hasDemoData
        }

        val normalizedSchedules = ensureSchedulesForProfiles(payload.profiles, payload.schedules)
        val nextMeta = AppMetaEntity(
            activeProfileId = targetActiveId,
            hasDemoData = hasDemoAfter,
            settingsJson = GpxTcxCodec.json.encodeToString(mergedSettings),
            updatedAtIso = UnitFormatter.nowIso()
        )
        dao.mergeBackupData(
            meta = nextMeta,
            profiles = payload.profiles.map { it.toEntity() },
            weights = payload.weightLogs.map { it.toEntity() },
            workouts = payload.workouts.map { it.toEntity() },
            intakes = payload.intakeLogs.map { it.toEntity() },
            schedules = normalizedSchedules.map { it.toEntity() },
            waterLogs = payload.waterLogs.map { it.toEntity() },
            waistLogs = payload.waistLogs.map { it.toEntity() },
            clearDemoBeforeMerge = clearDemoBeforeMerge
        )
        mergedSettings
    }

    suspend fun saveActiveProfile(profileId: String) = withContext(Dispatchers.IO) {
        val cur = dao.getMeta() ?: return@withContext
        dao.upsertMeta(cur.copy(activeProfileId = profileId, updatedAtIso = UnitFormatter.nowIso()))
    }

    suspend fun saveSettings(settings: AppSettings) = withContext(Dispatchers.IO) {
        val cur = dao.getMeta() ?: return@withContext
        dao.upsertMeta(
            cur.copy(
                settingsJson = GpxTcxCodec.json.encodeToString(settings),
                updatedAtIso = UnitFormatter.nowIso()
            )
        )
    }

    suspend fun upsertProfile(profile: Profile, activate: Boolean = false) = withContext(Dispatchers.IO) {
        dao.upsertProfile(profile.toEntity())
        val existingSched = dao.getAllSchedules().firstOrNull { it.profileId == profile.id }
        if (existingSched == null) {
            dao.upsertSchedule(WeeklySchedule("sched_${profile.id}", profile.id, ExerciseCatalog.defaultScheduleDays).toEntity())
        }
        if (activate) saveActiveProfile(profile.id)
    }

    suspend fun deleteProfile(profileId: String) = withContext(Dispatchers.IO) {
        val all = dao.getAllProfiles()
        if (all.size <= 1) return@withContext
        dao.deleteProfileById(profileId)
        val remaining = dao.getAllProfiles()
        val cur = dao.getMeta()
        if (cur != null && cur.activeProfileId == profileId && remaining.isNotEmpty()) {
            dao.upsertMeta(cur.copy(activeProfileId = remaining.first().id, updatedAtIso = UnitFormatter.nowIso()))
        }
    }

    suspend fun upsertWeight(log: WeightLog) = withContext(Dispatchers.IO) {
        dao.upsertWeight(log.toEntity())
    }

    suspend fun deleteWeight(id: String) = withContext(Dispatchers.IO) {
        dao.deleteWeightById(id)
    }

    suspend fun upsertWorkout(workout: WorkoutSession) = withContext(Dispatchers.IO) {
        dao.upsertWorkout(workout.toEntity())
    }

    suspend fun deleteWorkout(id: String) = withContext(Dispatchers.IO) {
        dao.deleteWorkoutById(id)
    }

    suspend fun upsertIntake(log: IntakeLog) = withContext(Dispatchers.IO) {
        dao.upsertIntake(log.toEntity())
    }

    suspend fun upsertIntakes(logs: List<IntakeLog>) = withContext(Dispatchers.IO) {
        if (logs.isNotEmpty()) dao.upsertIntakes(logs.map { it.toEntity() })
    }

    suspend fun deleteIntake(id: String) = withContext(Dispatchers.IO) {
        dao.deleteIntakeById(id)
    }

    suspend fun upsertWater(log: WaterLog) = withContext(Dispatchers.IO) {
        dao.upsertWater(log.toEntity())
    }

    suspend fun upsertWaist(log: WaistLog) = withContext(Dispatchers.IO) {
        dao.upsertWaist(log.toEntity())
    }

    suspend fun deleteWaist(id: String) = withContext(Dispatchers.IO) {
        dao.deleteWaistById(id)
    }

    suspend fun upsertSchedule(schedule: WeeklySchedule) = withContext(Dispatchers.IO) {
        dao.upsertSchedule(schedule.toEntity())
    }

    suspend fun clearDemoData(): BackupPayload = withContext(Dispatchers.IO) {
        val backupBefore = exportBackupPayload()
        dao.deleteDemoWeights()
        dao.deleteDemoWorkouts()
        dao.deleteDemoIntakes()
        dao.deleteDemoWater()
        dao.deleteDemoWaist()
        dao.deleteDemoProfiles()

        val remaining = dao.getAllProfiles()
        val cur = dao.getMeta()
        if (remaining.isEmpty()) {
            val def = DemoDataSeeder.createEmptyDefaultProfile()
            dao.upsertProfile(def.toEntity())
            dao.upsertSchedule(WeeklySchedule("sched_${def.id}", def.id, ExerciseCatalog.defaultScheduleDays).toEntity())
            dao.upsertMeta(
                AppMetaEntity(
                    activeProfileId = def.id,
                    hasDemoData = false,
                    settingsJson = cur?.settingsJson ?: GpxTcxCodec.json.encodeToString(AppSettings()),
                    updatedAtIso = UnitFormatter.nowIso()
                )
            )
        } else if (cur != null) {
            val nextActive = remaining.firstOrNull { it.id == cur.activeProfileId }?.id ?: remaining.first().id
            dao.upsertMeta(cur.copy(activeProfileId = nextActive, hasDemoData = false, updatedAtIso = UnitFormatter.nowIso()))
        }
        backupBefore
    }

    suspend fun exportBackupPayload(): BackupPayload = withContext(Dispatchers.IO) {
        val meta = dao.getMeta()
        BackupPayload(
            app = "RitmaFit",
            schemaVersion = 3,
            backupScope = "all",
            exportedAtIso = UnitFormatter.nowIso(),
            activeProfileId = meta?.activeProfileId.orEmpty(),
            hasDemoData = meta?.hasDemoData ?: false,
            settings = meta?.decodeSettings() ?: AppSettings(),
            profiles = dao.getAllProfiles().map { it.toDomain() },
            weightLogs = dao.getAllWeights().map { it.toDomain() },
            workouts = dao.getAllWorkouts().map { it.toDomain() },
            intakeLogs = dao.getAllIntakes().map { it.toDomain() },
            schedules = dao.getAllSchedules().map { it.toDomain() },
            waterLogs = dao.getAllWater().map { it.toDomain() },
            waistLogs = dao.getAllWaist().map { it.toDomain() }
        )
    }

    suspend fun exportProfileBackupPayload(profileId: String): BackupPayload? = withContext(Dispatchers.IO) {
        val profile = dao.getAllProfiles().map { it.toDomain() }.firstOrNull { it.id == profileId }
            ?: return@withContext null
        val settings = dao.getMeta()?.decodeSettings() ?: AppSettings()
        val scopedSettings = settings.copy(
            onboardingCompleted = true,
            skipLogs = settings.skipLogs.filter { it.profileId == profileId }
        )
        BackupPayload(
            app = "RitmaFit",
            schemaVersion = 3,
            backupScope = "profile",
            exportedAtIso = UnitFormatter.nowIso(),
            activeProfileId = profile.id,
            hasDemoData = profile.isDemo,
            settings = scopedSettings,
            profiles = listOf(profile),
            weightLogs = dao.getAllWeights().map { it.toDomain() }.filter { it.profileId == profileId },
            workouts = dao.getAllWorkouts().map { it.toDomain() }.filter { it.profileId == profileId },
            intakeLogs = dao.getAllIntakes().map { it.toDomain() }.filter { it.profileId == profileId },
            schedules = dao.getAllSchedules().map { it.toDomain() }.filter { it.profileId == profileId },
            waterLogs = dao.getAllWater().map { it.toDomain() }.filter { it.profileId == profileId },
            waistLogs = dao.getAllWaist().map { it.toDomain() }.filter { it.profileId == profileId }
        )
    }
}
