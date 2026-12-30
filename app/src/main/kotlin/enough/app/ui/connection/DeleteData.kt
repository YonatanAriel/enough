package enough.app.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.sync.DeleteResult
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.Question
import enough.app.ui.components.pageMargin
import kotlinx.coroutines.launch

/** Can't be undone, so it is the one place that asks a second time. */
@Composable
internal fun DeleteData(isConnected: Boolean, onDelete: suspend () -> DeleteResult) {
    var isAsking by rememberSaveable { mutableStateOf(false) }
    var deleted by remember { mutableStateOf<DeleteResult?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        OutlineButton(stringResource(R.string.delete_data), { isAsking = true }, Modifier.fillMaxWidth())
        deleted?.let { Text(stringResource(it.words), Modifier.semantics { liveRegion = LiveRegionMode.Polite }) }
    }
    if (isAsking) {
        Question(
            title = stringResource(R.string.delete_data_question),
            confirm = stringResource(R.string.delete_data),
            onConfirm = {
                isAsking = false
                scope.launch { deleted = onDelete() }
            },
            dismiss = stringResource(R.string.cancel),
            onDismiss = { isAsking = false },
        ) { Text(stringResource(if (isConnected) R.string.delete_data_everywhere else R.string.delete_data_here)) }
    }
}

private val DeleteResult.words: Int
    get() = when (this) {
        DeleteResult.DONE -> R.string.delete_data_done
        DeleteResult.PHONE_ONLY -> R.string.delete_data_phone_only
        DeleteResult.SERVER_REFUSED -> R.string.delete_data_server_refused
        DeleteResult.FAILED -> R.string.not_saved
    }
