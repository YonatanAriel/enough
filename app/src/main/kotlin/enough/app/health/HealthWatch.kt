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

    /** Android ended it in an orderly way. When the owner switched it off, it stays off and nothing nags about it. */
    fun guardSaidGoodbye(context: Context) {
        GuardLog(context).goodbye()
        StopAlert(context).clear()
        HomeWidget.blockingStopped(context)
    }
}
