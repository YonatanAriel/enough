package enough.core.screen.section

import enough.core.rules.Section
import enough.core.screen.Box
import enough.core.screen.FakeNode
import enough.core.screen.PHONE
import enough.core.screen.screen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FacebookSectionsTest {
    private val sections = FacebookSections()
    private val list = Box(0, 100, 1000, 2000)

    private fun look(at: Long, vararg nodes: FakeNode, activity: String? = null) =
        sections.look(SectionScreen(screen(*nodes), PHONE, activity), at)

    private fun pager(page: FakeNode, box: Box = list) = FakeNode(
        className = "androidx.recyclerview.widget.RecyclerView",
        box = box,
        isScrollable = true,
        inside = listOf(page),
    )

    private fun videoButton(longClickable: Boolean = true) = FakeNode(
        className = "android.widget.Button",
        box = list,
        isLongClickable = longClickable,
        inside = listOf(FakeNode(className = "android.view.SurfaceView", box = list)),
    )

    private fun framedPage(top: Int = 100) = FakeNode(
        className = "android.view.ViewGroup",
        box = Box(0, top, 1000, top + 1800),
        inside = listOf(FakeNode(inside = listOf(FakeNode(className = "android.widget.FrameLayout")))),
    )

    @Test
    fun `a full page video button is Reels at once`() =
        assertEquals(Section.FACEBOOK_REELS, look(0, pager(videoButton())).section)

    @Test
    fun `a framed page has to stay in place`() {
        assertEquals(SectionSight(null, 700), look(0, pager(framedPage())))
        assertEquals(Section.FACEBOOK_REELS, look(700, pager(framedPage())).section)
    }

    @Test
    fun `a tall post scrolling past is the feed`() {
        look(0, pager(framedPage()))
        assertEquals(SectionSight.NOTHING, look(400, pager(framedPage(top = 200))))
        assertEquals(SectionSight(null, 700), look(800, pager(framedPage())))
    }

    @Test
    fun `a video in a short list or an ordinary post is the feed`() {
        assertNull(look(0, pager(videoButton(longClickable = false))).section)
        assertNull(look(9_000, pager(videoButton(), box = Box(0, 0, 1000, 900))).section)
        assertNull(look(18_000, pager(FakeNode(box = Box(0, 100, 1000, 900)))).section)
    }

    @Test
    fun `stories are known by the name of their screen`() {
        val name = "com.facebook.stories.viewer.activity.StoryViewerActivity"
        assertEquals(Section.FACEBOOK_STORIES, look(0, activity = name).section)
        assertNull(look(1, activity = "com.facebook.katana.LoginActivity").section)
    }

    @Test
    fun `a web page inside the app isn't searched`() {
        val page = FakeNode(className = "android.webkit.WebView", inside = listOf(pager(videoButton())))
        assertNull(look(0, page).section)
    }
}
