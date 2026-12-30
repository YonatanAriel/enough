package enough.core.phone

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneSystemTest {

    @Test
    fun `reads the HyperOS version from its name`() {
        assertEquals(PhoneSystem.HYPEROS_1, xiaomi("OS1.0"))
        assertEquals(PhoneSystem.HYPEROS_2, xiaomi("OS2.0"))
        assertEquals(PhoneSystem.HYPEROS_3, xiaomi("OS3.0"))
    }

    @Test
    fun `reads the HyperOS version from the build when the name is hidden`() {
        assertEquals(PhoneSystem.HYPEROS_3, xiaomi(null, "OS3.0.305.0.WNOMIXM"))
    }

    @Test
    fun `a version nobody described yet is newer, not version 1`() {
        assertEquals(PhoneSystem.HYPEROS_NEWER, xiaomi("OS4.0"))
        assertEquals(PhoneSystem.HYPEROS_NEWER, xiaomi("OS10.0"))
    }

    @Test
    fun `an older Xiaomi phone runs MIUI`() {
        assertEquals(PhoneSystem.MIUI, PhoneSystem.of("Xiaomi", listOf("", "V14.0.5.0"), "V140"))
    }

    @Test
    fun `HyperOS wins over the MIUI name it still carries`() {
        assertEquals(PhoneSystem.HYPEROS_1, PhoneSystem.of("Xiaomi", listOf("OS1.0"), "V816"))
    }

    @Test
    fun `sub-brands count as Xiaomi`() {
        assertEquals(PhoneSystem.HYPEROS_2, PhoneSystem.of("POCO", listOf("OS2.0"), null))
        assertEquals(PhoneSystem.HYPEROS_2, PhoneSystem.of("Redmi", listOf("OS2.0"), null))
    }

    @Test
    fun `a Xiaomi phone that says nothing about itself is treated as plain Android`() {
        assertEquals(PhoneSystem.GENERAL, xiaomi(null))
    }

    @Test
    fun `other makers`() {
        assertEquals(PhoneSystem.ONE_UI, PhoneSystem.of("samsung", emptyList(), null))
        assertEquals(PhoneSystem.GENERAL, PhoneSystem.of("Google", emptyList(), null))
        assertEquals(PhoneSystem.GENERAL, PhoneSystem.of("OnePlus", listOf("OS2.0"), null))
    }

    @Test
    fun `only Xiaomi's systems are Xiaomi`() {
        assertTrue(PhoneSystem.HYPEROS_1.isXiaomi)
        assertTrue(PhoneSystem.HYPEROS_NEWER.isXiaomi)
        assertTrue(PhoneSystem.MIUI.isXiaomi)
        assertFalse(PhoneSystem.ONE_UI.isXiaomi)
        assertFalse(PhoneSystem.GENERAL.isXiaomi)
    }

    private fun xiaomi(vararg versions: String?) = PhoneSystem.of("Xiaomi", versions.asList(), null)
}
