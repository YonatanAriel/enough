@file:Suppress("DEPRECATION")

package enough.app.guard

import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_BACK
import android.accessibilityservice.AccessibilityService.GLOBAL_ACTION_HOME
import android.graphics.Rect
import android.media.AudioAttributes
import android.media.AudioManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import enough.app.data.UsageDatabase
import enough.app.widget.HomeWidget
import enough.app.widget.WidgetLimit
import enough.app.widget.WidgetMemory
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.usage.Bucket
import enough.core.usage.UsageTally.Slot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33, 36], manifest = Config.NONE, shadows = [SearchableNode::class])
@LooperMode(LooperMode.Mode.PAUSED)
class GuardTest {
    private val phone = FakePhone()

    private fun rule(vararg apps: String, sites: Set<String> = emptySet(), minutes: Int = 0) =
        Rule("r", "Evening", apps = apps.toSet(), sites = sites, limit = DailyLimit(minutes))

    private fun start(rules: RuleSet) = phone.start(rules)

    @Test
    fun `a blocked app is covered and left at once`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        phone.show(phone.window("test.game"))
        assertEquals(listOf(GLOBAL_ACTION_HOME), phone.pressed)
        assertEquals(listOf("EnoughCover"), phone.overlays())
    }

    @Test
    fun `other apps are left alone`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        phone.show(phone.window("test.notes"))
        phone.pass(2_000)
        assertTrue(phone.pressed.isEmpty() && phone.overlays().isEmpty())
    }

    @Test
    fun `settings stay open even with a rule for them`() {
        start(RuleSet(rules = listOf(rule("com.android.settings"))))
        phone.show(phone.window("com.android.settings"))
        assertTrue(phone.pressed.isEmpty())
    }

    @Test
    fun `an app that comes back is sent home again`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        phone.show(phone.window("test.game"))
        phone.show(phone.window("test.notes"))
        assertTrue("the cover makes room for another app", phone.overlays().isEmpty())
        phone.pass(500)
        phone.show(phone.window("test.game"))
        assertEquals(listOf(GLOBAL_ACTION_HOME, GLOBAL_ACTION_HOME), phone.pressed)
    }

    @Test
    fun `two hundred quick openings are all closed`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        repeat(200) {
            phone.show(phone.window("test.game"), phone.window(HOME_SCREEN, focused = false))
            phone.show(phone.window(HOME_SCREEN))
            phone.pass(400, patience = 1)
        }
        assertEquals(200, phone.pressed.size)
        assertTrue(phone.pressed.all { it == GLOBAL_ACTION_HOME })
    }

    @Test
    fun `a blocked app beside another one is closed, but not one that is just leaving`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        val both = arrayOf(phone.window("test.notes"), phone.window("test.game", focused = false))
        phone.show(*both)
        assertTrue(phone.pressed.isEmpty())
        phone.pass(1_000)
        assertTrue(GLOBAL_ACTION_HOME in phone.pressed)
    }

    @Test
    fun `a small window that ignores Home is covered alone`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        val small = phone.window("test.game", bounds = Rect(20, 60, 260, 380))
        phone.show(small, phone.window("test.notes", focused = false))
        phone.pass(3_000)
        assertEquals(listOf("EnoughWindowCover"), phone.overlays())
        val steps = phone.pressed.size
        phone.pass(10_000)
        assertEquals("nothing is pressed any more", steps, phone.pressed.size)
    }

    @Test
    fun `an app that people talk through stays open during a call`() {
        phone.service.getSystemService(AudioManager::class.java).mode = AudioManager.MODE_IN_COMMUNICATION
        start(RuleSet(rules = listOf(rule("com.whatsapp", "test.game"))))
        phone.show(phone.window("com.whatsapp"))
        assertTrue(phone.pressed.isEmpty())
        phone.show(phone.window("test.game"))
        assertEquals(listOf(GLOBAL_ACTION_HOME), phone.pressed)
        assertTrue("EnoughCover" !in phone.overlays())
    }

    @Test
    fun `a limit that runs out during use closes the app without any event`() {
        start(RuleSet(rules = listOf(rule("test.game", minutes = 1))))
        phone.show(phone.window("test.game"))
        phone.pass(58_000, patience = 1)
        assertTrue(phone.pressed.isEmpty())
        phone.pass(5_000)
        assertTrue(GLOBAL_ACTION_HOME in phone.pressed)
    }

    @Test
    fun `Reels are left with Back, and the app stays open`() {
        start(RuleSet(sections = setOf(Section.INSTAGRAM_REELS)))
        val app = "com.instagram.android"
        val root = phone.node(app)
        shadowOf(root).addChild(phone.node(app, "$app:id/clips_viewer_view_pager"))
        shadowOf(root).addChild(phone.node(app, "$app:id/tab_bar"))
        phone.show(phone.window(app, root = root))
        phone.pass(100)
        assertEquals(listOf(GLOBAL_ACTION_BACK), phone.pressed)
        assertEquals(listOf("EnoughPill"), phone.overlays())
        phone.show(phone.window(app))
        phone.pass(3_000)
        assertEquals(listOf(GLOBAL_ACTION_BACK), phone.pressed)
        val block = UsageDatabase(phone.service).record(0..Long.MAX_VALUE).blocks.single()
        assertEquals("section:INSTAGRAM_REELS" to "SECTION", block.key to block.reason)
    }

    @Test
    fun `the widget is told about the time and the closest limit`() {
        HomeWidget.blockingStopped(phone.service)
        val minute = mapOf(Slot(Bucket.at(System.currentTimeMillis()), "app:test.game") to 60_000L)
        UsageDatabase(phone.service).save(minute)
        start(RuleSet(rules = listOf(rule("test.game", minutes = 30))))
        phone.show(phone.window("test.notes"))
        phone.pass(200)
        val memory = WidgetMemory(phone.service)
        val shown = checkNotNull(phone.soon { memory.read()?.takeIf { it.isBlocking } })
        assertEquals(1, shown.totalMinutes)
        assertEquals(WidgetLimit("Evening", minutesLeft = 29, minutesPerDay = 30), shown.closest)
    }

    @Test
    fun `a blocked website opens a clean page and leaves the browser open`() {
        start(RuleSet(rules = listOf(rule(sites = setOf("news.example")))))
        phone.show(chromeAt("news.example/today"))
        phone.pass(100)
        val opened = shadowOf(phone.service).nextStartedActivity
        assertEquals("com.android.chrome", opened.`package`)
        assertTrue(phone.pressed.isEmpty())
        assertEquals(listOf("EnoughCover"), phone.overlays())
    }

    @Test
    fun `a blocked website that a dialog was hiding is closed when the dialog goes`() {
        start(RuleSet(rules = listOf(rule(sites = setOf("news.example")))))
        phone.show(phone.window("com.android.chrome"))
        phone.pass(2_000)
        assertTrue(phone.overlays().isEmpty())
        phone.show(chromeAt("news.example"))
        phone.pass(500)
        assertEquals(listOf("EnoughCover"), phone.overlays())
    }

    private fun chromeAt(address: String): AccessibilityWindowInfo {
        val chrome = "com.android.chrome"
        val root = phone.node(chrome)
        shadowOf(root).addChild(phone.node(chrome, "$chrome:id/url_bar").apply { text = address })
        return phone.window(chrome, root = root)
    }

    @Test
    fun `a floating video is dismissed, and covered when that fails`() {
        start(RuleSet(rules = listOf(rule("test.video"))))
        val root = phone.node("test.video")
        val corner = Rect(10, 10, 150, 90)
        val video = phone.window("test.video", focused = false, floating = true, bounds = corner, root = root)
        phone.show(video, phone.window("test.notes"))
        assertTrue(AccessibilityNodeInfo.ACTION_DISMISS in shadowOf(root).performedActions)
        phone.pass(2_500)
        assertTrue("EnoughWindowCover" in phone.overlays())
        val tries = shadowOf(root).performedActions.count { it == AccessibilityNodeInfo.ACTION_DISMISS }
        assertEquals("once more under the cover", 3, tries)
        assertTrue(phone.pressed.isEmpty())
        phone.show(phone.window("test.notes"))
        assertTrue("EnoughWindowCover" !in phone.overlays())
    }

    @Test
    fun `an app that rings with nothing but a sound stays open, and an alarm changes nothing`() {
        start(RuleSet(rules = listOf(rule("com.whatsapp"))))
        phone.sound(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
        phone.show(phone.window("com.whatsapp"))
        phone.pass(1_000)
        assertTrue(phone.pressed.isEmpty() && phone.overlays().isEmpty())
        phone.sound(AudioAttributes.USAGE_ALARM)
        phone.pass(100)
        assertEquals(listOf(GLOBAL_ACTION_HOME), phone.pressed)
    }

    @Test
    fun `a ringing phone removes the cover`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        phone.show(phone.window("test.game"))
        phone.service.getSystemService(AudioManager::class.java).mode = AudioManager.MODE_RINGTONE
        phone.pass(500)
        assertTrue("EnoughCover" !in phone.overlays())
    }

    @Test
    fun `nothing happens after it was switched off`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        phone.guard.stop()
        phone.show(phone.window("test.game"))
        phone.pass(1_000)
        assertTrue(phone.pressed.isEmpty() && phone.overlays().isEmpty())
    }

    @Test
    fun `failures inside Android don't end the guard`() {
        start(RuleSet(rules = listOf(rule("test.game"))))
        phone.pass(100)
        shadowOf(phone.service).setWindows(null)
        phone.guard.onEvent(AccessibilityEvent.obtain(1 shl 22))
        phone.show(phone.window("test.game"))
        assertEquals(listOf(GLOBAL_ACTION_HOME), phone.pressed)
    }
}
