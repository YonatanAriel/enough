package enough.app.ui.connection

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.StrongButton
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.ConnectResult
import kotlinx.coroutines.launch

/** Takes the one code that the server shows. It holds the address and the key, so there is nothing else to fill in. */
@Composable
internal fun CodeForm(onConnect: suspend (code: String) -> ConnectResult) {
    var code by remember { mutableStateOf("") }
    var result by rememberSaveable { mutableStateOf<ConnectResult?>(null) }
    var isBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val problem = result?.problem

    Column(Modifier.pageMargin(), Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = code,
            onValueChange = { code = it; result = null },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isBusy,
            label = { Text(stringResource(R.string.connection_code)) },
            supportingText = { Text(stringResource(problem ?: R.string.connection_code_hint)) },
            isError = problem != null,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            maxLines = 3,
        )
        StrongButton(
            stringResource(if (isBusy) R.string.connecting else R.string.connect),
            onClick = {
                isBusy = true
                scope.launch {
                    result = onConnect(code.trim())
                    isBusy = false
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = code.isNotBlank() && !isBusy,
        )
    }
}

private val ConnectResult.problem: Int?
    get() = when (this) {
        ConnectResult.CONNECTED -> null
        ConnectResult.WRONG_CODE -> R.string.connect_wrong_code
        ConnectResult.UNREACHABLE -> R.string.connect_unreachable
        ConnectResult.NOT_SAVED -> R.string.connect_not_saved
    }
