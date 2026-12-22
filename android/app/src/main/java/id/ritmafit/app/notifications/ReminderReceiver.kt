package id.ritmafit.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.ritmafit.app.data.ExerciseCatalog
import id.ritmafit.app.data.RitmaFitDatabase
import id.ritmafit.app.data.RitmaFitRepository
import id.ritmafit.app.engine.LoadAndPlateauEngine
import id.ritmafit.app.engine.RecommendationEngine
import id.ritmafit.app.engine.UnitFormatter
import id.ritmafit.app.engine.WeightTrendEngine
import id.ritmafit.app.model.WeeklySchedule
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra(ReminderScheduler.EXTRA_TYPE) ?: return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                handleReminder(context.applicationContext, type)
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun handleReminder(context: Context, type: String) {
        val db = RitmaFitDatabase.getInstance(context)
        val repo = RitmaFitRepository(db.dao())
        val snap = repo.getSnapshotOnce() ?: return
        val s = snap.settings

        // Jadwalkan ulang kejadian berikutnya lebih dulu supaya jadwal tidak terputus
        if (s.notifEnabled && ReminderScheduler.hasPermission(context)) {
            when (type) {
                ReminderScheduler.TYPE_MORNING -> if (s.notifMorningEnabled) {
                    ReminderScheduler.scheduleDaily(context, type, ReminderScheduler.requestCodeFor(type), s.notifMorningHour, s.notifMorningMin, forceNextDay = true)
                }
                ReminderScheduler.TYPE_WORKOUT -> if (s.notifWorkoutEnabled) {
                    ReminderScheduler.scheduleDaily(context, type, ReminderScheduler.requestCodeFor(type), s.notifWorkoutHour, s.notifWorkoutMin, forceNextDay = true)
                }
                ReminderScheduler.TYPE_MEAL -> if (s.notifMealEnabled) {
                    ReminderScheduler.scheduleDaily(context, type, ReminderScheduler.requestCodeFor(type), s.notifMealHour, s.notifMealMin, forceNextDay = true)
                }
                ReminderScheduler.TYPE_WEEKLY -> if (s.notifWeeklyEnabled) {
                    ReminderScheduler.scheduleWeeklySunday(context, s.notifWeeklyHour, s.notifWeeklyMin, forceNextWeek = true)
                }
            }
        } else return

        val profile = snap.profiles.firstOrNull { it.id == snap.activeProfileId } ?: snap.profiles.firstOrNull() ?: return
        val today = UnitFormatter.todayDateKey()
        val wLogs = snap.weightLogs.filter { it.profileId == profile.id }
        val workouts = snap.workouts.filter { it.profileId == profile.id }
        val intakes = snap.intakeLogs.filter { it.profileId == profile.id }
        val schedule = snap.schedules.firstOrNull { it.profileId == profile.id }
            ?: WeeklySchedule("sched_${profile.id}", profile.id, ExerciseCatalog.defaultScheduleDays)

        when (type) {
            ReminderScheduler.TYPE_MORNING -> {
                if (!s.notifMorningEnabled) return
                val alreadyWeighed = wLogs.any { it.dateKey == today }
                if (alreadyWeighed) return // anti-spam
                ReminderScheduler.showNotification(
                    context = context,
                    notifId = 4101,
                    title = "Waktunya timbang pagi",
                    body = "Catat berat pagi sebelum makan agar tren 7 hari tetap rapi dan akurat.",
                    actionLabel = "Catat Berat",
                    openSheet = "weight"
                )
            }

            ReminderScheduler.TYPE_WORKOUT -> {
                if (!s.notifWorkoutEnabled) return
                val alreadyWorkedOut = workouts.any { it.dateKey == today }
                if (alreadyWorkedOut) return // anti-spam
                val acwr = LoadAndPlateauEngine.calculateAcwr(workouts, today)
                val streak = RecommendationEngine.countConsecutiveActiveDays(workouts, today)
                val todayIdx = UnitFormatter.weekdayIndexMon0(today)
                val presetId = schedule.days.firstOrNull { it.dayIndex == todayIdx }?.presetId ?: "preset-quick-10"
                val presetName = ExerciseCatalog.findPreset(presetId).shortName

                val (title, body) = if (acwr.status == "high_risk" || streak >= 5) {
                    "Waktunya pemulihan ringan" to "Aktivitasmu cukup padat belakangan. Cukup peregangan 10 menit hari ini biar badan cepat pulih."
                } else if (presetId == "rest") {
                    "Hari istirahat terjadwal" to "Jaga hidrasi dan cukup jalan santai atau peregangan ringan bila perlu."
                } else {
                    "Jadwal latihan: $presetName" to "Luangkan 10–20 menit hari ini untuk menjaga konsistensi minggu ini."
                }
                if (presetId == "rest" && acwr.status != "high_risk") return

                ReminderScheduler.showNotification(
                    context = context,
                    notifId = 4102,
                    title = title,
                    body = body,
                    actionLabel = "Mulai Latihan",
                    openTab = "train"
                )
            }

            ReminderScheduler.TYPE_MEAL -> {
                if (!s.notifMealEnabled) return
                val todayMeals = intakes.filter { it.dateKey == today }
                val todayKcal = todayMeals.sumOf { it.kcal }
                if (todayMeals.size >= 2 || todayKcal >= 1000) return // sudah cukup lengkap
                val body = if (todayMeals.isEmpty()) {
                    "Belum ada catatan kalori makan hari ini. Tempel ringkasan makan atau ketik cepat dalam 10 detik."
                } else {
                    "Hari ini baru tercatat $todayKcal kkal. Lengkapi catatan makan malammu supaya target kalori akurat."
                }
                ReminderScheduler.showNotification(
                    context = context,
                    notifId = 4103,
                    title = "Tutup catatan makan hari ini",
                    body = body,
                    actionLabel = "Catat Makan",
                    openSheet = "meal"
                )
            }

            ReminderScheduler.TYPE_WEEKLY -> {
                if (!s.notifWeeklyEnabled) return
                val weekStart = UnitFormatter.addDays(today, -6)
                val trend = WeightTrendEngine.analyze(wLogs, s.noiseDetectionEnabled, profile.startWeightKg)
                val weekSess = workouts.filter { it.dateKey in weekStart..today }
                val weekBurn = weekSess.sumOf { it.kcal }
                val weekIntakeByDay = intakes
                    .filter { it.dateKey in weekStart..today && it.kcal > 0 }
                    .groupBy { it.dateKey }
                val avgIntakeTxt = if (weekIntakeByDay.isNotEmpty()) {
                    val avg = (weekIntakeByDay.values.sumOf { d -> d.sumOf { it.kcal } }.toDouble() / weekIntakeByDay.size).roundToInt()
                    " • rata-rata makan $avg kkal/hr"
                } else ""
                val deltaTxt = if (trend.latest != null) {
                    "Tren EMA-7: ${UnitFormatter.formatSignedWeight(trend.delta7dEmaKg, profile.weightUnit)}"
                } else "Belum ada timbangan minggu ini"

                ReminderScheduler.showNotification(
                    context = context,
                    notifId = 4104,
                    title = "Evaluasi minggu ini",
                    body = "$deltaTxt • ${weekSess.size} sesi ($weekBurn kkal)$avgIntakeTxt.",
                    actionLabel = "Lihat Tren",
                    openTab = "history"
                )
            }
        }
    }
}
