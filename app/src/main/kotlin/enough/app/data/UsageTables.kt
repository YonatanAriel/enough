package enough.app.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord

// Reading and writing single tables. Whoever calls these takes care of transactions and failures.

internal fun SQLiteDatabase.record(buckets: LongRange): UsageRecord {
    val ends = arrayOf(buckets.first.toString(), buckets.last.toString())
    val lastMilli = buckets.last.startMillis() + Bucket.MILLIS - 1
    val times = arrayOf(buckets.first.startMillis().toString(), lastMilli.toString())
    return UsageRecord(
        usage = usage(buckets),
        unlocks = rawQuery("SELECT bucket, count FROM unlocks WHERE bucket BETWEEN ? AND ?", ends)
            .rows { getLong(0) to getInt(1) }.toMap(),
        blocks = rawQuery("SELECT at, key, reason FROM block WHERE at BETWEEN ? AND ?", times).rows { block() },
    )
}

internal fun SQLiteDatabase.usage(buckets: LongRange): List<UsageEntry> = rawQuery(
    "SELECT bucket, key, millis FROM usage WHERE bucket BETWEEN ? AND ?",
    arrayOf(buckets.first.toString(), buckets.last.toString()),
).rows { usageEntry() }

/**
 * The larger value wins, so two writers can't take time away from each other, and saving twice changes nothing.
 * Two plain statements, because Android 13 and older don't know "insert or update" in one.
 */
internal fun SQLiteDatabase.merge(record: UsageRecord) {
    val usage = record.usage
    executeForEach(
        "INSERT OR IGNORE INTO usage (bucket, key, millis) VALUES (?, ?, 0)",
        usage.map { listOf(it.bucket, it.key) },
    )
    executeForEach(
        "UPDATE usage SET millis = max(millis, ?) WHERE bucket = ? AND key = ?",
        usage.map { listOf(it.millis, it.bucket, it.key) },
    )

    val unlocks = record.unlocks.map { (bucket, count) -> listOf(count.toLong(), bucket) }
    executeForEach("INSERT OR IGNORE INTO unlocks (count, bucket) VALUES (?, ?)", unlocks)
    executeForEach("UPDATE unlocks SET count = max(count, ?) WHERE bucket = ?", unlocks)

    executeForEach(
        "INSERT OR IGNORE INTO block (at, key, reason) VALUES (?, ?, ?)",
        record.blocks.map { listOf(it.atMillis, it.key, it.reason) },
    )
}

internal fun SQLiteDatabase.deleteBefore(bucket: Long) = delete("<", bucket)

/** Such rows were written while the phone's clock was ahead. */
internal fun SQLiteDatabase.deleteFrom(bucket: Long) = delete(">=", bucket)

private fun SQLiteDatabase.delete(comparison: String, bucket: Long) {
    execSQL("DELETE FROM usage WHERE bucket $comparison ?", arrayOf(bucket))
    execSQL("DELETE FROM unlocks WHERE bucket $comparison ?", arrayOf(bucket))
    execSQL("DELETE FROM block WHERE at $comparison ?", arrayOf(bucket.startMillis()))
}

/** A number to remember, kept next to the data it is about. */
internal fun SQLiteDatabase.note(name: String): Long? =
    rawQuery("SELECT value FROM note WHERE name = ?", arrayOf(name)).rows { getLong(0) }.firstOrNull()

internal fun SQLiteDatabase.setNote(name: String, value: Long) =
    execSQL("INSERT OR REPLACE INTO note (name, value) VALUES (?, ?)", arrayOf<Any>(name, value))

/** Each value is a Long or a String. */
internal fun SQLiteDatabase.executeForEach(sql: String, rows: List<List<Any>>) =
    compileStatement(sql).use { statement ->
        for (row in rows) {
            row.forEachIndexed { index, value ->
                if (value is Long) statement.bindLong(index + 1, value) else statement.bindString(index + 1, "$value")
            }
            statement.execute()
        }
    }

internal fun <T> Cursor.rows(read: Cursor.() -> T): List<T> = use { buildList { while (moveToNext()) add(read()) } }

internal fun Cursor.usageEntry() = UsageEntry(getLong(0), getString(1), getLong(2))

internal fun Cursor.block() = BlockEntry(getLong(0), getString(1), getString(2))

/** Stays in range for "until the end of time". */
private fun Long.startMillis(): Long = coerceIn(0, LAST_BUCKET) * Bucket.MILLIS

private const val LAST_BUCKET = Long.MAX_VALUE / Bucket.MILLIS - 1
