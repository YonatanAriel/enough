package enough.app.guard.cover

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager.LayoutParams
import android.widget.TextView
import enough.app.R
import enough.core.screen.Box

/**
 * Covers just one small window that refuses to close. The rest of the screen stays usable, and so does the top edge
 * of the window, where Android puts the handle for moving and closing it.
 */
class WindowCover(private val service: AccessibilityService, private val onTap: () -> Unit) {
    private val view = LayoutInflater.from(service).inflate(R.layout.window_cover, null) as TextView
    private val overlay = Overlay(service, view.apply { setOnClickListener { onTap() } })
    private var covered: Box? = null

    fun show(window: Box, message: String, hasHandle: Boolean) {
        view.text = message
        if (window == covered && overlay.isShown) return
        covered = window
        overlay.move(layoutOver(window, handle = if (hasHandle) handleHeight() else 0))
    }

    fun hide() {
        covered = null
        overlay.hide()
    }

    private fun handleHeight() = (HANDLE_DP * service.resources.displayMetrics.density).toInt()

    private fun layoutOver(window: Box, handle: Int) = LayoutParams(
        window.width,
        (window.height - handle).coerceAtLeast(0),
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.OPAQUE,
    ).apply {
        title = "EnoughWindowCover"
        gravity = Gravity.TOP or Gravity.LEFT
        x = window.left
        y = window.top + handle
    }

    private companion object {
        const val HANDLE_DP = 32
    }
}
