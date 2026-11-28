package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.KEY_BACKSPACE
import com.rojasdev.apprecconproject.domain.model.keypadInput
import com.rojasdev.apprecconproject.domain.model.parsePrice
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.components.RollingText
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.text.TextStyle
import com.rojasdev.apprecconproject.ui.theme.Sora

private val KEYS = listOf(listOf("1", "2", "3"), listOf("4", "5", "6"), listOf("7", "8", "9"), listOf("000", "0", KEY_BACKSPACE))

/** The app's numeric keypad for prices (digits, "000", backspace); input rules live in [keypadInput]. */
@Composable
internal fun PriceKeypad(value: String, onValueChange: (String) -> Unit, accent: Color, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        KEYS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key -> Key(key, accent, Modifier.weight(1f)) { onValueChange(keypadInput(value, key)) } }
            }
        }
    }
}

@Composable
private fun Key(key: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surface)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (key == KEY_BACKSPACE) Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = stringResource(R.string.prices_key_delete_cd), tint = accent)
        else Text(key, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 22.sp))
    }
}

/** Big "$ 600 /kg" read-out of the typed [digits]; highlighted with [accent] when [selected], tappable if [onClick] is set. */
@Composable
internal fun PriceDisplay(digits: String, accent: Color, textColor: Color, perKilo: Boolean, selected: Boolean, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val cost = parsePrice(digits)
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) accent else MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(16.dp))
            .let { if (onClick != null) it.clickable(role = Role.Button, onClick = onClick) else it }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        RollingText(
            stringResource(R.string.common_money, formatNumber((cost ?: 0).toDouble())),
            TextStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 32.sp),
            color = animateColorAsState(if (cost == null) MaterialTheme.colorScheme.outline else textColor, label = "priceColor").value
        )
        if (perKilo) Text(stringResource(R.string.common_per_kg_suffix), fontFamily = Sora, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 2.dp, bottom = 4.dp))
    }
}
