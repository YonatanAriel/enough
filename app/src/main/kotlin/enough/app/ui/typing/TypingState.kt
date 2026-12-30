package enough.app.ui.typing

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.LayoutDirection
import enough.core.challenge.ChallengeAttempt
import enough.core.challenge.ChallengeLetters
import enough.core.challenge.ChallengeText

/**
 * The text to type and how far it has come. Typing waits at a wrong letter, and the next letter takes its place, so a
 * mistake never costs more than itself.
 */
@Stable
class TypingState(expected: String, typed: String = "") {
    var attempt by mutableStateOf(ChallengeAttempt(expected, typed))
        private set

    val groups: List<String> = ChallengeText.grouped(expected)

    /** Follows the letters, not the app: the text stays as it is when the language is switched. */
    val direction: LayoutDirection =
        if (expected.first() in ChallengeLetters.HEBREW.letters) LayoutDirection.Rtl else LayoutDirection.Ltr

    val wrongLetter: Char? get() = attempt.firstMistake?.let { attempt.typed[it] }

    /** The position the next letter goes to: after the last right one. */
    val position: Int get() = attempt.firstMistake ?: attempt.typed.length

    val group: Int get() = (position / ChallengeText.GROUP).coerceAtMost(groups.lastIndex)

    fun onInput(input: String) {
        val letters = input.filterNot(Char::isWhitespace).lowercase()
        val isNextLetter = letters.length == attempt.typed.length + 1 && letters.startsWith(attempt.typed)
        attempt = if (wrongLetter != null && isNextLetter) replacingWrong(letters.last()) else attempt.edited(letters)
    }

    private fun replacingWrong(letter: Char): ChallengeAttempt {
        val rightPart = attempt.typed.take(position)
        return attempt.copy(typed = rightPart).edited(rightPart + letter)
    }

    companion object {
        val Saver: Saver<TypingState, *> = listSaver(
            save = { listOf(it.attempt.expected, it.attempt.typed) },
            restore = { (expected, typed) -> TypingState(expected, typed) },
        )
    }
}
