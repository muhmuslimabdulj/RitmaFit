package id.ritmafit.app.model

import kotlinx.serialization.Serializable

@Serializable
enum class WeightUnit(val label: String) {
    KG("kg"),
    LB("lb")
}

@Serializable
enum class DistanceUnit(val label: String) {
    KM("km"),
    MI("mi")
}

@Serializable
enum class Sex(val labelId: String) {
    MALE("Pria"),
    FEMALE("Wanita")
}

@Serializable
enum class ActivityLevel(
    val labelId: String,
    val shortDesc: String,
    val multiplier: Double
) {
    SEDENTARY("Banyak Duduk", "Kerja meja, minim jalan kaki", 1.20),
    LIGHT("Aktivitas Ringan", "Jalan santai / gerak 1–3×/mgg", 1.375),
    MODERATE("Cukup Aktif", "Banyak gerak / latihan 3–5×/mgg", 1.55),
    VERY_ACTIVE("Sangat Aktif", "Kerja fisik / latihan intens rutin", 1.725)
}

@Serializable
enum class ExerciseCategory(val labelId: String) {
    KARDIO("Kardio"),
    KEKUATAN("Kekuatan & Core"),
    MOBILITAS("Mobilitas")
}

@Serializable
enum class MuscleGroup(val id: String, val labelId: String, val side: String) {
    DADA("dada", "Dada", "front"),
    BAHU("bahu", "Bahu", "both"),
    LENGAN("lengan", "Lengan", "both"),
    CORE("core", "Core / Perut", "front"),
    PUNGGUNG("punggung", "Punggung", "back"),
    GLUTE("glute", "Glute / Pinggul", "back"),
    PAHA("paha", "Paha", "both"),
    BETIS("betis", "Betis", "both");

    companion object {
        fun fromId(id: String): MuscleGroup? = entries.firstOrNull { it.id == id }
    }
}

@Serializable
data class Profile(
    val id: String,
    val name: String,
    val age: Int = 28,
    val sex: Sex = Sex.MALE,
    val heightCm: Double = 170.0,
    val startWeightKg: Double = 70.0,
    val shortGoalKg: Double = 67.0,
    val longGoalKg: Double = 64.0,
    val baselineTdee: Int = 2150,
    val activityLevel: ActivityLevel = ActivityLevel.LIGHT,
    val estimatedDailyIntakeKcal: Int? = null,
    val weeklyWeightLogsGoal: Int = 5,
    val weeklySessionsGoal: Int = 4,
    val weeklyDistanceGoalKm: Double = 10.0,
    val dailyCalorieTargetKcal: Int? = null,
    val dailyProteinGoalG: Int? = null,
    val dailyWaterGoalMl: Int = 2000,
    val weightUnit: WeightUnit = WeightUnit.KG,
    val distanceUnit: DistanceUnit = DistanceUnit.KM,
    val isDemo: Boolean = false,
    val createdAtIso: String = ""
)

@Serializable
data class WeightLog(
    val id: String,
    val profileId: String,
    val dateKey: String, // YYYY-MM-DD (zona waktu lokal)
    val timestampIso: String,
    val weightKg: Double,
    val bowelMovement: Boolean = true,
    val urinated: Boolean = true,
    val highSaltCarb: Boolean = false,
    val note: String = "",
    val isDemo: Boolean = false
)

@Serializable
data class WorkoutSegment(
    val exerciseId: String,
    val name: String,
    val met: Double,
    val durationSec: Int
)

@Serializable
data class TrackPoint(
    val lat: Double,
    val lon: Double,
    val ele: Double? = null,
    val timeIso: String? = null
)

@Serializable
data class WorkoutSession(
    val id: String,
    val profileId: String,
    val dateKey: String,
    val timestampIso: String,
    val title: String,
    val type: String = "workout", // "workout" | "run"
    val category: String = "kardio", // "kardio" | "kekuatan" | "mobilitas"
    val presetId: String? = null,
    val exerciseId: String? = null,
    val durationSec: Int,
    val distanceKm: Double = 0.0,
    val elevationGainM: Int = 0,
    val elevationLossM: Int = 0,
    val kcal: Int,
    val avgMet: Double,
    val weightKgUsed: Double,
    val rpe: Int? = null,
    val hrOverrideKcal: Int? = null,
    val exercises: List<WorkoutSegment> = emptyList(),
    val trackpoints: List<TrackPoint> = emptyList(),
    val notes: String = "",
    val source: String = "guided", // "guided" | "manual" | "import_gpx" | "import_tcx"
    val isDemo: Boolean = false
)

@Serializable
enum class MealType(val labelId: String) {
    BREAKFAST("Sarapan"),
    LUNCH("Makan Siang"),
    DINNER("Makan Malam"),
    SNACK("Camilan"),
    OTHER("Lainnya")
}

@Serializable
data class IntakeLog(
    val id: String,
    val profileId: String,
    val dateKey: String,
    val kcal: Int,
    val isDemo: Boolean = false,
    val mealType: MealType = MealType.OTHER,
    val label: String = "",
    val proteinG: Double? = null,
    val timestampIso: String = ""
)

@Serializable
data class WaterLog(
    val id: String,
    val profileId: String,
    val dateKey: String,
    val amountMl: Int,
    val isDemo: Boolean = false
)

@Serializable
data class WaistLog(
    val id: String,
    val profileId: String,
    val dateKey: String,
    val waistCm: Double,
    val note: String = "",
    val isDemo: Boolean = false
)

@Serializable
data class DaySchedule(
    val dayIndex: Int, // 0 = Senin .. 6 = Minggu
    val presetId: String,
    val note: String = ""
)

@Serializable
data class WeeklySchedule(
    val id: String,
    val profileId: String,
    val days: List<DaySchedule>
)

@Serializable
enum class CoachGoal(val labelId: String) {
    BALANCED("Seimbang"),
    WEIGHT_LOSS("Turun Berat"),
    STRENGTH("Kekuatan"),
    RECOVERY("Santai")
}

@Serializable
enum class ReadinessLevel(val labelId: String) {
    READY("Bugar"),
    TIRED("Agak Lelah"),
    SHORT_TIME("Singkat")
}

@Serializable
enum class SkipReason(val labelId: String, val shortTag: String, val nextDayHint: String) {
    BUSY("Sibuk / Jadwal Padat", "Sibuk", "Besok Coach siapkan sesi super ringkas 8–10 menit supaya gampang mulai lagi."),
    TIRED("Badan Lelah / Kurang Tidur", "Lelah", "Istirahat yang cukup malam ini. Besok Coach turunkan tempo ke peregangan / latihan ringan."),
    SICK("Kurang Enak Badan", "Pemulihan", "Fokus pulih dulu ya. Besok Coach hanya sarankan peregangan lembut bila badan sudah enak."),
    TRAVEL_WEATHER("Perjalanan / Cuaca", "Fleksibel", "Besok Coach pilih latihan indoor tanpa alat supaya tidak tergantung cuaca atau lokasi."),
    PLANNED_REST("Hari Istirahat Terjadwal", "Istirahat", "Otot berkembang saat istirahat. Besok tubuhmu siap untuk latihan utama dengan tenaga segar!")
}

@Serializable
data class DaySkipLog(
    val profileId: String,
    val dateKey: String,
    val reason: SkipReason,
    val note: String = ""
)

@Serializable
data class SavedMealTemplate(
    val id: String,
    val label: String,
    val kcal: Int,
    val proteinG: Double? = null
)

@Serializable
data class AppSettings(
    val soundEnabled: Boolean = true,
    val adaptiveTdeeEnabled: Boolean = true,
    val noiseDetectionEnabled: Boolean = true,
    val autoSwitchSideSec: Int = 3,
    val coachGoal: CoachGoal = CoachGoal.BALANCED,
    val readinessDateKey: String = "",
    val readinessLevel: ReadinessLevel = ReadinessLevel.READY,
    val notifEnabled: Boolean = false,
    val notifMorningEnabled: Boolean = true,
    val notifMorningHour: Int = 6,
    val notifMorningMin: Int = 30,
    val notifWorkoutEnabled: Boolean = true,
    val notifWorkoutHour: Int = 17,
    val notifWorkoutMin: Int = 0,
    val notifMealEnabled: Boolean = true,
    val notifMealHour: Int = 20,
    val notifMealMin: Int = 30,
    val notifWeeklyEnabled: Boolean = true,
    val notifWeeklyHour: Int = 19,
    val notifWeeklyMin: Int = 30,
    val defaultDeficitKcal: Int = 400,
    val onboardingCompleted: Boolean = false,
    val simpleMode: Boolean = true,
    val skipLogs: List<DaySkipLog> = emptyList(),
    val favoriteMeals: List<SavedMealTemplate> = emptyList(),
    val hasDumbbell: Boolean = false,
    val hasJumpRope: Boolean = false,
    val hasTummyTrimmer: Boolean = false
)

@Serializable
data class BackupPayload(
    val app: String = "RitmaFit",
    val schemaVersion: Int = 3,
    val backupScope: String = "all", // "all" | "profile"
    val exportedAtIso: String = "",
    val activeProfileId: String = "",
    val hasDemoData: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val profiles: List<Profile> = emptyList(),
    val weightLogs: List<WeightLog> = emptyList(),
    val workouts: List<WorkoutSession> = emptyList(),
    val intakeLogs: List<IntakeLog> = emptyList(),
    val schedules: List<WeeklySchedule> = emptyList(),
    val waterLogs: List<WaterLog> = emptyList(),
    val waistLogs: List<WaistLog> = emptyList()
)

data class ExerciseDef(
    val id: String,
    val name: String,
    val category: ExerciseCategory,
    val met: Double,
    val metNote: String,
    val indoor: Boolean,
    val rainyDay: Boolean,
    val unilateral: Boolean,
    val defaultWorkSec: Int,
    val defaultRestSec: Int,
    val primaryMuscles: List<MuscleGroup>,
    val secondaryMuscles: List<MuscleGroup>,
    val equipment: String,
    val difficulty: String,
    val steps: List<String>,
    val cue: String
)

data class PresetStep(
    val exerciseId: String,
    val workSec: Int,
    val restSec: Int,
    val label: String? = null
)

data class RoutinePreset(
    val id: String,
    val name: String,
    val shortName: String,
    val badge: String,
    val description: String,
    val category: ExerciseCategory,
    val rainyDay: Boolean,
    val steps: List<PresetStep>
)

data class SessionTimelineStep(
    val exerciseId: String,
    val name: String,
    val category: ExerciseCategory,
    val met: Double,
    val unilateral: Boolean,
    val workSec: Int,
    val restSec: Int,
    val cue: String
)
