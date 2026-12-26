package id.ritmafit.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface RitmaFitDao {

    @Query("SELECT * FROM app_meta WHERE key = 'app_state' LIMIT 1")
    fun observeMeta(): Flow<AppMetaEntity?>

    @Query("SELECT * FROM app_meta WHERE key = 'app_state' LIMIT 1")
    suspend fun getMeta(): AppMetaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMeta(meta: AppMetaEntity)

    // Profiles
    @Query("SELECT * FROM profiles ORDER BY createdAtIso ASC")
    fun observeProfiles(): Flow<List<ProfileEntity>>

    @Query("SELECT * FROM profiles ORDER BY createdAtIso ASC")
    suspend fun getAllProfiles(): List<ProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: ProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfiles(profiles: List<ProfileEntity>)

    @Query("DELETE FROM profiles WHERE id = :profileId")
    suspend fun deleteProfileById(profileId: String)

    // Weight logs
    @Query("SELECT * FROM weight_logs ORDER BY dateKey ASC, timestampIso ASC")
    fun observeAllWeights(): Flow<List<WeightLogEntity>>

    @Query("SELECT * FROM weight_logs")
    suspend fun getAllWeights(): List<WeightLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeight(log: WeightLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeights(logs: List<WeightLogEntity>)

    @Query("DELETE FROM weight_logs WHERE id = :id")
    suspend fun deleteWeightById(id: String)

    @Query("DELETE FROM weight_logs WHERE isDemo = 1")
    suspend fun deleteDemoWeights()

    // Workouts
    @Query("SELECT * FROM workouts ORDER BY dateKey DESC, timestampIso DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM workouts")
    suspend fun getAllWorkouts(): List<WorkoutSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkout(workout: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkouts(workouts: List<WorkoutSessionEntity>)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteWorkoutById(id: String)

    @Query("DELETE FROM workouts WHERE isDemo = 1")
    suspend fun deleteDemoWorkouts()

    // Intake logs
    @Query("SELECT * FROM intake_logs ORDER BY dateKey DESC, timestampIso DESC")
    fun observeAllIntakes(): Flow<List<IntakeLogEntity>>

    @Query("SELECT * FROM intake_logs")
    suspend fun getAllIntakes(): List<IntakeLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntake(log: IntakeLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntakes(logs: List<IntakeLogEntity>)

    @Query("DELETE FROM intake_logs WHERE id = :id")
    suspend fun deleteIntakeById(id: String)

    @Query("DELETE FROM intake_logs WHERE isDemo = 1")
    suspend fun deleteDemoIntakes()

    // Water logs
    @Query("SELECT * FROM water_logs ORDER BY dateKey DESC")
    fun observeAllWater(): Flow<List<WaterLogEntity>>

    @Query("SELECT * FROM water_logs")
    suspend fun getAllWater(): List<WaterLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWater(log: WaterLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaterLogs(logs: List<WaterLogEntity>)

    @Query("DELETE FROM water_logs WHERE isDemo = 1")
    suspend fun deleteDemoWater()

    // Waist logs
    @Query("SELECT * FROM waist_logs ORDER BY dateKey DESC")
    fun observeAllWaist(): Flow<List<WaistLogEntity>>

    @Query("SELECT * FROM waist_logs")
    suspend fun getAllWaist(): List<WaistLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaist(log: WaistLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWaistLogs(logs: List<WaistLogEntity>)

    @Query("DELETE FROM waist_logs WHERE id = :id")
    suspend fun deleteWaistById(id: String)

    @Query("DELETE FROM waist_logs WHERE isDemo = 1")
    suspend fun deleteDemoWaist()

    // Schedules
    @Query("SELECT * FROM schedules")
    fun observeAllSchedules(): Flow<List<WeeklyScheduleEntity>>

    @Query("SELECT * FROM schedules")
    suspend fun getAllSchedules(): List<WeeklyScheduleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedule(schedule: WeeklyScheduleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSchedules(schedules: List<WeeklyScheduleEntity>)

    @Query("DELETE FROM profiles WHERE isDemo = 1")
    suspend fun deleteDemoProfiles()

    // Full clear for Restore Replace
    @Query("DELETE FROM schedules")
    suspend fun clearSchedules()

    @Query("DELETE FROM intake_logs")
    suspend fun clearIntakes()

    @Query("DELETE FROM water_logs")
    suspend fun clearWater()

    @Query("DELETE FROM waist_logs")
    suspend fun clearWaist()

    @Query("DELETE FROM workouts")
    suspend fun clearWorkouts()

    @Query("DELETE FROM weight_logs")
    suspend fun clearWeights()

    @Query("DELETE FROM profiles")
    suspend fun clearProfiles()

    @Transaction
    suspend fun replaceAllData(
        meta: AppMetaEntity,
        profiles: List<ProfileEntity>,
        weights: List<WeightLogEntity>,
        workouts: List<WorkoutSessionEntity>,
        intakes: List<IntakeLogEntity>,
        schedules: List<WeeklyScheduleEntity>,
        waterLogs: List<WaterLogEntity> = emptyList(),
        waistLogs: List<WaistLogEntity> = emptyList()
    ) {
        clearSchedules()
        clearIntakes()
        clearWater()
        clearWaist()
        clearWorkouts()
        clearWeights()
        clearProfiles()
        upsertProfiles(profiles)
        upsertWeights(weights)
        upsertWorkouts(workouts)
        upsertIntakes(intakes)
        upsertWaterLogs(waterLogs)
        upsertWaistLogs(waistLogs)
        upsertSchedules(schedules)
        upsertMeta(meta)
    }

    @Transaction
    suspend fun mergeBackupData(
        meta: AppMetaEntity,
        profiles: List<ProfileEntity>,
        weights: List<WeightLogEntity>,
        workouts: List<WorkoutSessionEntity>,
        intakes: List<IntakeLogEntity>,
        schedules: List<WeeklyScheduleEntity>,
        waterLogs: List<WaterLogEntity> = emptyList(),
        waistLogs: List<WaistLogEntity> = emptyList(),
        clearDemoBeforeMerge: Boolean = false
    ) {
        if (clearDemoBeforeMerge) {
            deleteDemoWeights()
            deleteDemoWorkouts()
            deleteDemoIntakes()
            deleteDemoWater()
            deleteDemoWaist()
            deleteDemoProfiles()
        }
        upsertProfiles(profiles)
        upsertWeights(weights)
        upsertWorkouts(workouts)
        upsertIntakes(intakes)
        upsertWaterLogs(waterLogs)
        upsertWaistLogs(waistLogs)
        upsertSchedules(schedules)
        upsertMeta(meta)
    }
}
