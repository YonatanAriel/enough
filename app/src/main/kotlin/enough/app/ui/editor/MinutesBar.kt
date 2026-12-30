package enough.app.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import enough.app.ui.theme.palette
import enough.app.ui.words.durationWords
import kotlin.math.roundToInt

const val MINUTES_STEP = 5
private const val LONGEST = 240

/** The bar of time that is left, pulled to the length of a day's limit. Longer limits are typed. */
@Composable
fun MinutesBar(minutes: Int, onChange: (Int) -> Unit, description: String, modifier: Modifier = Modifier) {
    val colors = palette
    val words = durationWords(minutes)
    val pull by rememberUpdatedState { x: Float, width: Int -> onChange(minutesAt(x / width)) }
    Canvas(
        modifier.fillMaxWidth()
            .height(56.dp)
            .semantics {
                contentDescription = description
                stateDescription = words
                progressBarRangeInfo =
                    ProgressBarRangeInfo(
                        minutes.coerceAtMost(LONGEST).toFloat(),
                        0f..LONGEST.toFloat(),
                        LONGEST / MINUTES_STEP - 1,
                    )
                setProgress { onChange(rounded(it)); true }
            }
            .pointerInput(Unit) { detectTapGestures { pull(it.x, size.width) } }
            .pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> pull(change.position.x, size.width) } },
    ) {
        val corner = CornerRadius(4.dp.toPx())
        val bar = Size(size.width, 28.dp.toPx())
        val top = (size.height - bar.height) / 2
        val grip = Size(6.dp.toPx(), 44.dp.toPx())
        val end = (minutes / LONGEST.toFloat()).coerceAtMost(1f) * (size.width - grip.width)
        drawRoundRect(colors.deep, Offset(0f, top), bar, corner)
        drawRoundRect(colors.left, Offset(0f, top), Size(end + grip.width / 2, bar.height), corner)
        drawRoundRect(colors.ink, Offset(end, (size.height - grip.height) / 2), grip, CornerRadius(3.dp.toPx()))
    }
}

private fun minutesAt(share: Float) = rounded(share.coerceIn(0f, 1f) * LONGEST)

private fun rounded(minutes: Float) = (minutes / MINUTES_STEP).roundToInt() * MINUTES_STEP
