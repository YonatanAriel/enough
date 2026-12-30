package enough.app.ui.shell

import enough.app.R
import enough.app.ui.contract.FilePicker
import enough.app.ui.contract.ScreenParts
import enough.app.ui.navigation.BackStack
import enough.app.ui.navigation.Screen
import enough.app.ui.settings.SettingsScreenActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

private const val BACKUP_NAME = "enough-backup.json"

/** What every row of the settings does. */
internal fun settingsActions(
    parts: ScreenParts,
    files: FilePicker,
    stack: BackStack,
    changes: Changes,
    scope: CoroutineScope,
    say: (message: Int) -> Unit,
) = SettingsScreenActions(
    onChange = parts.settings::update,
    onDayStart = parts.rules::moveDayStart,
    onTextLength = changes::textLength,
    onExport = {
        files.pickNew(BACKUP_NAME) { target ->
            scope.launch { say(if (parts.backup.export(target)) R.string.exported else R.string.export_failed) }
        }
    },
    onImport = { files.pickExisting { source -> scope.launch { changes.load(source) } } },
    onConnection = { stack.open(Screen.Connection) },
    onHealth = { stack.open(Screen.Health) },
    onAbout = { stack.open(Screen.About) },
    onTurnOff = { changes.make(parts.rules.current.value.copy(paused = true)) },
    onTurnOn = { changes.make(parts.rules.current.value.copy(paused = false)) },
)
