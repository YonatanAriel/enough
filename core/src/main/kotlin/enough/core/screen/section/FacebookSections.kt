package enough.core.screen.section

import enough.core.rules.Section

/** Facebook removes view names, so Reels are recognised by their shape and stories by the name of the screen. */
class FacebookSections : SectionDetector {
    private var unsureSince: Long? = null

    override fun look(screen: SectionScreen, nowMillis: Long): SectionSight {
        if (screen.activity.orEmpty().contains(STORY_SCREEN)) return SectionSight(Section.FACEBOOK_STORIES)
        return when (FacebookReelsShape.match(screen)) {
            ShapeMatch.CLEAR -> SectionSight(Section.FACEBOOK_REELS)
            ShapeMatch.LIKELY -> confirm(nowMillis)
            ShapeMatch.NONE -> SectionSight.NOTHING
        }.also { if (it == SectionSight.NOTHING) unsureSince = null }
    }

    /** A tall post in the feed can look the same while it scrolls past. A Reel stays in place. */
    private fun confirm(nowMillis: Long): SectionSight {
        val since = unsureSince ?: nowMillis.also { unsureSince = it }
        val left = since + SECOND_LOOK_MILLIS - nowMillis
        return if (left > 0) SectionSight(null, left) else SectionSight(Section.FACEBOOK_REELS)
    }

    private companion object {
        const val STORY_SCREEN = "StoryViewerActivity"
        const val SECOND_LOOK_MILLIS = 700L
    }
}
