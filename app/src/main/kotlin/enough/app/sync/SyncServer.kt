package enough.app.sync

import android.os.SystemClock
import android.util.Log
import enough.core.sync.Connection
import enough.core.sync.SyncBody
import enough.core.sync.SyncJson
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.HttpURLConnection.HTTP_FORBIDDEN
import java.net.HttpURLConnection.HTTP_OK
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import java.net.HttpURLConnection.HTTP_UNAVAILABLE
import java.net.SocketTimeoutException
import java.net.URI
import java.net.URL
import java.util.Timer
import javax.net.ssl.HttpsURLConnection
import kotlin.concurrent.timerTask

/** Talks to the owner's server. Each call returns what went wrong, or null when the server said yes. */
class SyncServer(
    private val connection: Connection,
    private val mostMillis: Long = MOST_MILLIS,
    private val open: (URL) -> HttpURLConnection = { it.openConnection() as HttpsURLConnection },
) {
    fun send(body: SyncBody): SyncProblem? = call("POST", "/v1/sync", SyncJson.encode(body).encodeToByteArray())

    fun deleteData(): SyncProblem? = call("DELETE", "/v1/data")

    private fun call(method: String, path: String, body: ByteArray? = null): SyncProblem? = try {
        val endsAt = SystemClock.elapsedRealtime() + mostMillis
        val request = open(URI(connection.url + path).toURL())
        val clock = Timer("sync clock", true).apply { schedule(timerTask { request.disconnect() }, mostMillis) }
        try {
            request.prepare(method)
            body?.let { request.fill(it) }
            request.problem(endsAt)
        } finally {
            clock.cancel()
            request.disconnect()
        }
    } catch (failure: IOException) {
        Log.i(TAG, "no answer: ${failure.javaClass.simpleName}")
        SyncProblem.UNREACHABLE
    }

    /** Redirects aren't followed, because the key would travel along to wherever they lead. */
    private fun HttpURLConnection.prepare(method: String) {
        requestMethod = method
        instanceFollowRedirects = false
        useCaches = false
        connectTimeout = CONNECT_MILLIS
        readTimeout = READ_MILLIS
        setRequestProperty("Authorization", "Bearer ${connection.key}")
        setRequestProperty("Accept", JSON)
        // Android would tell the phone's model and version here.
        setRequestProperty("User-Agent", "Enough")
    }

    private fun HttpURLConnection.fill(body: ByteArray) {
        doOutput = true
        setRequestProperty("Content-Type", JSON)
        setFixedLengthStreamingMode(body.size)
        outputStream.use { it.write(body) }
    }

    private fun HttpURLConnection.problem(endsAt: Long): SyncProblem? = when (val code = responseCode) {
        HTTP_OK -> if (SyncJson.isAccepted(inputStream.use { start(it, endsAt) })) null else SyncProblem.UNREACHABLE
        HTTP_UNAUTHORIZED, HTTP_FORBIDDEN -> SyncProblem.REFUSED
        HTTP_TOO_MANY_REQUESTS, HTTP_UNAVAILABLE -> SyncProblem.FULL_FOR_TODAY
        else -> SyncProblem.UNREACHABLE.also { Log.i(TAG, "answer $code") }
    }

    /** A yes is short. Anything longer isn't one and isn't worth reading. */
    private fun start(stream: InputStream, endsAt: Long): String {
        val buffer = ByteArray(LONGEST_ANSWER)
        var size = 0
        while (size < buffer.size) {
            val count = stream.read(buffer, size, buffer.size - size)
            if (count < 0) break
            if (SystemClock.elapsedRealtime() > endsAt) throw SocketTimeoutException("answer too slow")
            size += count
        }
        return buffer.decodeToString(0, size)
    }

    private companion object {
        const val TAG = "Sync"
        const val JSON = "application/json"
        const val HTTP_TOO_MANY_REQUESTS = 429
        const val CONNECT_MILLIS = 15_000
        const val READ_MILLIS = 30_000

        /** For everything together. A server that sends a letter now and then could hold the line forever. */
        const val MOST_MILLIS = 60_000L
        const val LONGEST_ANSWER = 4096
    }
}
