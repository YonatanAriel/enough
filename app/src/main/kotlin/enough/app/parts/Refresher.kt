package enough.app.parts

import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Does [work] each time it is asked to, one round at a time. Asking during a round leads to one more after it, so
 * nothing that changed in between is missed.
 */
internal class Refresher(scope: CoroutineScope, private val work: suspend () -> Unit) {
    private val asked = Channel<Unit>(Channel.CONFLATED)

    init {
        scope.launch { for (ask in asked) round() }
    }

    fun ask() {
        asked.trySend(Unit)
    }

    /** A round that fails leaves the old picture on the screen. The next one may work again. */
    private suspend fun round() = try {
        work()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Log.w("Refresher", "not refreshed", failure)
        Unit
    }
}
