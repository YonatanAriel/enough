package enough.app.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.health.GuardHealth
import enough.app.ui.components.MarigoldButton
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.words.detail
import enough.app.ui.words.title

/**
 * One quiet line while all is well. Anything else is the strongest thing on the screen, with the way to fix it.
 * Says nothing until [health] is known, because a wrong alarm is worse than a short wait.
 */
@Composable
fun GuardStatus(health: GuardHealth?, hasRules: Boolean, onTurnOn: () -> Unit, onSetUp: () -> Unit) {
    when (health) {
        null -> Unit
        GuardHealth.RUNNING -> if (hasRules) Text(stringResource(health.title), Modifier.pageMargin())
        GuardHealth.PAUSED -> Problem(health, R.string.guard_turn_on, onTurnOn)
        GuardHealth.OFF_BY_OWNER -> Problem(health, R.string.guard_turn_on, onSetUp)
        GuardHealth.NOT_SET_UP -> Problem(health, R.string.guard_set_up, onSetUp)
        GuardHealth.STOPPED -> Problem(health, R.string.guard_fix, onSetUp)
    }
}

@Composable
private fun Problem(health: GuardHealth, action: Int, onAction: () -> Unit) {
    Surface(Modifier.fillMaxWidth(), color = palette.deep, contentColor = palette.onDeep) {
        Column(Modifier.pageMargin().padding(vertical = 20.dp), Arrangement.spacedBy(4.dp)) {
            Column(Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                Text(stringResource(health.title), style = MaterialTheme.typography.titleLarge)
                Text(stringResource(health.detail), color = palette.onDeepQuiet)
            }
            MarigoldButton(stringResource(action), onAction, Modifier.padding(top = 12.dp))
        }
    }
}
