package enough.core.insights

import enough.core.JERUSALEM
import enough.core.time.DayStart
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import java.time.LocalDate
import java.time.LocalTime

/** Builds stored rows from "this app, on this day, from this hour, for so many minutes". */
class RecordBuilder {
    private val usage = ArrayList<UsageEntry>()
    private val unlocks = HashMap<Long, Int>()
    private val blocks = ArrayList<BlockEntry>()

    fun used(key: String, date: String, from: String, minutes: Int) = apply {
        val start = millis(date, from)
        Bucket.split(start, start + minutes * 60_000L).forEach { usage += UsageEntry(it.bucket, key, it.millis) }
    }

    fun unlocked(date: String, time: String, count: Int) = apply { unlocks[Bucket.at(millis(date, time))] = count }

    fun blocked(date: String, time: String, key: String) = apply {
        blocks += BlockEntry(millis(date, time), key, "DAILY_LIMIT")
    }

    fun build() = UsageRecord(usage, unlocks, blocks)

    private fun millis(date: String, time: String) =
        LocalDate.parse(date).atTime(LocalTime.parse(time)).atZone(JERUSALEM).toInstant().toEpochMilli()
}

/** A day in December 2026 with the given minutes per app, all used from noon on. */
fun report(day: Int, vararg minutes: Pair<String, Int>, blocks: Int = 0): DayReport {
    val date = "2026-12-%02d".format(day)
    val record = RecordBuilder().apply {
        minutes.forEach { (app, length) -> used("app:$app", date, "12:00", length) }
        repeat(blocks) { blocked(date, "13:%02d".format(it), "app:x") }
    }
    val noon = LocalDate.parse(date).atTime(12, 0).atZone(JERUSALEM)
    return DayReports(record.build()).of(DayStart(0).windowAt(noon))
}
