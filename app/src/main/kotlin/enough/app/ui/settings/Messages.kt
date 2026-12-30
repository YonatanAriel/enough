package enough.app.ui.settings

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import enough.app.R
import enough.app.data.AppSettings
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.PictureButton
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.pageMargin
import enough.app.ui.words.durationWords

private const val FIRST_NUDGE = 30
private const val NUDGE_STEP = 5
private const val LONGEST_NUDGE = 120

/** What the app may say, and when. */
@Composable
internal fun Messages(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Group(R.string.messages_title) {
        SwitchRow(
            stringResource(R.string.warn_title),
            settings.warnBeforeLimit,
            { on -> onChange { it.copy(warnBeforeLimit = on) } },
        )
        SwitchRow(
            stringResource(R.string.status_setting),
            settings.showStatus,
            { on -> onChange { it.copy(showStatus = on) } },
        )
        SwitchRow(
            stringResource(R.string.alert_title),
            settings.alertWhenStopped,
            { on -> onChange { it.copy(alertWhenStopped = on) } },
        )
        if (settings.alertWhenStopped) {
            SwitchRow(
                stringResource(R.string.quiet_night_title),
                settings.quietAlertsAtNight,
                { on -> onChange { it.copy(quietAlertsAtNight = on) } },
                detail = stringResource(R.string.quiet_night_detail),
            )
        }
        SwitchRow(
            stringResource(R.string.weekly_channel),
            settings.weeklySummary,
            { on -> onChange { it.copy(weeklySummary = on) } },
        )
        Nudge(settings.nudgeMinutes) { minutes -> onChange { it.copy(nudgeMinutes = minutes) } }
    }
}

@Composable
private fun Nudge(minutes: Int?, onChange: (Int?) -> Unit) {
    SwitchRow(
        stringResource(R.string.nudge_title),
        isOn = minutes != null,
        onChange = { onChange(if (it) FIRST_NUDGE else null) },
        detail = stringResource(R.string.nudge_detail),
    )
    if (minutes == null) return
    fun step(by: Int) = onChange((minutes + by).coerceIn(NUDGE_STEP, LONGEST_NUDGE))
    Row(Modifier.fillMaxWidth().pageMargin(), verticalAlignment = Alignment.CenterVertically) {
        Text(durationWords(minutes), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        LeftToRight {
            Row {
                PictureButton(R.drawable.ic_minus, stringResource(R.string.less_time), { step(-NUDGE_STEP) })
                PictureButton(R.drawable.ic_add, stringResource(R.string.more_time), { step(NUDGE_STEP) })
            }
        }
    }
}

@Composable
internal fun RecordSites(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) = SwitchRow(
    stringResource(R.string.record_sites_title),
    settings.recordSites,
    { on -> onChange { it.copy(recordSites = on) } },
    detail = stringResource(R.string.record_sites_detail),
)
