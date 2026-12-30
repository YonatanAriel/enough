package enough.app.ui.shell

import enough.app.R
import enough.app.data.AppSettings
import enough.app.ui.contract.FoundBackup
import enough.app.ui.contract.SaveResult
import enough.app.ui.contract.ScreenParts
import enough.app.ui.navigation.BackStack
import enough.app.ui.navigation.Screen
import enough.app.ui.typing.Change
import enough.core.rules.RuleSet
import enough.core.rules.Strictness
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/** The one way every change goes: at once when it is free, otherwise through the text. */
class Changes(
    private val parts: ScreenParts,
    private val stack: BackStack,
    private val scope: CoroutineScope,
    private val say: (message: Int) -> Unit,
) {

    fun make(after: RuleSet) {
        scope.launch {
            val result = parts.rules.save(after)
            if (result == SaveResult.NEEDS_TEXT) stack.open(Screen.Typing(Change.Rules(after))) else finish(result)
        }
    }

    /** Always free, because the start of the day can't be used to win time. */
    fun dayStart(minute: Int) = make(parts.rules.current.value.copy(dayStartMinute = minute))

    /** Preferences speak for themselves on the screen, so only a failure needs words. */
    fun preference(change: (AppSettings) -> AppSettings) {
        scope.launch { if (!parts.settings.update(change)) say(R.string.not_saved) }
    }

    /** Longer is free, shorter needs the text that is in use now. */
    fun textLength(length: Int) {
        val current = parts.settings.current.value.challengeLength
        val isShorter = Strictness.isShorterText(current, length)
        if (isShorter) stack.open(Screen.Typing(Change.TextLength(length))) else preference(lengthOf(length))
    }

    suspend fun load(source: String) {
        when (val found = parts.backup.read(source)) {
            FoundBackup.Unreadable -> say(R.string.import_unreadable)
            FoundBackup.TooMuch -> say(R.string.too_much)
            is FoundBackup.Ready ->
                if (found.needsText) {
                    stack.open(Screen.Typing(Change.Backup(source, found.rules)))
                } else {
                    finish(resultOf(parts.backup.apply(source)))
                }
        }
    }

    suspend fun typed(change: Change) {
        val result = when (change) {
            is Change.Rules -> parts.rules.saveTyped(change.after)
            is Change.Backup -> resultOf(parts.backup.apply(change.source))
            is Change.TextLength -> resultOf(parts.settings.update(lengthOf(change.length)))
        }
        finish(result)
    }

    private fun lengthOf(length: Int) = { settings: AppSettings -> settings.copy(challengeLength = length) }

    private fun resultOf(isSaved: Boolean) = if (isSaved) SaveResult.SAVED else SaveResult.FAILED

    /** When saving failed, the screen stays open with everything that was typed in it. */
    private fun finish(result: SaveResult) {
        if (result == SaveResult.SAVED) stack.backToMain()
        say(
            when (result) {
                SaveResult.SAVED -> R.string.saved
                SaveResult.TOO_MUCH -> R.string.too_much
                SaveResult.NEEDS_TEXT, SaveResult.FAILED -> R.string.not_saved
            },
        )
    }
}
