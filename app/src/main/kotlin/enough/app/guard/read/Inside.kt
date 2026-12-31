package enough.app.guard.read

import enough.core.rules.Section

/** What is open inside an app: a website, a section, or neither. */
data class Inside(val host: String? = null, val section: Section? = null, val isPrivate: Boolean = false) {
    /** Written to a developer's log, where the address of a private page has no business. */
    override fun toString() = if (isPrivate) "a private page" else "host $host, section $section"
}
