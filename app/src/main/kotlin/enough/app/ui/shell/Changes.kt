package enough.app.ui.shell

import enough.app.R
import enough.app.ui.contract.FoundBackup
import enough.app.ui.contract.SaveResult
import enough.app.ui.contract.ScreenParts
import enough.app.ui.navigation.BackStack
import enough.app.ui.navigation.Screen
import enough.app.ui.typing.Change
import enough.core.rules.RuleSet

/** The one way every change goes: at once when it is free, otherwise through the text. */
class Changes(private val parts: ScreenParts, private val stack: BackStack, private val say: (message: Int) -> Unit) {

    fun make(after: RuleSet) {
        when (val result = parts.rules.save(after)) {
            SaveResult.NEEDS_TEXT -> stack.open(Screen.Typing(Change.Rules(after)))
            else -> finish(result == SaveResult.SAVED)
        }
    }

    /** Longer is free, shorter needs the text that is in use now. */
    fun textLength(length: Int) {
        val current = parts.settings.current.value.challengeLength
        if (length < current) stack.open(Screen.Typing(Change.TextLength(length))) else setTextLength(length)
    }

    suspend fun load(source: String) {
        when (val found = parts.backup.read(source)) {
            FoundBackup.Unreadable -> say(R.string.import_unreadable)
            is FoundBackup.Ready ->
                if (found.needsText) {
                    stack.open(Screen.Typing(Change.Backup(source, found.rules)))
                } else {
                    finish(parts.backup.apply(source))
                }
        }
    }

    suspend fun typed(change: Change) {
        val isSaved = when (change) {
            is Change.Rules -> parts.rules.saveTyped(change.after) == SaveResult.SAVED
            is Change.Backup -> parts.backup.apply(change.source)
            is Change.TextLength -> true.also { setTextLength(change.length) }
        }
        finish(isSaved)
    }

    private fun setTextLength(length: Int) = parts.settings.update { it.copy(challengeLength = length) }

    /** When saving failed, the screen stays open with everything that was typed in it. */
    private fun finish(isSaved: Boolean) {
        if (isSaved) stack.backToMain()
        say(if (isSaved) R.string.saved else R.string.not_saved)
    }
}
