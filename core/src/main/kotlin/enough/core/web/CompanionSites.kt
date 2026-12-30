package enough.core.web

/** Websites that show the same thing as an app, so that blocking the app covers them too. */
object CompanionSites {
    private val byApp: Map<String, Set<String>> = mapOf(
        "com.instagram.android" to setOf("instagram.com"),
        "com.instagram.barcelona" to setOf("threads.net", "threads.com"),
        "com.facebook.katana" to setOf("facebook.com", "fb.com", "fb.watch"),
        "com.facebook.lite" to setOf("facebook.com", "fb.com", "fb.watch"),
        "org.telegram.messenger" to setOf("web.telegram.org", "t.me"),
        "org.telegram.messenger.web" to setOf("web.telegram.org", "t.me"),
        "org.thunderdog.challegram" to setOf("web.telegram.org", "t.me"),
        "com.google.android.youtube" to setOf("youtube.com", "youtu.be"),
        "com.zhiliaoapp.musically" to setOf("tiktok.com"),
        "com.twitter.android" to setOf("x.com", "twitter.com"),
        "com.reddit.frontpage" to setOf("reddit.com"),
        "com.snapchat.android" to setOf("snapchat.com"),
        "com.pinterest" to setOf("pinterest.com"),
        "com.linkedin.android" to setOf("linkedin.com"),
        "com.whatsapp" to setOf("web.whatsapp.com"),
        "com.netflix.mediaclient" to setOf("netflix.com"),
        "tv.twitch.android.app" to setOf("twitch.tv"),
        "com.discord" to setOf("discord.com"),
    )

    fun of(app: String): Set<String> = byApp[app].orEmpty()
}
