package enough.app.data

import android.app.usage.UsageEvents
import android.app.usage.UsageEvents.Event
import android.app.usage.UsageStatsManager
import android.content.Context
import enough.core.usage.Moment
import enough.core.usage.UsageKey
import enough.core.usage.UsageMeter
import enough.core.usage.UsageTally

/** Rebuilds time per app from Android's own record. Fills the gaps when the guard wasn't running. */
class SystemUsage(context: Context) {
    private val usageStats = context.getSystemService(UsageStatsManager::class.java)

    /** Empty when usage access isn't granted. */
    fun since(startMillis: Long, endMillis: Long = System.currentTimeMillis()): Map<UsageTally.Slot, Long> {
        val tally = UsageTally()
        val meter = UsageMeter(tally)
        val events = usageStats.queryEvents(startMillis, endMillis) ?: return emptyMap()
        val event = Event()
        var shown: Pair<String, String?>? = null

        while (events.getNextEvent(event)) {
            val activity = event.packageName to event.className
            val next = when (event.eventType) {
                Event.ACTIVITY_RESUMED -> if (event.isScreenSaver) continue else activity
                Event.ACTIVITY_PAUSED, Event.ACTIVITY_STOPPED -> if (activity == shown) null else continue
                Event.SCREEN_NON_INTERACTIVE, Event.KEYGUARD_SHOWN, Event.DEVICE_SHUTDOWN, Event.DEVICE_STARTUP -> null
                else -> continue
            }
            meter.switchTo(setOfNotNull(next?.first?.let(UsageKey::app)), event.moment)
            shown = next
        }
        // An app still open at the end may have been killed long ago, so only what is certain is counted.
        return tally.takeChanges()
    }

    private val UsageEvents.Event.moment get() = Moment(timeStamp, timeStamp)

    private val UsageEvents.Event.isScreenSaver get() = className?.endsWith(".service.dreams.DreamActivity") == true
}
