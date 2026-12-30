package enough.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import enough.app.ui.contract.ScreenPartsOwner
import enough.app.ui.language.SpokenIn
import enough.app.ui.navigation.Screen
import enough.app.ui.navigation.rememberBackStack
import enough.app.ui.shell.EnoughApp
import enough.app.ui.theme.EnoughTheme
import enough.app.ui.time.EveryMinute
import enough.app.ui.time.LocalNow
import java.time.ZonedDateTime

/** The only window of the app. Everything in it is drawn by [EnoughApp]. */
class MainActivity : ComponentActivity() {
    private val parts by lazy { (application as ScreenPartsOwner).screenParts }

    /** The rule whose "change" link was tapped on the cover. */
    private var askedRule by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) askedRule = intent.getStringExtra(RULE)
        val files = PhoneFilePicker(this)
        val lock = PhoneLock(this)

        setContent {
            val settings by parts.settings.current.collectAsState()
            var now by remember { mutableStateOf(ZonedDateTime.now()) }
            val stack = rememberBackStack()
            EveryMinute { now = it; parts.refresh() }
            LaunchedEffect(askedRule) {
                askedRule?.let { stack.backToMain(); stack.open(Screen.EditRule(it)) }
                askedRule = null
            }
            SpokenIn(settings.language) {
                CompositionLocalProvider(LocalNow provides now) {
                    EnoughTheme { EnoughApp(parts, files, stack, lock) }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        askedRule = intent.getStringExtra(RULE)
    }

    override fun onResume() {
        super.onResume()
        parts.refresh()
    }

    companion object {
        private const val RULE = "rule"

        fun editRule(context: Context, ruleId: String): Intent =
            Intent(context, MainActivity::class.java).putExtra(RULE, ruleId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
