package enough.core.screen

import enough.core.screen.ExitStep.BACK
import enough.core.screen.ExitStep.CLEAN_TAB
import enough.core.screen.ExitStep.COVER_WINDOW
import enough.core.screen.ExitStep.DISMISS
import enough.core.screen.ExitStep.HOME
import enough.core.screen.ExitStep.RESTART_APP

/** One thing the guard can do to get something off the screen. */
enum class ExitStep {
    HOME,
    BACK,

    /** Closes a floating video. */
    DISMISS,

    /** Opens an empty page in the browser. */
    CLEAN_TAB,

    /** Opens the app at its first screen. */
    RESTART_APP,

    /** Puts a small cover on the one window that refuses to close. */
    COVER_WINDOW,
}

/** What to try, in order. The last step is repeated while the thing stays on the screen. */
enum class ExitPlan(internal val steps: List<ExitStep>, val pauseMillis: Long) {
    APP(listOf(HOME), 400),

    /** Home doesn't close a small window, and pressing Back too early could close something else. */
    SMALL_APP(listOf(HOME, HOME, HOME, BACK, COVER_WINDOW), 400),
    FLOATING_VIDEO(listOf(DISMISS, DISMISS, COVER_WINDOW), 700),
    /**
     * Some phones ignore the clean tab without a word. Back then leaves the page as well, and the browser stays usable.
     * Home comes last, because the page is still there the next time the browser is opened.
     */
    SITE(listOf(CLEAN_TAB, BACK, BACK, HOME), 1_500),


    /** The first Back may only close the keyboard or the comments. The app itself stays open as long as possible. */
    SECTION(listOf(BACK, BACK, RESTART_APP, HOME), 800),
    SITE_SECTION(listOf(BACK, CLEAN_TAB, HOME), 1_200),
}
