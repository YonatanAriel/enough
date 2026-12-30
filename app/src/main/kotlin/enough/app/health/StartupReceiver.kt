package enough.app.health

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import enough.app.sync.SyncSchedule

/** After a restart or an update the guard was replaced without a goodbye. This checks that it came back. */
class StartupReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in STARTS) return
        WatchdogJob.keepScheduled(context)
        WatchdogJob.checkSoon(context)
        SyncSchedule(context).keep()
    }

    private companion object {
        val STARTS = setOf(Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED)
    }
}
