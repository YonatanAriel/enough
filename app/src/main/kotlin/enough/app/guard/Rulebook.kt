package enough.app.guard

import android.content.Context
import enough.app.data.AppSettings
import enough.app.data.Stores
import enough.app.guard.cover.CoverText
import enough.app.guard.read.ProtectedAppsFinder
import enough.app.system.InstalledApps
import enough.app.system.speaking
import enough.core.decide.Decider
import enough.core.rules.RuleSet
import enough.core.rules.Section
import enough.core.rules.Visit
import enough.core.screen.LookInside
import enough.core.screen.ProtectedApps
import enough.core.usage.UsageKey
import enough.core.web.CleanPage
import enough.core.web.SiteRecord

/** The rules and settings now in force, with everything worked out that doesn't change between two looks. */
class Rulebook(
    val rules: RuleSet,
    val settings: AppSettings,
    val text: CoverText,
    val homeScreens: Set<String>,
    val protectedApps: ProtectedApps,
) {
    val decider = Decider(rules)
    val lookInside = LookInside(rules, settings.recordSites)
    private val ruleSites = rules.activeRules.flatMap { it.allSites }.toSet()
    val cleanPage = CleanPage.outside(ruleSites)

    /**
     * The names under which the time of [visit] is kept. A section of a website counts as that website only. Otherwise
     * it would still tell about pages that aren't recorded.
     */
    fun usageKeys(visit: Visit, isPrivate: Boolean): Set<String> = UsageKey.of(
        visit.copy(host = recorded(visit, isPrivate), section = visit.section.takeIf { visit.host == null }),
    )

    /** The name under which a closed section is kept, or null when nothing may be. */
    fun sectionBlockKey(visit: Visit, section: Section, isPrivate: Boolean): String? =
        if (visit.host == null) UsageKey.section(section) else recorded(visit, isPrivate)?.let(UsageKey::site)

    fun blockKey(visit: Visit, isSite: Boolean, isPrivate: Boolean): String =
        recorded(visit, isPrivate)?.takeIf { isSite }?.let(UsageKey::site) ?: UsageKey.app(visit.app)

    private fun recorded(visit: Visit, isPrivate: Boolean): String? =
        visit.host?.let { SiteRecord.nameFor(it, isPrivate || !settings.recordSites, ruleSites) }

    companion object {
        /** Reads files and asks Android about its apps, so never call this on the main thread. */
        fun read(context: Context): Rulebook {
            val stores = Stores(context)
            val apps = InstalledApps(context)
            val settings = stores.settings
            return Rulebook(
                rules = stores.rules,
                settings = settings,
                text = CoverText(context.speaking(settings.language), apps),
                homeScreens = apps.homeScreens(),
                protectedApps = ProtectedAppsFinder(context).find(),
            )
        }
    }
}
