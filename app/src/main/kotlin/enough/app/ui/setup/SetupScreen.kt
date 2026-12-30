package enough.app.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.health.SetupStep
import enough.app.health.SetupStep.State
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Page
import enough.app.ui.components.QuietButton
import enough.app.ui.components.QuietText
import enough.app.ui.components.StrongButton
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.SetupSource
import enough.app.ui.words.words

/** One thing at a time. A step that the phone reports as done makes room for the next one by itself. */
@Composable
fun SetupScreen(steps: List<SetupStep>, startAt: String?, actions: SetupSource, onLeave: () -> Unit) {
    var skipped by rememberSaveable { mutableStateOf(listOf<String>()) }
    var asked by rememberSaveable { mutableStateOf(startAt) }
    val missing = steps.filter { it.state != State.DONE }
    val step = missing.find { it.id == asked } ?: missing.firstOrNull { it.id !in skipped }
    val skip = { id: String -> skipped = skipped + id; asked = null }

    Page(stringResource(R.string.setup_title), WayBack.arrow(onLeave)) {
        if (step == null) {
            Finished(isComplete = steps.none { it.isRequired && it.state == State.MISSING }, onLeave)
        } else {
            QuietText(
                stringResource(R.string.setup_progress, steps.indexOf(step) + 1, steps.size),
                Modifier.pageMargin(),
            )
            val disclosure = step.disclosure
            if (disclosure == null) {
                StepPage(step, { actions.open(step) }, { actions.confirm(step); asked = null }, { skip(step.id) })
            } else {
                Disclosure(disclosure.text, onAgree = { actions.agree(disclosure) }, onSkip = { skip(step.id) })
            }
        }
    }
}

@Composable
private fun StepPage(step: SetupStep, onOpen: () -> Unit, onConfirm: () -> Unit, onSkip: () -> Unit) {
    var isLost by rememberSaveable(step.id) { mutableStateOf(false) }
    Column(Modifier.pageMargin(), Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(step.title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(step.why))
        if (step.path.isNotEmpty()) PathDrawing(step.path)
        step.certainty.words?.let { QuietText(stringResource(it)) }
        if (step.intents.isNotEmpty()) {
            StrongButton(
                stringResource(R.string.open_phone_settings),
                onOpen,
                Modifier.fillMaxWidth(),
            )
        }
        if (step.state == State.UNKNOWN) {
            QuietText(stringResource(R.string.phone_does_not_say))
            OutlineButton(
                stringResource(R.string.i_did_it),
                onConfirm,
                Modifier.fillMaxWidth(),
                icon = R.drawable.ic_check,
            )
        }
        Column {
            if (isLost) OtherPlaces(step) else QuietButton(stringResource(R.string.cannot_find_it), { isLost = true })
            QuietButton(stringResource(R.string.not_now), onSkip)
        }
    }
}

/** Comes before a permission that can see a lot, on a page of its own, and goes on only after a clear yes. */
@Composable
private fun Disclosure(text: Int, onAgree: () -> Unit, onSkip: () -> Unit) {
    Column(Modifier.pageMargin(), Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(R.string.disclosure_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(text))
        StrongButton(stringResource(R.string.disclosure_agree), onAgree, Modifier.fillMaxWidth())
        QuietButton(stringResource(R.string.not_now), onSkip)
    }
}

@Composable
private fun OtherPlaces(step: SetupStep) {
    Column(Modifier.padding(bottom = 8.dp), Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.other_places_title), style = MaterialTheme.typography.titleSmall)
        step.alternatives.forEach { Text(it) }
        step.searchWord?.let { Text(stringResource(R.string.search_the_settings, it)) }
    }
}

@Composable
private fun Finished(isComplete: Boolean, onLeave: () -> Unit) {
    Column(Modifier.pageMargin(), Arrangement.spacedBy(16.dp)) {
        Text(
            stringResource(if (isComplete) R.string.setup_done else R.string.setup_incomplete),
            style = MaterialTheme.typography.headlineMedium,
        )
        Text(stringResource(if (isComplete) R.string.setup_done_detail else R.string.setup_incomplete_detail))
        StrongButton(stringResource(R.string.back_to_home), onLeave, Modifier.fillMaxWidth())
    }
}
