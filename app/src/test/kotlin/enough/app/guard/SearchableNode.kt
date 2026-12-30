package enough.app.guard

import android.view.accessibility.AccessibilityNodeInfo
import org.robolectric.annotation.Implementation
import org.robolectric.annotation.Implements
import org.robolectric.annotation.RealObject
import org.robolectric.shadows.ShadowAccessibilityNodeInfo

/** Adds the search by view name, which Robolectric's own stand-in doesn't have. */
@Implements(AccessibilityNodeInfo::class)
class SearchableNode : ShadowAccessibilityNodeInfo() {
    @RealObject
    private lateinit var real: AccessibilityNodeInfo

    @Implementation
    fun findAccessibilityNodeInfosByViewId(id: String): List<AccessibilityNodeInfo> = real.below().filter {
        it.viewIdResourceName == id
    }

    private fun AccessibilityNodeInfo.below(): List<AccessibilityNodeInfo> =
        listOf(this) + (0 until childCount).flatMap { getChild(it).below() }
}
