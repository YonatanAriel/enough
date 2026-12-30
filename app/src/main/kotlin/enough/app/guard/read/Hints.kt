package enough.app.guard.read

import android.view.accessibility.AccessibilityEvent

/** Facts that only events carry: which screen of an app opened last, and which page a vertical pager moved to. */
class Hints {
    private val activities = Recent()
    private val pages = Recent()

    fun activityIn(windowId: Int): String? = activities[windowId]

    fun pageIn(windowId: Int): Int? = pages[windowId]?.toInt()

    fun remember(event: AccessibilityEvent) {
        val name = event.className?.toString() ?: return
        when (event.eventType) {
            // Parts of a screen report themselves the same way, but only whole screens are called an activity.
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ->
                if (event.contentChangeTypes == 0 && "Activity" in name) activities[event.windowId] = name

            AccessibilityEvent.TYPE_VIEW_SCROLLED ->
                if (name.endsWith("ViewPager") && event.scrollDeltaY != 0 && event.fromIndex >= 0) {
                    pages[event.windowId] = event.fromIndex.toString()
                }
        }
    }

    private class Recent : LinkedHashMap<Int, String>() {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<Int, String>) = size > MAX
    }

    private companion object {
        const val MAX = 16
    }
}
