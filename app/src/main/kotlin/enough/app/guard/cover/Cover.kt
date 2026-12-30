package enough.app.guard.cover

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.LayoutInflater
import android.view.View
import android.view.WindowManager.LayoutParams
import android.widget.TextView
import enough.app.R
import enough.app.guard.safely
import enough.app.ui.MainActivity

/**
 * The screen shown over something that isn't allowed. An accessibility overlay appears at once, above everything, and
 * needs no extra permission. The view is built beforehand so that showing it takes a single frame.
 */
class Cover(private val service: AccessibilityService) {
    private val handler = Handler(Looper.getMainLooper())
    private val view: View = LayoutInflater.from(service).inflate(R.layout.cover, null).apply {
        isFocusableInTouchMode = true
        setOnKeyListener { _, key, event ->
            if (key == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) hide()
            key == KeyEvent.KEYCODE_BACK
        }
    }
    private val overlay = Overlay(service, view)
    private var coveredApp: String? = null

    val isShown: Boolean get() = overlay.isShown

    fun show(app: String, content: CoverContent, ruleId: String) {
        fill(content, ruleId)
        coveredApp = app
        overlay.show(layout())
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ hide() }, SHOWN_MILLIS)
    }

    fun hide() {
        handler.removeCallbacksAndMessages(null)
        overlay.hide()
    }

    /** Any other app that comes to the front must not stay hidden behind the cover. */
    fun hideIfReplaced(front: String?, homeScreens: Set<String>) {
        if (front != null && front != coveredApp && front !in homeScreens) hide()
    }

    private fun fill(content: CoverContent, ruleId: String) {
        view.layoutDirection = content.layoutDirection
        text(R.id.cover_title, content.title)
        text(R.id.cover_reopens, content.reopens)
        text(R.id.cover_rule, content.rule)
        text(R.id.cover_leave, content.leave).setOnClickListener { hide() }
        text(R.id.cover_change, content.change).setOnClickListener {
            hide()
            safely("open the rule") { service.startActivity(MainActivity.editRule(service, ruleId)) }
        }
    }

    private fun text(id: Int, value: CharSequence): TextView = view.findViewById<TextView>(id).apply { text = value }

    private fun layout() = LayoutParams(
        LayoutParams.MATCH_PARENT,
        LayoutParams.MATCH_PARENT,
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_LAYOUT_IN_SCREEN or LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.OPAQUE,
    ).apply {
        title = "EnoughCover"
        layoutInDisplayCutoutMode = LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
    }

    private companion object {
        /** Long enough to read, and short enough that the cover can never trap anybody. */
        const val SHOWN_MILLIS = 8_000L
    }
}
