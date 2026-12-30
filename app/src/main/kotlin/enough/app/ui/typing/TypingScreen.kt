package enough.app.ui.typing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.words.isolated

/** Names the change, then asks for the text. Leaving is always possible and changes nothing. */
@Composable
fun TypingScreen(words: ChangeWords, state: TypingState, onDone: suspend () -> Unit, onLeave: () -> Unit) {
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    LaunchedEffect(state.attempt.isComplete) { if (state.attempt.isComplete) onDone() }

    Page(stringResource(R.string.typing_title), WayBack.cross(onLeave)) {
        Column(Modifier.pageMargin(), Arrangement.spacedBy(12.dp)) {
            TheChange(words)
            Text(stringResource(R.string.typing_detail))
            TypingField(state, Modifier.padding(top = 4.dp).focusRequester(focus))
            Feedback(state)
            WholeText(state)
            OutlineButton(stringResource(R.string.keep_as_it_is), onLeave, Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun TheChange(words: ChangeWords) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(words.title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
        words.before?.let { QuietText(stringResource(R.string.change_before, it)) }
        words.after?.let { QuietText(stringResource(R.string.change_after, it)) }
    }
}

/** One line that is always there, so that nothing jumps when a letter is wrong. */
@Composable
private fun Feedback(state: TypingState) {
    val wrong = state.wrongLetter
    val expected = state.attempt.expected.getOrNull(state.position)
    Text(
        if (wrong != null && expected != null) {
            stringResource(R.string.wrong_letter, isolated(wrong.toString()), isolated(expected.toString()))
        } else {
            stringResource(R.string.typing_progress, state.position, state.attempt.expected.length)
        },
        Modifier.semantics { if (wrong != null) liveRegion = LiveRegionMode.Assertive },
        color = if (wrong != null) palette.blockedText else palette.quietInk,
        style = MaterialTheme.typography.bodyMedium,
    )
}
