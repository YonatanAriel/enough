package enough.core.screen

import enough.core.screen.ExitStep.BACK
import enough.core.screen.ExitStep.COVER_WINDOW
import enough.core.screen.ExitStep.HOME
import enough.core.screen.ExitStep.RESTART_APP
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExitingTest {
    private val exiting = Exiting()

    private fun stepsOf(plan: ExitPlan, count: Int) = List(count) { exiting.next("target", plan, it * 2_000L) }

    @Test
    fun `leaving a section stays inside the app as long as possible`() =
        assertEquals(listOf(BACK, BACK, RESTART_APP, HOME, HOME), stepsOf(ExitPlan.SECTION, 5))

    @Test
    fun `a small window that ignores Home ends up covered`() =
        assertEquals(listOf(HOME, HOME, HOME, BACK, COVER_WINDOW, null), stepsOf(ExitPlan.SMALL_APP, 6))

    @Test
    fun `a covered window needs no more looks`() {
        stepsOf(ExitPlan.FLOATING_VIDEO, 3)
        assertEquals(COVER_WINDOW, exiting.current("target"))
        assertNull(exiting.millisToNext(4_001))
    }

    @Test
    fun `each step gets time to work`() {
        assertEquals(HOME, exiting.next("a", ExitPlan.APP, 1_000))
        assertNull(exiting.next("a", ExitPlan.APP, 1_399))
        assertEquals(1L, exiting.millisToNext(1_399))
        assertEquals(HOME, exiting.next("a", ExitPlan.APP, 1_400))
    }

    @Test
    fun `closing one thing never delays another`() {
        assertEquals(BACK, exiting.next("reels", ExitPlan.SECTION, 0))
        assertEquals(HOME, exiting.next("app", ExitPlan.APP, 1))
    }

    @Test
    fun `an app opened again after it closed is closed at once`() {
        exiting.next("a", ExitPlan.SMALL_APP, 0)
        exiting.keepOnly(emptySet(), 400)
        assertNull(exiting.current("a"))
        assertEquals(HOME, exiting.next("a", ExitPlan.SMALL_APP, 410))
    }

    @Test
    fun `a page that comes back at once gets the next step, not the first one again`() {
        exiting.next("site", ExitPlan.SITE_SECTION, 0)
        exiting.keepOnly(emptySet(), 500)
        assertNull(exiting.next("site", ExitPlan.SITE_SECTION, 600))
        assertEquals(ExitStep.CLEAN_TAB, exiting.next("site", ExitPlan.SITE_SECTION, 1_200))
    }

    @Test
    fun `nothing is waited for once the last step had its time`() {
        exiting.next("a", ExitPlan.APP, 0)
        assertNull(exiting.millisToNext(400))
        exiting.startOver()
        assertNull(exiting.lastStepAt("a"))
    }
}
