package com.rojasdev.apprecconproject.ui.configuration

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.PriceKind
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.kind
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.theme.Sora

/** Plain screen header of V10/V16/V17: back arrow + title, no coloured bar. */
@Composable
internal fun SettingsHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.common_back_cd))
        }
        Text(title, style = MaterialTheme.typography.titleLarge)
    }
}

/** White rounded card with a title and an optional trailing text action. */
@Composable
internal fun SettingsCard(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    @DrawableRes icon: Int? = null,
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 6.dp)) {
            if (icon != null) {
                Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), modifier = Modifier.weight(1f))
            if (action != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable(role = Role.Button, onClick = onAction)
                        .heightIn(min = 48.dp).padding(start = 8.dp)
                ) {
                    Text(action, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.primary)
                    Icon(painterResource(R.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) { content() }
    }
}

/** A tappable row: [label] (+ optional [caption]) on the left, [value] and a chevron on the right. */
@Composable
internal fun PriceRow(label: String, value: String, modifier: Modifier = Modifier, caption: String? = null, @DrawableRes icon: Int? = null, onClick: () -> Unit) {
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp).padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            if (caption != null) Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 18.sp))
        Icon(painterResource(R.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun money(value: Int): String = stringResource(R.string.common_money, formatNumber(value.toDouble()))

/** "Con alimentación" / "Sin alimentación" / the activity name. */
@Composable
internal fun priceLabel(price: PriceSetting): String = when (price.kind) {
    PriceKind.WITH_FEEDING -> stringResource(R.string.common_with_feeding)
    PriceKind.WITHOUT_FEEDING -> stringResource(R.string.common_without_feeding)
    PriceKind.WORK -> price.name
}
