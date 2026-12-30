package enough.app.guard

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import enough.app.data.SystemUsage
import enough.app.data.UsageDatabase
import enough.core.decide.Verdict
import enough.core.rules.Visit
import enough.core.time.DayWindow
import enough.core.usage.Bucket
import enough.core.usage.DayUsage
import enough.core.usage.Moment
import enough.core.usage.UsageKey
import enough.core.usage.UsageMeter
import enough.core.usage.UsageTally
import java.time.ZonedDateTime
import java.util.concurrent.Executors

/** Counts in memory and saves in the background, so nothing on the blocking path waits for the disk. */
class TimeKeeper(private val context: Context) {
    private val database = UsageDatabase(context)
    private val disk = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val tally = UsageTally()
    private val meter = UsageMeter(tally)
    private var isCounting = false

    fun now(): ZonedDateTime = ZonedDateTime.now()

    /** Loads recent days, then asks Android about the time during which the guard wasn't running. */
    fun start(onFilled: () -> Unit) {
        val since = Bucket.at(System.currentTimeMillis()) - KEPT_BUCKETS
        database.usage(since..Long.MAX_VALUE).forEach { tally.raiseTo(it.bucket, it.key, it.millis) }
        tally.takeChanges()
        disk.execute {
            val missed = SystemUsage(context).since(since * Bucket.MILLIS)
            main.post {
                missed.forEach { (slot, millis) -> tally.raiseTo(slot.bucket, slot.key, millis) }
                save()
                onFilled()
            }
        }
    }

    fun switchTo(keys: Set<String>) {
        val wasCounting = isCounting
        meter.switchTo(keys, moment())
        isCounting = keys.isNotEmpty()
        if (isCounting && !wasCounting) main.postDelayed(::saveRegularly, SAVE_EVERY_MILLIS)
        if (!isCounting && wasCounting) save()
    }

    fun usageDuring(window: DayWindow): DayUsage = tally.during(window)

    fun recordBlock(visit: Visit, verdict: Verdict.Blocked) {
        val at = System.currentTimeMillis()
        val key = visit.host?.takeIf { visit.app !in verdict.rule.apps }?.let(UsageKey::site) ?: UsageKey.app(visit.app)
        disk.execute { database.addBlock(at, key, verdict.reason.name) }
    }

    fun stop() {
        main.removeCallbacksAndMessages(null)
        switchTo(emptySet())
        save()
        disk.execute(database::close)
        disk.shutdown()
    }

    private fun saveRegularly() {
        if (!isCounting) return
        meter.countUpTo(moment())
        save()
        main.postDelayed(::saveRegularly, SAVE_EVERY_MILLIS)
    }

    private fun save() {
        tally.forgetBefore(Bucket.at(System.currentTimeMillis()) - KEPT_BUCKETS)
        val changes = tally.takeChanges()
        if (changes.isNotEmpty()) disk.execute { database.save(changes) }
    }

    private fun moment() = Moment(System.currentTimeMillis(), SystemClock.elapsedRealtime())

    private companion object {
        const val SAVE_EVERY_MILLIS = 30_000L

        /** Two days: today can last up to 36 hours after its start was moved. */
        const val KEPT_BUCKETS = 2 * 24 * 4
    }
}
