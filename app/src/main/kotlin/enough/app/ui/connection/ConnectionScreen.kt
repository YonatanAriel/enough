package enough.app.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.sync.ServerStatus
import enough.app.ui.components.Heading
import enough.app.ui.components.Page
import enough.app.ui.components.SwitchRow
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.ConnectionActions
import enough.app.ui.contract.OwnerCheck

/** The owner's own server: connect it, see what goes there, and take it all back. */
@Composable
fun ConnectionScreen(
    status: ServerStatus?,
    sendsSites: Boolean,
    onSendSites: (Boolean) -> Unit,
    actions: ConnectionActions,
    owner: OwnerCheck,
    onBack: () -> Unit,
) {
    Page(stringResource(R.string.connection_title), WayBack.arrow(onBack)) {
        if (status == null) {
            Text(stringResource(R.string.connection_off), Modifier.pageMargin())
            CodeForm(sendsSites, owner, actions::connect)
        } else {
            Connected(status, actions::disconnect)
        }
        WhatIsSent(sendsSites, onSendSites)
        DeleteData(isConnected = status != null, actions::deleteMyData)
    }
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
