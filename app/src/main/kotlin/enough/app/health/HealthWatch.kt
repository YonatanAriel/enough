package enough.app.health

import android.content.Context
import enough.app.widget.HomeWidget

/** What the guard reports about its own life. Called in the guard's process. */
object HealthWatch {
    fun guardConnected(context: Context) {
        GuardLog(context).connected()
        StopAlert(context).clear()
        WatchdogJob.keepScheduled(context)
    }

    /** The owner switched it off. It stays off, and nothing nags about it. */
    fun guardSwitchedOff(context: Context) {
        GuardLog(context).goodbye()
        StopAlert(context).clear()
        HomeWidget.blockingStopped(context)
    }
}
