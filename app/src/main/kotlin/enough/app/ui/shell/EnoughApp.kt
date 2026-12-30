package enough.app.ui.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.LocalAppCatalog
import enough.app.ui.components.LocalSwitchLanguage
import enough.app.ui.contract.FilePicker
import enough.app.ui.contract.OwnerCheck
import enough.app.ui.contract.ScreenParts
import enough.app.ui.navigation.BackStack
import enough.app.ui.navigation.Screen
import enough.app.ui.theme.palette
import kotlinx.coroutines.launch

private val WIDE = 600.dp
private val ABOVE_THE_PLACES = 72.dp

/**
 * The frame around every screen: the four places, the way back, and short confirmations. Where nobody can ask the
 * [owner], what needs their yes stays closed.
 */
@Composable
fun EnoughApp(
    parts: ScreenParts,
    files: FilePicker,
    stack: BackStack,
    owner: OwnerCheck = OwnerCheck { _, _ -> },
) {
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val texts = rememberUpdatedState(confirmations())
    val say = { message: Int -> scope.launch { snackbar.showSnackbar(texts.value.getValue(message)) }; Unit }
    val changes = remember(parts, stack) { Changes(parts, stack, scope, say) }
    val settings = settingsActions(parts, files, stack, changes, scope, say)

    BackHandler(enabled = stack.canGoBack, onBack = stack::back)
    CompositionLocalProvider(
        LocalAppCatalog provides parts.apps,
        LocalSwitchLanguage provides { language -> changes.preference { it.copy(language = language) } },
    ) {
        Surface(Modifier.fillMaxSize(), color = palette.ground, contentColor = palette.ink) {
            Box(Modifier.safeDrawingPadding()) {
                Frame(stack) {
                    KeepWhileOpen(stack) { CurrentScreen(parts, stack, changes, settings, owner) }
                }
                SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).padding(bottom = ABOVE_THE_PLACES))
            }
        }
    }
}

/** A screen keeps what was typed in it while another one lies on top, and forgets it when it is closed. */
@Composable
private fun KeepWhileOpen(stack: BackStack, content: @Composable () -> Unit) {
    val holder = rememberSaveableStateHolder()
    val keys = stack.keys
    var known by remember { mutableStateOf(keys) }
    LaunchedEffect(keys) {
        (known - keys.toSet()).forEach(holder::removeState)
        known = keys
    }
    holder.SaveableStateProvider(keys.last(), content)
}

/** Everything that is confirmed with a few words at the bottom. */
@Composable
private fun confirmations(): Map<Int, String> =
    listOf(
        R.string.saved,
        R.string.not_saved,
        R.string.too_much,
        R.string.exported,
        R.string.export_failed,
        R.string.import_unreadable,
    ).associateWith { stringResource(it) }

/** Bars only frame the four main places; everything opened from them has the whole screen. */
@Composable
private fun Frame(stack: BackStack, content: @Composable () -> Unit) {
    if (stack.current !is Screen.Main) return content()
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= WIDE) {
            Row {
                PlaceRail(stack.place, stack::switchTo)
                Box(Modifier.weight(1f)) { content() }
            }
        } else {
            Column {
                Box(Modifier.weight(1f)) { content() }
                PlaceBar(stack.place, stack::switchTo)
            }
        }
    }
}
