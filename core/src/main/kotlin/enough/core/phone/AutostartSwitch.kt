package enough.core.phone

/** Xiaomi's "may start by itself" switch. It has no public API, so there is often no answer. */
enum class AutostartSwitch {
    ON,
    OFF,
    UNKNOWN;

    companion object {
        private const val ALLOWED = 0
        private const val IGNORED = 1

        /** [modes] are the answers of every place that may hold the switch. If they disagree, nobody knows. */
        fun from(modes: List<Int?>): AutostartSwitch {
            val answers = modes.filterNotNull().toSet()
            return when (answers) {
                setOf(ALLOWED) -> ON
                setOf(IGNORED) -> OFF
                else -> UNKNOWN
            }
        }
    }
}
