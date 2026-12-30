package enough.core.insights

/** Something worth saying in one plain sentence. The screens turn it into words. At most three are shown. */
sealed interface Observation {
    /** Something was closed [count] times since Sunday. */
    data class BlocksHeld(val count: Int) : Observation

    /** Both compare with the same part of last week. */
    data class LessThanLastWeek(val percent: Int) : Observation
    data class MoreThanLastWeek(val percent: Int) : Observation

    /** On an average day, more time goes by from [hour] to the next one than at any other hour. */
    data class BusiestHour(val hour: Int) : Observation
    data class MostlyOneApp(val packageName: String, val percent: Int) : Observation
    data class NoLimitYet(val packageName: String, val secondsPerDay: Long) : Observation
}
