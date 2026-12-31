package enough.core.web

import enough.core.screen.ScreenNode
import enough.core.screen.isWebPage
import enough.core.screen.nearestFirst
import enough.core.screen.shows
import enough.core.screen.visible
import enough.core.web.Browser.Family
import enough.core.web.BrowserSight.Hidden
import enough.core.web.BrowserSight.NoPage
import enough.core.web.BrowserSight.Page
import enough.core.web.BrowserSight.Typing

/** Finds the page that a browser is showing. */
object BrowserReader {
    /** Newer Firefox versions give their address bar this name, without the package. */
    private const val FIREFOX_BAR = "ADDRESSBAR_URL_BOX"
    private const val MAX_NODES = 400

    /** The little page that Chrome opens over another one when a link is held. */
    private const val PREVIEW_ADDRESS = "origin"
    private val TAB_LISTS = listOf("tab_list_recycler_view", "tab_list_view")
    private const val NEW_TAB_SEARCH = "search_box_text"
    private val PRIVATE_BADGES = listOf("incognito_badge", "incognito_indicator")

    fun look(browser: Browser, root: ScreenNode): BrowserSight {
        if (browser.family == Family.CHROMIUM) {
            val preview = root.visible(browser.id(PREVIEW_ADDRESS))?.text?.let(WebAddress::parse)
            if (preview != null) return Page(preview, root.isPrivate(browser))
            if (TAB_LISTS.any { root.shows(browser.id(it)) }) return NoPage
        }
        val bar = root.addressBar(browser)
        return when {
            bar == null -> if (root.shows(browser.id(NEW_TAB_SEARCH))) NoPage else Hidden
            bar.isFocused -> Typing
            bar.isShowingHint -> NoPage
            else -> Page(WebAddress.parse(bar.shownAddress()), isPrivate = root.isPrivate(browser))
        }
    }

    private fun ScreenNode.addressBar(browser: Browser): ScreenNode? =
        browser.barIds.firstNotNullOfOrNull { visible(browser.id(it)) }
            ?: if (browser.family == Family.FIREFOX) nearestFirst(MAX_NODES).firstOrNull { it.isFirefoxBar } else null

    /** Firefox hands out a name that a page gives itself in the same way, so a page can call itself the address bar. */
    private val ScreenNode.isFirefoxBar get() = id == FIREFOX_BAR && !isWebPage

    /**
     * Newer Firefox versions have no text, only "title address. hint" as a description. Without a title it starts with
     * the space, and all of the rest is the address, or the words that were searched for.
     */
    private fun ScreenNode.shownAddress(): String? {
        text?.takeIf(String::isNotBlank)?.let { return it }
        val shown = description?.substringBeforeLast(". ") ?: return null
        return if (shown.startsWith(' ')) shown else shown.substringAfterLast(' ')
    }

    private fun ScreenNode.isPrivate(browser: Browser) =
        browser.isAlwaysPrivate || PRIVATE_BADGES.any { shows(browser.id(it)) }
}
