package enough.core.web

import enough.core.rules.Section
import java.net.IDN
import java.util.Locale

/** The part of a web address that rules look at. The path is used for a moment and never stored. */
data class WebAddress(val host: String, val firstPathPart: String) {

    val section: Section?
        get() = Section.entries.firstOrNull { host.belongsTo(it.site) && firstPathPart in it.paths }

    companion object {
        private val SCHEME = Regex("^([a-z][a-z0-9+.-]*)://")
        private val INVISIBLE = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u2069\\uFEFF]")
        private val HOST = Regex("^([a-z0-9_]([a-z0-9_-]*[a-z0-9_])?\\.)+[a-z0-9-]{2,}$")
        private val IPV4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        private val SHOWN_PREFIX = Regex("^(www|m|mobile|touch)\\.(?=.+\\..+)")

        /** Reads what a browser shows in its address bar. Returns null for searches and browser pages. */
        fun parse(shown: CharSequence?): WebAddress? {
            val text = shown?.toString()?.replace(INVISIBLE, "")?.trim()?.lowercase(Locale.ROOT).orEmpty()
            val scheme = SCHEME.find(text)?.groupValues?.get(1)
            if (scheme != null && scheme != "http" && scheme != "https") return null

            val address = text.replace(SCHEME, "")
            val authority = address.takeWhile { it !in "/?#" }
            val host = asciiHost(authority.substringAfterLast('@').substringBefore(':')) ?: return null
            val path = address.drop(authority.length).removePrefix("/").takeWhile { it !in "/?#" }
            return WebAddress(host, path)
        }

        private fun asciiHost(host: String): String? {
            if (host.isEmpty() || host.any(Char::isWhitespace)) return null
            val ascii = runCatching { IDN.toASCII(host.trimEnd('.')) }.getOrNull() ?: return null
            if (IPV4.matches(ascii)) return ascii
            return ascii.replace(SHOWN_PREFIX, "").takeIf { HOST.matches(it) && !it.substringAfterLast('.').isNumber() }
        }

        private fun String.isNumber() = all(Char::isDigit)
    }
}
