package enough.app.sync

import android.content.Context
import enough.app.data.History
import enough.app.data.UsageDatabase
import enough.core.sync.Connection
import enough.core.sync.ConnectionCode
import enough.core.sync.SyncBodies
import enough.core.sync.SyncBody
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** What the screens show about the owner's server. */
data class ServerStatus(val host: String, val lastSent: Instant?, val problem: SyncProblem?)

/** What came of a pasted code. The last one means that the phone is full or its key store fails. */
enum class ConnectResult { CONNECTED, WRONG_CODE, UNREACHABLE, NOT_SAVED }

/** How far "Delete my data" got. */
enum class DeleteResult {
    DONE,

    /** Deleted here. The server didn't answer, and is asked again as soon as it does. */
    PHONE_ONLY,
    FAILED,
}

/** Connects this phone to the owner's own server. Off until the owner pastes the server's code. */
class ServerLink(
    private val context: Context,
    private val connections: ConnectionStore = ConnectionStore(context),
    private val serverOf: (Connection) -> SyncServer = ::SyncServer,
) {
    private val states = SyncStateStore(context)
    private val outbox = Outbox(UsageDatabase.shared(context))
    private val schedule = SyncSchedule(context)

    /** Null when nothing is connected. */
    suspend fun status(): ServerStatus? = withContext(Dispatchers.IO) {
        val state = states.read()
        connections.host()?.let { ServerStatus(it, state.lastSentAt?.let(Instant::ofEpochMilli), state.problem) }
    }

    /** Knocks at the server before anything is saved, so a wrong code is noticed while it is still on the screen. */
    suspend fun connect(code: String): ConnectResult = exclusively {
        val connection = ConnectionCode.read(code) ?: return@exclusively ConnectResult.WRONG_CODE
        when (serverOf(connection).send(SyncBody(timeZone = SyncBodies.nameOf(ZoneId.systemDefault())))) {
            SyncProblem.REFUSED -> ConnectResult.WRONG_CODE
            SyncProblem.UNREACHABLE, SyncProblem.FULL_FOR_TODAY -> ConnectResult.UNREACHABLE
            null -> if (start(connection)) ConnectResult.CONNECTED else ConnectResult.NOT_SAVED
        }
    }

    /** Stops sending and forgets the key. What the server already has stays there. */
    suspend fun disconnect() = exclusively { forget() }

    /** Deletes the history here and on the server. The rules stay. */
    suspend fun deleteMyData(): DeleteResult = exclusively {
        when {
            !History(context).delete() -> DeleteResult.FAILED
            !connections.exists -> DeleteResult.DONE
            else -> deleteOnServer()
        }
    }

    private fun deleteOnServer(): DeleteResult {
        val connection = connections.read()
        val isDeleted = connection != null && serverOf(connection).deleteData() == null
        if (isDeleted) outbox.sendAllAgain()
        states.save(states.read().copy(hasToDelete = !isDeleted, sentRules = null))
        schedule.soon()
        return if (isDeleted) DeleteResult.DONE else DeleteResult.PHONE_ONLY
    }

    private fun start(connection: Connection): Boolean {
        forget()
        val isSaved = outbox.sendAllAgain() && connections.save(connection)
        if (isSaved) schedule.start()
        return isSaved
    }

    private fun forget() {
        schedule.stop()
        connections.delete()
        states.delete()
    }

    private suspend fun <T> exclusively(work: suspend () -> T): T =
        withContext(Dispatchers.IO) { Sender.lock.withLock { work() } }
}
