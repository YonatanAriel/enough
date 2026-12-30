package enough.app.ui.typing

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import enough.app.ui.theme.AppTypography
import enough.app.ui.theme.palette

private val LetterStyle = AppTypography.headlineMedium.copy(fontSize = 34.sp, lineHeight = 42.sp)

private enum class Slot { DONE, NEXT, WRONG, AHEAD }

/** The five letters being typed now, large. Each tile shows whether its letter is typed, next, or wrong. */
@Composable
fun LetterGroup(state: TypingState, modifier: Modifier = Modifier) {
    val letters = state.groups[state.group]
    val next = state.position - state.groups.take(state.group).sumOf(String::length)
    Row(modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
        letters.forEachIndexed { index, letter ->
            val slot = when {
                index < next -> Slot.DONE
                index > next -> Slot.AHEAD
                state.wrongLetter != null -> Slot.WRONG
                else -> Slot.NEXT
            }
            LetterTile(letter, slot, Modifier.weight(1f))
        }
    }
}

@Composable
private fun LetterTile(letter: Char, slot: Slot, modifier: Modifier) {
    val (ground, ink) = when (slot) {
        Slot.DONE -> palette.deep to palette.onDeep
        Slot.NEXT -> palette.left to palette.onLeft
        Slot.WRONG -> palette.blocked to palette.onBlocked
        Slot.AHEAD -> palette.sheet to palette.ink
    }
    Surface(
        modifier,
        shape = MaterialTheme.shapes.small,
        color = ground,
        contentColor = ink,
        border = if (slot == Slot.AHEAD) BorderStroke(1.dp, palette.outline) else null,
    ) {
        Column(
            Modifier.heightIn(min = 72.dp).padding(vertical = 8.dp),
            Arrangement.Center,
            Alignment.CenterHorizontally,
        ) {
            Text(letter.toString(), style = LetterStyle)
        }
    }
}
