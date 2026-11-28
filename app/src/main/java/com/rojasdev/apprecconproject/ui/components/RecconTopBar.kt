package com.rojasdev.apprecconproject.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.theme.Ink

/** Contour-line texture of the identity, tinted for the ground it sits on. */
@Composable
fun ContourTexture(tint: Color, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.texture_contours),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier
    )
}

/** Readable colour on a solid [accent]: Ink on light grounds (yellow), white on red/green. */
fun onAccentColor(accent: Color): Color = if (accent.luminance() > 0.5f) Ink else Color.White

/**
 * Header of every screen (the look of the price setup): solid band in the module colour with the
 * contour texture and rounded bottom corners. [content] is drawn in [onAccent] below the status bar.
 */
@Composable
fun ModuleBand(
    accent: Color,
    modifier: Modifier = Modifier,
    onAccent: Color = onAccentColor(accent),
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp))
            .background(accent)
    ) {
        ContourTexture(onAccent, Modifier.matchParentSize())
        CompositionLocalProvider(LocalContentColor provides onAccent) {
            Column(Modifier.statusBarsPadding().padding(start = 4.dp, end = 16.dp, bottom = 20.dp), content = content)
        }
    }
}

/**
 * Shared top bar, laid out like the Jornales header: back chevron, optional module [icon] and the
 * title on one row with the [actions] at the end, then an optional [subtitle] below.
 */
@Composable
fun RecconTopBar(
    title: String,
    accent: Color,
    onBack: () -> Unit,
    actions: @Composable RowScope.() -> Unit = {},
    subtitle: String? = null,
    icon: Painter? = null
) {
    val onAccent = onAccentColor(accent)
    ModuleBand(accent, onAccent = onAccent) {
        Row(Modifier.heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.common_back_cd))
            }
            Spacer(Modifier.width(4.dp))
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                title,
                fontFamily = Fredoka,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                lineHeight = 32.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            actions()
        }
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyLarge,
                color = onAccent.copy(alpha = 0.9f),
                modifier = Modifier.padding(start = 16.dp, top = 6.dp)
            )
        }
    }
}
