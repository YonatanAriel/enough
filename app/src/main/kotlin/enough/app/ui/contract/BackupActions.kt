package enough.app.ui.contract

import enough.core.rules.RuleSet

/** Everything in one file. Files are named by the address that the phone's file picker gave them. */
interface BackupActions {
    /** False when the file couldn't be written completely. */
    suspend fun export(target: String): Boolean

    /** Looks at a file without changing anything. */
    suspend fun read(source: String): FoundBackup

    /** Puts the file in place of what is here now. False when the phone is out of space. */
    suspend fun apply(source: String): Boolean
}

sealed interface FoundBackup {
    /** [rules] are the ones that would hold afterwards. */
    data class Ready(val rules: RuleSet, val needsText: Boolean) : FoundBackup

    /** Holds more rules than there is room for. */
    data object TooMuch : FoundBackup

    data object Unreadable : FoundBackup
}

/** The phone's own file picker. Nothing is called when the owner picks no file. */
interface FilePicker {
    fun pickNew(name: String, onPicked: (target: String) -> Unit)

    fun pickExisting(onPicked: (source: String) -> Unit)
}
