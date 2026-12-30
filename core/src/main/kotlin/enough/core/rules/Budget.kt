package enough.core.rules

import enough.core.usage.DayUsage
import enough.core.web.Browsers
import enough.core.web.belongsTo

/** Apps and sites whose time is added up against one daily limit. */
data class Budget(val apps: Set<String>, val sites: Set<String>) {

    fun covers(visit: Visit): Boolean =
        visit.app in apps || (visit.host != null && sites.any(visit.host::belongsTo))

    /** Everything [other] counts is counted here too. */
    fun includes(other: Budget): Boolean =
        apps.containsAll(other.apps) && other.sites.all { site -> sites.any(site::belongsTo) }

    /**
     * A site visit is already part of its browser's time. When the browser is counted too, only site time that the
     * browser's own time can't explain is added.
     */
    fun usedSeconds(usage: DayUsage): Long {
        val (browsers, others) = apps.partition(Browsers::isBrowser)
        return others.sumOf(usage::ofApp) + maxOf(browsers.sumOf(usage::ofApp), usage.ofSites(sites))
    }
}
