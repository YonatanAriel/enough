package enough.core.web

/** Remembers the page each browser showed last, for as long as the browser doesn't say otherwise. */
class OpenPages {
    private val pages = HashMap<String, BrowserSight.Page>()
    private val leaving = HashSet<String>()

    fun see(browser: String, sight: BrowserSight): BrowserSight.Page? {
        when (sight) {
            is BrowserSight.Page -> pages[browser] = sight
            BrowserSight.NoPage -> pages.remove(browser)
            BrowserSight.Typing -> if (browser in leaving) pages.remove(browser)
            BrowserSight.Hidden -> Unit
        }
        if (sight != BrowserSight.Hidden) leaving -= browser
        return pages[browser]
    }

    /**
     * The browser was told to open a new tab. That one shows its address bar, so a bar in use no longer belongs to the
     * old page. A bar that is still hidden means that the old page never left.
     */
    fun leave(browser: String) {
        leaving += browser
    }
}
