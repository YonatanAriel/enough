package enough.app.guard.read

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import enough.core.rules.Visit
import enough.core.web.Browsers

/** Looks inside the app in front for a website or a section. */
class InsideReader {
    private val sites = SiteReader()
    private val sections = SectionReader()

    fun remember(event: AccessibilityEvent) = sections.remember(event)

    fun visit(app: String, root: AccessibilityNodeInfo?, readSites: Boolean): Visit {
        if (Browsers.isBrowser(app)) {
            val address = sites.read(app, root) ?: return Visit(app)
            return Visit(app, address.host.takeIf { readSites }, address.section)
        }
        return Visit(app, section = sections.read(app, root))
    }
}
