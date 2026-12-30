package enough.app.ui.navigation

import enough.app.ui.typing.Change
import kotlinx.serialization.Serializable

/** Every place in the app. */
@Serializable
sealed interface Screen {

    @Serializable
    data class Main(val place: Place) : Screen

    /** Without a [ruleId] this starts a new rule, for [app] when one is given. */
    @Serializable
    data class EditRule(val ruleId: String? = null, val app: String? = null) : Screen

    /** The text to type before [change] is made. */
    @Serializable
    data class Typing(val change: Change) : Screen

    /** Starts at [stepId], or at the first step that isn't done. */
    @Serializable
    data class Setup(val stepId: String? = null) : Screen

    @Serializable
    data object Health : Screen

    @Serializable
    data object Connection : Screen

    @Serializable
    data object About : Screen
}

/** The four places that are always one tap away. */
enum class Place { HOME, RULES, INSIGHTS, SETTINGS }
