package enough.app.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

/** A dialog with one thing to answer. [confirm] names what happens. [onOutside] is a tap beside it. */
@Composable
fun Question(
    title: String,
    confirm: String,
    onConfirm: () -> Unit,
    dismiss: String,
    onDismiss: () -> Unit,
    canConfirm: Boolean = true,
    onOutside: () -> Unit = onDismiss,
    content: @Composable () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onOutside,
        confirmButton = { StrongButton(confirm, onConfirm, enabled = canConfirm) },
        dismissButton = { QuietButton(dismiss, onDismiss, Modifier.padding(end = 16.dp)) },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = content,
        containerColor = palette.sheet,
        titleContentColor = palette.ink,
        textContentColor = palette.ink,
        tonalElevation = 0.dp,
    )
}
