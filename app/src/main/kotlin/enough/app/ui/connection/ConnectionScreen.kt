package enough.app.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.sync.ServerStatus
import enough.app.sync.SyncProblem
import enough.app.ui.components.Heading
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.ConnectionActions
import enough.app.ui.theme.palette
import enough.app.ui.time.LocalNow
import enough.app.ui.words.isolated
import enough.app.ui.words.momentWords
import kotlinx.coroutines.launch

/** The owner's own server: connect it, see what goes there, and take it all back. */
@Composable
fun ConnectionScreen(
    status: ServerStatus?,
    sendsSites: Boolean,
    onSendSites: (Boolean) -> Unit,
    actions: ConnectionActions,
    onBack: () -> Unit,
) {
    Page(stringResource(R.string.connection_title), WayBack.arrow(onBack)) {
        if (status == null) {
            Text(stringResource(R.string.connection_off), Modifier.pageMargin())
            CodeForm(actions::connect)
        } else {
            Connected(status, actions::disconnect)
        }
        WhatIsSent(sendsSites, onSendSites)
        DeleteData(isConnected = status != null, actions::deleteMyData)
    }
}

@Composable
private fun Connected(status: ServerStatus, onDisconnect: suspend () -> Unit) {
    val scope = rememberCoroutineScope()
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.connected_to, isolated(status.host)), style = MaterialTheme.typography.titleLarge)
        status.problem?.let { Text(stringResource(it.words), color = palette.blockedText) }
        val lastSent = status.lastSent?.let { momentWords(it.atZone(LocalNow.current.zone)) }
        QuietText(
            if (lastSent == null) stringResource(R.string.never_sent) else stringResource(R.string.last_sent, lastSent),
        )
        OutlineButton(stringResource(R.string.disconnect), { scope.launch { onDisconnect() } }, Modifier.fillMaxWidth())
    }
}

private val SyncProblem.words: Int
    get() = when (this) {
        SyncProblem.UNREACHABLE -> R.string.problem_unreachable
        SyncProblem.REFUSED -> R.string.problem_refused
        SyncProblem.FULL_FOR_TODAY -> R.string.problem_full
    }

@Composable
private fun WhatIsSent(sendsSites: Boolean, onSendSites: (Boolean) -> Unit) {
    Column(Modifier.pageMargin(), Arrangement.spacedBy(4.dp)) {
        Heading(stringResource(R.string.sent_title))
        Text(stringResource(R.string.sent_yes))
        Text(stringResource(R.string.sent_no))
    }
    SwitchRow(
        stringResource(R.string.send_sites_title),
        sendsSites,
        onSendSites,
        detail = stringResource(R.string.send_sites_detail),
    )
}
