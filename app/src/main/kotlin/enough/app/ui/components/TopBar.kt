package enough.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.data.Language
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.other
import enough.app.ui.theme.palette

/** Switches the whole app to a language. Provided once, used by the button in every top bar. */
val LocalSwitchLanguage = staticCompositionLocalOf<(Language) -> Unit> { {} }

/** How a screen that isn't one of the four main places is left. */
data class WayBack(val icon: Int, val description: Int, val onClick: () -> Unit) {
    companion object {
        fun arrow(onClick: () -> Unit) = WayBack(R.drawable.ic_back, R.string.back, onClick)
        fun cross(onClick: () -> Unit) = WayBack(R.drawable.ic_close, R.string.close_without_saving, onClick)
    }
}

@Composable
fun TopBar(title: String, modifier: Modifier = Modifier, wayBack: WayBack? = null) {
    Row(
        modifier.fillMaxWidth()
            .heightIn(min = 64.dp)
            .padding(start = if (wayBack == null) PAGE_MARGIN else 4.dp, end = PAGE_MARGIN, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        wayBack?.let { way ->
            IconButton(way.onClick, Modifier.size(48.dp)) { PointingIcon(way.icon, stringResource(way.description)) }
        }
        Text(
            title,
            Modifier.weight(1f).padding(end = 12.dp).semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        LanguageButton()
    }
}

/** Shows the language it switches to, in that language's own letters. */
@Composable
private fun LanguageButton() {
    val other = LocalLanguage.current.other
    val switchTo = LocalSwitchLanguage.current
    val (short, description) = when (other) {
        Language.HEBREW -> "עב" to "מעבר לעברית"
        Language.ENGLISH -> "EN" to "Switch to English"
    }
    Surface(
        onClick = { switchTo(other) },
        shape = MaterialTheme.shapes.small,
        color = palette.ground,
        contentColor = palette.ink,
        border = BorderStroke(1.dp, palette.outline),
    ) {
        Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).padding(horizontal = 10.dp), Alignment.Center) {
            Text(
                short,
                Modifier.clearAndSetSemantics { contentDescription = description },
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}
