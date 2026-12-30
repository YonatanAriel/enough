package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.util.Log
import enough.app.guard.cover.CoverText
import enough.app.guard.cover.Messages
import enough.app.guard.read.InsideWatch
import enough.app.guard.read.WindowReader
import enough.app.guard.read.box
import enough.core.decide.Verdict
import enough.core.rules.Visit
import enough.core.screen.ExitPlan
import enough.core.screen.ExitStep
import enough.core.screen.Exiting
import enough.core.screen.VisibleApps
import java.time.DayOfWeek

/** Gets what isn't allowed off the screen, step by step. */
class Closer(
    service: AccessibilityService,
    private val windows: WindowReader,
    private val inside: InsideWatch,
    private val messages: Messages,
) {
    private val exits = Exits(service)
    private val exiting = Exiting()

    /** Call on every look, also when nothing is [refused], so that finished work is forgotten. */
    fun close(
        refused: Map<Visit, Verdict>,
        visible: VisibleApps,
        text: CoverText,
        day: DayOfWeek,
        isInterrupted: Boolean,
    ) {
        val now = SystemClock.uptimeMillis()
        val targets = refused.mapValues { (visit, verdict) -> Target.of(visit, verdict, visible) }
        exiting.keepOnly(targets.values.toSet(), now)

        targets.forEach { (visit, target) ->
            val step = if (isStale(target)) null else exiting.next(target, target.plan, now)
            val current = exiting.current(target)
            // The message comes first: a full cover also hides the app while it closes.
            safely("explain") {
                messages.explain(visit, refused.getValue(visit), target, current, text, day, isInterrupted)
            }
            step?.let { safely("$it") { take(it, target) } }
            if (current == ExitStep.COVER_WINDOW) safely("cover window") { coverWindow(target, text.closed(visit)) }
        }
        if (targets.values.none { exiting.current(it) == ExitStep.COVER_WINDOW }) messages.uncoverWindow()
    }

    fun millisToNextStep(): Long? = exiting.millisToNext(SystemClock.uptimeMillis())

    fun startOver() = exiting.startOver()

    fun stop() = exits.stop()

    /** After a step inside an app, only what was read since then says whether it worked. */
    private fun isStale(target: Target): Boolean {
        val steppedAt = exiting.lastStepAt(target) ?: return false
        return target.isInside && !inside.wasReadSince(target.app, steppedAt + LEAVING_MILLIS)
    }

    private fun take(step: ExitStep, target: Target) {
        Log.i(TAG, "step $step")
        when (step) {
            ExitStep.HOME -> exits.goHome()
            ExitStep.BACK -> {
                // Back goes to the window that has the focus, and that must not be our own cover.
                messages.hideCover()
                exits.goBack()
            }
            ExitStep.DISMISS -> windows.floatingWindowOf(target.app)?.let(exits::closeFloating)
            ExitStep.CLEAN_TAB -> {
                inside.forgetPage(target.app)
                exits.openCleanTab(target.app)
            }
            ExitStep.RESTART_APP -> exits.restart(target.app)
            ExitStep.COVER_WINDOW -> messages.hideCover()
        }
        if (target.isInside) inside.confirm(target.app, target.plan.pauseMillis)
    }

    private fun coverWindow(target: Target, message: String) {
        val isFloating = target.plan == ExitPlan.FLOATING_VIDEO
        val window = if (isFloating) windows.floatingWindowOf(target.app) else windows.windowOf(target.app)
        window?.let { messages.coverWindow(it.box(), message, hasHandle = !isFloating) }
    }

    private companion object {
        /** An app needs about this long to draw the screen before. */
        const val LEAVING_MILLIS = 400L
    }
}
