package enough.app.sync

import android.content.Context
import enough.app.data.Stores
import enough.app.guard.GuardLink
import enough.app.health.GuardHealth
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Asks the guard itself whether it runs. */
class AskGuard(private val context: Context) {

    suspend fun health(): GuardHealth = when {
        !answers() -> GuardHealth.STOPPED
        Stores(context).rules.paused -> GuardHealth.PAUSED
        else -> GuardHealth.RUNNING
    }

    private suspend fun answers(): Boolean = withTimeoutOrNull(ANSWER_MILLIS) {
        suspendCancellableCoroutine { waiting -> GuardLink.ping(context) { waiting.resume(it) } }
    } ?: false

    private companion object {
        const val ANSWER_MILLIS = 5_000L
    }
}
