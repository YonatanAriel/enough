package enough.app.guard

import android.app.Service
import enough.app.R
import enough.app.data.AppSettings
import enough.app.guard.cover.CoverText
import enough.app.system.speaking
import enough.core.rules.RuleSet
import enough.core.screen.ClosestLimit

/** Decides what the status notification says. */
class StatusLine(private val service: Service) {
    private val notification = StatusNotification(service)
    private var isWanted = false
    private var blockingIsOn = ""

    /** Call when the rules or the settings changed. */
    fun follow(settings: AppSettings, rules: RuleSet) {
        val texts = service.speaking(settings.language)
        isWanted = settings.showStatus && !rules.paused
        blockingIsOn = texts.getString(R.string.status_title)
        notification.createChannel(texts.getString(R.string.status_channel))
        if (!isWanted) notification.hide() else if (!notification.isShown) notification.show(blockingIsOn)
    }

    /** Shows the time left of [limit]. Returns when the text will be out of date, or null when it won't be. */
    fun update(limit: ClosestLimit?, text: CoverText): Long? {
        if (!isWanted) return null
        notification.show(limit?.let(text::timeLeft) ?: blockingIsOn)
        return limit?.takeIf { it.isRunning }?.let { (it.secondsLeft - 1) % 60 * 1000 + 1000 }
    }
}
