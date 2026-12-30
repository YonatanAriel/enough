package enough.app.guard.read

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import enough.core.rules.Section

/** Recognises Reels, Stories and Shorts by the views an app shows. */
class SectionReader {
    fun remember(event: AccessibilityEvent) = Unit

    fun read(app: String, root: AccessibilityNodeInfo?): Section? = null
}
