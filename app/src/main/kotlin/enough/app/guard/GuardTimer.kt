package enough.app.guard

import android.os.Handler
import android.os.Looper
import enough.core.decide.Verdict
import enough.core.rules.Rule
import java.time.Duration
import java.time.ZonedDateTime

/** One alarm for the next moment at which something changes. There is no loop. */
class GuardTimer(private val check: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private val next = Runnable { check() }
    private val shortly = Runnable { check() }
    private var warning: Runnable? = null
    private var warnedFor: ZonedDateTime? = null

    fun schedule(allowed: List<Verdict.Allowed>, now: ZonedDateTime, onWarning: (Rule) -> Unit) {
        handler.removeCallbacks(next)
        warning?.let(handler::removeCallbacks)

        allowed.mapNotNull { it.recheckAt }.minOrNull()?.let { handler.postDelayed(next, now.millisTo(it) + 1) }

        val ending = allowed.filter { it.blocksAt != null }.minByOrNull { it.blocksAt!! } ?: return
        val delay = now.millisTo(ending.blocksAt!!.minus(WARN_BEFORE))
        if (delay < 0) return
        warning = Runnable { warnOnce(ending, onWarning) }.also { handler.postDelayed(it, delay) }
    }

    /** Looks again in a moment. Many calls in a row lead to one look. */
    fun soon() {
        if (!handler.hasCallbacks(shortly)) handler.postDelayed(shortly, SOON_MILLIS)
    }

    fun cancel() = handler.removeCallbacksAndMessages(null)

    private fun warnOnce(ending: Verdict.Allowed, onWarning: (Rule) -> Unit) {
        val last = warnedFor
        if (last != null && Duration.between(last, ending.blocksAt).abs() < WARN_BEFORE) return
        warnedFor = ending.blocksAt
        ending.rule?.let(onWarning)
    }

    private fun ZonedDateTime.millisTo(other: ZonedDateTime) = Duration.between(this, other).toMillis()

    private companion object {
        val WARN_BEFORE: Duration = Duration.ofMinutes(1)
        const val SOON_MILLIS = 200L
    }
}
