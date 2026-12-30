package enough.core.usage

/** [wallMillis] says when, [steadyMillis] measures how long and doesn't move when the clock is changed. */
data class Moment(val wallMillis: Long, val steadyMillis: Long)

/** Turns "this is now on the screen" into time in the [tally]. */
class UsageMeter(private val tally: UsageTally) {
    private var running: Set<String> = emptySet()
    private var since: Moment? = null

    /** Counts up to [now], then goes on with [keys]. An empty set stops counting. */
    fun switchTo(keys: Set<String>, now: Moment) {
        countUpTo(now)
        running = keys
    }

    fun countUpTo(now: Moment) {
        since?.let { start ->
            val length = (now.steadyMillis - start.steadyMillis).coerceAtLeast(0)
            running.forEach { key -> spread(key, start.wallMillis, length) }
        }
        since = now
    }

    private fun spread(key: String, from: Long, length: Long) {
        var position = from
        val end = from + length
        while (position < end) {
            val bucket = Bucket.at(position)
            val pieceEnd = minOf(end, (bucket + 1) * Bucket.MILLIS)
            tally.add(bucket, key, pieceEnd - position)
            position = pieceEnd
        }
    }
}
