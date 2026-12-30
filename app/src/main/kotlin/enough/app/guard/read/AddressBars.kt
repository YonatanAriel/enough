package enough.app.guard.read

import android.view.accessibility.AccessibilityNodeInfo

sealed interface AddressBar {
    data class Shows(val text: CharSequence?) : AddressBar
    data object Unreadable : AddressBar
}

/** Where each browser keeps its address. */
object AddressBars {
    private const val CHROMIUM = "url_bar"

    private val viewIds: Map<String, List<String>> = mapOf(
        "org.mozilla.firefox" to listOf("mozac_browser_toolbar_url_view"),
        "com.sec.android.app.sbrowser" to listOf("location_bar_edit_text"),
        "com.opera.browser" to listOf("url_field"),
        "com.opera.mini.native" to listOf("url_field"),
        "com.opera.gx" to listOf("addressbarEdit"),
        "com.duckduckgo.mobile.android" to listOf("omnibarTextInput"),
    )

    fun find(browser: String, root: AccessibilityNodeInfo?): AddressBar {
        val bar = (viewIds[browser] ?: listOf(CHROMIUM))
            .firstNotNullOfOrNull { root?.findAccessibilityNodeInfosByViewId("$browser:id/$it")?.firstOrNull() }
        return if (bar == null || bar.isFocused) AddressBar.Unreadable else AddressBar.Shows(bar.text)
    }
}
