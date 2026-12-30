package enough.core.screen.section

import enough.core.rules.Section
import enough.core.screen.Box
import enough.core.screen.FakeNode
import enough.core.screen.PHONE
import enough.core.screen.screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class YouTubeSectionsTest {
    private fun look(name: String, box: Box = PHONE) = SectionWatch().look(
        "com.google.android.youtube",
        SectionScreen(screen(FakeNode(id = "com.google.android.youtube:id/$name", box = box)), PHONE),
        nowMillis = 0,
    ).section

    @Test
    fun `any of the known players is Shorts`() =
        listOf("reel_recycler", "reel_player_page_container", "reel_player_underlay")
            .forEach { assertEquals(Section.YOUTUBE_SHORTS, look(it)) }

    @Test
    fun `videos and rows of Shorts are not`() {
        assertNull(look("watch_player"))
        assertNull(look("reel_recycler", Box(0, 500, 1000, 1100)))
    }

    @Test
    fun `an app without sections has none`() =
        assertNull(SectionWatch().look("com.example", SectionScreen(screen(), PHONE), 0).section)
}
