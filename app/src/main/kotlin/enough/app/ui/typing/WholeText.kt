package enough.app.ui.typing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

/** All groups, small, with the finished ones crossed out. Shows how much is still ahead. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WholeText(state: TypingState, modifier: Modifier = Modifier) {
    CompositionLocalProvider(LocalLayoutDirection provides state.direction) {
        FlowRow(modifier.clearAndSetSemantics {}, Arrangement.spacedBy(16.dp), Arrangement.spacedBy(6.dp)) {
            state.groups.forEachIndexed { index, group ->
                val isCurrent = index == state.group
                Text(
                    group,
                    color = if (isCurrent) palette.ink else palette.quietInk,
                    style = with(MaterialTheme.typography) { if (isCurrent) titleSmall else bodyLarge },
                    textDecoration = if (index < state.group) TextDecoration.LineThrough else null,
                )
            }
        }
    }
}
