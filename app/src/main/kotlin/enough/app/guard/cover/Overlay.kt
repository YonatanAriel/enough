package enough.app.guard.cover

import android.accessibilityservice.AccessibilityService
import android.view.View
import android.view.WindowManager
import android.view.WindowManager.LayoutParams

/** One view above all apps. Knows for sure whether it is up, also when Android refuses to add or remove it. */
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
        windowManager.removeViewImmediate(view)
    }
}
