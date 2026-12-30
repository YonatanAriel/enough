package enough.app.ui.editor

import enough.core.rules.BlockedHours
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Test

class RuleDraftTest {
    private val empty = Rule(id = "a", name = "")

    @Test
    fun `says what is missing one thing at a time`() {
        val draft = RuleDraft(empty, isNew = true)
        assertEquals(Missing.TARGETS, draft.missing)
        draft.rule = draft.rule.copy(apps = setOf("x"))
        assertEquals(Missing.LIMIT, draft.missing)
        draft.rule = draft.rule.copy(blockedHours = listOf(BlockedHours(emptySet(), 0, 60)))
        assertEquals(Missing.DAYS, draft.missing)
        draft.rule = draft.rule.copy(blockedHours = emptyList(), limit = DailyLimit(5))
        assertNull(draft.missing)
    }

    @Test
    fun `an empty name takes the suggestion and a typed one is kept`() {
        assertEquals("X", RuleDraft(empty, isNew = true).finished("X").name)
        assertEquals("Mine", RuleDraft(empty.copy(name = " Mine "), isNew = false).finished("X").name)
    }

    @Test
    fun `changing something back is no change`() {
        val draft = RuleDraft(empty, isNew = false)
        draft.rule = draft.rule.copy(sites = setOf("example.com"))
        draft.rule = draft.rule.copy(sites = emptySet())
        assertFalse(draft.hasChanged)
    }
}
