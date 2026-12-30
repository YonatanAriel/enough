package enough.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

private val Roomy = PaddingValues(horizontal = 20.dp, vertical = 12.dp)

/** The one thing to do next. At most one on a screen. */
@Composable
fun StrongButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        contentPadding = Roomy,
    ) { Text(text, textAlign = TextAlign.Center) }
}

/** The strong button on a deep surface, in the colour of time that is left. */
@Composable
fun MarigoldButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.small,
        contentPadding = Roomy,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.left,
            contentColor = palette.onLeft,
            disabledContainerColor = palette.onDeep.copy(alpha = 0.12f),
            disabledContentColor = palette.onDeepQuiet,
        ),
    ) { Text(text, textAlign = TextAlign.Center) }
}

/** Something that can be added or opened here. */
@Composable
fun OutlineButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: Int? = null) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = MaterialTheme.shapes.small,
        border = BorderStroke(1.dp, palette.outline),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = palette.ink),
    ) {
        icon?.let { Icon(painterResource(it), contentDescription = null, Modifier.padding(end = 8.dp).size(20.dp)) }
        Text(text, textAlign = TextAlign.Center)
    }
}

/** A way out or a side step. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp),
        shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(contentColor = palette.ink),
        contentPadding = PaddingValues(vertical = 12.dp),
    ) { Text(text, textAlign = TextAlign.Center) }
}

/** A button that is only a picture. [description] says what it does. */
@Composable
fun PictureButton(
    icon: Int,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    IconButton(onClick = onClick, modifier = modifier.size(48.dp), enabled = enabled) {
        Icon(painterResource(icon), contentDescription = description)
    }
}
