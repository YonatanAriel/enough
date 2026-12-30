package enough.core.rules

import enough.core.web.CompanionSites
import kotlinx.serialization.Serializable

/** Apps and websites that are limited together, by minutes per day, by hours, or both. */
@Serializable
data class Rule(
    val id: String,
    val name: String,
    val enabled: Boolean = true,
    val apps: Set<String> = emptySet(),
    val sites: Set<String> = emptySet(),
    val includeCompanionSites: Boolean = true,
    val limit: DailyLimit? = null,
    val blockedHours: List<BlockedHours> = emptyList(),
) {
    /** The chosen sites, plus the sites of the chosen apps. */
    val allSites: Set<String>
        get() = if (includeCompanionSites) sites + apps.flatMap(CompanionSites::of) else sites

    /** What each daily limit of this rule is counted against. */
    val budgets: List<Budget>
        get() = when {
            limit == null -> emptyList()
            limit.shared -> listOf(Budget(apps, allSites))
            else -> apps.map { Budget(setOf(it), companionsOf(it)) } + sites.map { Budget(emptySet(), setOf(it)) }
        }

    private fun companionsOf(app: String) = if (includeCompanionSites) CompanionSites.of(app) else emptySet()
}
