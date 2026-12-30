package enough.app.sync

import enough.app.data.UsageDatabase
import enough.app.data.block
import enough.app.data.executeForEach
import enough.app.data.rows
import enough.app.data.usageEntry
import enough.core.usage.UsageRecord

/** The rows the server doesn't have yet. A row that grew since it was sent is waiting again. */
class Outbox(private val database: UsageDatabase) {

    /** The oldest rows first, as many as fit into one request. */
    fun next(withSites: Boolean): UsageRecord = database.read(UsageRecord()) {
        val sites = if (withSites) "" else "AND key NOT LIKE 'site:%'"
        UsageRecord(
            usage = rawQuery(
                "SELECT bucket, key, millis FROM usage WHERE millis / 1000 > sent / 1000 $sites " +
                    "ORDER BY bucket LIMIT $USAGE",
                null,
            ).rows { usageEntry() },
            unlocks = rawQuery(
                "SELECT bucket, count FROM unlocks WHERE count > sent ORDER BY bucket LIMIT $OTHERS",
                null,
            ).rows { getLong(0) to getInt(1) }.toMap(),
            blocks = rawQuery(
                "SELECT at, key, reason FROM block WHERE sent = 0 $sites ORDER BY at LIMIT $OTHERS",
                null,
            ).rows { block() },
        )
    }

    /** Remembers the values that were sent, not the present ones, which may be larger by now. */
    fun markSent(record: UsageRecord): Boolean = database.write {
        executeForEach(
            "UPDATE usage SET sent = ? WHERE bucket = ? AND key = ?",
            record.usage.map { listOf(it.millis, it.bucket, it.key) },
        )
        executeForEach(
            "UPDATE unlocks SET sent = ? WHERE bucket = ?",
            record.unlocks.map { (bucket, count) -> listOf(count.toLong(), bucket) },
        )
        executeForEach(
            "UPDATE block SET sent = 1 WHERE at = ? AND key = ?",
            record.blocks.map { listOf(it.atMillis, it.key) },
        )
    }

    /** For a new server, or one that was emptied. */
    fun sendAllAgain(): Boolean = database.write {
        listOf("usage", "unlocks", "block").forEach { execSQL("UPDATE $it SET sent = 0") }
    }

    private companion object {
        const val USAGE = 800
        const val OTHERS = 400
    }
}
