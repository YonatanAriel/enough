package enough.core.web

/** What one look at a browser shows. */
sealed interface BrowserSight {
    data class Page(val address: WebAddress?, val isPrivate: Boolean = false) : BrowserSight

    /** A new tab or the list of tabs: no website is on the screen. */
    data object NoPage : BrowserSight

    /** The address is hidden or being typed. That says nothing about the page, which is still there. */
    data object Unclear : BrowserSight
}
