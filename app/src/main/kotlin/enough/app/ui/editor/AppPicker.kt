package enough.app.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.AppIcon
import enough.app.ui.components.LocalAppCatalog
import enough.app.ui.components.PAGE_MARGIN
import enough.app.ui.components.QuietText
import enough.app.ui.components.StrongButton
import enough.app.ui.components.TitleAndDetail
import enough.app.ui.components.TopBar
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.AppChoice
import enough.app.ui.words.durationWords
import enough.app.ui.words.isolated

/** Every app that can be limited, most used first. */
@Composable
fun AppPicker(chosen: Set<String>, onChange: (Set<String>) -> Unit, onDone: () -> Unit) {
    val catalog = LocalAppCatalog.current
    val apps by produceState<List<AppChoice>?>(null) { value = catalog.choices() }
    var search by rememberSaveable { mutableStateOf("") }
    val found = apps.orEmpty().filter { it.name.contains(search.trim(), ignoreCase = true) }

    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        TopBar(stringResource(R.string.pick_apps_title), wayBack = WayBack.arrow(onDone))
        SearchField(search, { search = it }, Modifier.pageMargin().padding(bottom = 8.dp))
        if (apps != null && found.isEmpty()) {
            QuietText(
                stringResource(R.string.no_app_found),
                Modifier.fillMaxWidth().pageMargin(),
            )
        }
        LazyColumn(Modifier.weight(1f).widthIn(max = 640.dp)) {
            items(found, key = AppChoice::packageName) { app ->
                AppRow(app, app.packageName in chosen) { isOn ->
                    onChange(if (isOn) chosen + app.packageName else chosen - app.packageName)
                }
            }
        }
        StrongButton(
            doneWords(chosen.size),
            onDone,
            Modifier.fillMaxWidth().padding(horizontal = PAGE_MARGIN, vertical = 12.dp),
        )
    }
}

@Composable
private fun doneWords(count: Int): String =
    if (count == 0) stringResource(R.string.done) else pluralStringResource(R.plurals.done_with, count, count)

@Composable
private fun AppRow(app: AppChoice, isChosen: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .toggleable(isChosen, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 64.dp)
            .padding(horizontal = PAGE_MARGIN, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIcon(app.packageName)
        val minutes = (app.secondsPerDay / 60).toInt()
        TitleAndDetail(
            isolated(app.name),
            if (minutes > 0) stringResource(R.string.usually_a_day, durationWords(minutes)) else null,
            Modifier.weight(1f).padding(horizontal = 16.dp),
        )
        Checkbox(isChosen, onCheckedChange = null)
    }
}
