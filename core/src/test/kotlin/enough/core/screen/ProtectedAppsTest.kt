package enough.core.screen

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectedAppsTest {
    private val apps = ProtectedApps(found = setOf("com.example.home"))

    @Test
    fun `settings, calls and what the phone reports are never closed`() {
        listOf("com.android.settings", "com.google.android.dialer", "com.example.home")
            .forEach { assertTrue(it in apps) }
        assertFalse("com.whatsapp" in apps)
    }

    @Test
    fun `a known name that another app borrowed protects it only when the phone reports it too`() {
        val dialer = "com.android.dialer"
        assertFalse(dialer in ProtectedApps(found = emptySet(), borrowed = setOf(dialer)))
        assertTrue(dialer in ProtectedApps(found = setOf(dialer), borrowed = setOf(dialer)))
        assertTrue("com.android.phone" in ProtectedApps(found = emptySet(), borrowed = setOf(dialer)))
    }

    @Test
    fun `an app stays open while people talk through it`() {
        assertTrue(apps.isProtected("com.whatsapp", duringCall = true))
        assertFalse(apps.isProtected("com.whatsapp", duringCall = false))
        assertFalse(apps.isProtected("com.instagram.android", duringCall = true))
    }
}
