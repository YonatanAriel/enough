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
    fun `an app stays open while people talk through it`() {
        assertTrue(apps.isProtected("com.whatsapp", duringCall = true))
        assertFalse(apps.isProtected("com.whatsapp", duringCall = false))
        assertFalse(apps.isProtected("com.instagram.android", duringCall = true))
    }
}
