package enough.app.health.setup

import android.content.Context
import android.content.Intent
import enough.app.R
import enough.app.health.Disclosure
import enough.app.health.SetupStep
import enough.app.health.SetupStep.State
import enough.app.health.setup.StepText.ACCESSIBILITY
import enough.app.health.setup.StepText.AUTOSTART
import enough.app.health.setup.StepText.BATTERY
import enough.app.health.setup.StepText.FIRST_TRY
import enough.app.health.setup.StepText.LOCK
import enough.app.health.setup.StepText.NEW_WINDOWS
import enough.app.health.setup.StepText.NOTIFICATIONS
import enough.app.health.setup.StepText.PAUSE
import enough.app.health.setup.StepText.RESTRICTED
import enough.app.health.setup.StepText.USAGE_ACCESS
import enough.core.phone.Certainty
import enough.core.phone.PhoneSetting

/**
 * Everything this phone has to allow, in the order in which it works. Read again each time the owner returns.
 * [context] speaks the app's language; names of settings follow the phone's.
 */
class SetupSteps(private val context: Context) {
    private val system = PhoneReader.system()
    private val guide = PhoneReader.guide(context)
    private val phoneIsHebrew = PhoneReader.language(context).language in HEBREW
    private val states = PermissionStates(context, system)
    private val pages = SettingsPages(context)

    fun all(): List<SetupStep> = accessibility() + listOfNotNull(
        step(USAGE_ACCESS, PhoneSetting.USAGE_ACCESS, states.usageAccess(), pages.usageAccess())
            ?.copy(disclosure = Disclosure.USAGE_ACCESS),
        step(NOTIFICATIONS, PhoneSetting.NOTIFICATIONS, states.notifications(), pages.notifications()),
    ) + if (system.isXiaomi) xiaomiOnly() else otherPhones()

    /**
     * An app that didn't come from a store is refused at first, and only that refusal makes the phone offer the
     * permission to try again. So the way there and back is two more steps.
     */
    private fun accessibility(): List<SetupStep> {
        val page = pages.accessibility()
        val turnOn = step(ACCESSIBILITY, PhoneSetting.ACCESSIBILITY, states.accessibility(), page, isRequired = true)
            ?.copy(disclosure = Disclosure.ACCESSIBILITY)
        if (!states.mayBeRestricted()) return listOfNotNull(turnOn)

        val isAllowed = states.restrictedSettings()
        val firstTry = step(FIRST_TRY, PhoneSetting.ACCESSIBILITY, isAllowed, page)
            ?.copy(disclosure = Disclosure.ACCESSIBILITY)
        val allow = step(RESTRICTED, PhoneSetting.RESTRICTED_SETTINGS, isAllowed, pages.appInfo())
        return listOfNotNull(firstTry, allow, turnOn)
    }

    private fun xiaomiOnly(): List<SetupStep> = listOfNotNull(
        step(AUTOSTART, PhoneSetting.AUTOSTART, states.autostart(), pages.autostart(), isRequired = true),
        step(NEW_WINDOWS, PhoneSetting.NEW_WINDOWS, states.newWindows(), pages.newWindows(), isRequired = true),
        step(BATTERY, PhoneSetting.BATTERY, states.battery(), pages.xiaomiBattery()),
        lockInRecents(),
        pauseIfUnused(),
    )

    private fun otherPhones(): List<SetupStep> = listOfNotNull(
        step(BATTERY, PhoneSetting.BATTERY, states.battery(), pages.battery()),
        pauseIfUnused(),
    )

    private fun pauseIfUnused(): SetupStep? =
        states.pauseIfUnused()?.let { step(PAUSE, PhoneSetting.PAUSE_IF_UNUSED, it, pages.appInfo()) }

    /** The short way is a gesture, so it is told in the app's language. The way through the settings comes second. */
    private fun lockInRecents(): SetupStep? {
        val longWay = step(LOCK, PhoneSetting.LOCK_IN_RECENTS, State.UNKNOWN, emptyList()) ?: return null
        val gesture = listOf(R.string.setup_lock_open, R.string.setup_lock_hold, R.string.setup_lock_padlock)
        return longWay.copy(
            path = gesture.map(context::getString),
            alternatives = listOfNotNull(guide.to(PhoneSetting.LOCK_IN_RECENTS)?.main?.onOneLine(phoneIsHebrew)),
            certainty = Certainty.REPORTED,
        )
    }

    private fun step(
        text: StepText,
        setting: PhoneSetting,
        state: State,
        intents: List<Intent>,
        isRequired: Boolean = false,
    ): SetupStep? = guide.to(setting)?.let { directions ->
        SetupStep(
            id = text.id,
            title = text.title,
            why = text.why(system),
            path = directions.main.shown(phoneIsHebrew),
            alternatives = directions.others.map { it.onOneLine(phoneIsHebrew) },
            searchWord = directions.searchWord?.typed(phoneIsHebrew),
            intents = intents,
            state = state,
            isRequired = isRequired,
            certainty = directions.main.certainty,
        )
    }

    private companion object {
        /** Android uses the old code for Hebrew in some places and the new one in others. */
        val HEBREW = setOf("iw", "he")
    }
}
