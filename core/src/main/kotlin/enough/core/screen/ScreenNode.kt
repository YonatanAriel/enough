package enough.core.screen

/** One element of what an app shows, as accessibility services see it. */
interface ScreenNode {
    /** With the package, as in `com.example:id/title`. Some apps use a bare name. */
    val id: String?
    val className: String?
    val text: String?
    val description: String?
    val box: Box

    /** False for elements that are kept in memory behind something else. */
    val isVisible: Boolean
    val isFocused: Boolean
    val isScrollable: Boolean
    val isLongClickable: Boolean

    /** The text is only a hint about what could be typed. */
    val isShowingHint: Boolean
    val parent: ScreenNode?

    /** Read one at a time, because each one is a question to the other app. */
    val children: Sequence<ScreenNode>

    fun withId(id: String): List<ScreenNode>
}

/** The first element with [id] that can be seen. */
fun ScreenNode.visible(id: String): ScreenNode? = withId(id).firstOrNull { it.isVisible }

fun ScreenNode.shows(id: String): Boolean = visible(id) != null

/** The outside of a web page. Everything in it was made by the website. */
val ScreenNode.isWebPage: Boolean get() = className == WEB_PAGE

/**
 * Everything below this element, nearest first and at most [limit] elements. Web pages are skipped: a long one holds
 * thousands of elements and can use up all memory.
 */
fun ScreenNode.nearestFirst(limit: Int): Sequence<ScreenNode> = sequence {
    val waiting = ArrayDeque(listOf(this@nearestFirst))
    var seen = 0
    while (waiting.isNotEmpty() && seen < limit) {
        val node = waiting.removeFirst()
        yield(node)
        seen++
        if (!node.isWebPage) node.children.take(limit - seen).forEach(waiting::add)
    }
}

private const val WEB_PAGE = "android.webkit.WebView"
