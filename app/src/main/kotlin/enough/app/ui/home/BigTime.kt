package enough.app.ui.home

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.TimeType

/** A time that can be read from across the room, with the words that belong to it beside it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BigTime(
    time: String,
    title: String,
    detail: String?,
    color: Color,
    isLead: Boolean,
    modifier: Modifier = Modifier,
) {
    val style: TextStyle = if (isLead) TimeType.huge else TimeType.large
    FlowRow(modifier) {
        Text(time, Modifier.padding(end = 12.dp).align(Alignment.Bottom), color = color, style = style, maxLines = 1)
        Column(Modifier.align(Alignment.Bottom).padding(bottom = if (isLead) 8.dp else 2.dp)) {
            Text(title, color = color, style = MaterialTheme.typography.titleSmall)
            detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
