package enough.app.ui.setup

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.QuietText
import enough.app.ui.theme.palette

/** What to tap, one after the other, and a sketch of the last list with its row marked. */
@Composable
fun PathDrawing(path: List<String>) {
    val words = stringResource(R.string.path_words, path.joinToString(". "))
    Column(Modifier.clearAndSetSemantics { contentDescription = words }, Arrangement.spacedBy(12.dp)) {
        path.dropLast(1).forEachIndexed { index, tap -> Tap(index + 1, tap) }
        Tap(path.size, path.last())
        SketchedList(path.last())
        QuietText(stringResource(R.string.names_may_differ))
    }
}

@Composable
private fun Tap(number: Int, name: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
        Text("$number", Modifier.width(20.dp), style = MaterialTheme.typography.titleSmall)
        Text(name)
    }
}

/** The top of a phone with a settings list. Only the row that matters has words. */
@Composable
private fun SketchedList(row: String) {
    val phone = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
    Column(
        Modifier.fillMaxWidth()
            .padding(start = 24.dp, end = 24.dp, top = 4.dp)
            .clip(phone)
            .background(palette.sheet)
            .border(2.dp, palette.outline, phone)
            .padding(top = 20.dp, bottom = 12.dp),
        Arrangement.spacedBy(8.dp),
    ) {
        BlankRow(0.45f)
        MarkedRow(row)
        BlankRow(0.6f)
        BlankRow(0.35f)
    }
}

@Composable
private fun BlankRow(share: Float) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        Arrangement.SpaceBetween,
        Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            Box(Modifier.fillMaxWidth(share).height(10.dp).background(palette.band, MaterialTheme.shapes.extraSmall))
        }
        SketchedSwitch(isOn = false)
    }
}

@Composable
private fun MarkedRow(name: String) {
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 8.dp)
            .background(palette.left, MaterialTheme.shapes.small)
            .heightIn(min = 52.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        Arrangement.spacedBy(12.dp),
        Alignment.CenterVertically,
    ) {
        Text(name, Modifier.weight(1f), color = palette.onLeft, style = MaterialTheme.typography.titleSmall)
        SketchedSwitch(isOn = true)
    }
}

@Composable
private fun SketchedSwitch(isOn: Boolean) {
    val track = if (isOn) palette.onLeft else palette.band
    val knob = if (isOn) palette.left else palette.sheet
    Box(Modifier.size(width = 36.dp, height = 20.dp).background(track, CircleShape), Alignment.CenterStart) {
        Box(Modifier.offset(x = if (isOn) 19.dp else 3.dp).size(14.dp).background(knob, CircleShape))
    }
}
