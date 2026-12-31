package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent
import enough.app.guard.read.EventFilter
import enough.app.guard.read.FrontFromDiary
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
    private val diary = FrontFromDiary(service, onAnswer = onChange)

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
        if (isWaitingForName) diary.forget()
        val usable = seen?.takeUnless { isWaitingForName }?.withFrontNamed(book) ?: visible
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

    /**
     * A window that had enough time and still hasn't said its name is looked up in Android's diary. An app that is seen
     * elsewhere on the screen isn't the one that is missing, and one that is never closed isn't worth a guess.
     */
    private fun VisibleApps.withFrontNamed(book: Rulebook): VisibleApps {
        if (!isFrontUnknown) return also { diary.forget() }
        val name = diary.name()?.takeIf { it !in all && it !in book.protectedApps } ?: return this
        return copy(front = name)
    }

    /** Stops reading while nobody can see the screen. */
    fun rest() {
        inside.follow(emptySet())
        events.hearInside(false)
        diary.forget()
    }

    /** When it's worth looking again because two apps are changing places, or one still has to say its name. */
    fun millisToNextLook(): Long? = listOfNotNull(
        beside.millisToSettle,
        windows.millisToNextQuestion(),
    ).minOrNull()

    fun stop() {
        inside.stop()
        windows.stop()
        diary.stop()
    }
}
