package enough.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import enough.app.ui.language.LocalLanguage
import enough.app.ui.language.chipName
import enough.app.ui.language.fullName
import enough.app.ui.language.weekInOrder
import enough.app.ui.theme.palette
import java.time.DayOfWeek

/** The seven days, each on or off. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayChips(chosen: Set<DayOfWeek>, onChange: (Set<DayOfWeek>) -> Unit, modifier: Modifier = Modifier) {
    FlowRow(modifier, Arrangement.spacedBy(4.dp), Arrangement.spacedBy(4.dp)) {
        weekInOrder().forEach { day ->
            DayChip(day, day in chosen) { onChange(if (it) chosen + day else chosen - day) }
        }
    }
}

@Composable
private fun DayChip(day: DayOfWeek, isOn: Boolean, onChange: (Boolean) -> Unit) {
    val language = LocalLanguage.current
    Surface(
        checked = isOn,
        onCheckedChange = onChange,
        shape = MaterialTheme.shapes.small,
        color = if (isOn) MaterialTheme.colorScheme.primary else palette.ground,
        contentColor = if (isOn) MaterialTheme.colorScheme.onPrimary else palette.ink,
        border = BorderStroke(1.dp, if (isOn) MaterialTheme.colorScheme.primary else palette.outline),
    ) {
        Box(Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).padding(horizontal = 4.dp), Alignment.Center) {
            Text(
                day.chipName(language),
                Modifier.clearAndSetSemantics { contentDescription = day.fullName(language) },
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
