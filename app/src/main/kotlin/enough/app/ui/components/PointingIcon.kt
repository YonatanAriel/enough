package enough.app.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import enough.app.R

/** An arrow that points along the reading direction, or against it for the way back. */
@Composable
fun PointingIcon(icon: Int, description: String?, tint: Color = LocalContentColor.current) {
    val mirror = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    Icon(painterResource(icon), description, Modifier.size(24.dp).scale(mirror, 1f), tint)
}

/** Says that a row leads somewhere. */
@Composable
fun LeadsOn(tint: Color) = PointingIcon(R.drawable.ic_forward, description = null, tint = tint)
