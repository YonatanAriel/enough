package enough.app.guard.read

import android.content.Context
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.Display
import android.view.WindowManager
import enough.core.screen.Box

/** The size of the whole screen as it is turned now. */
class ScreenSize(context: Context) {
    private val windows = context.getSystemService(WindowManager::class.java)
    private val displays = context.getSystemService(DisplayManager::class.java)

    fun box(): Box =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) windows.maximumWindowMetrics.bounds.toBox() else oldBox()

    @Suppress("DEPRECATION")
    private fun oldBox(): Box {
        val size = Point().also { displays.getDisplay(Display.DEFAULT_DISPLAY).getRealSize(it) }
        return Box(0, 0, size.x, size.y)
    }
}
