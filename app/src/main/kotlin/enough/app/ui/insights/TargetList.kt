package enough.app.ui.insights

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import enough.app.ui.components.Heading
import enough.app.ui.components.QuietText
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.words.durationWords
import enough.core.insights.TargetTime

internal const val MOST_SHOWN = 6

/** Where the time goes, longest first. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TargetList(
    title: String,
    targets: List<TargetTime>,
    icon: @Composable (String) -> Unit,
    name: @Composable (String) -> String,
    count: Int,
) {
    val longest = targets.firstOrNull()?.seconds?.toFloat() ?: return
    Column(Modifier.pageMargin(), Arrangement.spacedBy(12.dp)) {
        Heading(title)
        targets.take(count).forEach { target ->
            Row(
                Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                verticalAlignment = Alignment.CenterVertically,
            ) {
                icon(target.name)
                Column(Modifier.weight(1f).padding(start = 12.dp), Arrangement.spacedBy(4.dp)) {
                    FlowRow(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                        Text(name(target.name), Modifier.padding(end = 12.dp))
                        QuietText(durationWords((target.seconds / 60).toInt()))
                    }
                    ShareBar(target.seconds / longest, palette.used)
                }
            }
        }
    }
}
