package enough.app.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.PictureButton
import enough.app.ui.components.QuietText
import enough.app.ui.theme.TimeType
import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.clock
import enough.core.rules.BlockedHours

/** The start and the end, in the order in which they stand on the line above. A tap on a time types it exactly. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HoursEnds(hours: BlockedHours, dayStart: Int, onChange: (BlockedHours) -> Unit) {
    LeftToRight {
        FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Arrangement.spacedBy(8.dp)) {
            val inOrder = if (hours.spansFrom(dayStart).size == 1) HoursEnd.entries else HoursEnd.entries.reversed()
            inOrder.forEach { end ->
                key(end) {
                    when (end) {
                        HoursEnd.START -> HoursEndEditor(stringResource(R.string.closes_at), hours.startMinute) {
                            onChange(hours.copy(startMinute = it))
                        }
                        HoursEnd.END -> HoursEndEditor(stringResource(R.string.opens_at), hours.endMinute) {
                            onChange(hours.copy(endMinute = it))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HoursEndEditor(name: String, minute: Int, onChange: (Int) -> Unit) {
    var isTyping by rememberSaveable { mutableStateOf(false) }
    val time = clock(minute)
    val typeExactly = stringResource(R.string.type_exact_time)
    fun step(by: Int) = onChange(Math.floorMod(minute + by, MINUTES_PER_DAY))
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        QuietText(name)
        Row(verticalAlignment = Alignment.CenterVertically) {
            PictureButton(R.drawable.ic_minus, stringResource(R.string.earlier, name), { step(-HOURS_STEP) })
            Text(
                time,
                Modifier.clickable(onClickLabel = typeExactly, role = Role.Button) { isTyping = true }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 4.dp)
                    .semantics { contentDescription = "$name $time" },
                style = TimeType.large,
            )
            PictureButton(R.drawable.ic_add, stringResource(R.string.later, name), { step(HOURS_STEP) })
        }
    }
    if (isTyping) {
        ClockDialog(name, minute, onPick = { isTyping = false; onChange(it) }, onDismiss = { isTyping = false })
    }
}
