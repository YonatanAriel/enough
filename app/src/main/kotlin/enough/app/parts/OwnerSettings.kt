package enough.app.parts

import enough.app.data.AppSettings
import enough.app.data.Stores
import enough.app.ui.contract.SettingsActions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The preferences on the disk, as the screens see them. */
class OwnerSettings(private val stores: Stores) : SettingsActions {
    private val oneAtATime = Mutex()
    private val settings = MutableStateFlow(stores.settings)

    override val current = settings.asStateFlow()

    /** Shown before it is saved, because a switch that hesitates feels broken. */
    override suspend fun update(change: (AppSettings) -> AppSettings): Boolean {
        settings.update(change)
        return onDisk { stores.save(settings.value).also { isSaved -> if (!isSaved) readAgain() } }
    }

    /** For when something else wrote the file. */
    suspend fun reload() = onDisk(::readAgain)

    private fun readAgain() {
        settings.value = stores.settings
    }

    private suspend fun <T> onDisk(work: () -> T): T =
        withContext(Dispatchers.IO) { oneAtATime.withLock { work() } }
}
