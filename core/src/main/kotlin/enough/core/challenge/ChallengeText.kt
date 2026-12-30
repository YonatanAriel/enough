package enough.core.challenge

import kotlin.random.Random

/** Letters that can't be mistaken for one another, and that need no shift key. */
enum class ChallengeLetters(val letters: String) {
    HEBREW("אבגדהטילמעפצקש"),
    ENGLISH("abcdefhkmnprstuwxyz"),
}

/** The text to type before a rule can be loosened. */
object ChallengeText {
    const val GROUP = 5
    const val DEFAULT_LENGTH = 60
    val lengths = listOf(30, 60, 100)

    fun create(letters: ChallengeLetters, length: Int, random: Random): String {
        val text = StringBuilder(length)
        while (text.length < length) {
            val next = letters.letters.random(random)
            if (text.isEmpty() || text.last() != next) text.append(next)
        }
        return text.toString()
    }

    /** Groups make it possible to find the place again after looking away. */
    fun grouped(text: String): List<String> = text.chunked(GROUP)
}
