package enough.core.screen

/**
 * Warns once per rule. The moment a limit ends moves whenever the app is left for a while, so the moment itself can't
 * tell whether the owner already heard about it.
 */
class WarningMemo {
    private val warnedAt = HashMap<String, Long>()

    fun shouldWarn(ruleId: String, nowMillis: Long): Boolean {
        val last = warnedAt[ruleId]
        if (last != null && nowMillis - last < QUIET_MILLIS) return false
        warnedAt[ruleId] = nowMillis
        return true
    }

    private companion object {
        const val QUIET_MILLIS = 2 * 60_000L
    }
}
