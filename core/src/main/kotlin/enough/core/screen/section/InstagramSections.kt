package enough.core.screen.section

import enough.core.rules.Section
import enough.core.screen.ScreenNode
import enough.core.screen.section.ReelsScreen.ChatSigns
import enough.core.screen.shows
import enough.core.screen.visible

/** Instagram keeps readable view names. Inside, it calls Reels "clips" and stories "reels". */
class InstagramSections : SectionDetector {
    private val reels = ReelsWatch(Section.INSTAGRAM_REELS)

    override fun look(screen: SectionScreen, nowMillis: Long): SectionSight {
        val sight = reels.look(describe(screen), nowMillis)
        val isStory = screen.root.shows(id("reel_viewer_root"))
        return if (isStory) SectionSight(Section.INSTAGRAM_STORIES) else sight
    }

    private fun describe(screen: SectionScreen): ReelsScreen {
        val root = screen.root
        val viewer = root.visible(id("clips_viewer_view_pager"))
        val height = viewer?.box?.within(screen.window)?.heightShare(screen.window) ?: 0
        if (viewer == null || height < VIEWER_PERCENT || viewer.isInsideHomeFeed()) {
            return ReelsScreen(isViewerOpen = false, page = screen.page)
        }
        return ReelsScreen(
            isViewerOpen = true,
            hasTabBar = root.shows(id("tab_bar")),
            chat = root.chatSigns(),
            isTypingComment = root.visible(id("layout_comment_thread_edittext_multiline"))?.isFocused == true,
            page = screen.page,
        )
    }

    /** Two sets of names are known. Suggestions below a Reel mean that it is no longer the one from the chat. */
    private fun ScreenNode.chatSigns(): ChatSigns {
        if (shows(id("suggested_title"))) return ChatSigns.NONE
        if (shows(id("reply_bar_container_scroll_view"))) return ChatSigns.ALL
        return when (CHAT_VIEWS.count { shows(id(it)) }) {
            CHAT_VIEWS.size -> ChatSigns.ALL
            0 -> ChatSigns.NONE
            else -> ChatSigns.SOME
        }
    }

    /** Some versions play Reels inside the Home feed. That is the feed, not Reels. */
    private fun ScreenNode.isInsideHomeFeed() =
        generateSequence(parent) { it.parent }.take(MAX_ANCESTORS).any { it.id == id("merged_feed_view_pager") }

    private companion object {
        /** The Reels tab fills about 93%, a video in the feed 65% at most. */
        const val VIEWER_PERCENT = 80
        const val MAX_ANCESTORS = 8
        val CHAT_VIEWS = listOf("sender_username_or_fullname", "sender_timestamp", "reply_bar_edittext")

        fun id(name: String) = "com.instagram.android:id/$name"
    }
}
