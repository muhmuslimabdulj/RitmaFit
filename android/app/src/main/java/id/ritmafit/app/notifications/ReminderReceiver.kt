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
import id.ritmafit.app.model.SkipReason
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

                val todaySkip = s.skipLogs.firstOrNull { it.profileId == profile.id && it.dateKey == today }
                if (todaySkip != null) return // pengguna sudah izin/istirahat hari ini

                val yesterday = UnitFormatter.addDays(today, -1)
                val yesterdaySkip = s.skipLogs.firstOrNull { it.profileId == profile.id && it.dateKey == yesterday }

                val acwr = LoadAndPlateauEngine.calculateAcwr(workouts, today)
                val streak = RecommendationEngine.countConsecutiveActiveDays(workouts, today)
                val todayIdx = UnitFormatter.weekdayIndexMon0(today)
                val presetId = schedule.days.firstOrNull { it.dayIndex == todayIdx }?.presetId ?: "preset-quick-10"
                val presetName = ExerciseCatalog.findPreset(presetId).shortName

                val (title, body) = when {
                    yesterdaySkip != null -> when (yesterdaySkip.reason) {
                        SkipReason.SICK ->
                            "Cek kondisi badan dulu yuk" to "Kemarin kamu istirahat karena kurang enak badan. Kalau sudah enakan, coba peregangan ringan 10 menit."
                        SkipReason.TIRED ->
                            "Kembali pelan-pelan hari ini" to "Setelah istirahat kemarin, Coach siapkan gerakan ringan supaya badan makin segar."
                        SkipReason.BUSY ->
                            "Sesi super singkat 8–10 menit" to "Kemarin jadwal padat? Hari ini cukup sesi ringkas bareng Coach biar ritme tetap jalan!"
                        SkipReason.TRAVEL_WEATHER ->
                            "Latihan indoor tanpa alat siap!" to "Tidak perlu keluar rumah — 10 menit latihan dalam ruangan sudah cukup untuk hari ini."
                        SkipReason.PLANNED_REST ->
                            "Siap latihan dengan tenaga baru!" to "Setelah hari istirahat kemarin, waktunya kembali ke $presetName bersama Coach."
                    }
                    acwr.status == "high_risk" || streak >= 5 ->
                        "Waktunya pemulihan ringan" to "Aktivitasmu cukup padat belakangan. Cukup peregangan 10 menit hari ini biar badan cepat pulih."
                    presetId == "rest" ->
                        "Hari istirahat terjadwal" to "Jaga hidrasi dan cukup jalan santai atau peregangan ringan bila perlu."
                    else ->
                        "Jadwal latihan: $presetName" to "Luangkan 10–20 menit hari ini bareng Coach, atau catat Skip kalau berhalangan."
                }
                if (presetId == "rest" && acwr.status != "high_risk" && yesterdaySkip == null) return

                ReminderScheduler.showNotification(
                    context = context,
                    notifId = 4102,
                    title = title,
                    body = body,
                    actionLabel = "Buka Coach",
                    openTab = "today"
                )
            }

            ReminderScheduler.TYPE_MEAL -> {
                if (!s.notifMealEnabled) return
                val todayMeals = intakes.filter { it.dateKey == today }
                val todayKcal = todayMeals.sumOf { it.kcal }
                val todayWaterMl = snap.waterLogs
                    .firstOrNull { it.profileId == profile.id && it.dateKey == today }?.amountMl ?: 0
                val waterGoal = profile.dailyWaterGoalMl.coerceAtLeast(1000)
                val mealsEnough = todayMeals.size >= 2 || todayKcal >= 1000
                val waterLow = todayWaterMl < (waterGoal * 0.5).roundToInt()

                if (mealsEnough && !waterLow) return // sudah lengkap semua

                val (title, body) = when {
                    todayMeals.isEmpty() && waterLow ->
                        "Cek catatan makan & air hari ini" to "Belum ada catatan makan dan air baru $todayWaterMl ml. Luangkan 15 detik biar Coach makin akurat."
                    todayMeals.isEmpty() ->
                        "Tutup catatan makan hari ini" to "Belum ada catatan makan hari ini. Ketik menu singkat atau salin catatan kemarin dalam 1 ketukan."
                    !mealsEnough && waterLow ->
                        "Lengkapi makan & minum air dulu" to "Baru tercatat $todayKcal kkal dan $todayWaterMl/$waterGoal ml air. Lengkapi sebelum tidur ya!"
                    !mealsEnough ->
                        "Tutup catatan makan hari ini" to "Hari ini baru tercatat $todayKcal kkal. Lengkapi catatan makan malammu supaya target kalori akurat."
                    else ->
                        "Jangan lupa minum air!" to "Catatan makanmu sudah rapi, tapi air minum baru $todayWaterMl/$waterGoal ml. Tambah 1–2 gelas ya."
                }
                ReminderScheduler.showNotification(
                    context = context,
                    notifId = 4103,
                    title = title,
                    body = body,
                    actionLabel = if (!mealsEnough) "Catat Makan" else "Buka Hari Ini",
                    openSheet = if (!mealsEnough) "meal" else null,
                    openTab = "today"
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
