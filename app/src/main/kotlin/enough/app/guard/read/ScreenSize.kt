package enough.app.guard.read

import android.content.Context
import android.view.WindowManager
import enough.core.screen.Box

/** The size of the whole screen as it is turned now. */
class ScreenSize(context: Context) {
    private val windows = context.getSystemService(WindowManager::class.java)

    fun box(): Box = windows.maximumWindowMetrics.bounds.toBox()
}
