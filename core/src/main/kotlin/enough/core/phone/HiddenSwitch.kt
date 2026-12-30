package enough.core.phone

/** One of Xiaomi's own switches for an app. They have no public API, so there is often no answer. */
enum class HiddenSwitch {
    ON,
    OFF,
    UNKNOWN;

    companion object {
        private const val ALLOWED = 0
        private const val IGNORED = 1

        /** [modes] are the answers of every place that may hold the switch. If they disagree, nobody knows. */
        fun from(modes: List<Int?>): HiddenSwitch {
            val answers = modes.filterNotNull().toSet()
            return when (answers) {
                setOf(ALLOWED) -> ON
                setOf(IGNORED) -> OFF
                else -> UNKNOWN
            }
        }
    }
}
