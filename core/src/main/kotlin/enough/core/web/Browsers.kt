package enough.core.web

/** Browsers whose address bar can be read. */
object Browsers {
    val packages: Set<String> = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.vivaldi.browser",
        "com.kiwibrowser.browser",
        "org.mozilla.firefox",
        "com.sec.android.app.sbrowser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.opera.gx",
        "com.duckduckgo.mobile.android",
        "com.mi.globalbrowser",
        "com.android.browser",
    )

    fun isBrowser(packageName: String): Boolean = packageName in packages
}
