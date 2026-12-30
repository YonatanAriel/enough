package enough.app.health

import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], manifest = Config.NONE)
class GuardLogTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val log = GuardLog(context)

    @Test
    fun `nothing is known before the first connection`() {
        log.goodbye(now = 5)
        assertNull(log.read())
    }

    @Test
    fun `another process reads what the guard wrote`() {
        log.connected(now = 5)
        log.goodbye(now = 9)
        assertEquals(GuardRecord(connectedAt = 5, goodbyeAt = 9), GuardLog(context).read())
    }

    @Test
    fun `connecting again forgets the goodbye`() {
        log.connected(now = 5)
        log.goodbye(now = 9)
        log.connected(now = 12)
        assertEquals(GuardRecord(connectedAt = 12), log.read())
    }
}
