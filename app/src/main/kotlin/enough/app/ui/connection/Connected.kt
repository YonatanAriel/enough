package enough.app.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.sync.ServerStatus
import enough.app.sync.SyncProblem
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Question
import enough.app.ui.components.QuietText
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.time.LocalNow
import enough.app.ui.words.isolated
import enough.app.ui.words.momentWords
import kotlinx.coroutines.launch

/** Where the data goes, whether it arrives, and the way to stop it. */
@Composable
internal fun Connected(status: ServerStatus, onDisconnect: suspend () -> Unit) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val disconnect = { scope.launch { onDisconnect() }; Unit }
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.connected_to, isolated(status.address)),
            style = MaterialTheme.typography.titleLarge,
        )
        status.problem?.let { Text(stringResource(it.words), color = palette.blockedText) }
        if (status.hasToDelete) Text(stringResource(R.string.server_has_to_delete), color = palette.blockedText)
        val lastSent = status.lastSent?.let { momentWords(it.atZone(LocalNow.current.zone)) }
        QuietText(
            if (lastSent == null) stringResource(R.string.never_sent) else stringResource(R.string.last_sent, lastSent),
        )
        OutlineButton(
            stringResource(R.string.disconnect),
            { if (status.hasToDelete) isAsking = true else disconnect() },
            Modifier.fillMaxWidth(),
        )
    }
    if (isAsking) {
        Question(
            title = stringResource(R.string.disconnect_question),
            confirm = stringResource(R.string.disconnect),
            onConfirm = { isAsking = false; disconnect() },
            dismiss = stringResource(R.string.cancel),
            onDismiss = { isAsking = false },
        ) { Text(stringResource(R.string.disconnect_has_to_delete)) }
    }
}

private val SyncProblem.words: Int
    get() = when (this) {
        SyncProblem.UNREACHABLE -> R.string.problem_unreachable
        SyncProblem.REFUSED -> R.string.problem_refused
        SyncProblem.FULL_FOR_TODAY -> R.string.problem_full
    }
