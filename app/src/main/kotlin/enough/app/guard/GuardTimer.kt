package enough.app.guard

import android.os.Handler
import android.os.Looper

/**
 * Wakes the guard at the next moment at which something changes. There is no loop: with nothing to wait for, nothing
 * runs. The clock behind it stops while the phone sleeps, so the guard also looks whenever the screen turns on.
 */
class GuardTimer(check: () -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private val next = Runnable(check)
    private val afterEvent = SETTLE_MILLIS.associateWith { Runnable(check) }
    private val afterLastEvent = Runnable(check)

    /** Replaces the earlier appointment. The soonest of [delays] counts. */
    fun nextIn(delays: List<Long>) {
        handler.removeCallbacks(next)
        delays.minOrNull()?.let { handler.postDelayed(next, it.coerceAtLeast(SHORTEST_MILLIS)) }
    }

    /**
     * Right after an app opens, Android may still hand out the old list of windows. A busy phone needs longer to catch
     * up, and doesn't always tell when it has, so there is one more look when everything has been quiet for a while.
     */
    fun lookAgainSoon() {
        afterEvent.forEach { (delay, look) ->
            if (!handler.hasCallbacks(look)) handler.postDelayed(look, delay)
        }
        handler.removeCallbacks(afterLastEvent)
        handler.postDelayed(afterLastEvent, QUIET_MILLIS)
    }

    fun cancel() = handler.removeCallbacksAndMessages(null)

    private companion object {
        val SETTLE_MILLIS = listOf(50L, 150L)
        const val QUIET_MILLIS = 600L
        const val SHORTEST_MILLIS = 20L
    }
}
