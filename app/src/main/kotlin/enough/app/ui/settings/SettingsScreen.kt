package enough.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.data.AppSettings
import enough.app.data.Language
import enough.app.ui.components.ChoiceRow
import enough.app.ui.components.Heading
import enough.app.ui.components.LinkRow
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.StrongButton
import enough.app.ui.components.pageMargin
import enough.app.ui.words.isolated
import enough.core.rules.RuleSet

/** Everything that can be chosen, grouped by what it is about. While data goes to a [server], its address is shown. */
@Composable
fun SettingsScreen(settings: AppSettings, rules: RuleSet, server: String?, actions: SettingsScreenActions) {
    Page(stringResource(R.string.place_settings)) {
        DayAndText(settings, rules, actions)
        Messages(settings, actions.onChange)
        LanguageChoice(settings, actions.onChange)
        Group(R.string.data_title) {
            RecordSites(settings, actions.onChange)
            LinkRow(
                stringResource(R.string.export_rules),
                actions.onExport,
                detail = stringResource(R.string.export_rules_detail),
            )
            LinkRow(stringResource(R.string.import_rules), actions.onImport)
            LinkRow(
                stringResource(R.string.connection_title),
                actions.onConnection,
                detail = if (server == null) {
                    stringResource(R.string.connection_link)
                } else {
                    stringResource(R.string.sending_to, isolated(server))
                },
            )
        }
        Group(R.string.blocking_title) {
            LinkRow(
                stringResource(R.string.health_title),
                actions.onHealth,
                detail = stringResource(R.string.health_link),
            )
            LinkRow(stringResource(R.string.about_title), actions.onAbout)
        }
        MainSwitch(rules.paused, actions)
    }
}

class SettingsScreenActions(
    val onChange: ((AppSettings) -> AppSettings) -> Unit,
    val onDayStart: (minute: Int) -> Unit,
    val onTextLength: (length: Int) -> Unit,
    val onExport: () -> Unit,
    val onImport: () -> Unit,
    val onConnection: () -> Unit,
    val onHealth: () -> Unit,
    val onAbout: () -> Unit,
    val onTurnOff: () -> Unit,
    val onTurnOn: () -> Unit,
)

@Composable
internal fun Group(title: Int, content: @Composable () -> Unit) {
    Column {
        Heading(stringResource(title), Modifier.pageMargin().padding(bottom = 4.dp))
        content()
    }
}

@Composable
private fun LanguageChoice(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit) {
    Group(R.string.language_title) {
        ChoiceRow("עברית", settings.language == Language.HEBREW, { onChange { it.copy(language = Language.HEBREW) } })
        ChoiceRow(
            "English",
            settings.language == Language.ENGLISH,
            { onChange { it.copy(language = Language.ENGLISH) } },
        )
    }
}

/** Always here and never hidden: the owner can turn it off. */
@Composable
private fun MainSwitch(isPaused: Boolean, actions: SettingsScreenActions) {
    Column(Modifier.pageMargin().padding(top = 16.dp)) {
        if (isPaused) {
            StrongButton(stringResource(R.string.guard_turn_on), actions.onTurnOn, Modifier.fillMaxWidth())
        } else {
            OutlineButton(stringResource(R.string.turn_off), actions.onTurnOff, Modifier.fillMaxWidth())
            QuietText(stringResource(R.string.turn_off_detail), Modifier.padding(top = 8.dp))
        }
    }
}
