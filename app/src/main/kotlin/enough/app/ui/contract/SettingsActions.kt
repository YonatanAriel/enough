package enough.app.ui.contract

import enough.app.data.AppSettings
import kotlinx.coroutines.flow.StateFlow

/** Reads and changes the preferences. */
interface SettingsActions {
    val current: StateFlow<AppSettings>

    /** Shows the change at once. False, with the old preferences back in place, when the phone is out of space. */
    suspend fun update(change: (AppSettings) -> AppSettings): Boolean
}
