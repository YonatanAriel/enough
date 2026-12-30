package enough.app.widget

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdatePaceTest {
    private val pace = UpdatePace()
    private val content = WidgetContent(totalMinutes = 10, closest = null, isBlocking = true, validUntil = 0)

    @Test
    fun `the first content is shown at once`() {
        assertTrue(pace.allows(content, now = 5))
    }

    @Test
    fun `new numbers wait until a minute has passed`() {
        pace.allows(content, now = 0)
        assertFalse(pace.allows(content.copy(totalMinutes = 11), now = 59_999))
        assertTrue(pace.allows(content.copy(totalMinutes = 11), now = 60_000))
    }

    @Test
    fun `the same content is never drawn twice`() {
        pace.allows(content, now = 0)
        assertFalse(pace.allows(content, now = 600_000))
    }

    @Test
    fun `blocking that goes off is shown at once`() {
        pace.allows(content, now = 0)
        assertTrue(pace.allows(content.copy(isBlocking = false), now = 1))
    }

    @Test
    fun `after a reset even the same content is shown`() {
        pace.allows(content, now = 0)
        pace.reset()
        assertTrue(pace.allows(content, now = 1))
    }
}
