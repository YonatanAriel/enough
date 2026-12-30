package enough.app.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import enough.core.usage.UsageTally.Slot
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class UsageDatabaseTest {
    private val context: Context = RuntimeEnvironment.getApplication()
    private val file: File = context.getDatabasePath("usage.db")
    private val now = Bucket.at(System.currentTimeMillis())
    private val ever = 0..Long.MAX_VALUE
    private var database = UsageDatabase(context)

    @After
    fun close() = database.close()

    private fun save(bucket: Long, millis: Long, key: String = "app:a") =
        database.save(mapOf(Slot(bucket, key) to millis))

    @Test
    fun `the larger value wins, whoever writes last`() {
        val otherProcess = UsageDatabase(context)
        save(now, 500)
        otherProcess.save(mapOf(Slot(now, "app:a") to 900))
        save(now, 700)
        assertEquals(listOf(UsageEntry(now, "app:a", 900)), otherProcess.usage(ever))
        otherProcess.close()
    }

    @Test
    fun `saving the same unlocks and blocks twice changes nothing`() {
        val block = BlockEntry(now * Bucket.MILLIS, "app:a", "DAILY_LIMIT")
        val record = UsageRecord(unlocks = mapOf(now to 3), blocks = listOf(block))
        repeat(2) { assertTrue(database.add(record)) }
        assertTrue(database.add(UsageRecord(unlocks = mapOf(now to 1))))
        assertEquals(record, database.record(ever))
    }

    @Test
    fun `history older than 400 days is dropped`() {
        val old = now - 401 * 96
        database.close()
        database = UsageDatabase(context)
        database.restore(UsageRecord(listOf(UsageEntry(old, "app:a", 5), UsageEntry(now - 399 * 96, "app:a", 5))))
        assertEquals(now - 399 * 96, database.firstBucket())
        database.writableDatabase.execSQL("INSERT INTO usage (bucket, key, millis) VALUES ($old, 'app:a', 5)")
        database.close()
        database = UsageDatabase(context)
        save(now, 1)
        assertEquals(now - 399 * 96, database.firstBucket())
    }

    @Test
    fun `deleted history doesn't come back from Android's diary, only from a backup`() {
        val yesterday = UsageRecord(listOf(UsageEntry(now - 96, "app:a", 5)))
        database.add(yesterday)
        assertTrue(database.forgetAllBut(now..now))
        assertNull(database.firstBucket())
        database.add(yesterday)
        assertNull(database.firstBucket())
        database.restore(yesterday)
        assertEquals(now - 96, database.firstBucket())
    }

    @Test
    fun `a file from the first version is brought up to date and keeps its rows`() {
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { old ->
            old.execSQL("CREATE TABLE usage (bucket INTEGER, key TEXT, millis INTEGER, PRIMARY KEY (bucket, key))")
            old.execSQL("CREATE TABLE block (at INTEGER, key TEXT, reason TEXT, PRIMARY KEY (at, key)) WITHOUT ROWID")
            old.execSQL("CREATE TABLE unlocks (bucket INTEGER PRIMARY KEY, count INTEGER)")
            old.execSQL("INSERT INTO usage VALUES ($now, 'app:a', 7)")
            old.version = 1
        }
        assertEquals(listOf(UsageEntry(now, "app:a", 7)), database.usage(ever))
        save(now, 9)
        assertEquals(9L, database.usage(ever).single().millis)
    }

    @Test
    fun `a damaged file is replaced and counting goes on`() {
        file.parentFile?.mkdirs()
        file.writeText("this is not a database, but it is long enough to look like one ".repeat(100))
        save(now, 5)
        assertEquals(listOf(UsageEntry(now, "app:a", 5)), database.usage(ever))
    }

    @Test
    fun `when the other process replaced the file, this one moves to the new one`() {
        save(now, 5)
        listOf("", "-wal", "-shm").forEach { File(file.path + it).delete() }
        val otherProcess = UsageDatabase(context)
        otherProcess.save(mapOf(Slot(now, "app:b") to 1))
        save(now, 6)
        assertEquals(setOf("app:a", "app:b"), otherProcess.usage(ever).map { it.key }.toSet())
        otherProcess.close()
    }

    @Test
    fun `what can't be saved now is saved with the next change`() {
        database.writableDatabase.execSQL("ALTER TABLE usage RENAME TO hidden")
        save(now, 5)
        database.writableDatabase.execSQL("ALTER TABLE hidden RENAME TO usage")
        assertTrue(database.usage(ever).isEmpty())
        save(now, 2, "app:b")
        assertEquals(setOf("app:a", "app:b"), database.usage(ever).map { it.key }.toSet())
    }

    @Test
    fun `a full phone is not a reason to crash`() {
        // Inside a transaction, so that the limit is set on the connection that writes.
        database.write { maximumSize = 1 }
        val many = (0..20_000L).map { UsageEntry(now - it, "app:a", 5) }
        assertFalse(database.add(UsageRecord(many)))
        assertTrue(database.usage(ever).isEmpty())
    }
}
