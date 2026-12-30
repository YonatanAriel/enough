package enough.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.NumberField
import enough.app.ui.components.Question
import enough.app.ui.components.QuietText
import enough.app.ui.components.selectedNumber
import enough.app.ui.theme.TimeType

/** Types an exact length, up to a whole day. */
@Composable
fun DurationDialog(minutes: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit) =
    HoursAndMinutes(stringResource(R.string.duration_title), minutes, longest = 24 * 60, onPick, onDismiss)

/** Types a clock time that is a multiple of [step] minutes. */
@Composable
fun ClockDialog(title: String, minuteOfDay: Int, onPick: (Int) -> Unit, onDismiss: () -> Unit, step: Int = 1) =
    HoursAndMinutes(title, minuteOfDay, longest = 24 * 60 - 1, onPick, onDismiss, step)

@Composable
private fun HoursAndMinutes(
    title: String,
    start: Int,
    longest: Int,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    step: Int = 1,
) {
    var hours by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(selectedNumber(start / 60)) }
    var minutes by rememberSaveable(stateSaver = TextFieldValue.Saver) { mutableStateOf(selectedNumber(start % 60)) }
    val total = totalMinutes(hours.text, minutes.text)?.takeIf { it <= longest && it % step == 0 }
    val focus = remember { FocusRequester() }

    Question(
        title = title,
        confirm = stringResource(R.string.set_time),
        onConfirm = { total?.let(onPick) },
        dismiss = stringResource(R.string.cancel),
        onDismiss = onDismiss,
        canConfirm = total != null,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Inside the dialog, because the field doesn't exist before the dialog does.
            LaunchedEffect(Unit) { focus.requestFocus() }
            if (step > 1) QuietText(stringResource(R.string.quarter_hours_only))
            LeftToRight {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    val field = Modifier.weight(1f)
                    val isWrong = total == null
                    NumberField(
                        hours,
                        { hours = it },
                        stringResource(R.string.hours_field),
                        field.focusRequester(focus),
                        isWrong,
                    )
                    Text(":", Modifier.padding(bottom = 8.dp), style = TimeType.large)
                    NumberField(minutes, { minutes = it }, stringResource(R.string.minutes_field), field, isWrong)
                }
            }
        }
    }
}

private fun totalMinutes(hours: String, minutes: String): Int? {
    val rest = (minutes.ifEmpty { "0" }).toIntOrNull()?.takeIf { it < 60 } ?: return null
    return (hours.ifEmpty { "0" }).toIntOrNull()?.let { it * 60 + rest }
}
