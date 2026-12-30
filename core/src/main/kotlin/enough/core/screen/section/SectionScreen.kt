package enough.core.screen.section

import enough.core.screen.Box
import enough.core.screen.ScreenNode

/**
 * The app window a detector looks at. [activity] is the name of the screen the app opened last, and [page] the page
 * that a vertical pager last moved to; both are null when Android didn't say.
 */
class SectionScreen(val root: ScreenNode, val window: Box, val activity: String? = null, val page: Int? = null)

/** Recognises the sections of one app. An unknown layout is no section, so the app always stays usable. */
interface SectionDetector {
    fun look(screen: SectionScreen, nowMillis: Long): SectionSight
}
