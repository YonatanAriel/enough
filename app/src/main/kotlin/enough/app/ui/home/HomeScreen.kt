package enough.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.health.GuardHealth
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.StrongButton
import enough.app.ui.components.pageMargin
import enough.app.ui.dayline.DayLine
import enough.app.ui.dayline.DayPicture
import enough.app.ui.dayline.dayPicture
import enough.app.ui.time.LocalNow
import enough.app.ui.words.durationWords
import enough.app.ui.words.minuteOfDay
import enough.core.insights.DayReport
import enough.core.rules.RuleSet
import enough.core.usage.DayUsage

/** Is blocking on, how does the day look, and what is left. */
@Composable
fun HomeScreen(rules: RuleSet, health: GuardHealth?, today: DayReport?, actions: HomeActions) {
    Page(stringResource(R.string.app_name)) {
        GuardStatus(health, rules.rules.isNotEmpty(), actions.onTurnOn, actions.onSetUp)
        Today(rules, today)
        if (rules.rules.isEmpty()) {
            FirstRule(actions.onNewRule)
        } else {
            RuleRows(rules, today, actions)
        }
    }
}

class HomeActions(
    val onTurnOn: () -> Unit,
    val onSetUp: () -> Unit,
    val onOpenRule: (id: String) -> Unit,
    val onNewRule: () -> Unit,
)

@Composable
private fun Today(rules: RuleSet, today: DayReport?) {
    val now = LocalNow.current
    val picture = remember(rules, today, now) {
        today?.let { dayPicture(it, rules, now) } ?: DayPicture(rules.dayStart.windowAt(now).start.minuteOfDay)
    }
    Column(Modifier.padding(top = 4.dp), Arrangement.spacedBy(8.dp)) {
        DayLine(picture)
        val minutes = ((today?.totalSeconds ?: 0) / 60).toInt()
        if (minutes > 0) QuietText(stringResource(R.string.used_today, durationWords(minutes)), Modifier.pageMargin())
    }
}

@Composable
private fun RuleRows(rules: RuleSet, today: DayReport?, actions: HomeActions) {
    val now = LocalNow.current
    val statuses = remember(rules, today, now) { rules.statuses(today?.toUsage() ?: DayUsage.NONE, now) }
    Column {
        statuses.forEachIndexed { index, status ->
            RuleRow(status, isLead = index == 0) { actions.onOpenRule(status.rule.id) }
        }
        OutlineButton(
            stringResource(R.string.add_rule),
            actions.onNewRule,
            Modifier.pageMargin().padding(top = 12.dp),
            icon = R.drawable.ic_add,
        )
    }
}

@Composable
private fun FirstRule(onNewRule: () -> Unit) {
    Column(Modifier.pageMargin().padding(top = 16.dp), Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.first_rule_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.first_rule_detail))
        StrongButton(
            stringResource(R.string.first_rule_button),
            onNewRule,
            Modifier.fillMaxWidth().padding(top = 12.dp),
        )
    }
}
