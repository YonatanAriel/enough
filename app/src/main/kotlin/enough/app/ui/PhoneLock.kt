package enough.app.ui

import android.app.Activity
import android.app.KeyguardManager
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import enough.app.ui.contract.OwnerCheck

/** Asks for the PIN, the pattern, the password or the finger that unlocks the phone. Create it in `onCreate`. */
class PhoneLock(activity: ComponentActivity) : OwnerCheck {
    private val keyguard = activity.getSystemService(KeyguardManager::class.java)
    private var onYes: () -> Unit = {}

    private val unlock = activity.registerForActivityResult(StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) onYes()
        onYes = {}
    }

    /** Android's newer way works from version 11 on only, and this one still works everywhere. */
    @Suppress("DEPRECATION")
    override fun ask(title: String, onYes: () -> Unit) {
        if (!keyguard.isDeviceSecure) return onYes()
        val question = keyguard.createConfirmDeviceCredentialIntent(title, null) ?: return
        this.onYes = onYes
        unlock.launch(question)
    }
}
