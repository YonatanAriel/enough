package enough.app.guard

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import enough.app.data.AppSettings
import enough.app.data.Stores
import enough.app.guard.cover.Cover
import enough.app.guard.cover.CoverText
import enough.app.guard.cover.Pill
import enough.app.guard.read.EventFilter
import enough.app.guard.read.InsideReader
import enough.app.guard.read.WindowReader
import enough.app.system.InstalledApps
import enough.app.system.speaking
import enough.core.decide.Decider
import enough.core.decide.Verdict
import enough.core.rules.RuleSet
import enough.core.rules.Visit
import enough.core.screen.VisibleApps
import enough.core.usage.UsageKey

/** Watches what is on the screen, counts its time and closes what the rules don't allow. Runs on the main thread. */
class Guard(private val service: AccessibilityService) {
    private val stores = Stores(service)
    private val apps = InstalledApps(service)
    private val windows = WindowReader(service)
    private val inside = InsideReader()
    private val events = EventFilter(service)
    private val time = TimeKeeper(service)
    private val timer = GuardTimer(::check)
    private val cover = Cover(service)
    private val pill = Pill(service)
    private val exits = Exits(service)
    private val status = StatusNotification(service)
    private val screen = ScreenWatch(service, onChange = ::check, onOff = cover::hide)
    private var link: BroadcastReceiver? = null

    private var settings = AppSettings()
    private var ruleSet = RuleSet()
    private var decider = Decider(ruleSet)
    private var visible = VisibleApps.NOTHING
    private var homeScreens = emptySet<String>()

    fun start() {
        homeScreens = apps.homeScreens()
        time.start(onFilled = ::check)
        screen.start()
        link = GuardLink.listen(service, onRulesChanged = ::reload)
        reload()
        Log.i(TAG, "connected")
    }

    fun stop() {
        link?.let(service::unregisterReceiver)
        link = null
        timer.cancel()
        screen.stop()
        cover.hide()
        pill.hide()
        time.stop()
    }

    fun onEvent(event: AccessibilityEvent) {
        windows.remember(event)
        inside.remember(event)
        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED, AccessibilityEvent.TYPE_WINDOWS_CHANGED -> check()
            else -> timer.soon()
        }
    }

    private fun reload() {
        settings = stores.settings
        ruleSet = stores.rules
        decider = Decider(ruleSet)
        status.show(settings, isOn = !ruleSet.paused)
        check()
    }

    /** The one place where everything comes together: what is visible, how long, and is it allowed. */
    private fun check() {
        visible = windows.visibleApps() ?: visible
        cover.hideIfReplaced(visible.front, homeScreens)
        events.follow(visible.front, ruleSet)

        val visits = if (screen.isInUse) visits() else emptyList()
        time.switchTo(visits.flatMap(UsageKey::of).toSet())

        val now = time.now()
        val usage = time.usageDuring(ruleSet.dayStart.windowAt(now))
        val verdicts = visits.associateWith { decider.decide(it, now, usage) }
        verdicts.forEach { (visit, verdict) -> act(visit, verdict) }
        timer.schedule(verdicts.values.filterIsInstance<Verdict.Allowed>(), now, onWarning = ::warn)
    }

    private fun visits(): List<Visit> =
        visible.all.filterNot { it == service.packageName || it in homeScreens }.map { app ->
            if (app == visible.front) inside.visit(app, windows.rootOf(app), settings.recordSites) else Visit(app)
        }

    private fun act(visit: Visit, verdict: Verdict) {
        when (verdict) {
            is Verdict.Allowed -> Unit
            is Verdict.SectionBlocked -> leaveSection(verdict)
            is Verdict.Blocked -> close(visit, verdict)
        }
    }

    private fun close(visit: Visit, verdict: Verdict.Blocked) {
        if (visit.app in visible.floating) {
            exits.closeFloating(windows.floatingWindowOf(visit.app))
            return
        }
        val isSite = visit.host != null && visit.app !in verdict.rule.apps
        if (cover.show(visit, texts().blocked(visit, verdict, isSite), verdict.rule.id)) {
            time.recordBlock(visit, verdict)
        }
        if (isSite) exits.openCleanTab(visit.app) else exits.goHome()
    }

    private fun leaveSection(verdict: Verdict.SectionBlocked) {
        pill.show(texts().section(verdict.section))
        exits.goBack()
        timer.soon()
    }

    private fun warn(rule: enough.core.rules.Rule) {
        if (settings.warnBeforeLimit) pill.show(texts().warning(rule), vibrate = true)
    }

    private fun texts() = CoverText(service.speaking(settings.language), apps)

    private companion object {
        const val TAG = "Guard"
    }
}
