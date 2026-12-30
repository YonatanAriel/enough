package enough.core.web

/** Chooses the page that a browser is sent to in place of a blocked one. */
object CleanPage {
    /** Places to search from, so that the browser is of use at once. The last one is reserved for examples. */
    private val hosts = listOf("google.com", "duckduckgo.com", "bing.com", "example.com")

    /** Never one that belongs to [blockable], because then the clean page itself would be closed. */
    fun outside(blockable: Set<String>): String {
        val host = hosts.firstOrNull { host -> blockable.none(host::belongsTo) } ?: hosts.last()
        return "https://www.$host/"
    }
}
