package enough.app.health

import enough.app.data.AppSettings
import java.time.LocalTime
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlertRulesTest {
    private val quiet = AppSettings(quietAlertsAtNight = true)

    @Test
    fun `alerts come at any hour unless the owner asked for quiet nights`() {
        assertTrue(AlertRules.allows(AppSettings(), LocalTime.of(3, 0)))
        assertFalse(AlertRules.allows(quiet, LocalTime.of(3, 0)))
    }

    @Test
    fun `the quiet night is from ten to seven`() {
        assertTrue(AlertRules.allows(quiet, LocalTime.of(21, 59)))
        assertFalse(AlertRules.allows(quiet, LocalTime.of(22, 0)))
        assertFalse(AlertRules.allows(quiet, LocalTime.of(6, 59)))
        assertTrue(AlertRules.allows(quiet, LocalTime.of(7, 0)))
    }

    @Test
    fun `no alert when alerts are off`() {
        assertFalse(AlertRules.allows(AppSettings(alertWhenStopped = false), LocalTime.NOON))
    }

    @Test
    fun `a new stop is told at once`() {
        assertTrue(AlertRules.isDue(StopCause.ON_BUT_SILENT, NOW, shownAt = null))
    }

    @Test
    fun `the same stop is told again only after six hours`() {
        assertFalse(AlertRules.isDue(StopCause.REMOVED, NOW, NOW - 6 * HOUR + 1))
        assertTrue(AlertRules.isDue(StopCause.REMOVED, NOW, NOW - 6 * HOUR))
    }

    @Test
    fun `a clock that was set back doesn't silence alerts`() {
        assertTrue(AlertRules.isDue(StopCause.REMOVED, NOW, NOW + HOUR))
    }

    @Test
    fun `what may have been the owner is told once`() {
        assertTrue(AlertRules.isDue(StopCause.SWITCHED_OFF_AT_ONCE, NOW, shownAt = null))
        assertFalse(AlertRules.isDue(StopCause.SWITCHED_OFF_AT_ONCE, NOW, NOW - 48 * HOUR))
    }

    private companion object {
        const val HOUR = 60 * 60 * 1000L
        const val NOW = 1_000 * HOUR
    }
}
