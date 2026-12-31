package enough.core.usage

import enough.core.web.withParents

/** Seconds used during one day, by [UsageKey]. */
class DayUsage(private val secondsByKey: Map<String, Long>) {
    /** Each site with all hosts that belong to it. Added up once, because there may be a thousand limits to check. */
    private val secondsBySite: Map<String, Long> by lazy {
        val totals = HashMap<String, Long>()
        for ((key, seconds) in secondsByKey) {
            if (!key.startsWith(UsageKey.SITE)) continue
            key.removePrefix(UsageKey.SITE).withParents().forEach { totals.merge(it, seconds, Long::plus) }
        }
        totals
    }

    fun ofApp(packageName: String): Long = secondsByKey[UsageKey.app(packageName)] ?: 0

    /** Time in all apps together. Sites and sections are part of it already. */
    fun ofAllApps(): Long = secondsByKey.filterKeys { it.startsWith(UsageKey.APP) }.values.sum()

    /**
     * Each visited host counts once, even when several of [sites] match it: a site that belongs to another one of them
     * is part of that one's time already.
     */
    fun ofSites(sites: Set<String>): Long =
        sites.filter { site -> site.withParents().drop(1).none(sites::contains) }.sumOf { secondsBySite[it] ?: 0 }

    companion object {
        val NONE = DayUsage(emptyMap())
    }
}
