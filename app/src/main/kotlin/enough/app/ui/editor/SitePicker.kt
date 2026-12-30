package enough.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.OutlineButton
import enough.app.ui.components.PAGE_MARGIN
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.SiteIcon
import enough.app.ui.components.StrongButton
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.words.isolated
import enough.core.web.WebAddress

/** Adds websites by address, or from those that were used lately. */
@Composable
fun SitePicker(chosen: Set<String>, usedLately: List<String>, onChange: (Set<String>) -> Unit, onDone: () -> Unit) {
    Page(
        stringResource(R.string.pick_sites_title),
        WayBack.arrow(onDone),
        footer = {
            StrongButton(
                stringResource(R.string.done),
                onDone,
                Modifier.fillMaxWidth().padding(horizontal = PAGE_MARGIN, vertical = 12.dp),
            )
        },
    ) {
        AddressField { onChange(chosen + it) }
        Column { chosen.forEach { site -> TargetRow({ SiteIcon() }, isolated(site)) { onChange(chosen - site) } } }
        UsedLately(usedLately - chosen) { onChange(chosen + it) }
    }
}

@Composable
private fun AddressField(onAdd: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    var isWrong by rememberSaveable { mutableStateOf(false) }
    fun add() {
        val host = WebAddress.parse(text)?.host
        isWrong = host == null
        if (host != null) {
            onAdd(host)
            text = ""
        }
    }
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it; isWrong = false },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.site_address)) },
            placeholder = { Text("example.com") },
            supportingText = { Text(stringResource(if (isWrong) R.string.site_wrong else R.string.site_hint)) },
            isError = isWrong,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { add() }),
            singleLine = true,
        )
        if (text.isNotBlank()) OutlineButton(stringResource(R.string.add_site), ::add, icon = R.drawable.ic_add)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun UsedLately(sites: List<String>, onAdd: (String) -> Unit) {
    if (sites.isEmpty()) return
    Column(Modifier.pageMargin(), Arrangement.spacedBy(8.dp)) {
        QuietText(stringResource(R.string.sites_used_lately))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sites.forEach { OutlineButton(isolated(it), { onAdd(it) }, icon = R.drawable.ic_add) }
        }
    }
}
