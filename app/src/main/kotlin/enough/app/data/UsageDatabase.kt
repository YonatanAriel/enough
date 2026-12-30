package enough.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import enough.core.usage.UsageTally
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.attribute.BasicFileAttributes

/**
 * History on this phone: time per target and quarter hour, blocks, and unlocks. Used by both processes.
 *
 * History is nice to have and blocking isn't, so nothing here throws. A damaged file is replaced by an empty one, and
 * what can't be saved because the phone is full is tried again with the next save.
 */
class UsageDatabase(context: Context) : SQLiteOpenHelper(context, "usage.db", null, UsageSchema.VERSION) {
    private val unsaved = HashMap<UsageTally.Slot, Long>()
    private var openedFile: Any? = null
    private var lastTrim = 0L

    init {
        // Lets one process read while the other one writes.
        setWriteAheadLoggingEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) = UsageSchema.bringUpToDate(db)

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = UsageSchema.bringUpToDate(db)

    /** Later versions only add to the tables, so an older app can go on using them. */
    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    override fun onOpen(db: SQLiteDatabase) {
        openedFile = fileKey(Paths.get(db.path))
    }

    @Synchronized
    fun save(changes: Map<UsageTally.Slot, Long>) {
        changes.forEach { (slot, millis) -> unsaved.merge(slot, millis, ::maxOf) }
        val entries = unsaved.map { (slot, millis) -> UsageEntry(slot.bucket, slot.key, millis) }
        if (add(UsageRecord(entries))) unsaved.clear()
    }

    /** Adds what was seen on this phone. Nothing comes back that the owner deleted. */
    fun add(record: UsageRecord): Boolean = write {
        val first = maxOf(note(KEPT_FROM) ?: 0, oldestKept())
        merge(record.since(first))
        trimOnceADay()
    }

    /** Adds history from a backup, also from before the owner last deleted it. */
    fun restore(record: UsageRecord): Boolean = write { merge(record.since(oldestKept())) }

    fun addBlock(atMillis: Long, key: String, reason: String): Boolean =
        add(UsageRecord(blocks = listOf(BlockEntry(atMillis, key, reason))))

    fun usage(buckets: LongRange): List<UsageEntry> = read(emptyList()) { usage(buckets) }

    fun record(buckets: LongRange): UsageRecord = read(UsageRecord()) { record(buckets) }

    /** The first quarter of an hour with anything in it. */
    fun firstBucket(): Long? = read(null) {
        rawQuery("SELECT min(bucket) FROM usage", null).rows { if (isNull(0)) null else getLong(0) }.single()
    }

    /** Up to when Android's own diary was read. */
    fun filledUntil(): Long? = read(null) { note(FILLED_UNTIL) }

    fun setFilledUntil(atMillis: Long): Boolean = write { setNote(FILLED_UNTIL, atMillis) }

    /** Deletes everything but [kept], for good: Android's own diary isn't read again for the time before it. */
    fun forgetAllBut(kept: LongRange): Boolean {
        val isDone = write {
            deleteBefore(kept.first)
            deleteFrom(kept.last + 1)
            setNote(KEPT_FROM, kept.first)
        }
        // Otherwise the deleted rows could still be read in the log file beside the database.
        read(Unit) { rawQuery("PRAGMA wal_checkpoint(TRUNCATE)", null).rows {} }
        return isDone
    }

    internal fun <T> read(whenBroken: T, work: SQLiteDatabase.() -> T): T =
        attempt(whenBroken) { readableDatabase.work() }

    internal fun write(work: SQLiteDatabase.() -> Unit): Boolean = attempt(false) {
        closeIfReplaced()
        val db = writableDatabase
        db.beginTransactionNonExclusive()
        try {
            db.work()
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        true
    }

    private fun <T> attempt(whenBroken: T, work: () -> T): T = try {
        work()
    } catch (failure: SQLiteException) {
        whenBroken.also { Log.w(TAG, "history can't be used right now", failure) }
    } catch (failure: IllegalStateException) {
        whenBroken.also { Log.w(TAG, "history was closed while it was used", failure) }
    }

    /** When the other process found the file damaged and made a new one, this one must not go on with the old one. */
    @Synchronized
    private fun closeIfReplaced() {
        val present = openedFile?.let { fileKey(Paths.get(readableDatabase.path)) }
        if (present != openedFile) close()
    }

    private fun fileKey(path: Path): Any? = try {
        Files.readAttributes(path, BasicFileAttributes::class.java).fileKey()
    } catch (_: IOException) {
        null
    }

    private fun SQLiteDatabase.trimOnceADay() {
        val oldest = oldestKept()
        if (oldest - lastTrim < BUCKETS_PER_DAY) return
        deleteBefore(oldest)
        lastTrim = oldest
    }

    private fun oldestKept() = Bucket.at(System.currentTimeMillis()) - KEPT_DAYS * BUCKETS_PER_DAY

    private fun UsageRecord.since(bucket: Long) = UsageRecord(
        usage = usage.filter { it.bucket >= bucket },
        unlocks = unlocks.filterKeys { it >= bucket },
        blocks = blocks.filter { Bucket.at(it.atMillis) >= bucket },
    )

    companion object {
        const val KEPT_DAYS = 400
        private const val TAG = "UsageDatabase"
        private const val BUCKETS_PER_DAY = 24 * 4
        private const val KEPT_FROM = "kept_from"
        private const val FILLED_UNTIL = "filled_until"

        @Volatile private var shared: UsageDatabase? = null

        /** One connection for all screens and jobs of a process. */
        fun shared(context: Context): UsageDatabase = shared ?: synchronized(this) {
            shared ?: UsageDatabase(context.applicationContext).also { shared = it }
        }
    }
}
