package enough.app.ui.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.components.LeftToRight
import enough.app.ui.components.LinkRow
import enough.app.ui.components.Page
import enough.app.ui.components.QuietText
import enough.app.ui.components.WayBack
import enough.app.ui.components.pageMargin
import enough.app.ui.contract.AboutInfo
import enough.app.ui.contract.Licence

@Composable
fun AboutScreen(about: AboutInfo, onBack: () -> Unit) {
    Page(stringResource(R.string.about_title), WayBack.arrow(onBack)) {
        Text(stringResource(R.string.about_text), Modifier.pageMargin())
        QuietText(stringResource(R.string.version, about.version), Modifier.pageMargin())
        Group(R.string.licences_title) { about.licences.forEach { LicenceRow(it) } }
    }
}

/** Opens in place. The texts are English legal documents, so they run from left to right. */
@Composable
private fun LicenceRow(licence: Licence) {
    var isOpen by rememberSaveable(licence.name) { mutableStateOf(false) }
    Column {
        LinkRow(licence.name, { isOpen = !isOpen }) {
            Icon(painterResource(R.drawable.ic_expand), contentDescription = null)
        }
        if (isOpen) LeftToRight { QuietText(licence.text, Modifier.pageMargin().padding(bottom = 16.dp)) }
    }
}
