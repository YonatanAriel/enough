package enough.core.screen.section

/** What of the Reels viewer is visible. A Reel that somebody sent carries signs of the chat it came from. */
data class ReelsScreen(
    val isViewerOpen: Boolean,
    val hasTabBar: Boolean = false,
    val chat: ChatSigns = ChatSigns.NONE,
    val isTypingComment: Boolean = false,
    val page: Int? = null,
) {
    enum class ChatSigns { ALL, SOME, NONE }
}
