package enough.app.guard.cover

import android.accessibilityservice.AccessibilityService
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import enough.app.guard.safely

/**
 * One view above all apps. Knows for sure whether it is up, also when Android refuses to add or remove it. Hiding never
 * fails, because it is also called by clocks and buttons, where nobody would catch it.
 */
class Overlay(service: AccessibilityService, private val view: View) {
    private val windowManager = service.getSystemService(WindowManager::class.java)

    var isShown = false
        private set

    fun show(layout: LayoutParams) {
        if (isShown) return
        windowManager.addView(view, layout)
        isShown = true
    }

    fun move(layout: LayoutParams) = if (isShown) windowManager.updateViewLayout(view, layout) else show(layout)

    fun hide() {
        if (!isShown) return
        isShown = false
        safely("remove overlay") { windowManager.removeViewImmediate(view) }
    }
}
