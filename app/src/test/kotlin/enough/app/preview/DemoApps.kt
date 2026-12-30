package enough.app.preview

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import enough.app.ui.contract.AppCatalog
import enough.app.ui.contract.AppChoice

const val INSTAGRAM = "com.instagram.android"
const val YOUTUBE = "com.google.android.youtube"
const val REDDIT = "com.reddit.frontpage"
const val CHROME = "com.android.chrome"
const val NEWS = "example.news"
const val CHESS = "example.chess"

/** A phone that belongs to nobody. The icons are plain shapes, not logos. */
object DemoApps : AppCatalog {
    private val apps = listOf(
        AppChoice(INSTAGRAM, "Instagram", 58 * 60),
        AppChoice(YOUTUBE, "YouTube", 41 * 60),
        AppChoice(CHROME, "Chrome", 33 * 60),
        AppChoice(REDDIT, "Reddit", 17 * 60),
        AppChoice(NEWS, "Morning News", 9 * 60),
        AppChoice(CHESS, "Chess", 4 * 60),
        AppChoice("example.weather", "Weather", 0),
        AppChoice("example.trains", "Trains", 0),
        AppChoice("example.recipes", "Recipes", 0),
    )
    private val colors = listOf(
        0xFFB5476F,
        0xFFB3402F,
        0xFF3F6FA8,
        0xFFC96A2B,
        0xFF4B5C66,
        0xFF55773F,
        0xFF3E8C93,
        0xFF6E5A9B,
        0xFF9A7B2F,
    )

    override suspend fun choices(): List<AppChoice> = apps

    override fun nameOf(packageName: String): String = apps.find { it.packageName == packageName }?.name ?: packageName

    override suspend fun iconOf(packageName: String): ImageBitmap? {
        val index = apps.indexOfFirst { it.packageName == packageName }.takeIf { it >= 0 } ?: return null
        val image = ImageBitmap(SIZE, SIZE)
        val canvas = Canvas(image)
        canvas.drawRoundRect(
            Rect(Offset.Zero, Size(SIZE * 1f, SIZE * 1f)),
            CORNER,
            CORNER,
            Paint().apply { color = Color(colors[index]) },
        )
        canvas.drawCircle(
            Offset(SIZE / 2f, SIZE / 2f),
            SIZE * (0.16f + index % 3 * 0.05f),
            Paint().apply { color = Color.White },
        )
        return image
    }

    private fun Canvas.drawRoundRect(area: Rect, radiusX: Float, radiusY: Float, paint: Paint) =
        drawRoundRect(area.left, area.top, area.right, area.bottom, radiusX, radiusY, paint)

    private const val SIZE = 120
    private const val CORNER = 28f
}
