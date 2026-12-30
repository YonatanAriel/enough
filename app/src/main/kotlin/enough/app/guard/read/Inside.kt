package enough.app.guard.read

import enough.core.rules.Section

/** What is open inside an app: a website, a section, or neither. */
data class Inside(val host: String? = null, val section: Section? = null, val isPrivate: Boolean = false)
