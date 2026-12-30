package enough.app.guard

import android.view.accessibility.AccessibilityEvent
import enough.app.guard.FakeApp.Answers
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** What isn't allowed is left within seconds, whatever else the app reports meanwhile, and with few steps. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE, shadows = [SearchableNode::class])
@LooperMode(LooperMode.Mode.PAUSED)
class LeavingTest {
    private lateinit var phone: FakePhone

    private fun start(rules: RuleSet) {
        phone = FakePhone()
        phone.start(rules)
    }

    private fun browser(seed: Int, answers: Answers): FakeApp {
        start(RuleSet(rules = listOf(Rule("r", "News", sites = setOf("news.example"), limit = DailyLimit(0)))))
        return FakeApp(phone, "com.android.chrome", BLOCKED, seed, answers)
    }

    private fun instagram(seed: Int, first: Parts, answers: Answers): FakeApp {
        start(RuleSet(sections = setOf(Section.INSTAGRAM_REELS)))
        return FakeApp(phone, "com.instagram.android", first, seed, answers)
    }

    private fun forManyTimings(check: (seed: Int) -> Unit) = repeat(TIMINGS) { seed ->
        check(seed)
        phone.guard.stop()
    }

    @Test
    fun `a blocked site makes room for one clean tab, and the browser stays open`() = forManyTimings { seed ->
        val browser = browser(seed, Answers(link = { CLEAN }))
        browser.live(6_000)
        assertTrue("$seed", browser.shows("url_bar", "google.com"))
        assertEquals("$seed", 1 to 0, browser.links to browser.backs + browser.homes)
    }

    @Test
    fun `where the phone ignores the clean tab, Back leaves the site and the browser stays open`() =
        forManyTimings { seed ->
            val browser = browser(seed, Answers(back = { mapOf("url_bar" to "other.example") }))
            browser.live(SECONDS)
            assertTrue("$seed", browser.shows("url_bar", "other.example"))
            browser.live(5_000)
            assertEquals("$seed", listOf(1, 1, 0), listOf(browser.links, browser.backs, browser.homes))
        }

    @Test
    fun `an address that is hidden doesn't hide a page that never left`() = forManyTimings { seed ->
        val browser = browser(seed, Answers(back = { mapOf("url_bar" to "other.example") }))
        browser.change(mapOf("toolbar" to null))
        browser.live(SECONDS)
        assertTrue("$seed", browser.shows("url_bar", "other.example"))
    }

    @Test
    fun `a site that nothing moves ends on the home screen`() = forManyTimings { seed ->
        val browser = browser(seed, Answers())
        browser.live(SECONDS)
        assertTrue("$seed", browser.isHome)
        browser.live(5_000)
        assertEquals("$seed", listOf(1, 2, 1), listOf(browser.links, browser.backs, browser.homes))
    }

    @Test
    fun `Reels that open again after the first Back are left with the second`() = forManyTimings { seed ->
        var left = 2
        val app = instagram(seed, REELS, Answers(back = { if (--left == 0) FEED else null }))
        app.live(SECONDS)
        assertTrue("$seed", app.shows("tab_bar") && !app.shows("clips_viewer_view_pager"))
        app.live(5_000)
        assertEquals("$seed", listOf(0, 2, 0), listOf(app.links, app.backs, app.homes))
    }

    @Test
    fun `Reels that nothing moves end on the home screen, without endless Back`() = forManyTimings { seed ->
        val app = instagram(seed, REELS, Answers())
        app.live(SECONDS)
        assertTrue("$seed", app.isHome)
        assertEquals("$seed", 2 to 1, app.backs to app.homes)
    }

    @Test
    fun `a Reel from a chat plays on, and swiping on leads back to the chat`() = forManyTimings { seed ->
        val app = instagram(seed, SENT_REEL, Answers(back = { CHAT }))
        app.live(4_000)
        assertEquals("$seed", emptyList<Int>(), phone.pressed)
        app.change(mapOf("clips_viewer_view_pager" to null, "suggested_title" to null))
        app.live(SECONDS)
        assertTrue("$seed", app.shows("message_list"))
        assertEquals("$seed", listOf(0, 1, 0), listOf(app.links, app.backs, app.homes))
    }

    @Test
    fun `one event at any moment after a step doesn't stop the next ones`() {
        for (delay in 50L..1_550L step 300L) {
            val browser = browser(seed = 0, Answers())
            phone.pass(delay)
            phone.event(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED, "com.android.chrome")
            phone.pass(SECONDS)
            assertFalse("$delay", phone.pressed.isEmpty())
            assertEquals("$delay", 2, browser.backs)
            phone.guard.stop()
        }
    }

    private companion object {
        const val TIMINGS = 10

        /** "A few seconds" for something that resists every step. */
        const val SECONDS = 6_000L
        val BLOCKED = mapOf("url_bar" to "news.example/today")
        val CLEAN = mapOf("url_bar" to "google.com")
        val REELS = mapOf("clips_viewer_view_pager" to null, "tab_bar" to null)
        val FEED = mapOf("tab_bar" to null)
        val CHAT = mapOf("message_list" to null)
        val SENT_REEL = mapOf(
            "clips_viewer_view_pager" to null,
            "sender_username_or_fullname" to null,
            "sender_timestamp" to null,
            "reply_bar_edittext" to null,
        )
    }
}
