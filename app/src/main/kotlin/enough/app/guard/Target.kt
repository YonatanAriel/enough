package enough.app.guard

import enough.core.decide.Verdict
import enough.core.rules.Visit
import enough.core.screen.ExitPlan
import enough.core.screen.VisibleApps
import enough.core.web.Browsers

/** One thing that has to leave the screen. [plan] says how. */
data class Target(val app: String, val site: String?, val plan: ExitPlan) {

    /** What is left after a step can only be seen by looking inside the app. */
    val isInside: Boolean get() = plan == ExitPlan.SITE || plan == ExitPlan.SECTION || plan == ExitPlan.SITE_SECTION

    companion object {
        fun of(visit: Visit, verdict: Verdict, visible: VisibleApps): Target = when {
            verdict is Verdict.SectionBlocked && Browsers.isBrowser(visit.app) ->
                Target(visit.app, visit.host, ExitPlan.SITE_SECTION)

            verdict is Verdict.SectionBlocked -> Target(visit.app, null, ExitPlan.SECTION)
            visit.isSiteOf(verdict) -> Target(visit.app, visit.host, ExitPlan.SITE)
            visit.app in visible.floating - visible.beside - setOfNotNull(visible.front) ->
                Target(visit.app, null, ExitPlan.FLOATING_VIDEO)
            visit.app in visible.small -> Target(visit.app, null, ExitPlan.SMALL_APP)
            else -> Target(visit.app, null, ExitPlan.APP)
        }
    }
}

/** True when the website is refused, and not the browser it is open in. */
fun Visit.isSiteOf(verdict: Verdict) = verdict is Verdict.Blocked && host != null && app !in verdict.rule.apps
