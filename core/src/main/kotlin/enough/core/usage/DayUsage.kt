package enough.core.usage

import enough.core.web.belongsTo

/** Seconds used during one day, by [UsageKey]. */
class DayUsage(private val secondsByKey: Map<String, Long>) {

    fun ofApp(packageName: String): Long = secondsByKey[UsageKey.app(packageName)] ?: 0

    /** Time in all apps together. Sites and sections are part of it already. */
    fun ofAllApps(): Long = secondsByKey.filterKeys { it.startsWith(UsageKey.APP) }.values.sum()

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
