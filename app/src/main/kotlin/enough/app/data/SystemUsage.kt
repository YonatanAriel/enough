package enough.app.data

import android.app.usage.UsageEvents
import android.app.usage.UsageEvents.Event
import android.app.usage.UsageStatsManager
import android.content.Context
import enough.app.system.InstalledApps
import enough.core.usage.AppSpans
import enough.core.usage.Bucket
import enough.core.usage.PhoneDiary
import enough.core.usage.PhoneEvent
import enough.core.usage.PhoneEvent.Kind
import enough.core.usage.UsageRecord
import enough.core.usage.UsageTally

/** Reads Android's own diary of the last days. Fills the gaps when the guard wasn't running. */
class SystemUsage(private val context: Context) {
    private val usageStats = context.getSystemService(UsageStatsManager::class.java)

    /** Time per app. Empty when usage access isn't granted. */
    fun since(startMillis: Long, endMillis: Long = System.currentTimeMillis()): Map<UsageTally.Slot, Long> =
        read(startMillis, endMillis).usage.associate { UsageTally.Slot(it.bucket, it.key) to it.millis }

    /** Time per app, and unlocks. Home screens and this app are left out. */
    fun read(startMillis: Long, endMillis: Long = System.currentTimeMillis()): UsageRecord {
        val diary = PhoneDiary(notCounted = InstalledApps(context).homeScreens() + context.packageName)
        // An app that was already open at the start was opened some time before it.
        forEachEvent(startMillis - AppSpans.LONGEST_GUESS, endMillis, diary::add)

        val first = Bucket.at(startMillis)
        val record = diary.until(endMillis)
        return UsageRecord(
            usage = record.usage.filter { it.bucket >= first },
            unlocks = record.unlocks.filterKeys { it >= first },
        )
    }

    /** The app that was opened last and hasn't left since. Null when that was long ago or can't be told. */
    fun appInFront(nowMillis: Long = System.currentTimeMillis()): String? {
        val spans = AppSpans()
        forEachEvent(nowMillis - LONG_AGO_MILLIS, nowMillis, spans::add)
        return spans.appInFront
    }

    private fun forEachEvent(startMillis: Long, endMillis: Long, use: (PhoneEvent) -> Unit) {
        val events = usageStats.queryEvents(startMillis, endMillis) ?: return
        val event = Event()
        while (events.getNextEvent(event)) use(event.toPhoneEvent())
    }

    private fun UsageEvents.Event.toPhoneEvent() = PhoneEvent(timeStamp, kind(), packageName.orEmpty(), className)

    private fun UsageEvents.Event.kind(): Kind = when (eventType) {
        Event.ACTIVITY_RESUMED -> Kind.RESUMED
        Event.ACTIVITY_PAUSED -> Kind.PAUSED
        Event.ACTIVITY_STOPPED -> Kind.STOPPED
        Event.SCREEN_NON_INTERACTIVE -> Kind.SCREEN_OFF
        Event.KEYGUARD_SHOWN -> Kind.LOCKED
        Event.KEYGUARD_HIDDEN -> Kind.UNLOCKED
        Event.DEVICE_SHUTDOWN -> Kind.SHUT_DOWN
        Event.DEVICE_STARTUP -> Kind.STARTED_UP
        else -> Kind.OTHER
    }

    private companion object {
        const val LONG_AGO_MILLIS = 60 * 60 * 1000L
    }
}
