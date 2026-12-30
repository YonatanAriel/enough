package enough.core.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BesideWatchTest {
    private val watch = BesideWatch()
    private fun settle(seen: VisibleApps, nowMillis: Long) = watch.settle(seen, setOf("home"), nowMillis)
    private val replacing = VisibleApps("new", beside = setOf("old"))

    @Test
    fun `an app that is being replaced doesn't count`() {
        assertEquals(VisibleApps("new"), settle(replacing, 0))
        assertTrue(watch.isUnsettled)
        assertEquals(VisibleApps("new"), settle(VisibleApps("new"), 300))
        assertFalse(watch.isUnsettled)
    }

    @Test
    fun `both halves of a split screen count after a moment`() {
        settle(replacing, 0)
        assertEquals(replacing, settle(replacing, 700))
    }

    @Test
    fun `an app opening over the home screen counts at once`() {
        val opening = VisibleApps("home", beside = setOf("app"))
        assertEquals(opening, settle(opening, 0))
    }

    @Test
    fun `leaving and coming back starts over`() {
        settle(replacing, 0)
        settle(VisibleApps("new"), 400)
        assertEquals(VisibleApps("new"), settle(replacing, 800))
    }
}
