package enough.testing.reels

import android.annotation.SuppressLint
import android.content.Context
import android.widget.TextView

/** Changes its text all the time, as the clock of a playing video does. Every change is an accessibility event. */
@SuppressLint("ViewConstructor", "AppCompatCustomView")
class MovingView(context: Context) : TextView(context) {
    private var frame = 0

    private val move = object : Runnable {
        override fun run() {
            text = "Frame ${frame++}"
            postDelayed(this, PAUSE_MILLIS)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        post(move)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(move)
        super.onDetachedFromWindow()
    }

    private companion object {
        const val PAUSE_MILLIS = 50L
    }
}
