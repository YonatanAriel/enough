package enough.core.rules

/** A part of an app that can be switched off while the rest of the app keeps working. */
enum class Section(val app: String, val site: String, val paths: List<String>) {
    INSTAGRAM_REELS("com.instagram.android", "instagram.com", listOf("reels")),
    INSTAGRAM_STORIES("com.instagram.android", "instagram.com", listOf("stories")),
    FACEBOOK_REELS("com.facebook.katana", "facebook.com", listOf("reel", "reels")),
    FACEBOOK_STORIES("com.facebook.katana", "facebook.com", listOf("stories")),
    YOUTUBE_SHORTS("com.google.android.youtube", "youtube.com", listOf("shorts")),
}
