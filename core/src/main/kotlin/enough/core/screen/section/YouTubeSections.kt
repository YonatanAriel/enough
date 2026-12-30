package enough.core.screen.section

import enough.core.rules.Section
import enough.core.screen.visible

/** YouTube calls Shorts "reels" inside. */
class YouTubeSections : SectionDetector {

    override fun look(screen: SectionScreen, nowMillis: Long): SectionSight {
        val isOpen = PLAYERS.any { name ->
            val player = screen.root.visible("com.google.android.youtube:id/$name")
            player != null && player.box.within(screen.window).heightShare(screen.window) >= PLAYER_PERCENT
        }
        return if (isOpen) SectionSight(Section.YOUTUBE_SHORTS) else SectionSight.NOTHING
    }

    private companion object {
        /** A row of Shorts between other videos is much lower than this. */
        const val PLAYER_PERCENT = 60
        val PLAYERS = listOf("reel_recycler", "reel_player_page_container", "reel_player_underlay")
    }
}
