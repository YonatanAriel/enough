package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import enough.app.guard.read.EventFilter
import enough.app.guard.read.InsideWatch
import enough.app.guard.read.WindowReader
import enough.core.rules.Visit
import enough.core.screen.BesideWatch
import enough.core.screen.VisibleApps

/** Sees which apps are open, and what is open inside them. */
class Eyes(private val service: AccessibilityService, onChange: () -> Unit) {
    val windows = WindowReader(service, onOwnerAnswer = onChange)
    val inside = InsideWatch(windows, onChange)
    private val events = EventFilter(service)
    private val beside = BesideWatch()

    /** A new app is in front and hasn't said its name yet. Until it does, [visible] is what was there before. */
    var isWaitingForName = false
        private set

    var visible = VisibleApps.NOTHING
        private set

    fun remember(event: AccessibilityEvent) {
        windows.remember(event)
        inside.remember(event)
    }

    /** Everything open that isn't a home screen or this app itself. */
    fun look(book: Rulebook): List<OpenThing> {
        val seen = windows.visibleApps()
        isWaitingForName = seen?.isFrontUnknown == true && windows.isNameOnItsWay
        val usable = seen?.takeUnless { isWaitingForName } ?: visible
        visible = beside.settle(usable, book.homeScreens, SystemClock.uptimeMillis())
        val apps = visible.all - book.homeScreens - service.packageName
        val readable = apps.filterTo(HashSet()) { it !in visible.floating && book.lookInside.isNeeded(it) }
        inside.follow(readable)
        events.hearInside(readable.isNotEmpty())
        return apps.map { app ->
            val found = inside[app]
            OpenThing(Visit(app, found.host, found.section), found.isPrivate)
        }
    }

    /** Stops reading while nobody can see the screen. */
    fun rest() {
        inside.follow(emptySet())
        events.hearInside(false)
    }

    /** When it's worth looking again because two apps are changing places, or one still has to say its name. */
    fun millisToNextLook(): Long? = listOfNotNull(
        BesideWatch.SETTLE_MILLIS.takeIf { beside.isUnsettled },
        windows.millisToNextQuestion(),
    ).minOrNull()

    fun stop() {
        inside.stop()
        windows.stop()
    }
}
