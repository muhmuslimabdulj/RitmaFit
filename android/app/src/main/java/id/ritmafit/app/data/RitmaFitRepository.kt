package id.ritmafit.app.data

import id.ritmafit.app.engine.GpxTcxCodec
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.BackupPayload
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSession
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString

data class LocalDatabaseSnapshot(
    val activeProfileId: String,
    val hasDemoData: Boolean,
    val settings: AppSettings,
    val profiles: List<Profile>,
    val weightLogs: List<WeightLog>,
    val workouts: List<WorkoutSession>,
    val intakeLogs: List<id.ritmafit.app.model.IntakeLog>,
    val schedules: List<WeeklySchedule>
)

/**
 * Repository offline-first RitmaFit. Seluruh operasi I/O Room dibungkus di Dispatchers.IO.
 */
class RitmaFitRepository(private val dao: RitmaFitDao) {

    fun observeSnapshot(): Flow<LocalDatabaseSnapshot?> = combine(
        dao.observeMeta(),
        dao.observeProfiles(),
        dao.observeAllWeights(),
        dao.observeAllWorkouts(),
        dao.observeAllIntakes(),
        dao.observeAllSchedules()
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
        val activeId = profs.firstOrNull { it.id == meta.activeProfileId }?.id ?: profs.first().id
        LocalDatabaseSnapshot(
            activeProfileId = activeId,
            hasDemoData = meta.hasDemoData,
            settings = meta.decodeSettings(),
            profiles = profs,
            weightLogs = weights,
            workouts = workouts,
            intakeLogs = intakes,
            schedules = schedules
        )
    }.flowOn(Dispatchers.IO)

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        val existing = dao.getAllProfiles()
        if (existing.isEmpty()) {
            val demo = DemoDataSeeder.createDemoPayload()
            applyFullReplace(demo)
        }
    }

    suspend fun applyFullReplace(payload: BackupPayload) = withContext(Dispatchers.IO) {
        val meta = AppMetaEntity(
            activeProfileId = payload.activeProfileId.ifBlank { payload.profiles.first().id },
            hasDemoData = payload.hasDemoData,
            settingsJson = GpxTcxCodec.json.encodeToString(payload.settings),
            updatedAtIso = UnitFormatter.nowIso()
        )
        dao.replaceAllData(
            meta = meta,
            profiles = payload.profiles.map { it.toEntity() },
            weights = payload.weightLogs.map { it.toEntity() },
            workouts = payload.workouts.map { it.toEntity() },
            intakes = payload.intakeLogs.map { it.toEntity() },
            schedules = payload.schedules.map { it.toEntity() }
        )
    }

    suspend fun mergeBackup(payload: BackupPayload) = withContext(Dispatchers.IO) {
        dao.upsertProfiles(payload.profiles.map { it.toEntity() })
        dao.upsertWeights(payload.weightLogs.map { it.toEntity() })
        dao.upsertWorkouts(payload.workouts.map { it.toEntity() })
        dao.upsertIntakes(payload.intakeLogs.map { it.toEntity() })
        dao.upsertSchedules(payload.schedules.map { it.toEntity() })
        val cur = dao.getMeta()
        if (cur != null && payload.hasDemoData) {
            dao.upsertMeta(cur.copy(hasDemoData = true, updatedAtIso = UnitFormatter.nowIso()))
        }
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

    suspend fun upsertSchedule(schedule: WeeklySchedule) = withContext(Dispatchers.IO) {
        dao.upsertSchedule(schedule.toEntity())
    }

    suspend fun clearDemoData(): BackupPayload = withContext(Dispatchers.IO) {
        val backupBefore = exportBackupPayload()
        dao.deleteDemoWeights()
        dao.deleteDemoWorkouts()
        dao.deleteDemoIntakes()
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
            schemaVersion = 1,
            exportedAtIso = UnitFormatter.nowIso(),
            activeProfileId = meta?.activeProfileId.orEmpty(),
            hasDemoData = meta?.hasDemoData ?: false,
            settings = meta?.decodeSettings() ?: AppSettings(),
            profiles = dao.getAllProfiles().map { it.toDomain() },
            weightLogs = dao.getAllWeights().map { it.toDomain() },
            workouts = dao.getAllWorkouts().map { it.toDomain() },
            intakeLogs = dao.getAllIntakes().map { it.toDomain() },
            schedules = dao.getAllSchedules().map { it.toDomain() }
        )
    }
}
