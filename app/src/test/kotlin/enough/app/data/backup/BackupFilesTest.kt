package enough.app.data.backup

import android.app.Application
import android.net.Uri
import enough.app.data.AppSettings
import enough.app.data.Stores
import enough.app.data.UsageDatabase
import enough.app.sync.ConnectionStore
import enough.app.sync.testBox
import enough.core.rules.DailyLimit
import enough.core.rules.Rule
import enough.core.rules.RuleSet
import enough.core.sync.Connection
import enough.core.usage.Bucket
import enough.core.usage.UsageTally.Slot
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class BackupFilesTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val stores = Stores(context)
    private val database = UsageDatabase(context)
    private val files = BackupFiles(context, stores, database)
    private val file = File(context.cacheDir, "backup.json")
    private val target = Uri.fromFile(file)
    private val bucket = Bucket.at(System.currentTimeMillis())
    private val rules = RuleSet(rules = listOf(Rule("a", "A", apps = setOf("app.a"), limit = DailyLimit(5))))

    @After
    fun close() = database.close()

    @Test
    fun `a backup brings everything back, and the larger value wins`() = runBlocking {
        stores.rules = rules
        database.save(mapOf(Slot(bucket, "app:a") to 500L, Slot(bucket - 1, "app:a") to 500L))
        assertTrue(files.export(target))

        stores.rules = RuleSet()
        database.forgetAllBut(bucket + 1..bucket)
        database.writableDatabase.execSQL("INSERT INTO usage (bucket, key, millis) VALUES ($bucket, 'app:a', 900)")
        val plan = checkNotNull(files.plan((files.read(target) as ReadBackup.Read).backup))
        assertFalse(plan.needsText)
        assertTrue(files.apply(plan))
        assertEquals(rules.rules, stores.rules.rules)
        val saved = database.usage(0..Long.MAX_VALUE).associate { it.bucket to it.millis }
        assertEquals(mapOf(bucket to 900L, bucket - 1 to 500L), saved)
    }

    @Test
    fun `a large history is gone through away from the thread that asks`() = runBlocking {
        var reader: Thread? = null
        val usage = object : AbstractMap<String, Map<Long, Long>>() {
            override val entries: Set<Map.Entry<String, Map<Long, Long>>>
                get() = emptySet<Map.Entry<String, Map<Long, Long>>>().also { reader = Thread.currentThread() }
        }
        files.plan(Backup(createdAt = "", rules = rules, settings = AppSettings(), usage = usage))
        assertNotNull(reader)
        assertNotSame(Thread.currentThread(), reader)
    }

    @Test
    fun `the key of the server is never written into it`() = runBlocking {
        val key = "secret-key-of-the-server"
        ConnectionStore(context, testBox()).save(Connection("https://enough.example", key))
        assertTrue(files.export(target))
        val text = file.readText()
        assertFalse(key in text || "enough.example" in text)
    }

    @Test
    fun `a file that isn't there is reported`() = runBlocking {
        assertEquals(ReadBackup.Unreachable, files.read(Uri.fromFile(File(context.cacheDir, "none.json"))))
    }
}
