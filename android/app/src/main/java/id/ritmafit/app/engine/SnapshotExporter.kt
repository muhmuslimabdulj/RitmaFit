package id.ritmafit.app.engine

import id.ritmafit.app.model.Profile
import id.ritmafit.app.model.WeightLog
import id.ritmafit.app.model.WorkoutSession
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class SnapshotRange(val code: String, val labelId: String) {
    D7("7D", "7 Hari"),
    D14("14D", "14 Hari"),
    D30("30D", "30 Hari"),
    LAST_RUN("LAST_RUN", "Last Run")
}

/**
 * Generator ringkasan teks deterministik siap copy-paste ke chat AI (Copy-to-Chat Export).
 * Toggle privasi `includeNotes` default false agar catatan bebas & status BAB/BAK tidak bocor.
 */
object SnapshotExporter {

    fun generate(
        range: SnapshotRange = SnapshotRange.D14,
        includeNotes: Boolean = false,
        profile: Profile,
        trend: WeightTrendEngine.TrendAnalysis,
        workouts: List<WorkoutSession>,
        weightLogs: List<WeightLog>,
        acwr: LoadAndPlateauEngine.AcwrResult,
        todayKey: String = UnitFormatter.todayDateKey(),
        intakeLogs: List<id.ritmafit.app.model.IntakeLog> = emptyList(),
        waterLogs: List<id.ritmafit.app.model.WaterLog> = emptyList(),
        waistLogs: List<id.ritmafit.app.model.WaistLog> = emptyList(),
        calorieTargetKcal: Int? = null
    ): String {
        val wUnit = profile.weightUnit
        val dUnit = profile.distanceUnit
        val daysWindow = when (range) {
            SnapshotRange.D7 -> 6
            SnapshotRange.D14 -> 13
            SnapshotRange.D30 -> 29
            SnapshotRange.LAST_RUN -> 0
        }

        val cp1 = String.format(Locale.US, "%.1f", UnitFormatter.fromKg(profile.shortGoalKg, wUnit))
        val cp2 = String.format(Locale.US, "%.1f", UnitFormatter.fromKg(profile.longGoalKg, wUnit))

        val latestPt = trend.latest
        val weightLine = if (latestPt == null) {
            "Weight: latest - | EMA7 - | EMA14 - | delta_24h 0.00${wUnit.label} (no_data)"
        } else {
            val lVal = String.format(Locale.US, "%.2f", UnitFormatter.fromKg(latestPt.weightKg, wUnit))
            val e7 = String.format(Locale.US, "%.2f", UnitFormatter.fromKg(trend.ema7, wUnit))
            val e14 = String.format(Locale.US, "%.2f", UnitFormatter.fromKg(trend.ema14, wUnit))
            val dVal = UnitFormatter.fromKg(trend.deltaDayKg, wUnit)
            val dSign = when {
                dVal > 0.004 -> "+"
                dVal < -0.004 -> "-"
                else -> ""
            }
            val dStr = "$dSign${String.format(Locale.US, "%.2f", abs(dVal))}${wUnit.label}"

            val flags = if (includeNotes) {
                buildList {
                    if (latestPt.noise.isNoise) add("fluktuasi_cairan")
                    add("BAB:${if (latestPt.bowelMovement) "ya" else "belum"}")
                    add("BAK:${if (latestPt.urinated) "ya" else "belum"}")
                    if (latestPt.highSaltCarb) add("garam_karbo:tinggi")
                }.joinToString(", ")
            } else {
                if (latestPt.noise.isNoise) "fluktuasi_cairan" else "normal"
            }
            "Weight: latest ${lVal}${wUnit.label} | EMA7 ${e7}${wUnit.label} | EMA14 ${e14}${wUnit.label} | delta_24h $dStr ($flags)"
        }

        val lastRun = workouts
            .filter { it.type == "run" || it.distanceKm > 0.0 }
            .maxWithOrNull(compareBy<WorkoutSession> { it.dateKey }.thenBy { it.timestampIso })

        val scopedWorkouts = if (range == SnapshotRange.LAST_RUN) {
            listOfNotNull(lastRun)
        } else {
            workouts.filter {
                UnitFormatter.daysBetween(it.dateKey, todayKey) in 0..daysWindow
            }
        }

        val totalKcal = scopedWorkouts.sumOf { it.kcal }
        val acwrVal = acwr.ratio?.let { String.format(Locale.US, "%.2f", it) } ?: "n/a"
        val acwrStatus = when (acwr.status) {
            "optimal" -> "optimal"
            "low" -> "low_load"
            "caution" -> "caution"
            "high_risk" -> "high_deload"
            else -> "building_baseline"
        }
        val workoutLine = "Workout: ${scopedWorkouts.size} sessions, $totalKcal kcal (MET), ACWR $acwrVal ($acwrStatus)"

        val lastRunLine = if (lastRun == null) {
            "Last_Run: none"
        } else {
            val dist = String.format(Locale.US, "%.2f", UnitFormatter.fromKm(lastRun.distanceKm, dUnit))
            val dur = UnitFormatter.formatRunDurationCompact(lastRun.durationSec)
            val pace = UnitFormatter.formatPaceCompact(lastRun.durationSec, lastRun.distanceKm, dUnit)
            "Last_Run: $dist ${dUnit.label}, $dur, avg_pace $pace, elev +${lastRun.elevationGainM}m"
        }

        val lines = mutableListOf(
            "[RITMAFIT SNAPSHOT | ${range.code} | UNIT: ${wUnit.label}, ${dUnit.label}, kcal]",
            "Profile: ${profile.age}y, ${profile.heightCm.roundToInt()}cm, target ${cp1}${wUnit.label} -> ${cp2}${wUnit.label}",
            weightLine,
            workoutLine,
            lastRunLine
        )

        if (range != SnapshotRange.LAST_RUN) {
            val scopedIntakeByDay = intakeLogs
                .filter { UnitFormatter.daysBetween(it.dateKey, todayKey) in 0..daysWindow && it.kcal > 0 }
                .groupBy { it.dateKey }
            if (scopedIntakeByDay.isNotEmpty()) {
                val avgKcal = (scopedIntakeByDay.values.sumOf { day -> day.sumOf { it.kcal } }.toDouble() / scopedIntakeByDay.size).roundToInt()
                val proteinDays = scopedIntakeByDay.values.mapNotNull { day ->
                    day.mapNotNull { it.proteinG }.takeIf { it.isNotEmpty() }?.sum()
                }
                val proteinTxt = if (proteinDays.isNotEmpty()) {
                    " | protein ${(proteinDays.sum() / proteinDays.size).roundToInt()}g/d"
                } else ""
                val targetTxt = calorieTargetKcal?.let { " | target ${it} kcal/d" }.orEmpty()
                lines.add("Intake: avg $avgKcal kcal/d (${scopedIntakeByDay.size}d)$proteinTxt$targetTxt")
            }

            val scopedWater = waterLogs.filter { UnitFormatter.daysBetween(it.dateKey, todayKey) in 0..daysWindow && it.amountMl > 0 }
            if (scopedWater.isNotEmpty()) {
                val avgWater = (scopedWater.sumOf { it.amountMl }.toDouble() / scopedWater.size).roundToInt()
                lines.add("Water: avg ${avgWater}ml/d (${scopedWater.size}d)")
            }

            val latestWaist = waistLogs.maxByOrNull { it.dateKey }
            if (latestWaist != null) {
                lines.add("Waist: ${String.format(Locale.US, "%.1f", latestWaist.waistCm)}cm (${latestWaist.dateKey})")
            }
        }

        if (includeNotes) {
            val notesPool = linkedSetOf<String>()
            weightLogs
                .filter { it.note.isNotBlank() }
                .filter { range == SnapshotRange.LAST_RUN || UnitFormatter.daysBetween(it.dateKey, todayKey) in 0..daysWindow }
                .sortedByDescending { it.dateKey }
                .take(3)
                .forEach { notesPool.add("${it.dateKey}: ${it.note.trim().replace(Regex("\\s+"), " ")}") }

            scopedWorkouts
                .filter { it.notes.isNotBlank() }
                .take(3)
                .forEach { notesPool.add("${it.dateKey} (${it.title}): ${it.notes.trim().replace(Regex("\\s+"), " ")}") }

            val joined = notesPool.joinToString(" | ").take(280)
            lines.add("Notes: ${joined.ifBlank { "-" }}")
        }

        val taskLine = if (range == SnapshotRange.LAST_RUN) {
            "Task: Evaluasi pace/beban sesi lari terakhir & saran pemulihan/latihan 7 hari ke depan secara ringkas."
        } else {
            "Task: Evaluasi tren berat & saran penyesuaian 7 hari ke depan secara ringkas."
        }
        lines.add(taskLine)

        return lines.joinToString("\n")
    }
}
