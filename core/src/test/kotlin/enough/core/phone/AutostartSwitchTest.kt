package enough.core.phone

import org.junit.Assert.assertEquals
import org.junit.Test

class AutostartSwitchTest {

    @Test
    fun `one clear answer is enough`() {
        assertEquals(AutostartSwitch.ON, AutostartSwitch.from(listOf(0, null)))
        assertEquals(AutostartSwitch.OFF, AutostartSwitch.from(listOf(null, 1)))
    }

    @Test
    fun `answers that agree are believed`() {
        assertEquals(AutostartSwitch.ON, AutostartSwitch.from(listOf(0, 0)))
        assertEquals(AutostartSwitch.OFF, AutostartSwitch.from(listOf(1, 1)))
    }

    @Test
    fun `answers that disagree, are strange or are missing are never guessed`() {
        assertEquals(AutostartSwitch.UNKNOWN, AutostartSwitch.from(listOf(0, 1)))
        assertEquals(AutostartSwitch.UNKNOWN, AutostartSwitch.from(listOf(3)))
        assertEquals(AutostartSwitch.UNKNOWN, AutostartSwitch.from(listOf(0, 3)))
        assertEquals(AutostartSwitch.UNKNOWN, AutostartSwitch.from(listOf(null, null)))
    }
}
