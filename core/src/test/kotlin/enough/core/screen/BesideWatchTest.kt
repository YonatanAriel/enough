package enough.core.screen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BesideWatchTest {
    private val watch = BesideWatch(homeScreens = setOf("home"))
    private val replacing = VisibleApps("new", beside = setOf("old"))

    @Test
    fun `an app that is being replaced doesn't count`() {
        assertEquals(VisibleApps("new"), watch.settle(replacing, 0))
        assertTrue(watch.isUnsettled)
        assertEquals(VisibleApps("new"), watch.settle(VisibleApps("new"), 300))
        assertFalse(watch.isUnsettled)
    }

    @Test
    fun `both halves of a split screen count after a moment`() {
        watch.settle(replacing, 0)
        assertEquals(replacing, watch.settle(replacing, 700))
    }

    @Test
    fun `an app opening over the home screen counts at once`() {
        val opening = VisibleApps("home", beside = setOf("app"))
        assertEquals(opening, watch.settle(opening, 0))
    }

    @Test
    fun `leaving and coming back starts over`() {
        watch.settle(replacing, 0)
        watch.settle(VisibleApps("new"), 400)
        assertEquals(VisibleApps("new"), watch.settle(replacing, 800))
    }
}
