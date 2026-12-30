package enough.core.screen.section

import enough.core.rules.Section
import enough.core.screen.section.ReelsScreen.ChatSigns

/**
 * Tells browsing Reels from watching the one Reel that somebody sent. The sent one is fine; swiping on from it is
 * browsing. The signs of the chat can vanish for a moment, so losing them needs a second look.
 */
class ReelsWatch(private val section: Section) {
    private var isWatchingSentReel = false
    private var sentPage: Int? = null
    private var pageBefore: Int? = null
    private var doubtSince: Long? = null
    private var last = SectionSight.NOTHING

    fun look(screen: ReelsScreen, nowMillis: Long): SectionSight {
        if (!screen.isViewerOpen) return SectionSight.NOTHING.also { forget(screen.page) }
        // The keyboard hides the chat for a moment, and nobody should lose a comment half written.
        if (screen.isTypingComment) return last
        return decide(screen, nowMillis).also { last = it }
    }

    private fun decide(screen: ReelsScreen, nowMillis: Long): SectionSight {
        if (isWatchingSentReel) sentPage = sentPage ?: screen.freshPage()
        val hasSwipedOn = screen.page != null && sentPage != null && screen.page != sentPage
        return when {
            hasSwipedOn || screen.hasTabBar -> browsing()
            screen.chat == ChatSigns.ALL -> sentReel(screen)
            screen.chat == ChatSigns.SOME && isWatchingSentReel -> SectionSight.NOTHING.also { doubtSince = null }
            else -> doubt(nowMillis)
        }
    }

    private fun sentReel(screen: ReelsScreen): SectionSight {
        isWatchingSentReel = true
        sentPage = sentPage ?: screen.freshPage()
        doubtSince = null
        return SectionSight.NOTHING
    }

    private fun doubt(nowMillis: Long): SectionSight {
        val since = doubtSince ?: nowMillis.also { doubtSince = it }
        val left = since + SECOND_LOOK_MILLIS - nowMillis
        return if (left > 0 && last.section == null) SectionSight(null, left) else browsing()
    }

    /** A page number left over from an earlier viewer says nothing about this one. */
    private fun ReelsScreen.freshPage() = page.takeIf { it != pageBefore }

    private fun browsing() = SectionSight(section)

    private fun forget(page: Int?) {
        pageBefore = page
        isWatchingSentReel = false
        sentPage = null
        doubtSince = null
        last = SectionSight.NOTHING
    }

    private companion object {
        /** The chat's own views leave first when a sent Reel closes. */
        const val SECOND_LOOK_MILLIS = 700L
    }
}
