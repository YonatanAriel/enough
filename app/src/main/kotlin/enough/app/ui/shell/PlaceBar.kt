package enough.app.ui.shell

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.navigation.Place
import enough.app.ui.theme.palette

/** The four places along the bottom. */
@Composable
fun PlaceBar(current: Place, onSwitch: (Place) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier) {
        HorizontalDivider(color = palette.band)
        Row(Modifier.fillMaxWidth().selectableGroup()) {
            Place.entries.forEach { PlaceTab(it, it == current, Modifier.weight(1f)) { onSwitch(it) } }
        }
    }
}

/** The same places along the side, where the screen is wide or low. */
@Composable
fun PlaceRail(current: Place, onSwitch: (Place) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxHeight().width(104.dp).selectableGroup(), Arrangement.Center) {
        Place.entries.forEach { PlaceTab(it, it == current, Modifier.fillMaxWidth()) { onSwitch(it) } }
    }
}

@Composable
private fun PlaceTab(place: Place, isCurrent: Boolean, modifier: Modifier, onSwitch: () -> Unit) {
    val color = if (isCurrent) palette.ink else palette.quietInk
    Column(
        modifier.selectable(isCurrent, role = Role.Tab, onClick = onSwitch)
            .heightIn(min = 64.dp)
            .padding(bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(width = 32.dp, height = 4.dp).background(if (isCurrent) palette.left else Color.Transparent))
        Icon(
            painterResource(place.icon),
            contentDescription = null,
            Modifier.padding(top = 8.dp, bottom = 2.dp),
            tint = color,
        )
        Text(
            stringResource(place.title),
            color = color,
            style = MaterialTheme.typography.labelMedium.notLargerThan(LARGEST_LABEL),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** Four names share the width of the screen, so they stop growing before they run into each other. */
@Composable
private fun TextStyle.notLargerThan(scale: Float): TextStyle {
    val shrink = (scale / LocalDensity.current.fontScale).coerceAtMost(1f)
    return copy(fontSize = fontSize * shrink, lineHeight = lineHeight * shrink)
}

private const val LARGEST_LABEL = 1.6f

private val Place.icon: Int
    get() = when (this) {
        Place.HOME -> R.drawable.ic_home
        Place.RULES -> R.drawable.ic_rules
        Place.INSIGHTS -> R.drawable.ic_insights
        Place.SETTINGS -> R.drawable.ic_settings
    }

private val Place.title: Int
    get() = when (this) {
        Place.HOME -> R.string.place_home
        Place.RULES -> R.string.place_rules
        Place.INSIGHTS -> R.string.place_insights
        Place.SETTINGS -> R.string.place_settings
    }
