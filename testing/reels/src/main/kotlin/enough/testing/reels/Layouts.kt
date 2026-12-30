package enough.testing.reels

import android.app.Activity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView

internal fun Activity.column(vararg views: View) = LinearLayout(this).apply {
    orientation = LinearLayout.VERTICAL
    fitsSystemWindows = true
    views.forEach(::addView)
}

internal fun Activity.label(viewId: Int, words: String) = TextView(this).apply {
    id = viewId
    text = words
    layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT)
}

/** Takes all the height that the others leave. */
internal fun <T : View> filling(view: T): T = view.apply {
    layoutParams = LinearLayout.LayoutParams(MATCH_PARENT, 0, 1f)
}
