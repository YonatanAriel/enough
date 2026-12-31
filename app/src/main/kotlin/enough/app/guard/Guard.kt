package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import enough.app.guard.cover.Messages
import enough.app.guard.cover.Pill
import enough.core.decide.Verdict
import enough.core.rules.Visit
import enough.core.screen.ClosestLimit
import enough.core.screen.Upcoming
import enough.core.time.DayWindow
import java.time.ZonedDateTime

/** Watches what is on the screen, counts its time and closes what the rules don't allow. Runs on the main thread. */
class Guard(private val service: AccessibilityService) {
    private val eyes = Eyes(service, onChange = ::look)
    private val files = Worker("files")
    private val time = TimeKeeper(service)
    private val timer = GuardTimer(::look)
    private val pill = Pill(service)
    private val messages = Messages(service, pill, onWindowCoverTap = ::closeAgain)
    private val closer = Closer(service, eyes.windows, eyes.inside, messages)
    private val reminders = Reminders(pill)
    private val blocks = BlockLog(time)
    private val status = StatusLine(service)
    private val widget = WidgetFeed(service)
    private val interruptions = Interruptions(service, onChange = ::look)
    private val screen = ScreenWatch(service, onChange = ::screenChanged, onOff = messages::hideAll)

    private var link: BroadcastReceiver? = null
    private var book: Rulebook? = null
    private var isRunning = false
    private var isWorking = false

    init {
        Faults.readBuild(service.applicationInfo)
    }

    fun start() {
        isRunning = true
        reload()
        time.start(onFilled = ::look)
        screen.start()
        interruptions.start()
        link = GuardLink.listen(service, isWorking = { isWorking }, onRulesChanged = ::reload)
        Log.i(TAG, "connected")
    }

    /** Each part stops by itself, so that one that fails can't keep the others alive. */
    fun stop() {
        isRunning = false
        safely("stop link") { link?.let(service::unregisterReceiver) }
        val parts = listOf(
            screen::stop, interruptions::stop, timer::cancel, messages::hideAll,
            time::stop, eyes::stop, closer::stop, files::stop,
        )
        parts.forEach { stopPart -> safely("stop", stopPart) }
    }

    fun onEvent(event: AccessibilityEvent) {
        eyes.remember(event)
        val isAboutWindows = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        if (!isAboutWindows) return
        trace { "hears ${AccessibilityEvent.eventTypeToString(event.eventType)}" }
        look()
        timer.lookAgainSoon()
    }

    /** Also runs at every unlock, because home screens and keyboards come and go. */
    private fun reload() = files.ask("read the rules", work = { Rulebook.read(service) }) { read ->
        book = read ?: return@ask
        Log.i(TAG, "rules read")
        status.follow(read.settings, read.rules)
        look()
    }

    private fun screenChanged() {
        look()
        if (screen.isInUse) reload()
    }

    private fun closeAgain() {
        closer.startOver()
        look()
    }

    /** The one place where everything comes together: what is open, for how long, and is it allowed. */
    private fun look() {
        val book = book ?: return
        if (!isRunning) return
        isWorking = safely("look") { if (screen.isInUse) look(book) else rest(book) } != null
        if (!isWorking) timer.nextIn(listOf(RETRY_MILLIS))
    }

    private fun rest(book: Rulebook) {
        trace { "rests, because the screen is off or locked" }
        time.switchTo(emptySet())
        eyes.rest()
        reminders.nudge(null, book)
        timer.nextIn(emptyList())
    }

    private fun look(book: Rulebook) {
        val open = eyes.look(book)
        trace { "sees ${eyes.visible}" + if (eyes.isWaitingForName) ", and something without a name yet" else "" }
        time.switchTo(open.flatMap { book.usageKeys(it.visit, it.isPrivate) }.toSet())

        val now = ZonedDateTime.now()
        val day = book.rules.dayStart.windowAt(now)
        val usage = time.usageDuring(day)
        val verdicts = open.associate { it.visit to book.decider.decide(it.visit, now, usage) }
        close(open, verdicts, book, day)

        val upcoming = Upcoming(verdicts.values.filterIsInstance<Verdict.Allowed>(), now)
        reminders.warn(upcoming, book)
        val closest = ClosestLimit.find(book.rules, verdicts.keys, now, usage)
        if (time.isLoaded) safely("widget") { widget.update(book.rules, usage, closest, day) }
        val front = eyes.visible.front?.takeIf { it !in book.protectedApps && it !in book.homeScreens }
        timer.nextIn(
            listOfNotNull(
                eyes.millisToNextLook(),
                closer.millisToNextStep(),
                upcoming.millisToNextLook(),
                reminders.nudge(front, book),
                status.update(closest, book.text),
            ),
        )
    }

    private fun close(open: List<OpenThing>, verdicts: Map<Visit, Verdict>, book: Rulebook, day: DayWindow) {
        val isInterrupted = interruptions.isActive
        val refused = verdicts.filter { (visit, verdict) ->
            verdict !is Verdict.Allowed && !book.protectedApps.isProtected(visit.app, interruptions.isCall)
        }
        if (isInterrupted) messages.hideCover()
        if (eyes.isWaitingForName) return
        if (refused.values.none { it is Verdict.Blocked }) {
            messages.hideCoverIfReplaced(eyes.visible.front, book.homeScreens)
        }

        closer.close(refused, eyes.visible, book, day.weekday, isInterrupted)
        open.forEach { thing -> refused[thing.visit]?.let { blocks.note(thing, it, book) } }
    }

    private companion object {
        const val RETRY_MILLIS = 1_000L
    }
}
