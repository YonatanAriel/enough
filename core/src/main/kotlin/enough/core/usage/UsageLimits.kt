package enough.core.usage

/**
 * How many different apps, sites and sections a file may bring. The guard adds up a whole day at every look, so a
 * made-up file with endless names would slow it down.
 *
 * Nobody reaches these numbers: it would take a new name every 5 seconds, or one a minute for 16 hours. Where there are
 * more, those with the most time stay.
 */
object UsageLimits {
    const val NAMES_PER_QUARTER_HOUR = 200
    const val NAMES_PER_DAY = 1_000
    private const val BUCKETS_PER_DAY = 24 * 4

    fun cut(entries: List<UsageEntry>): List<UsageEntry> = entries
        .mostUsedNames(NAMES_PER_QUARTER_HOUR) { it.bucket }
        .mostUsedNames(NAMES_PER_DAY) { it.bucket / BUCKETS_PER_DAY }

    private fun List<UsageEntry>.mostUsedNames(count: Int, period: (UsageEntry) -> Long): List<UsageEntry> {
        val names = groupBy(period).mapValues { (_, entries) -> entries.mostUsedNames(count) }
        return filter { it.key in names.getValue(period(it)) }
    }

    private fun List<UsageEntry>.mostUsedNames(count: Int): Set<String> {
        val millis = groupingBy(UsageEntry::key).fold(0L) { total, entry -> total + entry.millis }
        return millis.entries.sortedByDescending { it.value }.take(count).mapTo(HashSet()) { it.key }
    }
}
