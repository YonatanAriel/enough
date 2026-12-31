package enough.core.web

import enough.core.rules.Section
import java.net.IDN
import java.util.Locale

/** The part of a web address that rules look at. The path is used for a moment and never stored. */
data class WebAddress(val host: String, val firstPathPart: String) {

    val section: Section?
        get() = Section.entries.firstOrNull { host.belongsTo(it.site) && firstPathPart in it.paths }

    companion object {
        private const val LONGEST_HOST = 253
        private val SCHEME = Regex("^([a-z][a-z0-9+.-]*)://")
        private val INVISIBLE = Regex("[\\u200B-\\u200F\\u202A-\\u202E\\u2060-\\u2069\\uFEFF]")
        private val HOST = Regex("^([a-z0-9_]([a-z0-9_-]*[a-z0-9_])?\\.)+[a-z0-9-]{2,}$")
        private val IPV4 = Regex("^\\d{1,3}(\\.\\d{1,3}){3}$")
        private val SHOWN_PREFIX = Regex("^(www|m|mobile|touch)\\.(?=.+\\..+)")

        /** Reads what a browser shows in its address bar. Returns null for searches and browser pages. */
        fun parse(shown: CharSequence?): WebAddress? {
            val text = shown?.toString()?.replace(INVISIBLE, "")?.trim()?.lowercase(Locale.ROOT).orEmpty()
            // An address never has a space in it. Words that were searched for can end in something like a host.
            if (text.any(Char::isWhitespace)) return null
            val scheme = SCHEME.find(text)?.groupValues?.get(1)
            if (scheme != null && scheme != "http" && scheme != "https") return null

            val address = text.replace(SCHEME, "")
            val authority = address.takeWhile { it !in "/?#" }
            val host = asciiHost(authority.substringAfterLast('@').substringBefore(':')) ?: return null
            val path = address.drop(authority.length).removePrefix("/").takeWhile { it !in "/?#" }
            return WebAddress(host, path)
        }

        /** True for a host in the form in which [parse] returns it. */
        fun isHost(text: String): Boolean =
            text.length <= LONGEST_HOST && (IPV4.matches(text) || HOST.matches(text) && !text.endsInNumber())

        private fun asciiHost(host: String): String? {
            if (host.isEmpty()) return null
            val ascii = runCatching { IDN.toASCII(host.trimEnd('.')) }.getOrNull() ?: return null
            return ascii.replace(SHOWN_PREFIX, "").takeIf(::isHost)
        }

        private fun String.endsInNumber() = substringAfterLast('.').all(Char::isDigit)
    }
}
