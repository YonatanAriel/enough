package enough.app.ui.editor

import enough.app.R
import enough.core.rules.BlockedHours
import java.time.DayOfWeek

/** Starting points for blocked hours. Nothing is added until one is tapped, and all of it can be changed after that. */
enum class HoursPreset(val title: Int, private val startMinute: Int, private val endMinute: Int) {
    NIGHT(R.string.preset_night, 22 * 60, 7 * 60),
    MORNING(R.string.preset_morning, 6 * 60, 9 * 60),
    WORK(R.string.preset_work, 9 * 60, 17 * 60),
    ALL_DAY(R.string.preset_all_day, 0, 0),
    ;

    /** [week] starts with the owner's first day; work takes the first five. */
    fun toHours(week: List<DayOfWeek>): BlockedHours {
        val days = if (this == WORK) week.take(WORK_DAYS) else week
        return BlockedHours(days.toSet(), startMinute, endMinute)
    }

    private companion object {
        const val WORK_DAYS = 5
    }
}
