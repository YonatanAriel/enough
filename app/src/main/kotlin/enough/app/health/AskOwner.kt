package enough.app.health

import android.content.Context
import enough.app.data.Stores
import java.time.LocalTime

/** Leaves the repair to the owner: shows what stopped and opens the right settings page. */
class AskOwner(private val context: Context) : GuardRepair {
    private val alert = StopAlert(context)
    private val notices = NoticeLog(context)

    override fun attempt(cause: StopCause) {
        val settings = Stores(context).settings
        val now = System.currentTimeMillis()
        val connectedAt = GuardLog(context).read()?.connectedAt
        val shownForThisStop = notices.stopAlertAt?.takeIf { connectedAt == null || it >= connectedAt }

        if (!AlertRules.allows(settings, LocalTime.now())) return
        if (!AlertRules.isDue(cause, now, shownForThisStop)) return
        if (alert.show(cause, settings.language)) notices.stopAlertAt = now
    }
}
