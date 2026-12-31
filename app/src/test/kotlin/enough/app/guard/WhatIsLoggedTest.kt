@file:Suppress("DEPRECATION")

package enough.app.guard

import android.content.pm.ApplicationInfo
import android.util.Log
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.LooperMode
import org.robolectric.shadows.ShadowLog

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE, shadows = [SearchableNode::class])
@LooperMode(LooperMode.Mode.PAUSED)
class WhatIsLoggedTest {

    /** Everything in the log after somebody asked for all of it. */
    private fun logAfterReading(isDeveloperBuild: Boolean, isPrivate: Boolean = false): String {
        val phone = phone(isDeveloperBuild)
        ShadowLog.setLoggable(TAG, Log.VERBOSE)
        phone.start(RuleSet(rules = listOf(Rule("r", "R", sites = setOf("other.example")))))
        val root = phone.node(CHROME)
        shadowOf(root).addChild(phone.node(CHROME, "$CHROME:id/url_bar").apply { text = "news.example" })
        if (isPrivate) shadowOf(root).addChild(phone.node(CHROME, "$CHROME:id/incognito_badge"))
        phone.show(phone.window(CHROME, root = root))
        phone.pass(500)
        return log()
    }

    private fun phone(isDeveloperBuild: Boolean): FakePhone {
        val app = RuntimeEnvironment.getApplication().applicationInfo
        val others = app.flags and ApplicationInfo.FLAG_DEBUGGABLE.inv()
        app.flags = if (isDeveloperBuild) others or ApplicationInfo.FLAG_DEBUGGABLE else others
        return FakePhone()
    }

    private fun log() = ShadowLog.getLogsForTag(TAG)
        .joinToString("\n") { "${it.msg} ${it.throwable?.let(Log::getStackTraceString).orEmpty()}" }

    @Test
    fun `a developer's build says what it sees when asked`() {
        val log = logAfterReading(isDeveloperBuild = true)
        assertTrue(log, CHROME in log && "news.example" in log)
    }

    @Test
    fun `the site of a private page is never said`() {
        val log = logAfterReading(isDeveloperBuild = true, isPrivate = true)
        assertTrue(log, "reads $CHROME" in log)
        assertFalse(log, "news.example" in log)
    }

    @Test
    fun `other builds name no app and no site, whoever asks`() {
        val log = logAfterReading(isDeveloperBuild = false)
        assertTrue(log, "rules read" in log)
        assertFalse(log, CHROME in log || "news.example" in log)
    }

    @Test
    fun `a failure is logged with its place, and only a developer sees what it says`() {
        val failure = IllegalStateException("secret.example", IllegalArgumentException("news.example"))
        phone(isDeveloperBuild = false)
        assertEquals(null, safely("test") { throw failure })
        val log = log()
        assertTrue(log, "test failed" in log && "IllegalStateException" in log && "IllegalArgumentException" in log)
        assertTrue(log, "WhatIsLoggedTest" in log)
        assertFalse(log, "secret.example" in log || "news.example" in log)

        phone(isDeveloperBuild = true)
        safely("test") { throw failure }
        assertTrue("secret.example" in log() && "news.example" in log())
    }

    private companion object {
        const val CHROME = "com.android.chrome"
    }
}
