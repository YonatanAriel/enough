package enough.app.ui.typing

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import enough.app.R


/**
 * The letters themselves are the text field: a tap anywhere on them opens the keyboard. The cursor stays at the end,
 * and there is no menu to paste from. Whatever else a keyboard sends at once is turned away by [TypingState].
 */
@Composable
fun TypingField(state: TypingState, modifier: Modifier = Modifier) {
    val typed = state.attempt.typed
    val group = state.groups[state.group]
    val description = stringResource(
        R.string.typing_field,
        state.group + 1,
        state.groups.size,
        group.toList().joinToString(),
        state.attempt.expected.getOrNull(state.position)?.toString().orEmpty(),
    )
    CompositionLocalProvider(LocalLayoutDirection provides state.direction, LocalTextToolbar provides NoTextToolbar) {
        BasicTextField(
            value = TextFieldValue(typed, TextRange(typed.length)),
            onValueChange = { state.onInput(it.text) },
            modifier = modifier.fillMaxWidth().semantics { contentDescription = description },
            keyboardOptions = LettersKeyboard,
            decorationBox = { field ->
                Column(Modifier.clearAndSetSemantics {}) {
                    LetterGroup(state)
                    Box(Modifier.size(1.dp).alpha(0f)) { field() }
                }
            },
        )
    }
}

/** No capitals and no corrections. Not a password field, because some phones swap those to a Latin-only keyboard. */
private val LettersKeyboard = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrect = false)
