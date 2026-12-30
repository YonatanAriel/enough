package enough.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import enough.app.R
import enough.app.ui.contract.AppCatalog
import enough.app.ui.theme.palette

val LocalAppCatalog = staticCompositionLocalOf<AppCatalog> { error("No app catalog") }

/** An app's own icon, with a plain tile while it loads or when the app is gone. The name is always beside it. */
@Composable
fun AppIcon(packageName: String, size: Dp = 40.dp) {
    val catalog = LocalAppCatalog.current
    val icon by produceState<ImageBitmap?>(null, packageName) { value = catalog.iconOf(packageName) }
    icon?.let { Image(it, contentDescription = null, Modifier.size(size)) } ?: IconTile(R.drawable.ic_app, size)
}

@Composable
fun SiteIcon(size: Dp = 40.dp) = IconTile(R.drawable.ic_site, size)

@Composable
private fun IconTile(icon: Int, size: Dp) {
    Box(Modifier.size(size).clip(MaterialTheme.shapes.small).background(palette.bandAhead)) {
        Icon(
            painterResource(icon),
            contentDescription = null,
            Modifier.padding(size / 5).size(size),
            tint = palette.quietInk,
        )
    }
}
