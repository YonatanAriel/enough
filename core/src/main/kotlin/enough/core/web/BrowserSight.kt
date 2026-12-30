package enough.core.web

/** What one look at a browser shows. */
sealed interface BrowserSight {
    data class Page(val address: WebAddress?, val isPrivate: Boolean = false) : BrowserSight

    /** A new tab or the list of tabs: no website is on the screen. */
    data object NoPage : BrowserSight

    /** An address is being typed. The page is still there. */
    data object Typing : BrowserSight

    /** No address bar, as after scrolling down. The page is still there. */
    data object Hidden : BrowserSight
}
