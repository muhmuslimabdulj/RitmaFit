package id.ritmafit.app.data

/**
 * Referensi Skema Data Room / SQLite yang setara 1:1 dengan IndexedDB `RitmaFitDB` (v1) pada PWA.
 *
 * File ini sengaja bebas ketergantungan compiler Room/KSP agar kerangka proyek ringan dan cepat
 * dikompilasi. Jika nanti ingin migrasi ke native SQLite/Room penuh, tambahkan anotasi
 * `@Entity`, `@PrimaryKey`, dan `@ForeignKey` sesuai skema di bawah (lihat juga docs/SCHEMA_ROOM_SQLITE.md).
 */

data class ProfileEntity(
    val id: String,
    val name: String,
    val age: Int,
    val sex: String, // "male" | "female" | "other"
    val heightCm: Double,
    val startWeightKg: Double,
    val shortGoalKg: Double,
    val longGoalKg: Double,
    val baselineTdee: Int,
    val estimatedDailyIntakeKcal: Int?,
    val weeklyWeightLogsGoal: Int = 5,
    val weeklySessionsGoal: Int = 4,
    val weeklyDistanceGoalKm: Double = 10.0,
    val weightUnit: String = "kg", // "kg" | "lb"
    val distanceUnit: String = "km", // "km" | "mi"
    val createdAtIso: String
)

data class WeightLogEntity(
    val id: String,
    val profileId: String,
    val dateKey: String, // YYYY-MM-DD (zona waktu lokal)
    val timestampIso: String,
    val weightKg: Double,
    val bowelMovement: Boolean,
    val urinated: Boolean,
    val highSaltCarb: Boolean,
    val note: String = ""
)

data class WorkoutSessionEntity(
    val id: String,
    val profileId: String,
    val dateKey: String,
    val timestampIso: String,
    val title: String,
    val type: String, // "workout" | "run"
    val category: String, // "kardio" | "kekuatan" | "mobilitas"
    val durationSec: Int,
    val distanceKm: Double = 0.0,
    val elevationGainM: Int = 0,
    val kcal: Int,
    val avgMet: Double,
    val weightKgUsed: Double,
    val rpe: Int? = null,
    val hrOverrideKcal: Int? = null,
    val exercisesJson: String = "[]",
    val trackpointsJson: String = "[]",
    val notes: String = "",
    val source: String = "guided"
)

data class IntakeLogEntity(
    val id: String,
    val profileId: String,
    val dateKey: String,
    val kcal: Int
)

data class WeeklyScheduleEntity(
    val id: String,
    val profileId: String,
    val daysJson: String // JSON array 7 hari (0=Senin..6=Minggu)
)
