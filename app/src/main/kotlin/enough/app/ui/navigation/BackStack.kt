package enough.app.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import enough.core.rules.RuleSet
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/** The screens that are open, the visible one last. Home is always at the bottom, so back never ends anywhere else. */
@Stable
class BackStack(screens: List<Screen> = listOf(Screen.Main(Place.HOME))) {
    var screens by mutableStateOf(screens)
        private set

    val current: Screen get() = screens.last()

    /** The main place that is open, or lies under what is open. */
    val place: Place get() = screens.last { it is Screen.Main }.let { (it as Screen.Main).place }

    val canGoBack: Boolean get() = screens.size > 1

    /** Names each open screen, so that what was typed or scrolled in it can be kept until it is closed. */
    val keys: List<String>
        get() = screens.mapIndexed { index, screen -> "$index " + Json.encodeToString(Screen.serializer(), screen) }

    fun open(screen: Screen) {
        if (screen != current) screens = screens + screen
    }

    fun back() {
        if (canGoBack) screens = screens.dropLast(1)
    }

    /** Switches between the four main places. */
    fun switchTo(place: Place) {
        screens = listOf(Place.HOME, place).distinct().map(Screen::Main)
    }

    /**
     * Opens a rule that was asked for from outside: by the cover, or by any other app. So an unknown one is ignored,
     * and what is being edited stays open underneath.
     */
    fun openRule(id: String, rules: RuleSet) {
        val editor = Screen.EditRule(id)
        if (rules.rules.any { it.id == id } && editor !in screens) open(editor)
    }

    /** Closes everything above the last main place, for example when a rule is saved. */
    fun backToMain() {
        screens = screens.dropLastWhile { it !is Screen.Main }
    }

    companion object {
        private val format = ListSerializer(Screen.serializer())

        val Saver = Saver<BackStack, String>(
            save = { Json.encodeToString(format, it.screens) },
            restore = { BackStack(Json.decodeFromString(format, it)) },
        )
    }
}

@Composable
fun rememberBackStack(): BackStack = rememberSaveable(saver = BackStack.Saver) { BackStack() }
