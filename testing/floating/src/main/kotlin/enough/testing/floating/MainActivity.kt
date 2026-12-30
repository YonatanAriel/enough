package enough.testing.floating

import android.app.Activity
import android.app.PictureInPictureParams
import android.os.Bundle
import android.util.Rational
import android.view.Gravity
import android.widget.TextView

/** Shrinks into a floating window when it is left, the way video players do. */
class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(
            TextView(this).apply {
                text = title
                gravity = Gravity.CENTER
            },
        )
    }

    override fun onUserLeaveHint() {
        enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
    }
}
