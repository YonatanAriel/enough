package enough.app.health

import org.junit.Assert.assertEquals
import org.junit.Test

class GuardRecordTest {

    @Test
    fun `no goodbye while the guard is connected`() {
        assertEquals(Goodbye.NONE, GuardRecord(connectedAt = 1_000).goodbye(phoneMayInterfere = true))
    }

    @Test
    fun `a goodbye within five seconds is suspicious only where the phone is known to do that`() {
        val record = GuardRecord(connectedAt = 1_000, goodbyeAt = 3_000)
        assertEquals(Goodbye.AT_ONCE, record.goodbye(phoneMayInterfere = true))
        assertEquals(Goodbye.SAID, record.goodbye(phoneMayInterfere = false))
    }

    @Test
    fun `a later goodbye is the owner's`() {
        assertEquals(Goodbye.SAID, GuardRecord(1_000, 7_000).goodbye(phoneMayInterfere = true))
    }

    @Test
    fun `a clock that was set back doesn't make a goodbye suspicious`() {
        assertEquals(Goodbye.SAID, GuardRecord(9_000, 7_000).goodbye(phoneMayInterfere = true))
    }
}
