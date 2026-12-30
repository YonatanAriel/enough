package enough.core.challenge

/** What has been typed so far. Mistakes stay visible and can be fixed; progress is never thrown away. */
data class ChallengeAttempt(val expected: String, val typed: String = "") {

    val isComplete: Boolean get() = typed == expected

    val firstMistake: Int? get() = typed.indices.firstOrNull { typed[it] != expected[it] }

    /**
     * Applies an edit from the keyboard. One new letter at the end or any deletion is accepted.
     * More than one letter at once is a paste, autofill or suggestion and changes nothing.
     */
    fun edited(input: String): ChallengeAttempt {
        val letters = input.filterNot(Char::isWhitespace).lowercase()
        val isDeletion = letters.length < typed.length
        val isOneMoreLetter = letters.length == typed.length + 1 && letters.startsWith(typed)
        val fits = letters.length <= expected.length
        return if (fits && (isDeletion || isOneMoreLetter)) copy(typed = letters) else this
    }
}
