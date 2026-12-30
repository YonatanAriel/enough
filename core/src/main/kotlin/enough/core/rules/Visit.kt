package enough.core.rules

/** What is on the screen: an app, and the website or section open inside it when known. */
data class Visit(val app: String, val host: String? = null, val section: Section? = null)
