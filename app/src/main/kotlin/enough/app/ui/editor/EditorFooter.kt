package enough.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.MarigoldButton
import enough.app.ui.components.pageMargin
import enough.app.ui.theme.palette
import enough.app.ui.words.ruleSentence

/** Says what the rule will do while it is being written, and saves it. */
@Composable
fun EditorFooter(draft: RuleDraft, loosens: Boolean, onSave: () -> Unit) {
    val missing = draft.missing
    Surface(Modifier.fillMaxWidth(), color = palette.deep, contentColor = palette.onDeep) {
        Column(Modifier.pageMargin().padding(vertical = 16.dp), Arrangement.spacedBy(12.dp)) {
            Column {
                Text(
                    if (missing == null) ruleSentence(draft.rule) else stringResource(missing.words),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
                if (missing == null && loosens) {
                    Text(
                        stringResource(R.string.loosens),
                        color = palette.onDeepQuiet,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            MarigoldButton(
                stringResource(if (loosens) R.string.continue_to_typing else R.string.save_rule),
                onSave,
                Modifier.fillMaxWidth(),
                enabled = missing == null && (draft.hasChanged || draft.isNew),
            )
        }
    }
}

private val Missing.words: Int
    get() = when (this) {
        Missing.TARGETS -> R.string.missing_targets
        Missing.LIMIT -> R.string.missing_limit
        Missing.DAYS -> R.string.missing_days
    }
