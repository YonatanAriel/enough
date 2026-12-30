package enough.testing.plain

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

/** An app that does nothing, for testing how apps are closed. */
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
}
