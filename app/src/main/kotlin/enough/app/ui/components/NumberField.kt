package enough.app.ui.components

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import enough.app.ui.theme.TimeType
import java.util.Locale

/** Two figures of a clock time or a duration. */
@Composable
fun NumberField(value: TextFieldValue, onChange: (TextFieldValue) -> Unit, label: String, modifier: Modifier = Modifier, isWrong: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = { if (it.text.length <= 2 && it.text.all(Char::isDigit)) onChange(it) },
        modifier = modifier,
        textStyle = TimeType.large.copy(textAlign = TextAlign.Center),
        label = { Text(label) },
        isError = isWrong,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
    )
}

/** All of it selected, so that typing replaces it. */
fun selectedNumber(number: Int): TextFieldValue {
    val text = "%02d".format(Locale.ROOT, number)
    return TextFieldValue(text, TextRange(0, text.length))
}
