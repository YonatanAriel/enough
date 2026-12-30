package enough.testing.reels

import android.annotation.SuppressLint
import android.content.Context
import android.view.Gravity
import android.view.MotionEvent
import android.view.accessibility.AccessibilityEvent
import android.widget.TextView

/** Swiping up moves to the next page. Reports it the way the real pager does. */
@SuppressLint("ViewConstructor", "AppCompatCustomView")
class PagerView(context: Context, private val onPage: (Int) -> Unit) : TextView(context) {
    private var page = 0
    private var touchedAt = 0f

    init {
        gravity = Gravity.CENTER
        text = "Reel 0"
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.action) {
            MotionEvent.ACTION_DOWN -> touchedAt = event.y.also { report() }
            MotionEvent.ACTION_UP -> if (touchedAt - event.y > height / 5) moveTo(page + 1)
        }
        return true
    }

    private fun moveTo(next: Int) {
        page = next
        text = "Reel $next"
        onPage(next)
        report()
    }

    @Suppress("DEPRECATION")
    private fun report() {
        val event = AccessibilityEvent.obtain(AccessibilityEvent.TYPE_VIEW_SCROLLED)
        onInitializeAccessibilityEvent(event)
        event.className = "androidx.viewpager.widget.ViewPager"
        event.fromIndex = page
        event.scrollDeltaY = height
        parent.requestSendAccessibilityEvent(this, event)
    }
}
