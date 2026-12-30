package enough.app.ui.setup

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.health.GuardHealth
import enough.app.health.SetupStep
import enough.app.health.SetupStep.State
import enough.app.ui.components.Heading
import enough.app.ui.components.LeadsOn
import enough.app.ui.components.PAGE_MARGIN
import enough.app.ui.components.Page
import enough.app.ui.components.StrongButton
import enough.app.ui.components.TitleAndDetail
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.words.detail
import enough.app.ui.words.title

/** Is blocking working, and does the phone allow everything it needs? */
@Composable
fun HealthScreen(
    health: GuardHealth?,
    steps: List<SetupStep>,
    onOpenStep: (id: String?) -> Unit,
    onTurnOn: () -> Unit,
    onBack: () -> Unit,
) {
    Page(stringResource(R.string.health_title), WayBack.arrow(onBack)) {
        Column(Modifier.pageMargin(), Arrangement.spacedBy(12.dp)) {
            health?.let {
                Text(stringResource(it.title), style = MaterialTheme.typography.headlineMedium)
                Text(stringResource(it.detail))
            }
            if (health == GuardHealth.PAUSED) {
                StrongButton(
                    stringResource(R.string.guard_turn_on),
                    onTurnOn,
                    Modifier.fillMaxWidth(),
                )
            }
            Heading(stringResource(R.string.health_steps_title))
        }
        Column { steps.forEach { step -> StepRow(step) { onOpenStep(step.id) } } }
    }
}

@Composable
private fun StepRow(step: SetupStep, onOpen: () -> Unit) {
    val isDone = step.state == State.DONE
    Row(
        Modifier.fillMaxWidth()
            .then(if (isDone) Modifier else Modifier.clickable(onClick = onOpen))
            .heightIn(min = 56.dp)
            .padding(horizontal = PAGE_MARGIN, vertical = 8.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        TitleAndDetail(stringResource(step.title), stringResource(step.state.words), Modifier.weight(1f))
        if (isDone) Icon(painterResource(R.drawable.ic_check), contentDescription = null) else LeadsOn(palette.quietInk)
    }
}

private val State.words: Int
    get() = when (this) {
        State.DONE -> R.string.step_done
        State.MISSING -> R.string.step_missing
        State.UNKNOWN -> R.string.step_unknown
    }
