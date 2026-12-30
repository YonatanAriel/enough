package enough.app.ui.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.data.AppSettings
import enough.app.ui.components.ChoiceRow
import enough.app.ui.components.LinkRow
import enough.app.ui.components.QuietText
import enough.app.ui.components.pageMargin
import enough.app.ui.editor.ClockDialog
import enough.app.ui.editor.HOURS_STEP
import enough.app.ui.words.clock
import enough.app.ui.words.isolated
import enough.core.challenge.ChallengeText
import enough.core.rules.RuleSet

/** When a day starts, and how long the text is that loosens a rule. */
@Composable
internal fun DayAndText(settings: AppSettings, rules: RuleSet, actions: SettingsScreenActions) {
    var isPicking by rememberSaveable { mutableStateOf(false) }
    LinkRow(
        stringResource(R.string.day_start_title, isolated(clock(rules.dayStartMinute))),
        { isPicking = true },
        detail = stringResource(R.string.day_start_detail),
    )
    Group(R.string.text_length_title) {
        QuietText(stringResource(R.string.text_length_detail), Modifier.pageMargin().padding(bottom = 4.dp))
        ChallengeText.lengths.forEach { length ->
            ChoiceRow(
                pluralStringResource(R.plurals.letters, length, length),
                isChosen = settings.challengeLength == length,
                onChoose = { actions.onTextLength(length) },
            )
        }
    }
    if (isPicking) {
        ClockDialog(
            stringResource(R.string.day_start_question),
            rules.dayStartMinute,
            onPick = { isPicking = false; actions.onDayStart(it) },
            onDismiss = { isPicking = false },
            step = HOURS_STEP,
        )
    }
}
