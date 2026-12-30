package enough.core.usage

import enough.core.time.DayWindow

/**
 * Time is stored per quarter of an hour, counted from the Unix epoch. Every time zone is a multiple of 15 minutes
 * away from UTC, so any start of day, trip or clock change is a plain sum over buckets.
 */
object Bucket {
    const val SECONDS = 15 * 60L
    const val MILLIS = SECONDS * 1000

    fun at(epochMillis: Long): Long = Math.floorDiv(epochMillis, MILLIS)

    fun range(window: DayWindow): LongRange =
        window.start.toEpochSecond() / SECONDS until window.end.toEpochSecond() / SECONDS

    /** Cuts a stretch of time into one piece per quarter of an hour. */
    fun split(fromMillis: Long, untilMillis: Long): Sequence<Piece> =
        generateSequence(piece(fromMillis, untilMillis)) { piece((it.bucket + 1) * MILLIS, untilMillis) }

    private fun piece(fromMillis: Long, untilMillis: Long): Piece? {
        if (fromMillis >= untilMillis) return null
        val bucket = at(fromMillis)
        return Piece(bucket, minOf(untilMillis, (bucket + 1) * MILLIS) - fromMillis)
    }

    data class Piece(val bucket: Long, val millis: Long)
}
