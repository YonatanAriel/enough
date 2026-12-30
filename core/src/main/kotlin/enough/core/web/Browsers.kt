package enough.core.web

/** Where a browser shows its address. [barIds] are tried in order. */
data class Browser(
    val packageName: String,
    val barIds: List<String>,
    val family: Family,
    /** Made for private browsing, so there is no sign on the screen that tells private pages apart. */
    val isAlwaysPrivate: Boolean = false,
) {
    enum class Family { CHROMIUM, FIREFOX, OTHER }

    /** Names of views carry the browser's package. */
    fun id(name: String) = "$packageName:id/$name"
}

/** Browsers whose address bar can be read. */
object Browsers {
    private val chromium = listOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "com.brave.browser",
        "com.brave.browser_beta",
        "com.brave.browser_nightly",
        "com.microsoft.emmx",
        "com.vivaldi.browser",
        "com.kiwibrowser.browser",
        "com.ecosia.android",
        "com.naver.whale",
        "org.cromite.cromite",
        "app.vanadium.browser",
        // Their address bars aren't documented anywhere. Both are built on Chromium, so its name is the best guess.
        "com.mi.globalbrowser",
        "com.android.browser",
    ).map { Browser(it, listOf("url_bar"), Browser.Family.CHROMIUM) }

    private val alwaysPrivate = setOf("org.mozilla.focus", "org.torproject.torbrowser")

    private val firefox = listOf(
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "org.mozilla.fenix",
        "org.mozilla.fennec_fdroid",
        "org.mozilla.focus",
        "org.torproject.torbrowser",
    ).map { Browser(it, listOf("mozac_browser_toolbar_url_view"), Browser.Family.FIREFOX, it in alwaysPrivate) }

    private val others = listOf(
        "com.sec.android.app.sbrowser" to listOf("location_bar_edit_text"),
        "com.opera.browser" to listOf("url_field", "address_field"),
        "com.opera.mini.native" to listOf("url_field"),
        "com.opera.gx" to listOf("addressbarEdit"),
        "com.duckduckgo.mobile.android" to listOf("omnibarTextInput", "omniboxTextInput"),
    ).map { (name, bars) -> Browser(name, bars, Browser.Family.OTHER) }

    private val byPackage = (chromium + firefox + others).associateBy(Browser::packageName)

    val packages: Set<String> = byPackage.keys

    fun find(packageName: String): Browser? = byPackage[packageName]

    fun isBrowser(packageName: String): Boolean = packageName in byPackage
}
