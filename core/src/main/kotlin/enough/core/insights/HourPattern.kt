package enough.core.insights

import enough.core.usage.Bucket
import java.time.Instant

/** An average day by the clock: [secondsByHour] has 24 values, the first one from midnight to one. */
data class HourPattern(val secondsByHour: List<Long>, val days: Int) {

    companion object {
        /** Days without any use are left out, because the phone may simply not have been counting. */
        fun of(reports: List<DayReport>): HourPattern {
            val used = reports.filter { it.totalSeconds > 0 }
            val totals = LongArray(HOURS)
            for (report in used) {
                val zone = report.window.start.zone
                Bucket.range(report.window).zip(report.quarters).forEach { (bucket, seconds) ->
                    totals[Instant.ofEpochSecond(bucket * Bucket.SECONDS).atZone(zone).hour] += seconds
                }
            }
            return HourPattern(totals.map { it / used.size.coerceAtLeast(1) }, used.size)
        }

        private const val HOURS = 24
    }
}
