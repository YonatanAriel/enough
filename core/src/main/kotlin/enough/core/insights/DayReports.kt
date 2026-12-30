package enough.core.insights

import enough.core.time.DayWindow
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageKey
import enough.core.usage.UsageRecord

/** Adds up what is stored into one report per day. [notCounted] are home screens and this app itself. */
class DayReports(private val record: UsageRecord, private val notCounted: Set<String> = emptySet()) {
    private val usage = record.usage
        .filterNot { it.key.removePrefix(UsageKey.APP) in notCounted }
        .groupBy(UsageEntry::bucket)

    fun of(window: DayWindow): DayReport {
        val buckets = Bucket.range(window)
        val entries = buckets.flatMap { usage[it].orEmpty() }
        val apps = entries.totals(UsageKey.APP)
        return DayReport(
            window = window,
            totalSeconds = appSeconds(buckets),
            apps = apps,
            sites = entries.totals(UsageKey.SITE),
            sections = entries.totals(UsageKey.SECTION),
            quarters = buckets.map { appSeconds(it..it).coerceAtMost(Bucket.SECONDS) },
            unlocks = buckets.sumOf { record.unlocks[it] ?: 0 },
            blocks = record.blocks.count { Bucket.at(it.atMillis) in buckets },
        )
    }

    /** Time in all apps together. Sites and sections are part of it already. */
    fun appSeconds(buckets: LongRange): Long = buckets.sumOf(::appMillis) / 1000

    private fun appMillis(bucket: Long): Long =
        usage[bucket].orEmpty().filter { it.key.startsWith(UsageKey.APP) }.sumOf(UsageEntry::millis)

    private fun List<UsageEntry>.totals(kind: String): List<TargetTime> =
        filter { it.key.startsWith(kind) }
            .groupingBy { it.key.removePrefix(kind) }
            .fold(0L) { sum, entry -> sum + entry.millis }
            .map { (name, millis) -> TargetTime(name, millis / 1000) }
            .filter { it.seconds > 0 }
            .sortedWith(compareByDescending(TargetTime::seconds).thenBy(TargetTime::name))
}
