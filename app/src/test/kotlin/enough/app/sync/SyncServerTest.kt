package enough.app.sync

import android.os.Build
import enough.core.sync.Connection
import enough.core.sync.SyncBody
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.URI
import kotlin.concurrent.thread
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class SyncServerTest {
    private val connection = Connection("https://enough.example", "k".repeat(43))

    @Test
    fun `a request says nothing about the phone`() = TestServer().use { server ->
        assertNull(server.client(connection).send(SyncBody(timeZone = "UTC")))
        assertEquals("Enough", server.requests.single().agent)
        assertTrue(Build.MODEL !in server.requests.single().toString())
    }

    @Test(timeout = 20_000)
    fun `a server that sends a letter now and then is given up`() {
        ServerSocket(0, 0, InetAddress.getLoopbackAddress()).use { socket ->
            thread(isDaemon = true) {
                runCatching {
                    val output = socket.accept().getOutputStream()
                    val head = "HTTP/1.1 200 OK\r\nContent-Length: 4000\r\nConnection: close\r\n\r\n"
                    output.write(head.encodeToByteArray())
                    while (true) output.write(' '.code).also { Thread.sleep(100) }
                }
            }
            val server = SyncServer(connection, mostMillis = 1_000) {
                URI("http://127.0.0.1:${socket.localPort}/").toURL().openConnection() as HttpURLConnection
            }
            assertEquals(SyncProblem.UNREACHABLE, server.deleteData())
        }
    }

    @Test(timeout = 20_000)
    fun `a server that never answers is given up`() {
        ServerSocket(0, 0, InetAddress.getLoopbackAddress()).use { socket ->
            val server = SyncServer(connection, mostMillis = 1_000) {
                URI("http://127.0.0.1:${socket.localPort}/").toURL().openConnection() as HttpURLConnection
            }
            assertEquals(SyncProblem.UNREACHABLE, server.send(SyncBody(timeZone = "UTC")))
        }
    }
}
