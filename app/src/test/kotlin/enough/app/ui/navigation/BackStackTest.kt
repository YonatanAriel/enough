package enough.app.ui.navigation

import androidx.compose.runtime.saveable.SaverScope
import enough.app.ui.typing.Change
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class BackStackTest {
    private val stack = BackStack()
    private val rules = RuleSet(rules = listOf(Rule("a", "A"), Rule("b", "B")))

    @Test
    fun `back leads home and stops there`() {
        stack.switchTo(Place.SETTINGS)
        stack.open(Screen.Health)
        stack.back()
        assertEquals(Place.SETTINGS, stack.place)
        stack.back()
        stack.back()
        assertEquals(Screen.Main(Place.HOME), stack.current)
        assertFalse(stack.canGoBack)
    }

    @Test
    fun `saving a rule returns to where it was opened`() {
        stack.switchTo(Place.RULES)
        stack.open(Screen.EditRule("a"))
        stack.open(Screen.Typing(Change.TextLength(30)))
        stack.backToMain()
        assertEquals(Screen.Main(Place.RULES), stack.current)
    }

    @Test
    fun `an unknown rule that another app asks for changes nothing`() {
        stack.open(Screen.EditRule("a"))
        val before = stack.screens
        stack.openRule("x", rules)
        assertEquals(before, stack.screens)
    }

    @Test
    fun `a rule asked for on the cover opens without throwing away an edit`() {
        stack.open(Screen.EditRule("a"))
        stack.open(Screen.Typing(Change.TextLength(30)))
        val before = stack.screens
        stack.openRule("b", rules)
        assertEquals(Screen.EditRule("b"), stack.current)
        stack.back()
        assertEquals(before, stack.screens)
        stack.openRule("a", rules)
        assertEquals("it is open already", before, stack.screens)
    }

    @Test
    fun `opening the same screen twice opens it once`() {
        stack.open(Screen.About)
        stack.open(Screen.About)
        assertEquals(2, stack.screens.size)
    }

    @Test
    fun `everything that is open survives being saved`() {
        stack.switchTo(Place.RULES)
        stack.open(Screen.EditRule(app = "x"))
        stack.open(Screen.Typing(Change.Rules(RuleSet(dayStartMinute = 240))))
        val saved = with(BackStack.Saver) { SaverScope { true }.save(stack) }
        assertEquals(stack.screens, BackStack.Saver.restore(saved!!)!!.screens)
    }
}
