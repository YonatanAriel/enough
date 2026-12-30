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
        assertEquals(listOf(HOME, HOME, HOME, BACK, COVER_WINDOW, COVER_WINDOW), stepsOf(ExitPlan.SMALL_APP, 6))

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
    fun `an app opened again right after it closed is closed at once`() {
        exiting.next("a", ExitPlan.APP, 0)
        exiting.keepOnly(emptySet())
        assertNull(exiting.millisToNext(10))
        assertEquals(HOME, exiting.next("a", ExitPlan.APP, 10))
    }
}
