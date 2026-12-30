package enough.app

import android.app.Application
import enough.app.health.WatchdogJob
import enough.app.parts.AppParts
import enough.app.sync.SyncSchedule
import enough.app.ui.contract.ScreenParts
import enough.app.ui.contract.ScreenPartsOwner

/**
 * Android makes one of these in each process. The process named after the package belongs to the screens; the guard's
 * has `:guard` behind that name and gets nothing from here, so that it stays small.
 */
class EnoughApplication : Application(), ScreenPartsOwner {
    override val screenParts: ScreenParts by lazy {
        check(isForScreens) { "the guard has no screens" }
        AppParts(this)
    }

    private val isForScreens get() = getProcessName() == packageName

    override fun onCreate() {
        super.onCreate()
        if (!isForScreens) return
        WatchdogJob.keepScheduled(this)
        SyncSchedule(this).keep()
    }
}
