package enough.app.sync

import android.content.Context
import enough.app.data.History
import enough.app.data.Stores
import enough.app.data.UsageDatabase
import enough.app.health.GuardHealth
import enough.app.health.HealthCheck
import enough.app.system.InstalledApps
import enough.core.sync.Connection
import enough.core.sync.SyncBodies
import enough.core.sync.SyncHealth
import enough.core.usage.UsageRecord
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** How one round of sending ended. */
enum class SendResult {
    DONE,

    /** There was more than fits into one go. */
    MORE_TO_SEND,
    TRY_LATER,

    /** Nothing is connected, or the server doesn't accept the key. */
    STOPPED,
}

/** Sends what changed since the last time, in pieces. Sending a piece twice does no harm. */
class Sender(
    context: Context,
    private val connections: ConnectionStore = ConnectionStore(context),
    private val serverOf: (Connection) -> SyncServer = ::SyncServer,
    private val guardHealth: suspend () -> GuardHealth = { HealthCheck(context).check().health },
) {
    private val stores = Stores(context)
    private val apps = InstalledApps(context)
    private val history = History(context, stores)
    private val outbox = Outbox(UsageDatabase.shared(context))
    private val states = SyncStateStore(context)

    suspend fun send(): SendResult = withContext(Dispatchers.IO) {
        lock.withLock {
            val state = states.read()
            if (!connections.exists || state.problem == SyncProblem.REFUSED) return@withLock SendResult.STOPPED
            val connection = connections.read() ?: return@withLock stop(state, SyncProblem.REFUSED)
            history.fillGaps()
            sendAll(serverOf(connection), state, hasToDelete = state.deleteAt == connection.url)
        }
    }

    private suspend fun sendAll(server: SyncServer, before: SyncState, hasToDelete: Boolean): SendResult {
        var state = seeGuard(before)
        if (hasToDelete) {
            server.deleteData()?.let { return stop(state, it) }
            outbox.sendAllAgain()
            state = state.copy(deleteAt = null, sentRules = null)
        }
        repeat(MOST_REQUESTS) { round ->
            val rows = outbox.next(withSites = stores.settings.syncSites)
            val rules = stores.rules
            if (round > 0 && rows == NOTHING && rules == state.sentRules) return SendResult.DONE

            val newRules = rules.takeIf { it != state.sentRules }
            val piece = SyncBodies.piece(rows, newRules, state.health(), ZoneId.systemDefault(), apps::nameOf)
            server.send(piece.body)?.let { return stop(state, it) }
            state = state.copy(lastSentAt = System.currentTimeMillis(), problem = null, sentRules = rules)
            if (!states.save(state) || !outbox.markSent(piece.rows)) return SendResult.TRY_LATER
        }
        return SendResult.MORE_TO_SEND
    }

    private suspend fun seeGuard(state: SyncState): SyncState {
        val health = guardHealth()
        val seenAt = if (health == GuardHealth.RUNNING) System.currentTimeMillis() else state.guardSeenAt
        return state.copy(guardHealth = health, guardSeenAt = seenAt)
    }

    private fun SyncState.health() = SyncHealth(guardHealth.name, guardSeenAt / 1000)

    private fun stop(state: SyncState, problem: SyncProblem): SendResult {
        states.save(state.copy(problem = problem))
        return if (problem == SyncProblem.REFUSED) SendResult.STOPPED else SendResult.TRY_LATER
    }

    companion object {
        /** The job and the screens must not talk to the server at the same time. */
        internal val lock = Mutex()

        private const val MOST_REQUESTS = 50
        private val NOTHING = UsageRecord()
    }
}
