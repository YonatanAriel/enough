package enough.app.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

/** A setting that is on or off, and can be tapped anywhere. With [isHeading] it opens a whole part of a page. */
@Composable
fun SwitchRow(
    title: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    isHeading: Boolean = false,
) {
    Row(
        modifier.toggleable(isOn, role = Role.Switch, onValueChange = onChange).rowSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TitleAndDetail(title, detail, Modifier.weight(1f).padding(end = 16.dp), isHeading)
        Switch(isOn, onCheckedChange = null, colors = switchColors())
    }
}

@Composable
private fun switchColors() = SwitchDefaults.colors(
    uncheckedThumbColor = palette.outline,
    uncheckedTrackColor = palette.sheet,
    uncheckedBorderColor = palette.outline,
)

/** One of several answers, of which exactly one is chosen. */
@Composable
fun ChoiceRow(
    title: String,
    isChosen: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
) {
    Row(
        modifier.selectable(isChosen, role = Role.RadioButton, onClick = onChoose).rowSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(isChosen, onClick = null, Modifier.padding(end = 16.dp))
        TitleAndDetail(title, detail, Modifier.weight(1f))
    }
}

/** Leads to another screen, or opens a question. */
@Composable
fun LinkRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    detail: String? = null,
    trailing: @Composable () -> Unit = { LeadsOn(palette.quietInk) },
) {
    Row(modifier.clickable(onClick = onClick).rowSize(), verticalAlignment = Alignment.CenterVertically) {
        TitleAndDetail(title, detail, Modifier.weight(1f).padding(end = 16.dp))
        trailing()
    }
}

/** The name of something that opens when its row is tapped. */
@Composable
fun TitleWithArrow(title: String) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f).padding(end = 16.dp), style = MaterialTheme.typography.titleLarge)
        LeadsOn(palette.quietInk)
    }
}

@Composable
fun TitleAndDetail(title: String, detail: String?, modifier: Modifier = Modifier, isHeading: Boolean = false) {
    Column(modifier) {
        Text(title, style = if (isHeading) MaterialTheme.typography.titleLarge else MaterialTheme.typography.bodyLarge)
        detail?.let { QuietText(it) }
    }
}

private fun Modifier.rowSize() = fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = PAGE_MARGIN, vertical = 8.dp)
