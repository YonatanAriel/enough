package enough.app.health

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class DiagnosisTest {
    private val working = GuardSigns(
        isSwitchedOn = true,
        answers = true,
        wasEverConnected = true,
        isPaused = false,
        goodbye = Goodbye.NONE,
    )

    @Test
    fun `a guard that answers is running`() {
        assertEquals(Diagnosis(GuardHealth.RUNNING), working.diagnose())
    }

    @Test
    fun `paused in the app is not a stop, whether the guard answers or not`() {
        assertEquals(Diagnosis(GuardHealth.PAUSED), working.copy(isPaused = true).diagnose())
        assertEquals(Diagnosis(GuardHealth.PAUSED), working.copy(isPaused = true, answers = false).diagnose())
    }

    @Test
    fun `never switched on is not set up`() {
        val fresh = working.copy(isSwitchedOn = false, answers = false, wasEverConnected = false)
        assertEquals(Diagnosis(GuardHealth.NOT_SET_UP), fresh.diagnose())
        assertEquals(Diagnosis(GuardHealth.NOT_SET_UP), fresh.copy(isPaused = true).diagnose())
    }

    @Test
    fun `switched off with a goodbye is the owner's choice, even while paused`() {
        val off = working.copy(isSwitchedOn = false, answers = false, goodbye = Goodbye.SAID)
        assertEquals(Diagnosis(GuardHealth.OFF_BY_OWNER), off.diagnose())
        assertEquals(Diagnosis(GuardHealth.OFF_BY_OWNER), off.copy(isPaused = true).diagnose())
    }

    @Test
    fun `on but silent has stopped, as after a crash, an update or a restart that didn't bring it back`() {
        val expected = Diagnosis(GuardHealth.STOPPED, StopCause.ON_BUT_SILENT)
        assertEquals(expected, working.copy(answers = false).diagnose())
    }

    @Test
    fun `switched on but crashed before it ever connected has stopped`() {
        val expected = Diagnosis(GuardHealth.STOPPED, StopCause.ON_BUT_SILENT)
        assertEquals(expected, working.copy(answers = false, wasEverConnected = false).diagnose())
    }

    @Test
    fun `switched on again after a goodbye but silent has stopped`() {
        val expected = Diagnosis(GuardHealth.STOPPED, StopCause.ON_BUT_SILENT)
        assertEquals(expected, working.copy(answers = false, goodbye = Goodbye.SAID).diagnose())
    }

    @Test
    fun `gone from the list without a goodbye was a force stop, not the owner`() {
        val expected = Diagnosis(GuardHealth.STOPPED, StopCause.REMOVED)
        assertEquals(expected, working.copy(isSwitchedOn = false, answers = false).diagnose())
    }

    @Test
    fun `off seconds after it went on is told apart`() {
        val expected = Diagnosis(GuardHealth.STOPPED, StopCause.SWITCHED_OFF_AT_ONCE)
        val signs = working.copy(isSwitchedOn = false, answers = false, goodbye = Goodbye.AT_ONCE)
        assertEquals(expected, signs.diagnose())
    }

    @Test
    fun `only a stop has a cause`() {
        for (signs in everyCombination()) {
            val diagnosis = signs.diagnose()
            if (diagnosis.health == GuardHealth.STOPPED) assertNotNull(diagnosis.cause) else assertNull(diagnosis.cause)
        }
    }

    @Test
    fun `a plain goodbye with the switch off never leads to an alert`() {
        everyCombination()
            .filter { !it.isSwitchedOn && it.goodbye == Goodbye.SAID }
            .forEach { assertNull(it.toString(), it.diagnose().cause) }
    }

    private fun everyCombination(): List<GuardSigns> {
        val both = listOf(true, false)
        return both.flatMap { on ->
            both.flatMap { answers ->
                both.flatMap { connected ->
                    both.flatMap { paused ->
                        Goodbye.entries.map { GuardSigns(on, answers, connected, paused, it) }
                    }
                }
            }
        }
    }
}
