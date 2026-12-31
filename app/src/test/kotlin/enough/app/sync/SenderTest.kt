package enough.app.sync

import android.app.Application
import enough.app.data.Stores
import enough.app.data.UsageDatabase
import enough.app.health.GuardHealth
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.usage.BlockEntry
import enough.core.usage.Bucket
import enough.core.usage.UsageEntry
import enough.core.usage.UsageRecord
import java.util.Base64
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SenderTest {
    private val context: Application = RuntimeEnvironment.getApplication()
    private val server = TestServer()
    private val connections = ConnectionStore(context, testBox())
    private val link = ServerLink(context, connections, server::client)
    private val sender = Sender(context, connections, server::client) { GuardHealth.RUNNING }
    private val database = UsageDatabase.shared(context)
    private val stores = Stores(context)
    private val bucket = Bucket.at(System.currentTimeMillis())
    private val key = "k".repeat(43)

    private fun code(key: String = this.key, url: String = "https://enough.example") =
        Base64.getUrlEncoder().encodeToString("""{"url":"$url","key":"$key"}""".encodeToByteArray())

    private fun send() = runBlocking { sender.send() }
    private fun bodies() = server.requests.filter { it.method == "POST" }.map { it.body }
    private fun use(name: String, millis: Long, at: Long = bucket) =
        database.add(UsageRecord(listOf(UsageEntry(at, name, millis))))

    @Before
    fun connect() = runBlocking {
        assertEquals(ConnectResult.CONNECTED, link.connect(code()))
        server.requests.clear()
    }

    @After
    fun close() {
        server.close()
        database.writableDatabase.execSQL("DELETE FROM usage")
        database.writableDatabase.execSQL("DELETE FROM block")
        database.writableDatabase.execSQL("DELETE FROM note")
    }

    @Test
    fun `sends with the key, and only what changed`() {
        use("app:a", 5000)
        assertEquals(SendResult.DONE, send())
        assertEquals("Bearer $key", server.requests.single().key)
        assertTrue("\"seconds\":5" in bodies().single() && "\"rules\"" in bodies().single())

        server.requests.clear()
        assertEquals(SendResult.DONE, send())
        assertFalse("\"seconds\"" in bodies().single() || "\"rules\"" in bodies().single())

        server.requests.clear()
        use("app:a", 5400)
        stores.rules = RuleSet(sections = setOf(Section.YOUTUBE_SHORTS))
        send()
        assertFalse("\"seconds\"" in bodies().single())
        assertTrue("YOUTUBE_SHORTS" in bodies().single())

        server.requests.clear()
        use("app:a", 9000)
        send()
        assertTrue("\"seconds\":9" in bodies().single())
    }

    @Test
    fun `nothing is lost when the server doesn't answer`() {
        use("app:a", 5000)
        server.code = 500
        assertEquals(SendResult.TRY_LATER, send())
        assertEquals(SyncProblem.UNREACHABLE, runBlocking { link.status() }?.problem)
        server.code = 200
        server.answer = "<html>hotel sign-in</html>"
        assertEquals(SendResult.TRY_LATER, send())
        server.answer = """{"ok":true}"""
        server.requests.clear()
        assertEquals(SendResult.DONE, send())
        assertTrue("\"seconds\":5" in bodies().single())
        assertNull(runBlocking { link.status() }?.problem)
    }

    @Test
    fun `a refused key stops everything until the owner connects again`() {
        server.code = 401
        assertEquals(SendResult.STOPPED, send())
        server.code = 200
        server.requests.clear()
        assertEquals(SendResult.STOPPED, send())
        assertTrue(server.requests.isEmpty())
        assertEquals(SyncProblem.REFUSED, runBlocking { link.status() }?.problem)
        runBlocking { link.connect(code()) }
        assertEquals(SendResult.DONE, send())
    }

    @Test
    fun `a full server is told apart`() {
        server.code = 429
        assertEquals(SendResult.TRY_LATER, send())
        assertEquals(SyncProblem.FULL_FOR_TODAY, runBlocking { link.status() }?.problem)
    }

    @Test
    fun `a redirect isn't followed`() {
        server.code = 307
        send()
        assertEquals(listOf("/v1/sync"), server.requests.map { it.path })
    }

    @Test
    fun `much history goes in several pieces`() {
        database.restore(UsageRecord((0L until 2000).map { UsageEntry(bucket - it, "app:a", 5000) }))
        assertEquals(SendResult.DONE, send())
        assertEquals(listOf(1000, 1000), bodies().map { it.split("\"seconds\"").size - 1 })
        assertTrue(bodies().all { it.length <= 128 * 1024 })
    }

    @Test
    fun `websites stay here when the owner says so`() {
        stores.settings = stores.settings.copy(syncSites = false)
        use("site:private.example", 5000)
        val block = BlockEntry(bucket * Bucket.MILLIS, "site:private.example", "DAILY_LIMIT")
        database.add(UsageRecord(blocks = listOf(block)))
        send()
        assertFalse("private.example" in bodies().joinToString())
        stores.settings = stores.settings.copy(syncSites = true)
        send()
        assertTrue("private.example" in bodies().joinToString())
    }

    @Test
    fun `deleting reaches the server, now or later`() {
        use("app:a", 5000)
        server.code = 503
        assertEquals(DeleteResult.PHONE_ONLY, runBlocking { link.deleteMyData() })
        server.code = 200
        server.requests.clear()
        send()
        assertEquals(listOf("DELETE", "POST"), server.requests.map { it.method })
        assertFalse("\"seconds\"" in bodies().joinToString())
        assertEquals(DeleteResult.DONE, runBlocking { link.deleteMyData() })
    }

    @Test
    fun `a server that refuses the key is told to delete as soon as it is connected again`() {
        use("app:a", 5000)
        server.code = 401
        assertEquals(DeleteResult.SERVER_REFUSED, runBlocking { link.deleteMyData() })
        assertEquals(true, runBlocking { link.status() }?.hasToDelete)
        runBlocking { link.disconnect() }
        assertNull(runBlocking { link.status() })

        server.code = 200
        runBlocking { link.connect(code("n".repeat(43))) }
        assertEquals(true, runBlocking { link.status() }?.hasToDelete)
        server.requests.clear()
        assertEquals(SendResult.DONE, send())
        assertEquals(listOf("DELETE", "POST"), server.requests.map { it.method })
        assertEquals(false, runBlocking { link.status() }?.hasToDelete)
    }

    @Test
    fun `two servers that still have to delete are both told when they come back`() {
        val other = "https://other.example"
        server.code = 503
        runBlocking { link.deleteMyData() }
        server.code = 200
        runBlocking { link.connect(code(url = other)) }
        server.code = 503
        runBlocking { link.deleteMyData() }

        server.code = 200
        listOf("https://enough.example", other).forEach { url ->
            runBlocking { link.connect(code(url = url)) }
            server.requests.clear()
            send()
            assertEquals(url, listOf("DELETE", "POST"), server.requests.map { it.method })
            assertEquals(false, runBlocking { link.status() }?.hasToDelete)
        }
    }

    @Test
    fun `another server is never told to delete`() {
        server.code = 503
        runBlocking { link.deleteMyData() }
        server.code = 200
        val other = "https://other.example"
        runBlocking { link.connect(code(url = other)) }
        server.requests.clear()
        send()
        assertEquals(listOf("POST"), server.requests.map { it.method })
    }

    @Test
    fun `the whole address of the server is shown`() = runBlocking {
        assertEquals("enough.example", link.status()?.address)
        link.connect(code(url = "https://shared.example:8443/mine"))
        assertEquals("shared.example:8443/mine", link.status()?.address)
    }

    @Test
    fun `after disconnecting nothing is sent and no key is left`() {
        runBlocking { link.disconnect() }
        server.requests.clear()
        assertEquals(SendResult.STOPPED, send())
        assertTrue(server.requests.isEmpty())
        assertNull(connections.read())
        assertNull(runBlocking { link.status() })
    }

    @Test
    fun `a wrong code changes nothing`() = runBlocking {
        assertEquals(ConnectResult.WRONG_CODE, link.connect("nonsense"))
        server.code = 401
        assertEquals(ConnectResult.WRONG_CODE, link.connect(code("x".repeat(43))))
        assertEquals(key, connections.read()?.key)
    }

    @Test
    fun `the key isn't readable in the app's files`() {
        assertFalse(context.filesDir.walk().filter { it.isFile }.any { key in it.readText() })
    }
}
