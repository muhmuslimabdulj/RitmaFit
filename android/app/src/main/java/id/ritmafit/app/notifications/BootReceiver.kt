package id.ritmafit.app.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.ritmafit.app.data.RitmaFitDatabase
import id.ritmafit.app.data.RitmaFitRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != Intent.ACTION_TIME_CHANGED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = RitmaFitRepository(RitmaFitDatabase.getInstance(context.applicationContext).dao())
                val snap = repo.getSnapshotOnce() ?: return@launch
                ReminderScheduler.syncAll(context.applicationContext, snap.settings)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
