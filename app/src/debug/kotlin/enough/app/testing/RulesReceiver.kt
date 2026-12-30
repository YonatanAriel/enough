package enough.app.testing

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Base64
import enough.app.data.Stores
import enough.core.rules.RuleSetJson

/** Loads a rules file sent with adb. Part of the debug build only. The JSON is packed as Base64, so no shell mangles it. */
class RulesReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val packed = intent.getStringExtra("rules") ?: return
        val rules = RuleSetJson.decode(Base64.decode(packed, Base64.DEFAULT).decodeToString()) ?: return
        Stores(context).rules = rules
        setResult(Activity.RESULT_OK, "loaded", null)
    }
}
