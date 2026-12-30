package enough.app.guard.read

import android.os.SystemClock
import android.view.accessibility.AccessibilityWindowInfo
import enough.core.screen.section.SectionScreen
import enough.core.screen.section.SectionSight
import enough.core.screen.section.SectionWatch
import enough.core.web.Browsers
import enough.core.web.BrowserReader
import enough.core.web.OpenPages

/** Reads one window from the inside. Used on one thread only, never the main one. */
class InsideReader {
    private val pages = OpenPages()
    private val sections = SectionWatch()

    data class Answer(val inside: Inside, val lookAgainMillis: Long? = null)

    /** Null when the window doesn't answer, which says nothing about what is in it. */
    fun read(app: String, window: AccessibilityWindowInfo, activity: String?, page: Int?): Answer? {
        val root = window.root?.let(::AndroidNode) ?: return null
        val browser = Browsers.find(app)
        if (browser != null) {
            val open = pages.see(app, BrowserReader.look(browser, root)) ?: return Answer(Inside())
            return Answer(Inside(open.address?.host, open.address?.section, open.isPrivate))
        }
        val screen = SectionScreen(root, window.box(), activity, page)
        val sight: SectionSight = sections.look(app, screen, SystemClock.uptimeMillis())
        return Answer(Inside(section = sight.section), sight.lookAgainMillis)
    }

    fun forgetPage(browser: String) = pages.forget(browser)
}
