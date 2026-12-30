package enough.core.usage

import enough.core.time.DayWindow

/** Recent time in memory, so that a decision never waits for the disk. */
class UsageTally {
    private val millis = HashMap<Long, HashMap<String, Long>>()
    private val changed = HashSet<Slot>()

    data class Slot(val bucket: Long, val key: String)

    fun add(bucket: Long, key: String, addedMillis: Long) {
        if (addedMillis <= 0) return
        millis.getOrPut(bucket, ::HashMap).merge(key, addedMillis, Long::plus)
        changed += Slot(bucket, key)
    }

    /** Fills a gap from another source. The larger value wins, so time already counted is never lost. */
    fun raiseTo(bucket: Long, key: String, totalMillis: Long) {
        if (totalMillis <= this[bucket, key]) return
        millis.getOrPut(bucket, ::HashMap)[key] = totalMillis
        changed += Slot(bucket, key)
    }

    operator fun get(bucket: Long, key: String): Long = millis[bucket]?.get(key) ?: 0

    fun during(window: DayWindow): DayUsage {
        val totals = HashMap<String, Long>()
        for (bucket in Bucket.range(window)) {
            millis[bucket]?.forEach { (key, value) -> totals.merge(key, value, Long::plus) }
        }
        return DayUsage(totals.mapValues { (_, value) -> value / 1000 })
    }

    /** Hands over what changed since the last call, for saving. */
    fun takeChanges(): Map<Slot, Long> {
        val result = changed.associateWith { this[it.bucket, it.key] }
        changed.clear()
        return result
    }

    fun forgetBefore(bucket: Long) {
        millis.keys.removeAll { it < bucket }
        changed.removeAll { it.bucket < bucket }
    }
}
