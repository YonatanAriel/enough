package enough.app.ui.typing

import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TypingStateTest {
    private val state = TypingState("abcdefhkmn")

    private fun type(letters: String) = letters.forEach { state.onInput(state.attempt.typed + it) }

    @Test
    fun `right letters lead to the end`() {
        type("abcdefhkmn")
        assertTrue(state.attempt.isComplete)
    }

    @Test
    fun `the next letter takes the place of a wrong one`() {
        type("abx")
        assertEquals('x', state.wrongLetter)
        assertEquals(2, state.position)
        type("k")
        assertEquals('k', state.wrongLetter)
        type("c")
        assertNull(state.wrongLetter)
        assertEquals("abc", state.attempt.typed)
    }

    @Test
    fun `a wrong letter can also be deleted`() {
        type("abx")
        state.onInput("ab")
        assertNull(state.wrongLetter)
    }

    @Test
    fun `several letters at once change nothing, also after a mistake`() {
        state.onInput("abc")
        assertEquals("", state.attempt.typed)
        type("x")
        state.onInput("xabc")
        assertEquals("x", state.attempt.typed)
    }

    @Test
    fun `capitals and spaces from the keyboard are forgiven`() {
        state.onInput("A")
        state.onInput("a B")
        assertEquals("ab", state.attempt.typed)
    }

    @Test
    fun `the group follows the place where typing goes on`() {
        type("abcde")
        assertEquals(1, state.group)
        type("fhkmn")
        assertEquals(1, state.group)
    }

    @Test
    fun `the direction belongs to the letters`() {
        assertEquals(LayoutDirection.Ltr, state.direction)
        assertEquals(LayoutDirection.Rtl, TypingState("אבגדה").direction)
    }
}
