package com.rojasdev.apprecconproject.ui.recollection

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/** "$ 50.000" with a no-break space, so the sign never wraps away from the amount. */
internal fun money(value: Double) = "$ ${formatNumber(value)}"

/** Module header of V2–V4/V13: soft module colour, contour texture, rounded bottom corners. */
@Composable
internal fun ModuleHeader(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val colors = RecconTheme.colors.recollection
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .background(colors.soft)
    ) {
        Image(
            painter = painterResource(R.drawable.texture_contours),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(colors.onSoft),
            modifier = Modifier.matchParentSize().alpha(0.18f)
        )
        Column(
            modifier = Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            content = { content() }
        )
    }
}

/** Round avatar: the illustration the user chose, or the collector's initial when none was chosen (never guessed from the name). */
@Composable
internal fun InitialAvatar(name: String, size: Dp = 44.dp, filled: Boolean = false, avatar: CollectorAvatar? = null) {
    val colors = RecconTheme.colors.recollection
    if (avatar != null && size >= 32.dp) {
        val res = if (avatar == CollectorAvatar.MALE) R.drawable.ill_avatar_collector_m else R.drawable.ill_avatar_collector_f
        Image(painterResource(res), contentDescription = null, modifier = Modifier.size(size).clip(CircleShape))
        return
    }
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (filled) colors.accent else colors.soft),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.4f).sp),
            color = if (filled) colors.onAccent else colors.onSoft
        )
    }
}

@Composable
internal fun moduleAccent(): Color = RecconTheme.colors.recollection.accent

private val payDay = java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", java.util.Locale.forLanguageTag("es-CO"))

/** "lun 23 nov · 7:00 a. m." for a stored date-time; the time is left out when none is stored. */
internal fun payDateTime(date: String): String {
    val day = payDay.format(com.rojasdev.apprecconproject.domain.model.parseDay(date)).replace(".", "")
    val time = com.rojasdev.apprecconproject.domain.model.timeOfDay(date)?.let { com.rojasdev.apprecconproject.ui.common.timeLabel(it) }
    return if (time == null) day else "$day · $time"
}
