package enough.app.parts

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

/** Pictures of apps, small and kept in memory, so that a long list scrolls smoothly. */
internal class AppIcons(private val context: Context) {
    private val size = (SIZE_DP * context.resources.displayMetrics.density).toInt()
    private val drawn = LruCache<String, ImageBitmap>(KEPT)

    /** Null when the app is no longer installed. */
    fun of(packageName: String): ImageBitmap? = drawn[packageName] ?: try {
        val icon = context.packageManager.getApplicationIcon(packageName).toBitmap().asImageBitmap()
        icon.also { drawn.put(packageName, it) }
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun Drawable.toBitmap(): Bitmap {
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        setBounds(0, 0, size, size)
        draw(Canvas(bitmap))
        return bitmap
    }

    private companion object {
        /** The size in which the screens show an icon. */
        const val SIZE_DP = 40

        /** A few screens full, about 3 MB. */
        const val KEPT = 60
    }
}
