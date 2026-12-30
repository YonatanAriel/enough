package enough.app.parts

import enough.app.sync.ConnectResult
import enough.app.sync.DeleteResult
import enough.app.sync.ServerLink
import enough.app.sync.ServerStatus
import enough.app.ui.contract.ConnectionActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The owner's server, as the screens see it. What was begun is finished in [scope], also when its screen is left. */
class ServerConnection(
    private val link: ServerLink,
    private val scope: CoroutineScope,
    private val onDeleted: () -> Unit,
) : ConnectionActions {
    private val found = MutableStateFlow<ServerStatus?>(null)

    override val status = found.asStateFlow()

    suspend fun refresh() {
        found.value = link.status()
    }

    override suspend fun connect(code: String): ConnectResult = finish { link.connect(code) }

    override suspend fun disconnect() = finish { link.disconnect() }

    override suspend fun deleteMyData(): DeleteResult = finish { link.deleteMyData().also { onDeleted() } }

    private suspend fun <T> finish(work: suspend () -> T): T = scope.async { work().also { refresh() } }.await()
}
