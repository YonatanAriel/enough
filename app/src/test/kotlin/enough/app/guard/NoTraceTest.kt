@file:Suppress("DEPRECATION")

package enough.app.guard

import enough.app.data.AppSettings
import enough.app.data.Stores
import enough.app.data.UsageDatabase
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.usage.UsageRecord
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

/** Which names are left in the history after Shorts were closed on their website. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE, shadows = [SearchableNode::class])
@LooperMode(LooperMode.Mode.PAUSED)
class NoTraceTest {
    private val phone = FakePhone()

    private fun historyAfterShortsIn(browser: String, bar: String, vararg badges: String): UsageRecord {
        phone.start(RuleSet(sections = setOf(Section.YOUTUBE_SHORTS)))
        val root = phone.node(browser)
        val address = phone.node(browser, "$browser:id/$bar").apply { text = "youtube.com/shorts/abc" }
        shadowOf(root).addChild(address)
        badges.forEach { shadowOf(root).addChild(phone.node(browser, "$browser:id/$it")) }
        phone.show(phone.window(browser, root = root))
        phone.pass(2_000)
        assertTrue("Shorts are closed everywhere", phone.pressed.isNotEmpty())
        phone.show(phone.window(HOME_SCREEN))
        phone.guard.stop()
        phone.pass(100)
        return UsageDatabase(phone.service).record(0..Long.MAX_VALUE)
    }

    private fun UsageRecord.names() = usage.map { it.key }.toSet() + blocks.map { it.key } - "app:$HOME_SCREEN"

    @Test
    fun `an ordinary tab is kept as its website, never as a section`() {
        val history = historyAfterShortsIn(CHROME, "url_bar")
        assertEquals(setOf("app:$CHROME", "site:youtube.com"), history.names())
        assertEquals("site:youtube.com" to "SECTION", history.blocks.single().run { key to reason })
    }

    @Test
    fun `a private tab leaves only the browser`() =
        assertEquals(setOf("app:$CHROME"), historyAfterShortsIn(CHROME, "url_bar", "incognito_badge").names())

    @Test
    fun `nothing about websites is kept when the owner doesn't want it`() {
        Stores(phone.service).settings = AppSettings(recordSites = false)
        assertEquals(setOf("app:$CHROME"), historyAfterShortsIn(CHROME, "url_bar").names())
    }

    @Test
    fun `a browser made for private browsing leaves only itself`() {
        val focus = "org.mozilla.focus"
        assertEquals(setOf("app:$focus"), historyAfterShortsIn(focus, "mozac_browser_toolbar_url_view").names())
    }

    private companion object {
        const val CHROME = "com.android.chrome"
    }
}
