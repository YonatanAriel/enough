package enough.app.ui.editor

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.PAGE_MARGIN
import enough.app.ui.components.PictureButton

/** One chosen app or site, with a way to take it out again. */
@Composable
fun TargetRow(icon: @Composable () -> Unit, name: String, onRemove: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(start = PAGE_MARGIN, end = PAGE_MARGIN - 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Text(name, Modifier.weight(1f).padding(horizontal = 16.dp))
        PictureButton(R.drawable.ic_close, stringResource(R.string.remove_target, name), onRemove)
    }
}
