package enough.app.guard.read

import android.graphics.Rect
import android.view.accessibility.AccessibilityNodeInfo
import enough.core.screen.Box
import enough.core.screen.ScreenNode

/** A real screen element. Every property is asked for only when somebody needs it. */
class AndroidNode(private val info: AccessibilityNodeInfo) : ScreenNode {
    override val id: String? get() = info.viewIdResourceName
    override val className: String? get() = info.className?.toString()
    override val text: String? get() = info.text?.toString()
    override val description: String? get() = info.contentDescription?.toString()
    override val box: Box by lazy(LazyThreadSafetyMode.NONE) { Rect().also(info::getBoundsInScreen).toBox() }
    override val isVisible: Boolean get() = info.isVisibleToUser
    override val isFocused: Boolean get() = info.isFocused
    override val isScrollable: Boolean get() = info.isScrollable
    override val isLongClickable: Boolean get() = info.isLongClickable
    override val isShowingHint: Boolean get() = info.isShowingHintText
    override val parent: ScreenNode? get() = info.parent?.let(::AndroidNode)

    override val children: Sequence<ScreenNode>
        get() = (0 until info.childCount).asSequence().mapNotNull { info.getChild(it) }.map(::AndroidNode)

    override fun withId(id: String): List<ScreenNode> =
        info.findAccessibilityNodeInfosByViewId(id).orEmpty().map(::AndroidNode)
}

internal fun Rect.toBox() = Box(left, top, right, bottom)
