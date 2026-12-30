package enough.app.ui.contract

import enough.app.data.AppSettings
import kotlinx.coroutines.flow.StateFlow

/** Reads and changes the preferences. */
interface SettingsActions {
    val current: StateFlow<AppSettings>

    fun update(change: (AppSettings) -> AppSettings)
}
