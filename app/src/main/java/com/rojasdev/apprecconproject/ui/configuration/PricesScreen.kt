package com.rojasdev.apprecconproject.ui.configuration

import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.fillMaxWidth
import com.rojasdev.apprecconproject.domain.model.PriceKind
import com.rojasdev.apprecconproject.domain.model.kind
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.WORK_PRICE_LIMIT
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.theme.Sora
import androidx.compose.ui.res.painterResource


import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.Role

/**
 * V16 · Precios, laid out like the legacy ActivitySettings (con alimentación, sin alimentación, jornal list with its
 * "add" action, link to the previous prices) with the identity of S35: every kind of price carries its art and colour
 * ([priceStyle]). Theme, icon and backup live in [ConfigurationScreen].
 */
@Composable
fun PricesScreen(onBack: () -> Unit, onOpenHistory: () -> Unit, viewModel: PricesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf<PriceEdit?>(null) }

    PriceEditHost(edit, viewModel) { edit = null }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            RecconTopBar(
                stringResource(R.string.prices_title), RecconTheme.colors.recollection.accent, onBack,
                icon = painterResource(R.drawable.ic_tag_price)
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(top = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.prices_collection), style = MaterialTheme.typography.titleMedium)
            // Legacy order: con alimentación, then sin alimentación. A missing price is registered by "Actualizar" (id = null).
            (state.priceYes ?: PriceSetting(null, "yes", 0, "active", "")).let { KiloCard(stringResource(R.string.prices_kilo_with), it) { edit = PriceEdit.Update(it) } }
            (state.priceNo ?: PriceSetting(null, "no", 0, "active", "")).let { KiloCard(stringResource(R.string.prices_kilo_without), it) { edit = PriceEdit.Update(it) } }

            Text(stringResource(R.string.prices_work), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
            if (state.workPrices.isEmpty()) {
                Text(stringResource(R.string.settings_no_work_prices), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            state.workPrices.forEach { work -> WorkPriceCard(work) { edit = PriceEdit.Update(work) } }
            if (state.canAddWorkPrice) AddWorkCard { edit = PriceEdit.NewWork }
            Text(
                if (state.canAddWorkPrice) stringResource(R.string.prices_work_note, WORK_PRICE_LIMIT, state.remainingWorkPrices)
                else stringResource(R.string.prices_work_limit_reached, WORK_PRICE_LIMIT),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(MaterialTheme.colorScheme.surface)
                    .clickable(role = Role.Button, onClick = onOpenHistory).heightIn(min = 60.dp).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_history), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(12.dp))
                Text(stringResource(R.string.prices_see_previous), style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp), color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                Icon(painterResource(R.drawable.ic_chevron_forward), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

/** Per-kilo card: art tile in the price's colour, title, big value, "desde el …" and a tonal "Actualizar". */
@Composable
private fun KiloCard(title: String, price: PriceSetting, onUpdate: () -> Unit) {
    val none = price.id == null
    val style = priceStyle(price.kind)
    Column(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PriceTile(style)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyMedium, color = style.text, fontWeight = FontWeight.SemiBold)
                if (none) {
                    Text(stringResource(R.string.settings_no_price), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 22.sp), color = MaterialTheme.colorScheme.error)
                } else {
                    val amount = money(price.cost)
                    val perKg = stringResource(R.string.common_per_kg_suffix)
                    Text(
                        buildAnnotatedString {
                            withStyle(SpanStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 30.sp)) { append(amount) }
                            append(perKg)
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(stringResource(R.string.prices_since, shortDay(price.date)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        UpdateButton(style, Modifier.fillMaxWidth(), onUpdate)
    }
}

/** Jornal activity: hoe tile, name, price and a tonal "Actualizar" in the Jornales colour. */
@Composable
private fun WorkPriceCard(work: PriceSetting, onUpdate: () -> Unit) {
    val style = priceStyle(PriceKind.WORK)
    Row(
        Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(20.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PriceTile(style, size = 52.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(work.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            Text(money(work.cost), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 20.sp))
        }
        UpdateButton(style, Modifier, onUpdate)
    }
}

/** Dashed outline card: "Agregar precio de jornal". */
@Composable
private fun AddWorkCard(onClick: () -> Unit) {
    val style = priceStyle(PriceKind.WORK)
    val dash = MaterialTheme.colorScheme.outline
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button, onClick = onClick)
            .drawBehind {
                drawRoundRect(dash, cornerRadius = CornerRadius(20.dp.toPx()), style = Stroke(width = 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 14f))))
            }
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(painterResource(R.drawable.ic_plus), contentDescription = null, tint = style.text, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(10.dp))
        Text(stringResource(R.string.prices_add_work), style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp), color = style.text)
    }
}

@Composable
private fun UpdateButton(style: PriceStyle, modifier: Modifier, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = style.soft, contentColor = style.text),
        border = BorderStroke(1.dp, style.accent.copy(alpha = 0.45f)),
        modifier = modifier.heightIn(min = 48.dp)
    ) {
        Icon(painterResource(R.drawable.ic_pencil), contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(stringResource(R.string.home_update), fontWeight = FontWeight.Bold)
    }
}
