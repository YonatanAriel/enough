package enough.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.PAGE_MARGIN
import enough.app.ui.components.QuietText
import enough.app.ui.components.TitleWithArrow
import enough.app.ui.theme.palette
import enough.app.ui.time.LocalNow
import enough.app.ui.words.budgetName
import enough.app.ui.words.clock
import enough.app.ui.words.dayName
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated
import enough.app.ui.words.leftUnit
import enough.app.ui.words.listed
import enough.app.ui.words.minutesLeft
import enough.app.ui.words.momentWords
import enough.app.ui.words.shortDuration
import enough.app.ui.words.targetNames
import enough.core.decide.BlockReason
import enough.core.rules.Rule

/** One rule: what it covers and what is left of it. The [isLead] one is the closest to its limit, and the largest. */
@Composable
fun RuleRow(status: RuleStatus, isLead: Boolean, onOpen: () -> Unit) {
    Column(
        Modifier.fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.open_rule), role = Role.Button, onClick = onOpen)
            .padding(horizontal = PAGE_MARGIN, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RuleTitle(status.rule)
        when (status) {
            is RuleStatus.Limited -> LimitedStatus(status, isLead)
            is RuleStatus.Closed -> ClosedStatus(status, isLead)
            is RuleStatus.Open -> OpenStatus(status, isLead)
        }
    }
}

@Composable
private fun RuleTitle(rule: Rule) {
    Column {
        TitleWithArrow(rule.name)
        targetNames(rule).takeIf { it != listOf(isolated(rule.name)) }?.let { QuietText(listed(it)) }
    }
}

@Composable
private fun LimitedStatus(status: RuleStatus.Limited, isLead: Boolean) {
    val minutes = minutesLeft(status.secondsLeft)
    BigTime(
        time = shortDuration(minutes),
        title = leftUnit(minutes),
        detail = status.tightest?.let { stringResource(R.string.left_of, budgetName(it)) }
            ?: stringResource(R.string.left_of_total, durationWords((status.allowedSeconds / 60).toInt())),
        color = palette.ink,
        isLead = isLead,
    )
    TimeLeftBar(status.shareLeft)
    if (status.closed.isNotEmpty()) {
        QuietText(
            pluralStringResource(R.plurals.used_up, status.closed.size, listed(status.closed.map { budgetName(it) })),
        )
    }
    status.closesAt?.takeIf { it < LocalNow.current.plusDays(1) }?.let {
        QuietText(stringResource(R.string.closes_moment, momentWords(it)))
    }
}

@Composable
private fun ClosedStatus(status: RuleStatus.Closed, isLead: Boolean) {
    val reopens = status.reopensAt
    if (reopens == null) {
        Text(
            stringResource(R.string.closed_until_changed),
            color = palette.blockedText,
            style = MaterialTheme.typography.titleSmall,
        )
    } else {
        BigTime(
            time = clock(reopens),
            title = stringResource(R.string.opens_day, dayName(reopens)),
            detail = stringResource(
                if (status.reason == BlockReason.DAILY_LIMIT) R.string.closed_by_limit else R.string.closed_by_hours,
            ),
            color = palette.blockedText,
            isLead = isLead,
        )
    }
    ClosedBar()
}

@Composable
private fun OpenStatus(status: RuleStatus.Open, isLead: Boolean) {
    val closes = status.closesAt ?: return
    BigTime(
        time = clock(closes),
        title = stringResource(R.string.closes_day, dayName(closes)),
        detail = null,
        color = palette.ink,
        isLead = isLead,
    )
}
