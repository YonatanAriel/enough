package enough.app.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.Question
import enough.app.ui.words.isolated

/**
 * Says where the data will go, and which, before anything does. A code can't be read by a person, so one that somebody
 * else sent looks just like the owner's own.
 */
@Composable
internal fun ConnectQuestion(address: String, sendsSites: Boolean, onConnect: () -> Unit, onDismiss: () -> Unit) {
    Question(
        title = stringResource(R.string.connect_question, isolated(address)),
        confirm = stringResource(R.string.connect),
        onConfirm = onConnect,
        dismiss = stringResource(R.string.cancel),
        onDismiss = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.connect_what))
            Text(stringResource(R.string.sent_yes))
            if (sendsSites) Text(stringResource(R.string.connect_sites))
            Text(stringResource(R.string.connect_only_own))
        }
    }
}
