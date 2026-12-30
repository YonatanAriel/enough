package enough.core.screen.section

import enough.core.screen.Box
import enough.core.screen.ScreenNode
import enough.core.screen.nearestFirst
import kotlin.math.abs

internal enum class ShapeMatch { CLEAR, LIKELY, NONE }

/** The shape of Facebook's Reels viewer: a list that fills the window, with one page that fills the list. */
internal object FacebookReelsShape {
    /** Enough to reach the viewer. More would slow down scrolling through long pages. */
    private const val MAX_NODES = 250
    private const val MAX_CHAIN = 8
    private const val MIN_WIDTH = 90
    private const val MIN_HEIGHT = 70
    private const val PAGE_HEIGHT = 85
    private const val ALIGNED_PERCENT = 2

    /** Names of parts of the Reels composer in older versions. */
    private val MARKERS = setOf(
        "FbShortsComposerAttachmentComponentSpec_STICKER",
        "FbShortsComposerAttachmentComponentSpec_GIF",
    )

    fun match(screen: SectionScreen): ShapeMatch {
        var best = ShapeMatch.NONE
        for (node in screen.root.nearestFirst(MAX_NODES)) {
            if (!node.isVisible) continue
            if (node.description in MARKERS) return ShapeMatch.CLEAR
            if (!node.isListFilling(screen.window)) continue
            val page = node.children.firstOrNull { it.fills(node.box) } ?: continue
            if (page.isVideoButton()) return ShapeMatch.CLEAR
            if (page.isAlignedWith(node.box) && page.holdsLargeFrame()) best = ShapeMatch.LIKELY
        }
        return best
    }

    private fun ScreenNode.isListFilling(window: Box): Boolean {
        val shown = box.within(window)
        return isScrollable && className.orEmpty().endsWith("RecyclerView") &&
            shown.widthShare(window) >= MIN_WIDTH && shown.heightShare(window) >= MIN_HEIGHT
    }

    private fun ScreenNode.fills(list: Box): Boolean {
        val shown = box.within(list)
        return shown.widthShare(list) >= MIN_WIDTH && shown.heightShare(list) >= PAGE_HEIGHT
    }

    private fun ScreenNode.isVideoButton() =
        className == "android.widget.Button" && isLongClickable &&
            children.any { it.className == "android.view.SurfaceView" && it.fills(box) }

    private fun ScreenNode.isAlignedWith(list: Box) =
        abs(box.top - list.top) * 100L <= list.height.toLong() * ALIGNED_PERCENT

    private fun ScreenNode.holdsLargeFrame(): Boolean =
        generateSequence(children.firstOrNull()) { it.children.firstOrNull() }
            .take(MAX_CHAIN)
            .any { it.className == "android.widget.FrameLayout" && it.box.heightShare(box) >= 50 }
}
