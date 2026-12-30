package enough.app.ui.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette

/** Drains to the left as the minutes are used. The number above it says the same, so it is silent for TalkBack. */
@Composable
fun TimeLeftBar(share: Float, modifier: Modifier = Modifier) {
    val shown by animateFloatAsState(share.coerceIn(0f, 1f), label = "time left")
    Bar(track = palette.deep, fill = palette.left, shown, modifier)
}

/** The same bar when the rule is closed: solid, like closed hours on the day line. */
@Composable
fun ClosedBar(modifier: Modifier = Modifier) = Bar(palette.blocked, palette.blocked, share = 1f, modifier)

@Composable
private fun Bar(track: Color, fill: Color, share: Float, modifier: Modifier) {
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val corner = CornerRadius(3.dp.toPx())
        drawRoundRect(track, cornerRadius = corner)
        if (share > 0f) {
            drawRoundRect(
                fill,
                size = Size(maxOf(size.width * share, corner.x * 2), size.height),
                cornerRadius = corner,
            )
        }
    }
}
