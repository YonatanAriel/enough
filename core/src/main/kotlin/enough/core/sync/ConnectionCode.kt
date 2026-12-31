package enough.core.sync

import java.net.URI
import java.net.URISyntaxException
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** The owner's own server: where it is, and the key that lets this phone write to it. */
data class Connection(val url: String, val key: String) {
    val address: String get() = addressOf(url)

    /** Never shows the key, also not in a crash report. */
    override fun toString() = "Connection($url)"

    companion object {
        /** What the owner is shown: all of it but `https://`, because several servers may share one host. */
        fun addressOf(url: String): String = url.substringAfter("://")
    }
}

/** The text the server shows after it was set up: base64url of `{"url":"https://…","key":"…"}`. */
object ConnectionCode {
    private const val LONGEST_CODE = 4096
    private val KEY = Regex("[A-Za-z0-9._~+/-]{16,512}=*")
    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    private class Content(val url: String, val key: String)

    /** Returns null for anything but a complete code for an https address. */
    fun read(code: String): Connection? {
        val text = code.filterNot(Char::isWhitespace).trimEnd('=')
        if (text.length > LONGEST_CODE) return null
        return try {
            val decoded = Base64.getUrlDecoder().decode(text).decodeToString()
            val content = json.decodeFromString(Content.serializer(), decoded)
            val url = safeUrl(content.url)
            if (url != null && KEY.matches(content.key)) Connection(url, content.key) else null
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /**
     * Only a plain https address: no user name in it, no question mark, nothing after a hash. Other letters than ASCII
     * are spelled out, so that none of them can hide or turn around what the owner is shown.
     */
    private fun safeUrl(url: String): String? {
        val address = try {
            URI(url.trim())
        } catch (_: URISyntaxException) {
            return null
        }
        val isPlain = address.rawUserInfo == null && address.rawQuery == null && address.rawFragment == null
        val isSafe = address.scheme.equals("https", ignoreCase = true) && !address.host.isNullOrEmpty() && isPlain
        return if (isSafe) address.normalize().toASCIIString().trimEnd('/') else null
    }
}
