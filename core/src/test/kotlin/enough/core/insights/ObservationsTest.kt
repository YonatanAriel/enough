package enough.core.insights

import enough.core.FACEBOOK
import enough.core.INSTAGRAM
import enough.core.NOTES
import enough.core.limitRule
import enough.core.rules.RuleSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservationsTest {
    private val quiet = week(emptyList())

    private fun week(days: List<DayReport>, before: Long = 0, hasBoth: Boolean = false) =
        WeekComparison(days, emptyList(), days.sumOf(DayReport::totalSeconds), before, hasBoth)

    private fun observe(days: List<DayReport>, week: WeekComparison = quiet, rules: RuleSet = RuleSet()) =
        Observations.of(days, week, rules)

    @Test
    fun `two days are too little to say anything`() {
        val days = listOf(report(28, INSTAGRAM to 200), report(29, INSTAGRAM to 200), report(27))
        assertEquals(emptyList<Observation>(), observe(days, week(listOf(report(28, blocks = 5)))))
    }

    @Test
    fun `what was closed comes first, and at most three are said`() {
        val days = (27..29).map { report(it, INSTAGRAM to 200, blocks = 2) }
        val said = observe(days, week(days, before = 20 * 3600, hasBoth = true))
        assertEquals(
            listOf(
                Observation.BlocksHeld(6),
                Observation.LessThanLastWeek(50),
                Observation.NoLimitYet(INSTAGRAM, 200 * 60),
            ),
            said,
        )
    }

    @Test
    fun `small changes and short weeks aren't mentioned`() {
        val days = (27..29).map { report(it, NOTES to 60) }
        fun saidAbout(week: WeekComparison) = observe(days, week).filter {
            it is Observation.LessThanLastWeek || it is Observation.MoreThanLastWeek
        }
        assertEquals(listOf(Observation.MoreThanLastWeek(50)), saidAbout(week(days, 2 * 3600, true)))
        assertTrue(saidAbout(week(days, 3 * 3600 - 600, true)).isEmpty())
        assertTrue(saidAbout(week(days.take(2), 4 * 3600, true)).isEmpty())
        assertTrue(saidAbout(week(days, 2 * 3600, false)).isEmpty())
    }

    @Test
    fun `an app with a rule isn't suggested again`() {
        val days = (27..29).map { report(it, INSTAGRAM to 100, FACEBOOK to 50) }
        val said = observe(days, rules = RuleSet(rules = listOf(limitRule(30, INSTAGRAM))))
        assertEquals(Observation.NoLimitYet(FACEBOOK, 50 * 60), said[0])
        assertEquals(Observation.MostlyOneApp(INSTAGRAM, 66), said[1])
        assertEquals(Observation.BusiestHour(12), said[2])
    }

    @Test
    fun `little use gives no sentences`() {
        assertEquals(emptyList<Observation>(), observe((20..29).map { report(it, NOTES to 5) }))
    }

    @Test
    fun `the weekly summary has the numbers of the week`() {
        val before = (13..19).map { report(it, INSTAGRAM to 60) }
        val week = (20..26).map { report(it, INSTAGRAM to 30, NOTES to 15, blocks = 1) }
        val summary = WeeklySummary.of(week, before, isWeekBeforeWhole = true)
        assertEquals(WeeklySummary(7 * 45 * 60, 45 * 60, -25, 7, TargetTime(INSTAGRAM, 7 * 30 * 60)), summary)
        assertNull(WeeklySummary.of(week, before, isWeekBeforeWhole = false)?.changePercent)
        assertNull(WeeklySummary.of(week.take(2) + report(23), before, isWeekBeforeWhole = true))
    }
}
