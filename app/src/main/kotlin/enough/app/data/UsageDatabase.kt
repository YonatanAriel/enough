package enough.app.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteDatabase.CONFLICT_IGNORE
import android.database.sqlite.SQLiteOpenHelper
import enough.core.usage.UsageTally

/** History on this phone: time per target and quarter hour, blocks, and unlocks. Used by both processes. */
class UsageDatabase(context: Context) : SQLiteOpenHelper(context, "usage.db", null, 1) {

    data class Row(val bucket: Long, val key: String, val millis: Long)

    override fun onConfigure(db: SQLiteDatabase) {
        db.enableWriteAheadLogging()
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE usage (bucket INTEGER, key TEXT, millis INTEGER, PRIMARY KEY (bucket, key)) WITHOUT ROWID")
        db.execSQL("CREATE TABLE block (at INTEGER, key TEXT, reason TEXT, PRIMARY KEY (at, key)) WITHOUT ROWID")
        db.execSQL("CREATE TABLE unlocks (bucket INTEGER PRIMARY KEY, count INTEGER)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** The larger value wins, so two writers can't take time away from each other. */
    fun save(changes: Map<UsageTally.Slot, Long>) = inTransaction {
        val statement = compileStatement(
            "INSERT INTO usage VALUES (?, ?, ?) ON CONFLICT DO UPDATE SET millis = max(millis, excluded.millis)",
        )
        changes.forEach { (slot, millis) ->
            statement.bindLong(1, slot.bucket)
            statement.bindString(2, slot.key)
            statement.bindLong(3, millis)
            statement.execute()
        }
    }

    fun usage(buckets: LongRange): List<Row> =
        readableDatabase.rawQuery(
            "SELECT bucket, key, millis FROM usage WHERE bucket BETWEEN ? AND ?",
            arrayOf(buckets.first.toString(), buckets.last.toString()),
        ).use { cursor ->
            buildList { while (cursor.moveToNext()) add(Row(cursor.getLong(0), cursor.getString(1), cursor.getLong(2))) }
        }

    fun addBlock(atMillis: Long, key: String, reason: String) {
        val values = ContentValues().apply {
            put("at", atMillis)
            put("key", key)
            put("reason", reason)
        }
        writableDatabase.insertWithOnConflict("block", null, values, CONFLICT_IGNORE)
    }

    private fun inTransaction(work: SQLiteDatabase.() -> Unit) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.work()
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
