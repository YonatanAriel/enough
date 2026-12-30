package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.util.Log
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
        book: Rulebook,
        day: DayOfWeek,
        isInterrupted: Boolean,
    ) {
        val now = SystemClock.uptimeMillis()
        val targets = refused.mapValues { (visit, verdict) -> Target.of(visit, verdict, visible) }
        exiting.keepOnly(targets.values.toSet(), now)

        targets.forEach { (visit, target) ->
            val step = if (isStale(target, now)) null else exiting.next(target, target.plan, now)
            val current = exiting.current(target)
            // The message comes first: a full cover also hides the app while it closes.
            safely("explain") {
                messages.explain(visit, refused.getValue(visit), target, current, book.text, day, isInterrupted)
            }
            step?.let { safely("$it") { take(it, target, book.cleanPage) } }
            if (current == ExitStep.COVER_WINDOW) {
                safely("cover window") { coverWindow(target, book.text.closed(visit)) }
            }
        }
        if (targets.values.none { exiting.current(it) == ExitStep.COVER_WINDOW }) messages.uncoverWindow()
    }

    fun millisToNextStep(): Long? = exiting.millisToNext(SystemClock.uptimeMillis())

    fun startOver() = exiting.startOver()

    fun stop() = exits.stop()

    /**
     * Inside an app, only a look since a step had its time says whether the step worked. Events lead to other looks,
     * which come too soon to tell, so the right one is asked for again until it has been.
     */
    private fun isStale(target: Target, now: Long): Boolean {
        val dueAt = exiting.nextAt(target) ?: return false
        if (!target.isInside || inside.wasReadSince(target.app, dueAt)) return false
        inside.confirm(target.app, (dueAt - now).coerceAtLeast(0))
        return true
    }

    private fun take(step: ExitStep, target: Target, cleanPage: String) {
        Log.i(TAG, "step $step")
        when (step) {
            ExitStep.HOME -> exits.goHome()
            ExitStep.BACK -> {
                // Back goes to the window that has the focus, and that must not be our own cover.
                messages.hideCover()
                exits.goBack()
            }
            ExitStep.DISMISS -> dismiss(target.app)
            ExitStep.CLEAN_TAB -> {
                inside.leavePage(target.app)
                exits.openCleanTab(target.app, cleanPage)
            }
            ExitStep.RESTART_APP -> exits.restart(target.app)
            ExitStep.COVER_WINDOW -> {
                messages.hideCover()
                // A window that is still on its way to its corner refuses. By now it has arrived.
                if (target.plan == ExitPlan.FLOATING_VIDEO) dismiss(target.app)
            }
        }
    }

    private fun dismiss(app: String) = windows.floatingWindowOf(app)?.let(exits::closeFloating)

    private fun coverWindow(target: Target, message: String) {
        val isFloating = target.plan == ExitPlan.FLOATING_VIDEO
        val window = if (isFloating) windows.floatingWindowOf(target.app) else windows.windowOf(target.app)
        window?.let { messages.coverWindow(it.box(), message, hasHandle = !isFloating) }
    }
}
