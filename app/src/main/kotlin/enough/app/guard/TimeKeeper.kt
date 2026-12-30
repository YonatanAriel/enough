package enough.app.guard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import enough.app.data.SystemUsage
import enough.app.data.UsageDatabase
import enough.core.time.DayWindow
import enough.core.usage.Bucket
import enough.core.usage.DayUsage
import enough.core.usage.Moment
import enough.core.usage.UsageMeter
import enough.core.usage.UsageTally
import enough.core.usage.UsageTally.Slot

/** Counts in memory and saves in the background, so nothing on the blocking path waits for the disk. */
class TimeKeeper(private val context: Context) {
    private val database = UsageDatabase(context)
    private val disk = Worker("disk")
    private val main = Handler(Looper.getMainLooper())
    private val tally = UsageTally()
    private val meter = UsageMeter(tally)
    private val saving = Runnable { safely("save regularly", ::saveRegularly) }
    private var isCounting = false

    /** False for a moment after the start, while today's time still looks shorter than it is. */
    var isLoaded = false
        private set

    /** Loads recent days, then asks Android about the time during which the guard wasn't running. */
    fun start(onFilled: () -> Unit) {
        val since = Bucket.at(System.currentTimeMillis()) - KEPT_BUCKETS
        disk.ask("load usage", work = { database.usage(since..Long.MAX_VALUE) }) { saved ->
            // Added, not compared: the guard may have counted a few seconds since it started.
            saved?.forEach { tally.add(it.bucket, it.key, it.millis) }
            isLoaded = true
            onFilled()
            fillGaps(since, onFilled)
        }
    }

    fun switchTo(keys: Set<String>) {
        meter.switchTo(keys, moment())
        if (keys.isNotEmpty() == isCounting) return
        isCounting = keys.isNotEmpty()
        main.removeCallbacks(saving)
        if (isCounting) main.postDelayed(saving, SAVE_EVERY_MILLIS) else save()
    }

    fun usageDuring(window: DayWindow): DayUsage = tally.during(window)

    fun recordBlock(key: String, reason: String) {
        val at = System.currentTimeMillis()
        disk.run("record block") { database.addBlock(at, key, reason) }
    }

    fun stop() {
        main.removeCallbacksAndMessages(null)
        switchTo(emptySet())
        save()
        disk.run("close database", database::close)
        disk.stop()
    }

    /**
     * Android's record overlaps with ours, so the larger number wins and nothing is counted twice. What the guard has
     * counted since the question was asked is part of ours only, and gets lost in a few seconds at most.
     */
    private fun fillGaps(since: Long, onFilled: () -> Unit) =
        disk.ask("fill gaps", work = { SystemUsage(context).since(since * Bucket.MILLIS) }) { missed ->
            missed?.forEach { (slot: Slot, millis) -> tally.raiseTo(slot.bucket, slot.key, millis) }
            save()
            onFilled()
        }

    private fun saveRegularly() {
        meter.countUpTo(moment())
        save()
        main.postDelayed(saving, SAVE_EVERY_MILLIS)
    }

    private fun save() {
        tally.forgetBefore(Bucket.at(System.currentTimeMillis()) - KEPT_BUCKETS)
        val changes = tally.takeChanges()
        if (changes.isNotEmpty()) disk.run("save usage") { database.save(changes) }
    }

    private fun moment() = Moment(System.currentTimeMillis(), SystemClock.elapsedRealtime())

    private companion object {
        const val SAVE_EVERY_MILLIS = 30_000L

        /** Two days: today can last up to 36 hours after its start was moved. */
        const val KEPT_BUCKETS = 2 * 24 * 4
    }
}
