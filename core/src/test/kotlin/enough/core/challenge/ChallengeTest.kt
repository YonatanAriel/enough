package enough.core.challenge

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChallengeTest {
    @Test
    fun `texts have the right length and letters, and no doubles`() {
        for (letters in ChallengeLetters.entries) for (length in ChallengeText.lengths) {
            val text = ChallengeText.create(letters, length, Random(length))
            assertEquals(length, text.length)
            assertTrue(text.all { it in letters.letters })
            assertTrue(text.zipWithNext().none { (a, b) -> a == b })
        }
    }

    @Test
    fun `typing letter by letter completes it`() {
        var attempt = ChallengeAttempt("abcde")
        "abcde".forEach { attempt = attempt.edited(attempt.typed + it) }
        assertTrue(attempt.isComplete)
    }

    @Test
    fun `a paste changes nothing`() {
        val attempt = ChallengeAttempt("abcde", "ab")
        assertEquals(attempt, attempt.edited("abcde"))
        assertEquals(attempt, attempt.edited("abcd"))
        assertEquals(attempt, attempt.edited("xyz"))
    }

    @Test
    fun `a mistake is shown and can be fixed`() {
        val wrong = ChallengeAttempt("abcde", "ab").edited("abx")
        assertEquals(2, wrong.firstMistake)
        assertFalse(wrong.isComplete)
        assertEquals("abc", wrong.edited("ab").edited("abc").typed)
    }

    @Test
    fun `spaces and capitals don't matter`() = assertEquals("abc", ChallengeAttempt("abcde", "ab").edited("AB C").typed)
}
