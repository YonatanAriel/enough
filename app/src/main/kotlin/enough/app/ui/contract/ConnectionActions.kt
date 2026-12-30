package enough.app.ui.contract

import java.time.Instant
import kotlinx.coroutines.flow.StateFlow

/** The owner's own server. The app works fully without one. */
interface ConnectionActions {
    val state: StateFlow<ConnectionState>

    /** [code] is the one the server shows after it was set up. */
    suspend fun connect(code: String): ConnectResult

    /** Stops sending. What the server already has stays there. */
    suspend fun disconnect()

    /** Deletes the history on this phone, and on the server when one is connected. Rules stay. */
    suspend fun deleteMyData(): DeletedData
}

sealed interface ConnectionState {
    data object Off : ConnectionState

    data class On(val host: String, val lastSent: Instant?, val problem: ConnectionProblem? = null) : ConnectionState
}

enum class ConnectionProblem { UNREACHABLE, REFUSED, FULL_FOR_TODAY }

/** [NOT_SAVED] means that the phone is out of space or can't keep the key safe. */
enum class ConnectResult { CONNECTED, WRONG_CODE, UNREACHABLE, NOT_SAVED }

/** With [PHONE_ONLY] the server didn't answer, and is asked again as soon as it does. */
enum class DeletedData { ALL, PHONE_ONLY, NOTHING }
