package enough.app.guard.read

import android.view.accessibility.AccessibilityNodeInfo
import enough.core.web.WebAddress

/** Reads the address bar. While it is hidden or being edited, the last page still counts. */
class SiteReader {
    private val lastByBrowser = HashMap<String, WebAddress?>()

    fun read(browser: String, root: AccessibilityNodeInfo?): WebAddress? {
        when (val bar = AddressBars.find(browser, root)) {
            AddressBar.Unreadable -> Unit
            is AddressBar.Shows -> lastByBrowser[browser] = WebAddress.parse(bar.text)
        }
        return lastByBrowser[browser]
    }
}
