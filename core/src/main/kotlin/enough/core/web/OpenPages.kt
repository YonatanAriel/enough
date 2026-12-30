package enough.core.web

/** Remembers the page each browser showed last, for as long as the browser doesn't say otherwise. */
class OpenPages {
    private val pages = HashMap<String, BrowserSight.Page>()

    fun see(browser: String, sight: BrowserSight): BrowserSight.Page? {
        when (sight) {
            is BrowserSight.Page -> pages[browser] = sight
            BrowserSight.NoPage -> pages.remove(browser)
            BrowserSight.Unclear -> Unit
        }
        return pages[browser]
    }

    /** The browser was told to open something else, so what it showed before says nothing any more. */
    fun forget(browser: String) {
        pages.remove(browser)
    }
}
