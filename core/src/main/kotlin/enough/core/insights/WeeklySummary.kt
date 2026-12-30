package enough.core.insights

/** The numbers in the message that arrives on Sunday, about the week that ended on Saturday. */
data class WeeklySummary(
    val totalSeconds: Long,
    val secondsPerDay: Long,
    /** Against the week before. Null when that week wasn't counted from its start. */
    val changePercent: Int?,
    val blocks: Int,
    val mostUsedApp: TargetTime?,
) {
    companion object {
        private const val FEWEST_DAYS = 3

        /** Null when fewer than three days of [week] have anything in them: too little to sum up. */
        fun of(week: List<DayReport>, weekBefore: List<DayReport>, isWeekBeforeWhole: Boolean): WeeklySummary? {
            val used = week.filter { it.totalSeconds > 0 }
            if (used.size < FEWEST_DAYS) return null

            val total = used.sumOf(DayReport::totalSeconds)
            val change = percentChange(weekBefore.sumOf(DayReport::totalSeconds), total)
            return WeeklySummary(
                totalSeconds = total,
                secondsPerDay = total / used.size,
                changePercent = change.takeIf { isWeekBeforeWhole },
                blocks = week.sumOf(DayReport::blocks),
                mostUsedApp = used.appTotals().firstOrNull(),
            )
        }
    }
}
