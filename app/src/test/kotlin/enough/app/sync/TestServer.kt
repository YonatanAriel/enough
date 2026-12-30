package enough.app.sync

import enough.core.sync.Connection
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.net.SocketException
import java.net.URI
import javax.crypto.spec.SecretKeySpec
import kotlin.concurrent.thread

/** Encrypts with a fixed key, because there is no secure hardware in a test. */
fun testBox() = SecretBox { SecretKeySpec(ByteArray(32) { it.toByte() }, "AES") }

/** A small web server on this machine, standing in for the owner's. */
class TestServer(@Volatile var code: Int = 200, @Volatile var answer: String = """{"ok":true}""") : AutoCloseable {
    data class Request(val method: String, val path: String, val key: String?, val body: String, val agent: String?)

    val requests = ArrayList<Request>()

    private val socket = ServerSocket(0, 0, InetAddress.getLoopbackAddress())

    init {
        thread(name = "test server", isDaemon = true) {
            try {
                while (true) socket.accept().use(::serve)
            } catch (_: SocketException) {
                // The test is over.
            }
        }
    }

    /** Sends to this machine what was meant for the https address of [connection]. */
    fun client(connection: Connection) = SyncServer(connection) { url ->
        URI("http://127.0.0.1:${socket.localPort}${url.path}").toURL().openConnection() as HttpURLConnection
    }

    override fun close() = socket.close()

    private fun serve(client: Socket) {
        val input = client.getInputStream()
        val (method, path) = input.line().split(" ")
        val headers = generateSequence { input.line().ifEmpty { null } }
            .associate { it.substringBefore(": ").lowercase() to it.substringAfter(": ") }
        val body = ByteArray(headers["content-length"]?.toInt() ?: 0).also { input.readFully(it) }
        requests += Request(method, path, headers["authorization"], body.decodeToString(), headers["user-agent"])

        val redirect = if (code in 300..399) "Location: /elsewhere\r\n" else ""
        val head = "HTTP/1.1 $code Test\r\n${redirect}Content-Length: ${answer.length}\r\nConnection: close\r\n\r\n"
        client.getOutputStream().write((head + answer).encodeToByteArray())
    }

    private fun InputStream.line(): String =
        generateSequence { read().takeIf { it >= 0 && it != '\n'.code } }.map { it.toChar() }.joinToString("").trimEnd()

    private fun InputStream.readFully(into: ByteArray) {
        var size = 0
        while (size < into.size) size += read(into, size, into.size - size).also { check(it > 0) { "cut off" } }
    }
}
