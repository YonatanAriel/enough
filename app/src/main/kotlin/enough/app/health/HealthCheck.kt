package enough.app.health

import android.content.Context
import enough.app.data.Stores
import enough.app.guard.GuardLink
import enough.app.health.setup.PhoneReader
import kotlin.coroutines.resume
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** Finds out whether blocking works right now. It only looks and never switches anything on or off. */
class HealthCheck(private val context: Context) {
    private val log = GuardLog(context)
    private val phoneMayInterfere = PhoneReader.system().isXiaomi

    /**
     * Android may need a moment to start the guard, so a silent one is asked again, up to [tries] times in all.
     * A guard that isn't switched on won't start by waiting.
     */
    suspend fun check(tries: Int = 2): Diagnosis {
        repeat(tries - 1) {
            val signs = signs()
            if (signs.answers || !signs.isSwitchedOn) return signs.diagnose()
            delay(PAUSE_MILLIS)
        }
        return signs().diagnose()
    }

    private suspend fun signs(): GuardSigns {
        val answers = guardAnswers()
        val record = log.read()
        return GuardSigns(
            isSwitchedOn = EnabledServices.hasGuard(context),
            answers = answers,
            wasEverConnected = record != null,
            isPaused = Stores(context).rules.paused,
            goodbye = record?.goodbye(phoneMayInterfere) ?: Goodbye.NONE,
        )
    }

    /** With no guard the answer comes at once. The time limit is for one that hangs. */
    private suspend fun guardAnswers(): Boolean = withTimeoutOrNull(ANSWER_MILLIS) {
        suspendCancellableCoroutine { waiting -> GuardLink.ping(context) { waiting.resume(it) } }
    } ?: false

    private companion object {
        const val ANSWER_MILLIS = 5_000L
        const val PAUSE_MILLIS = 3_000L
    }
}
