package enough.core.usage

import enough.core.web.belongsTo

/** Seconds used during one day, by [UsageKey]. */
class DayUsage(private val secondsByKey: Map<String, Long>) {

    fun ofApp(packageName: String): Long = secondsByKey[UsageKey.app(packageName)] ?: 0

    /** Each visited host counts once, even when several of [sites] match it. */
    fun ofSites(sites: Set<String>): Long =
        if (sites.isEmpty()) 0 else secondsByKey.entries.sumOf { (key, seconds) ->
            val host = key.removePrefix(UsageKey.SITE)
            if (key.startsWith(UsageKey.SITE) && sites.any(host::belongsTo)) seconds else 0
        }

    companion object {
        val NONE = DayUsage(emptyMap())
    }
}
