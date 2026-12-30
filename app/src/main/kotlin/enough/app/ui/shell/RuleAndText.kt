package enough.app.ui.shell

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import enough.app.data.Language
import enough.app.ui.contract.ScreenParts
import enough.app.ui.editor.EditorActions
import enough.app.ui.editor.RuleDraft
import enough.app.ui.editor.RuleEditorScreen
import enough.app.ui.language.LocalLanguage
import enough.app.ui.navigation.BackStack
import enough.app.ui.navigation.Screen
import enough.app.ui.typing.Change
import enough.app.ui.typing.TypingScreen
import enough.app.ui.typing.TypingState
import enough.app.ui.typing.changeWords
import enough.core.challenge.ChallengeLetters
import enough.core.challenge.ChallengeText
import enough.core.insights.DayReport
import enough.core.rules.Rule
import java.security.SecureRandom
import java.util.UUID
import kotlin.random.asKotlinRandom

private const val SITES_OFFERED = 6

/** The editor. A rule that no longer exists, for example from an old notification, leads back instead of failing. */
@Composable
internal fun EditRule(screen: Screen.EditRule, parts: ScreenParts, stack: BackStack, changes: Changes) {
    val rules by parts.rules.current.collectAsState()
    val days by parts.insights.days.collectAsState()
    val existing = rules.rules.find { it.id == screen.ruleId }
    if (screen.ruleId != null && existing == null) {
        LaunchedEffect(Unit) { stack.back() }
        return
    }
    val draft = rememberSaveable(saver = RuleDraft.Saver) {
        RuleDraft(existing ?: newRule(screen.app), isNew = existing == null)
    }
    val sites = remember(days) { days.orEmpty().sitesUsedMost() }
    val actions = EditorActions(
        onSave = { changes.make(rules.withRule(it)) },
        onDelete = { changes.make(rules.withoutRule(it)) },
        onLeave = stack::back,
    )
    RuleEditorScreen(rules, draft, sites, actions)
}

private fun newRule(app: String?) = Rule(id = UUID.randomUUID().toString(), name = "", apps = setOfNotNull(app))

private fun List<DayReport>.sitesUsedMost(): List<String> =
    flatMap(DayReport::sites).groupBy({ it.name }, { it.seconds })
        .entries.sortedByDescending { it.value.sum() }.take(SITES_OFFERED).map { it.key }

/** The text is chosen once, and is still the same after a rotation, a phone call or a switch of language. */
@Composable
internal fun Typing(change: Change, parts: ScreenParts, stack: BackStack, changes: Changes) {
    val rules by parts.rules.current.collectAsState()
    val length = parts.settings.current.collectAsState().value.challengeLength
    val letters = if (LocalLanguage.current == Language.HEBREW) ChallengeLetters.HEBREW else ChallengeLetters.ENGLISH
    val state = rememberSaveable(saver = TypingState.Saver) {
        TypingState(ChallengeText.create(letters, length, SecureRandom().asKotlinRandom()))
    }
    TypingScreen(changeWords(change, rules, length), state, onDone = { changes.typed(change) }, onLeave = stack::back)
}
