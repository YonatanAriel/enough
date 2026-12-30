package enough.app.parts

import enough.app.data.Stores
import enough.app.ui.contract.RulesActions
import enough.app.ui.contract.SaveResult
import enough.core.rules.EditedRules
import enough.core.rules.RuleEditor
import enough.core.rules.RuleSet
import java.time.ZonedDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The rules on the disk, as the screens see them. Each change waits for the one before it. */
class OwnerRules(private val stores: Stores) : RulesActions {
    private val editor = RuleEditor()
    private val oneAtATime = Mutex()
    private val rules = MutableStateFlow(stores.rules)

    override val current = rules.asStateFlow()

    override suspend fun save(after: RuleSet): SaveResult = change(after, isTyped = false)

    override suspend fun saveTyped(after: RuleSet): SaveResult = change(after, isTyped = true)

    /** For when something else wrote the file. */
    suspend fun reload() = onDisk { rules.value = stores.rules }

    private suspend fun change(after: RuleSet, isTyped: Boolean): SaveResult = onDisk {
        when (val edited = editor.edit(rules.value, after, ZonedDateTime.now())) {
            is EditedRules.Free -> write(edited.rules)
            is EditedRules.NeedsText -> if (isTyped) write(edited.rules) else SaveResult.NEEDS_TEXT
            is EditedRules.TooMuch -> SaveResult.TOO_MUCH
        }
    }

    private fun write(changed: RuleSet): SaveResult {
        if (!stores.save(changed)) return SaveResult.FAILED
        rules.value = changed
        return SaveResult.SAVED
    }

    private suspend fun <T> onDisk(work: () -> T): T =
        withContext(Dispatchers.IO) { oneAtATime.withLock { work() } }
}
