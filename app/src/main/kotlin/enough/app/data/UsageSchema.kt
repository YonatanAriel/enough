package enough.app.data

import android.database.sqlite.SQLiteDatabase

/** The tables, as steps from an empty file to the present version. A step that was released never changes. */
internal object UsageSchema {
    private val steps: List<List<String>> = listOf(
        listOf(
            "CREATE TABLE usage (bucket INTEGER, key TEXT, millis INTEGER, PRIMARY KEY (bucket, key)) WITHOUT ROWID",
            "CREATE TABLE block (at INTEGER, key TEXT, reason TEXT, PRIMARY KEY (at, key)) WITHOUT ROWID",
            "CREATE TABLE unlocks (bucket INTEGER PRIMARY KEY, count INTEGER)",
        ),
        // `sent` is the value the owner's server has already confirmed.
        listOf(
            "ALTER TABLE usage ADD COLUMN sent INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE block ADD COLUMN sent INTEGER NOT NULL DEFAULT 0",
            "ALTER TABLE unlocks ADD COLUMN sent INTEGER NOT NULL DEFAULT 0",
            "CREATE TABLE note (name TEXT PRIMARY KEY, value INTEGER NOT NULL) WITHOUT ROWID",
        ),
    )

    val VERSION = steps.size

    /** Reads the version again, because the other process may have done the work a moment ago. */
    fun bringUpToDate(db: SQLiteDatabase) = steps.drop(db.version).flatten().forEach(db::execSQL)
}
