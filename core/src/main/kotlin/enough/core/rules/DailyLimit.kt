package enough.core.rules

import java.time.DayOfWeek
import kotlinx.serialization.Serializable

/**
 * Minutes allowed per day. [byDay] overrides [minutes] on chosen weekdays.
 * When [shared], all targets of the rule use up the same minutes; otherwise each has its own.
 */
@Serializable
data class DailyLimit(
    val minutes: Int,
    val byDay: Map<DayOfWeek, Int> = emptyMap(),
    val shared: Boolean = true,
) {
    init {
        require(minutes in 0..MINUTES_PER_DAY) { "minutes out of range: $minutes" }
        require(byDay.values.all { it in 0..MINUTES_PER_DAY }) { "byDay out of range: $byDay" }
    }

    fun minutesOn(day: DayOfWeek): Int = byDay[day] ?: minutes
}
