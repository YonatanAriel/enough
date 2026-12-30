package enough.core.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class HiddenSwitchTest {

    @Test
    fun `one clear answer is enough`() {
        assertEquals(HiddenSwitch.ON, HiddenSwitch.from(listOf(0, null)))
        assertEquals(HiddenSwitch.OFF, HiddenSwitch.from(listOf(null, 1)))
    }

    @Test
    fun `answers that agree are believed`() {
        assertEquals(HiddenSwitch.ON, HiddenSwitch.from(listOf(0, 0)))
        assertEquals(HiddenSwitch.OFF, HiddenSwitch.from(listOf(1, 1)))
    }

    @Test
    fun `answers that disagree, are strange or are missing are never guessed`() {
        assertEquals(HiddenSwitch.UNKNOWN, HiddenSwitch.from(listOf(0, 1)))
        assertEquals(HiddenSwitch.UNKNOWN, HiddenSwitch.from(listOf(3)))
        assertEquals(HiddenSwitch.UNKNOWN, HiddenSwitch.from(listOf(0, 3)))
        assertEquals(HiddenSwitch.UNKNOWN, HiddenSwitch.from(listOf(null, null)))
    }
}
