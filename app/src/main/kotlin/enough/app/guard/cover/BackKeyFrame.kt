package enough.app.guard.cover

import android.annotation.SuppressLint
import android.content.Context
import android.view.KeyEvent
import android.widget.FrameLayout

/**
 * Hears the Back key wherever the focus is. While a phone is used by touch nothing has the focus at all, and then a key
 * listener on a view hears nothing.
 */
@SuppressLint("ViewConstructor")
internal class BackKeyFrame(context: Context, private val onBack: () -> Unit) : FrameLayout(context) {

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_UP) onBack()
        return true
    }
}
