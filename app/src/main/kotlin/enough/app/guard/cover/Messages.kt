package enough.app.guard.cover

import android.accessibilityservice.AccessibilityService
import enough.app.guard.Target
import enough.app.guard.isSiteOf
import enough.core.decide.Verdict
import enough.core.rules.Visit
import enough.core.screen.Box
import enough.core.screen.ExitPlan
import enough.core.screen.ExitStep
import java.time.DayOfWeek

/** Tells the owner why something closes, in the way that fits the place: a full cover, a small one, or a pill. */
class Messages(service: AccessibilityService, private val pill: Pill, onWindowCoverTap: () -> Unit) {
    private val cover = Cover(service)
    private val windowCover = WindowCover(service, onWindowCoverTap)

    /** While [isInterrupted] by a call or an alarm, nothing big may be shown. */
    fun explain(
        visit: Visit,
        verdict: Verdict,
        target: Target,
        step: ExitStep?,
        text: CoverText,
        day: DayOfWeek,
        isInterrupted: Boolean,
    ) = when {
        verdict is Verdict.SectionBlocked -> pill.show(text.section(verdict.section))
        verdict !is Verdict.Blocked || step == ExitStep.COVER_WINDOW -> Unit
        isInterrupted || target.plan == ExitPlan.FLOATING_VIDEO -> pill.show(text.closed(visit))
        step == ExitStep.BACK -> Unit
        else -> cover.show(visit.app, text.blocked(visit, verdict, visit.isSiteOf(verdict), day), verdict.rule.id)
    }

    fun coverWindow(window: Box, message: String, hasHandle: Boolean) = windowCover.show(window, message, hasHandle)

    fun uncoverWindow() = windowCover.hide()

    fun hideCover() = cover.hide()

    fun hideCoverIfReplaced(front: String?, homeScreens: Set<String>) = cover.hideIfReplaced(front, homeScreens)

    fun hideAll() {
        cover.hide()
        windowCover.hide()
        pill.hide()
    }
}
