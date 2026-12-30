package enough.app.guard.cover

import android.accessibilityservice.AccessibilityService
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.view.LayoutInflater
import android.view.WindowManager
import android.view.WindowManager.LayoutParams
import android.widget.TextView
import enough.app.R

/** A short message at the top of the screen. Touches go through it to the app below. */
class Pill(private val service: AccessibilityService) {
    private val windowManager = service.getSystemService(WindowManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val view = LayoutInflater.from(service).inflate(R.layout.pill, null) as TextView
    private var isShown = false

    fun show(message: String, vibrate: Boolean = false) {
        view.text = message
        if (!isShown) windowManager.addView(view, layout())
        isShown = true
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed(::hide, SHOWN_MILLIS)
        if (vibrate) service.getSystemService(Vibrator::class.java).vibrate(SHORT_BUZZ)
    }

    fun hide() {
        if (!isShown) return
        isShown = false
        handler.removeCallbacksAndMessages(null)
        windowManager.removeView(view)
    }

    private fun layout() = LayoutParams(
        LayoutParams.WRAP_CONTENT,
        LayoutParams.WRAP_CONTENT,
        LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        LayoutParams.FLAG_NOT_FOCUSABLE or LayoutParams.FLAG_NOT_TOUCHABLE,
        PixelFormat.TRANSLUCENT,
    ).apply {
        title = "EnoughPill"
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        y = (TOP_MARGIN_DP * service.resources.displayMetrics.density).toInt()
    }

    private companion object {
        const val SHOWN_MILLIS = 4_000L
        const val TOP_MARGIN_DP = 24
        val SHORT_BUZZ: VibrationEffect = VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)
    }
}
