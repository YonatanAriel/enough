package enough.app.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.PictureButton
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.TimeType
import enough.app.ui.words.MINUTES_PER_DAY
import enough.app.ui.words.perDayUnit
import enough.app.ui.words.shortDuration
import enough.core.rules.DailyLimit

private const val FIRST_VALUE = 30

/** Minutes a day: pulled on a bar, moved by five, or typed. */
@Composable
fun LimitEditor(limit: DailyLimit?, onChange: (DailyLimit?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SwitchRow(
            stringResource(R.string.limit_title),
            isOn = limit != null,
            onChange = { onChange(if (it) DailyLimit(FIRST_VALUE) else null) },
            isHeading = true,
        )
        if (limit != null) {
            UsualMinutes(limit.minutes) { onChange(limit.copy(minutes = it)) }
            DayExceptions(limit, onChange)
        }
    }
}

@Composable
private fun UsualMinutes(minutes: Int, onChange: (Int) -> Unit) {
    val typeExactly = stringResource(R.string.type_exact_time)
    var isTyping by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.pageMargin()) {
        Row(
            Modifier.clickable(onClickLabel = typeExactly, role = Role.Button) { isTyping = true }
                .heightIn(min = 48.dp)
                .padding(end = 12.dp),
            Arrangement.spacedBy(10.dp),
            Alignment.Bottom,
        ) {
            Text(shortDuration(minutes), style = TimeType.huge)
            Text(perDayUnit(minutes), Modifier.padding(bottom = 10.dp), style = MaterialTheme.typography.titleSmall)
        }
        LeftToRight {
            Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                Stepper(R.drawable.ic_minus, stringResource(R.string.less_time), minutes - MINUTES_STEP, onChange)
                MinutesBar(minutes, onChange, stringResource(R.string.limit_title), Modifier.weight(1f))
                Stepper(R.drawable.ic_add, stringResource(R.string.more_time), minutes + MINUTES_STEP, onChange)
            }
        }
    }
    if (isTyping) {
        DurationDialog(minutes, onPick = { isTyping = false; onChange(it) }, onDismiss = { isTyping = false })
    }
}

@Composable
internal fun Stepper(icon: Int, description: String, next: Int, onChange: (Int) -> Unit) {
    PictureButton(icon, description, { onChange(next.coerceIn(0, MINUTES_PER_DAY)) })
}
