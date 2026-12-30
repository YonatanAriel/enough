package enough.app.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import enough.app.ui.theme.TimeType
import java.util.Locale

/** Two figures of a clock time or a duration, with their name above them. */
@Composable
fun NumberField(
    value: TextFieldValue,
    onChange: (TextFieldValue) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    isWrong: Boolean = false,
) {
    Column(modifier) {
        QuietText(label, Modifier.clearAndSetSemantics {})
        OutlinedTextField(
            value = value,
            onValueChange = { if (it.text.length <= 2 && it.text.all(Char::isDigit)) onChange(it) },
            modifier = Modifier.semantics { contentDescription = label },
            textStyle = TimeType.large.copy(textAlign = TextAlign.Center),
            isError = isWrong,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            singleLine = true,
        )
    }
}

/** All of it selected, so that typing replaces it. */
fun selectedNumber(number: Int): TextFieldValue {
    val text = "%02d".format(Locale.ROOT, number)
    return TextFieldValue(text, TextRange(0, text.length))
}
