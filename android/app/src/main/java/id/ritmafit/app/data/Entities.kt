package id.ritmafit.app.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import id.ritmafit.app.engine.GpxTcxCodec
import id.ritmafit.app.model.ActivityLevel
import id.ritmafit.app.model.AppSettings
import id.ritmafit.app.model.DaySchedule
import id.ritmafit.app.model.DistanceUnit
import id.ritmafit.app.model.IntakeLog
import id.ritmafit.app.model.MealType
import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.Sex
import id.ritmafit.app.model.TrackPoint
import id.ritmafit.app.model.WaistLog
import id.ritmafit.app.model.WaterLog
import id.ritmafit.app.model.WeeklySchedule
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WeightUnit
import id.ritmafit.app.model.WorkoutSegment
import id.ritmafit.app.model.WorkoutSession
import kotlinx.serialization.encodeToString

@Entity(tableName = "app_meta")
data class AppMetaEntity(
    @PrimaryKey val key: String = "app_state",
    val activeProfileId: String,
    val hasDemoData: Boolean,
    val settingsJson: String,
    val updatedAtIso: String
)

@Entity(tableName = "profiles")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val name: String,
    val age: Int,
    val sex: String,
    val heightCm: Double,
    val startWeightKg: Double,
    val shortGoalKg: Double,
    val longGoalKg: Double,
    val baselineTdee: Int,
    val activityLevel: String = ActivityLevel.LIGHT.name,
    val estimatedDailyIntakeKcal: Int?,
    val weeklyWeightLogsGoal: Int,
    val weeklySessionsGoal: Int,
    val weeklyDistanceGoalKm: Double,
    val dailyCalorieTargetKcal: Int?,
    val dailyProteinGoalG: Int?,
    val dailyWaterGoalMl: Int,
    val weightUnit: String,
    val distanceUnit: String,
    val isDemo: Boolean,
    val createdAtIso: String
)

@Entity(
    tableName = "weight_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index(value = ["profileId", "dateKey"])]
)
data class WeightLogEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val dateKey: String,
    val timestampIso: String,
    val weightKg: Double,
    val bowelMovement: Boolean,
    val urinated: Boolean,
    val highSaltCarb: Boolean,
    val note: String,
    val isDemo: Boolean
)

@Entity(
    tableName = "workouts",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index(value = ["profileId", "dateKey"])]
)
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val dateKey: String,
    val timestampIso: String,
    val title: String,
    val type: String,
    val category: String,
    val presetId: String?,
    val exerciseId: String?,
    val durationSec: Int,
    val distanceKm: Double,
    val elevationGainM: Int,
    val elevationLossM: Int,
    val kcal: Int,
    val avgMet: Double,
    val weightKgUsed: Double,
    val rpe: Int?,
    val hrOverrideKcal: Int?,
    val exercisesJson: String,
    val trackpointsJson: String,
    val notes: String,
    val source: String,
    val isDemo: Boolean
)

@Entity(
    tableName = "intake_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index(value = ["profileId", "dateKey"])]
)
data class IntakeLogEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val dateKey: String,
    val kcal: Int,
    val isDemo: Boolean,
    val mealType: String,
    val label: String,
    val proteinG: Double?,
    val timestampIso: String
)

@Entity(
    tableName = "water_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index(value = ["profileId", "dateKey"], unique = true)]
)
data class WaterLogEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val dateKey: String,
    val amountMl: Int,
    val isDemo: Boolean
)

@Entity(
    tableName = "waist_logs",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("profileId"), Index(value = ["profileId", "dateKey"])]
)
data class WaistLogEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val dateKey: String,
    val waistCm: Double,
    val note: String,
    val isDemo: Boolean
)

@Entity(
    tableName = "schedules",
    foreignKeys = [
        ForeignKey(
            entity = ProfileEntity::class,
            parentColumns = ["id"],
            childColumns = ["profileId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["profileId"], unique = true)]
)
data class WeeklyScheduleEntity(
    @PrimaryKey val id: String,
    val profileId: String,
    val daysJson: String
)

// === Mappers ===
fun ProfileEntity.toDomain() = Profile(
    id = id,
    name = name,
    age = age,
    sex = runCatching { Sex.valueOf(sex) }.getOrDefault(Sex.MALE),
    heightCm = heightCm,
    startWeightKg = startWeightKg,
    shortGoalKg = shortGoalKg,
    longGoalKg = longGoalKg,
    baselineTdee = baselineTdee,
    activityLevel = runCatching { ActivityLevel.valueOf(activityLevel) }.getOrDefault(ActivityLevel.LIGHT),
    estimatedDailyIntakeKcal = estimatedDailyIntakeKcal,
    weeklyWeightLogsGoal = weeklyWeightLogsGoal,
    weeklySessionsGoal = weeklySessionsGoal,
    weeklyDistanceGoalKm = weeklyDistanceGoalKm,
    dailyCalorieTargetKcal = dailyCalorieTargetKcal,
    dailyProteinGoalG = dailyProteinGoalG,
    dailyWaterGoalMl = dailyWaterGoalMl,
    weightUnit = runCatching { WeightUnit.valueOf(weightUnit) }.getOrDefault(WeightUnit.KG),
    distanceUnit = runCatching { DistanceUnit.valueOf(distanceUnit) }.getOrDefault(DistanceUnit.KM),
    isDemo = isDemo,
    createdAtIso = createdAtIso
)

fun Profile.toEntity() = ProfileEntity(
    id = id, name = name, age = age, sex = sex.name, heightCm = heightCm,
    startWeightKg = startWeightKg, shortGoalKg = shortGoalKg, longGoalKg = longGoalKg,
    baselineTdee = baselineTdee, activityLevel = activityLevel.name,
    estimatedDailyIntakeKcal = estimatedDailyIntakeKcal,
    weeklyWeightLogsGoal = weeklyWeightLogsGoal, weeklySessionsGoal = weeklySessionsGoal,
    weeklyDistanceGoalKm = weeklyDistanceGoalKm,
    dailyCalorieTargetKcal = dailyCalorieTargetKcal,
    dailyProteinGoalG = dailyProteinGoalG,
    dailyWaterGoalMl = dailyWaterGoalMl,
    weightUnit = weightUnit.name,
    distanceUnit = distanceUnit.name, isDemo = isDemo, createdAtIso = createdAtIso
)

fun WeightLogEntity.toDomain() = WeightLog(
    id, profileId, dateKey, timestampIso, weightKg, bowelMovement, urinated, highSaltCarb, note, isDemo
)

fun WeightLog.toEntity() = WeightLogEntity(
    id, profileId, dateKey, timestampIso, weightKg, bowelMovement, urinated, highSaltCarb, note, isDemo
)

fun WorkoutSessionEntity.toDomain(): WorkoutSession {
    val segs = runCatching {
        GpxTcxCodec.json.decodeFromString<List<WorkoutSegment>>(exercisesJson)
    }.getOrDefault(emptyList())
    val pts = runCatching {
        GpxTcxCodec.json.decodeFromString<List<TrackPoint>>(trackpointsJson)
    }.getOrDefault(emptyList())
    return WorkoutSession(
        id, profileId, dateKey, timestampIso, title, type, category, presetId, exerciseId,
        durationSec, distanceKm, elevationGainM, elevationLossM, kcal, avgMet, weightKgUsed,
        rpe, hrOverrideKcal, segs, pts, notes, source, isDemo
    )
}

fun WorkoutSession.toEntity() = WorkoutSessionEntity(
    id, profileId, dateKey, timestampIso, title, type, category, presetId, exerciseId,
    durationSec, distanceKm, elevationGainM, elevationLossM, kcal, avgMet, weightKgUsed,
    rpe, hrOverrideKcal,
    GpxTcxCodec.json.encodeToString(exercises),
    GpxTcxCodec.json.encodeToString(trackpoints),
    notes, source, isDemo
)

fun IntakeLogEntity.toDomain() = IntakeLog(
    id = id,
    profileId = profileId,
    dateKey = dateKey,
    kcal = kcal,
    isDemo = isDemo,
    mealType = runCatching { MealType.valueOf(mealType) }.getOrDefault(MealType.OTHER),
    label = label,
    proteinG = proteinG,
    timestampIso = timestampIso
)

fun IntakeLog.toEntity() = IntakeLogEntity(
    id = id,
    profileId = profileId,
    dateKey = dateKey,
    kcal = kcal,
    isDemo = isDemo,
    mealType = mealType.name,
    label = label,
    proteinG = proteinG,
    timestampIso = timestampIso
)

fun WaterLogEntity.toDomain() = WaterLog(id, profileId, dateKey, amountMl, isDemo)
fun WaterLog.toEntity() = WaterLogEntity(id, profileId, dateKey, amountMl, isDemo)

fun WaistLogEntity.toDomain() = WaistLog(id, profileId, dateKey, waistCm, note, isDemo)
fun WaistLog.toEntity() = WaistLogEntity(id, profileId, dateKey, waistCm, note, isDemo)

fun WeeklyScheduleEntity.toDomain(): WeeklySchedule {
    val days = runCatching {
        GpxTcxCodec.json.decodeFromString<List<DaySchedule>>(daysJson)
    }.getOrDefault(ExerciseCatalog.defaultScheduleDays)
    return WeeklySchedule(id, profileId, days)
}

fun WeeklySchedule.toEntity() = WeeklyScheduleEntity(
    id, profileId, GpxTcxCodec.json.encodeToString(days)
)

fun AppMetaEntity.decodeSettings(): AppSettings = runCatching {
    GpxTcxCodec.json.decodeFromString<AppSettings>(settingsJson)
}.getOrDefault(AppSettings())
