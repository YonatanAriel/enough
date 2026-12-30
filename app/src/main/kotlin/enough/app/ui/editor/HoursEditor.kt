package enough.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.DayChips
import enough.app.ui.components.Heading
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.QuietButton
import enough.app.ui.components.QuietText
import enough.app.ui.components.pageMargin
import enough.app.ui.language.weekInOrder
import enough.core.rules.BlockedHours

/** All blocked hours of a rule. Each can be changed on its own. */
@Composable
fun HoursEditor(hours: List<BlockedHours>, dayStart: Int, onChange: (List<BlockedHours>) -> Unit) {
    Column(Modifier.pageMargin(), Arrangement.spacedBy(12.dp)) {
        Column {
            Heading(stringResource(R.string.hours_title))
            QuietText(stringResource(R.string.hours_detail))
        }
        hours.forEachIndexed { index, block ->
            BlockEditor(
                block,
                dayStart,
                onChange = { new -> onChange(hours.mapIndexed { at, old -> if (at == index) new else old }) },
                onRemove = { onChange(hours.filterIndexed { at, _ -> at != index }) },
            )
        }
        Presets { onChange(hours + it) }
    }
}

@Composable
private fun BlockEditor(block: BlockedHours, dayStart: Int, onChange: (BlockedHours) -> Unit, onRemove: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        HoursLine(block, dayStart, onChange)
        HoursEnds(block, dayStart, onChange)
        DayChips(block.days, { onChange(block.copy(days = it)) })
        QuietButton(stringResource(R.string.remove_hours), onRemove)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Presets(onAdd: (BlockedHours) -> Unit) {
    val week = weekInOrder()
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        HoursPreset.entries.forEach { preset ->
            OutlineButton(stringResource(preset.title), { onAdd(preset.toHours(week)) }, icon = R.drawable.ic_add)
        }
    }
}
