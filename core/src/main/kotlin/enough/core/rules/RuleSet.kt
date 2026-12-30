package enough.core.rules

import enough.core.time.DayStart
import enough.core.time.DayStartChange
import kotlinx.serialization.Serializable

/** Everything that decides what is blocked. This is also the format shared with the server and the browser extension. */
@Serializable
data class RuleSet(
    val version: Int = FORMAT_VERSION,
    val updatedAt: String? = null,
    val dayStartMinute: Int = 0,
    val dayStartChange: DayStartChange? = null,
    val paused: Boolean = false,
    val sections: Set<Section> = emptySet(),
    val rules: List<Rule> = emptyList(),
) {
    init {
        require(dayStartMinute in 0 until MINUTES_PER_DAY) { "dayStartMinute out of range: $dayStartMinute" }
        require(dayStartChange == null || dayStartChange.isPossible) { "dayStartChange out of range: $dayStartChange" }
    }

    val dayStart: DayStart get() = DayStart(dayStartMinute, dayStartChange)

    val activeRules: List<Rule> get() = if (paused) emptyList() else rules.filter(Rule::enabled)

    val activeSections: Set<Section> get() = if (paused) emptySet() else sections

    fun withRule(rule: Rule): RuleSet =
        if (rules.any { it.id == rule.id }) {
            copy(rules = rules.map { if (it.id == rule.id) rule else it })
        } else {
            copy(rules = rules + rule)
        }

    fun withoutRule(id: String): RuleSet = copy(rules = rules.filterNot { it.id == id })

    private val DayStartChange.isPossible get() =
        previousMinute in 0 until MINUTES_PER_DAY && todayEndsAt in 0..LAST_TIME

    companion object {
        const val FORMAT_VERSION = 1

        /** The year 2100, in Unix seconds. */
        private const val LAST_TIME = 4_102_444_800
    }
}
