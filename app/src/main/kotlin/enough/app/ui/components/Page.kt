package enough.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

/** The space between the edge of the screen and the text. */
val PAGE_MARGIN = 20.dp

private val WIDEST = 640.dp

/**
 * One screen: a bar that stays, and content that scrolls under it. Content isn't given a margin, so that the day line
 * can run from edge to edge; use [Modifier.pageMargin] for the rest. [footer] stays at the bottom.
 */
@Composable
fun Page(
    title: String,
    wayBack: WayBack? = null,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar(title, Modifier.widthIn(max = WIDEST), wayBack)
        Column(
            Modifier.weight(1f)
                .widthIn(max = WIDEST)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
        footer?.invoke()
    }
}

fun Modifier.pageMargin(): Modifier = padding(horizontal = PAGE_MARGIN)

/** Names a part of a page. */
@Composable
fun Heading(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.padding(top = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.titleLarge,
    )
}

/** Explains, in a quieter colour. */
@Composable
fun QuietText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = palette.quietInk, style = MaterialTheme.typography.bodyMedium)
}
