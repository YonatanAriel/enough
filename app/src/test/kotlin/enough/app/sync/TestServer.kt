package enough.app.sync

import com.sun.net.httpserver.HttpServer
import enough.core.sync.Connection
import java.net.HttpURLConnection
import java.net.InetSocketAddress
import java.net.URI
import javax.crypto.spec.SecretKeySpec

/** Encrypts with a fixed key, because there is no secure hardware in a test. */
fun testBox() = SecretBox { SecretKeySpec(ByteArray(32) { it.toByte() }, "AES") }

/** A real web server on this machine, standing in for the owner's. */
class TestServer(var code: Int = 200, var answer: String = """{"ok":true}""") : AutoCloseable {
    data class Request(val method: String, val path: String, val key: String?, val body: String)

    val requests = ArrayList<Request>()

    private val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/") { exchange ->
            val key = exchange.requestHeaders.getFirst("Authorization")
            val body = exchange.requestBody.readBytes().decodeToString()
            requests += Request(exchange.requestMethod, exchange.requestURI.path, key, body)
            if (code in 300..399) exchange.responseHeaders.add("Location", "/elsewhere")
            exchange.sendResponseHeaders(code, answer.length.toLong())
            exchange.responseBody.use { it.write(answer.encodeToByteArray()) }
        }
        start()
    }

    /** Sends to this machine what was meant for the https address of [connection]. */
    fun client(connection: Connection) = SyncServer(connection) { url ->
        URI("http://127.0.0.1:${server.address.port}${url.path}").toURL().openConnection() as HttpURLConnection
    }

    override fun close() = server.stop(0)
}
