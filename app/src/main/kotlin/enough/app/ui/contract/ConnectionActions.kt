package enough.app.ui.contract

import enough.app.sync.ConnectResult
import enough.app.sync.DeleteResult
import enough.app.sync.ServerStatus
import kotlinx.coroutines.flow.StateFlow

/** The owner's own server. The app works fully without one. */
interface ConnectionActions {
    /** Null while no server is connected. */
    val status: StateFlow<ServerStatus?>

    /** [code] is the one the server shows after it was set up. */
    suspend fun connect(code: String): ConnectResult

    /** Stops sending. What the server already has stays there. */
    suspend fun disconnect()

    /** Deletes the history on this phone, and on the server when one is connected. Rules stay. */
    suspend fun deleteMyData(): DeleteResult
}
