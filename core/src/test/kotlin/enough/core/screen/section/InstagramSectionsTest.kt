package enough.core.screen.section

import enough.core.rules.Section
import enough.core.screen.Box
import enough.core.screen.FakeNode
import enough.core.screen.PHONE
import enough.core.screen.screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InstagramSectionsTest {
    private val sections = InstagramSections()
    private var now = 0L

    private fun view(name: String, box: Box = PHONE, visible: Boolean = true, focused: Boolean = false) =
        FakeNode(id = "com.instagram.android:id/$name", box = box, isVisible = visible, isFocused = focused)

    private fun look(vararg nodes: FakeNode, page: Int? = null, after: Long = 100): SectionSight {
        now += after
        return sections.look(SectionScreen(screen(*nodes), PHONE, page = page), now)
    }

    private val viewer = "clips_viewer_view_pager"
    private val chat = listOf("sender_username_or_fullname", "sender_timestamp", "reply_bar_edittext")
    private fun sentReel() = arrayOf(view(viewer), *chat.map(::view).toTypedArray())

    @Test
    fun `the Reels tab is recognised at the first look`() =
        assertEquals(Section.INSTAGRAM_REELS, look(view(viewer, Box(0, 0, 1000, 1860)), view("tab_bar")).section)

    @Test
    fun `hidden and tiny viewers don't count`() {
        assertEquals(SectionSight.NOTHING, look(view(viewer, visible = false), view("tab_bar")))
        assertEquals(SectionSight.NOTHING, look(view(viewer, Box(0, 0, 0, 0)), view("tab_bar")))
        assertEquals(SectionSight.NOTHING, look(view(viewer, Box(0, 300, 1000, 1600)), view("tab_bar")))
    }

    @Test
    fun `a viewer that lies mostly below the window doesn't count`() =
        assertEquals(SectionSight.NOTHING, look(view(viewer, Box(0, 1500, 1000, 3500)), view("tab_bar")))

    @Test
    fun `Reels inside the Home feed belong to the feed`() {
        val feed = FakeNode(
            id = "com.instagram.android:id/merged_feed_view_pager",
            inside = listOf(FakeNode(inside = listOf(view(viewer)))),
        )
        assertEquals(SectionSight.NOTHING, look(feed, view("tab_bar")))
    }

    @Test
    fun `a Reel without signs of a chat gets a second look first`() {
        assertEquals(SectionSight(null, 700), look(view(viewer)))
        assertEquals(SectionSight(null, 300), look(view(viewer), after = 400))
        assertEquals(Section.INSTAGRAM_REELS, look(view(viewer), after = 300).section)
    }

    @Test
    fun `a Reel sent in a chat stays open, with either set of names`() {
        assertEquals(SectionSight.NOTHING, look(*sentReel()))
        assertEquals(SectionSight.NOTHING, look(*sentReel(), after = 60_000))
        look()
        assertEquals(SectionSight.NOTHING, look(view(viewer), view("reply_bar_container_scroll_view")))
    }

    @Test
    fun `signs of the chat may appear late`() {
        look(view(viewer))
        assertEquals(SectionSight.NOTHING, look(*sentReel(), after = 500))
        assertEquals(SectionSight.NOTHING, look(*sentReel(), after = 5_000))
    }

    @Test
    fun `swiping on from a sent Reel is Reels`() {
        look(*sentReel(), page = 0)
        assertEquals(Section.INSTAGRAM_REELS, look(*sentReel(), page = 1).section)
        assertNull("swiping back is fine", look(*sentReel(), page = 0).section)
    }

    @Test
    fun `the first scroll after opening tells where the sent Reel is`() {
        look(*sentReel())
        assertNull(look(*sentReel(), page = 4).section)
        assertEquals(Section.INSTAGRAM_REELS, look(view(viewer), page = 5).section)
    }

    @Test
    fun `a page number from an earlier viewer is not a swipe`() {
        look(view(viewer), view("tab_bar"), page = 7)
        look(view("message_list"), page = 7)
        assertNull(look(*sentReel(), page = 7).section)
        assertNull(look(*sentReel(), page = 0).section)
        assertEquals(Section.INSTAGRAM_REELS, look(*sentReel(), page = 1).section)
    }

    @Test
    fun `suggestions below a sent Reel are Reels`() {
        look(*sentReel())
        look(*sentReel(), view("suggested_title"))
        assertEquals(Section.INSTAGRAM_REELS, look(*sentReel(), view("suggested_title"), after = 700).section)
    }

    @Test
    fun `holding to speed up hides only some signs and changes nothing`() {
        look(*sentReel())
        assertEquals(SectionSight.NOTHING, look(view(viewer), view("reply_bar_edittext"), after = 10_000))
    }

    @Test
    fun `some signs alone don't open the way to Reels`() {
        look(view(viewer), view("reply_bar_edittext"))
        assertEquals(Section.INSTAGRAM_REELS, look(view(viewer), view("reply_bar_edittext"), after = 700).section)
    }

    @Test
    fun `typing a comment keeps the earlier answer`() {
        val typing = view("layout_comment_thread_edittext_multiline", focused = true)
        look(*sentReel())
        assertEquals(SectionSight.NOTHING, look(view(viewer), typing, after = 60_000))
        assertEquals(SectionSight.NOTHING, look(*sentReel()))
    }

    @Test
    fun `closing a sent Reel is no reason to go back`() {
        look(*sentReel())
        assertNotNull(look(view(viewer)).lookAgainMillis)
        assertEquals(SectionSight.NOTHING, look(view("message_list"), after = 300))
    }

    @Test
    fun `one sent Reel doesn't excuse the next visit`() {
        look(*sentReel(), page = 0)
        look(view("message_list"))
        assertEquals(Section.INSTAGRAM_REELS, look(view(viewer), view("tab_bar"), page = 0).section)
    }

    @Test
    fun `stories are recognised by their viewer, not by the row on Home`() {
        assertEquals(Section.INSTAGRAM_STORIES, look(view("reel_viewer_root")).section)
        assertNull(look(view("reels_tray_container"), view("tab_bar")).section)
        assertNull(look(view("reel_viewer_root", visible = false)).section)
    }

    @Test
    fun `an unknown layout is no section`() = assertEquals(SectionSight.NOTHING, look(view("something_new")))
}
