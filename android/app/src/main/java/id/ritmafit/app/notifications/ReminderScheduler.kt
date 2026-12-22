package id.ritmafit.app.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import id.ritmafit.app.MainActivity
import id.ritmafit.app.R
import id.ritmafit.app.model.AppSettings
import java.util.Calendar

object ReminderScheduler {

    const val CHANNEL_ID = "ritmafit_reminders"
    const val EXTRA_TYPE = "ritmafit_reminder_type"
    const val EXTRA_OPEN_SHEET = "ritmafit_open_sheet"
    const val EXTRA_OPEN_TAB = "ritmafit_open_tab"

    const val TYPE_MORNING = "morning"
    const val TYPE_WORKOUT = "workout"
    const val TYPE_MEAL = "meal"
    const val TYPE_WEEKLY = "weekly"

    private const val REQ_MORNING = 4101
    private const val REQ_WORKOUT = 4102
    private const val REQ_MEAL = 4103
    private const val REQ_WEEKLY = 4104

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Pengingat Harian",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pengingat timbang pagi, jadwal latihan, catatan kalori, dan evaluasi mingguan."
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else true
    }

    fun syncAll(context: Context, settings: AppSettings) {
        ensureChannel(context)
        if (!settings.notifEnabled || !hasPermission(context)) {
            cancelAll(context)
            return
        }
        if (settings.notifMorningEnabled) {
            scheduleDaily(context, TYPE_MORNING, REQ_MORNING, settings.notifMorningHour, settings.notifMorningMin)
        } else cancel(context, TYPE_MORNING, REQ_MORNING)

        if (settings.notifWorkoutEnabled) {
            scheduleDaily(context, TYPE_WORKOUT, REQ_WORKOUT, settings.notifWorkoutHour, settings.notifWorkoutMin)
        } else cancel(context, TYPE_WORKOUT, REQ_WORKOUT)

        if (settings.notifMealEnabled) {
            scheduleDaily(context, TYPE_MEAL, REQ_MEAL, settings.notifMealHour, settings.notifMealMin)
        } else cancel(context, TYPE_MEAL, REQ_MEAL)

        if (settings.notifWeeklyEnabled) {
            scheduleWeeklySunday(context, settings.notifWeeklyHour, settings.notifWeeklyMin)
        } else cancel(context, TYPE_WEEKLY, REQ_WEEKLY)
    }

    fun cancelAll(context: Context) {
        cancel(context, TYPE_MORNING, REQ_MORNING)
        cancel(context, TYPE_WORKOUT, REQ_WORKOUT)
        cancel(context, TYPE_MEAL, REQ_MEAL)
        cancel(context, TYPE_WEEKLY, REQ_WEEKLY)
    }

    private fun cancel(context: Context, type: String, reqCode: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        am.cancel(buildReceiverPendingIntent(context, type, reqCode))
    }

    fun scheduleDaily(context: Context, type: String, reqCode: Int, hour: Int, minute: Int, forceNextDay: Boolean = false) {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceNextDay || cal.timeInMillis <= now.timeInMillis + 15_000L) {
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildReceiverPendingIntent(context, type, reqCode)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }

    fun scheduleWeeklySunday(context: Context, hour: Int, minute: Int, forceNextWeek: Boolean = false) {
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (forceNextWeek || cal.timeInMillis <= now.timeInMillis + 15_000L) {
            cal.add(Calendar.WEEK_OF_YEAR, 1)
        }
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = buildReceiverPendingIntent(context, TYPE_WEEKLY, REQ_WEEKLY)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.timeInMillis, pi)
    }

    fun requestCodeFor(type: String): Int = when (type) {
        TYPE_MORNING -> REQ_MORNING
        TYPE_WORKOUT -> REQ_WORKOUT
        TYPE_MEAL -> REQ_MEAL
        else -> REQ_WEEKLY
    }

    private fun buildReceiverPendingIntent(context: Context, type: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = "id.ritmafit.app.ACTION_REMINDER_$type"
            putExtra(EXTRA_TYPE, type)
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showNotification(
        context: Context,
        notifId: Int,
        title: String,
        body: String,
        actionLabel: String,
        openSheet: String? = null,
        openTab: String? = null
    ) {
        if (!hasPermission(context)) return
        ensureChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (openSheet != null) putExtra(EXTRA_OPEN_SHEET, openSheet)
            if (openTab != null) putExtra(EXTRA_OPEN_TAB, openTab)
        }
        val contentPi = PendingIntent.getActivity(
            context,
            notifId + 100,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_pulse)
            .setColor(0xFFFF6A1A.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .addAction(0, actionLabel, contentPi)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, notif)
        }
    }

    fun sendTestNotification(context: Context): Boolean {
        if (!hasPermission(context)) return false
        showNotification(
            context = context,
            notifId = 4999,
            title = "Pengingat aktif",
            body = "Notifikasi pagi, jadwal latihan, catatan kalori, dan evaluasi mingguan siap berjalan di perangkat ini.",
            actionLabel = "Catat Makan",
            openSheet = "meal"
        )
        return true
    }
}
