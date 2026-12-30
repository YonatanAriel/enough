package enough.core.insights

/** Something worth saying in one plain sentence. The screens turn it into words. At most three are shown. */
sealed interface Observation {
    data class BlocksHeld(val count: Int) : Observation
    data class LessThanLastWeek(val percent: Int) : Observation
    data class MoreThanLastWeek(val percent: Int) : Observation
    data class BusiestHour(val hour: Int) : Observation
    data class MostlyOneApp(val packageName: String, val percent: Int) : Observation
    data class NoLimitYet(val packageName: String, val secondsPerDay: Long) : Observation
}
