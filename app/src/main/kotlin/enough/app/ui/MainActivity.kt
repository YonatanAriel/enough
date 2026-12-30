package enough.app.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.Text

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { Text("Enough") }
    }

    companion object {
        private const val RULE = "rule"

        fun editRule(context: Context, ruleId: String): Intent =
            Intent(context, MainActivity::class.java).putExtra(RULE, ruleId).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
