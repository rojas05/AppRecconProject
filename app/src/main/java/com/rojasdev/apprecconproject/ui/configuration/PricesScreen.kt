package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.PriceHistoryEntry
import com.rojasdev.apprecconproject.domain.model.PriceKind
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.WORK_PRICE_LIMIT
import com.rojasdev.apprecconproject.domain.model.kind
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.theme.Sora
import androidx.compose.ui.res.painterResource

private const val PREVIOUS_IN_STRIP = 6

/** V16 · Precios: current collection and jornal prices with validity date, plus a strip of previous ones. */
@Composable
fun PricesScreen(onBack: () -> Unit, onOpenHistory: () -> Unit, viewModel: PricesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf<PriceEdit?>(null) }

    PriceEditHost(edit, viewModel) { edit = null }

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsHeader(stringResource(R.string.prices_title), onBack)

            SettingsCard(stringResource(R.string.prices_collection)) {
                // First run: no price yet, "Actualizar" registers it.
                (state.priceYes ?: PriceSetting(null, "yes", 0, "active", "")).let { KiloPrice(it) { edit = PriceEdit.Update(it) } }
                (state.priceNo ?: PriceSetting(null, "no", 0, "active", "")).let { KiloPrice(it) { edit = PriceEdit.Update(it) } }
            }

            SettingsCard(stringResource(R.string.prices_work)) {
                if (state.workPrices.isEmpty()) {
                    Text(stringResource(R.string.settings_no_work_prices), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                }
                state.workPrices.forEach { work -> PriceRow(work.name, money(work.cost), caption = stringResource(R.string.prices_since, shortDay(work.date))) { edit = PriceEdit.Update(work) } }
                if (state.canAddWorkPrice) {
                    OutlinedButton(onClick = { edit = PriceEdit.NewWork }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 6.dp)) {
                        Icon(painterResource(R.drawable.ic_plus), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.prices_add_activity, state.remainingWorkPrices, WORK_PRICE_LIMIT))
                    }
                } else {
                    Text(stringResource(R.string.prices_work_limit, WORK_PRICE_LIMIT), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                }
            }

            SettingsCard(stringResource(R.string.prices_previous), action = stringResource(R.string.prices_see_all), onAction = onOpenHistory, icon = R.drawable.ic_history) {
                if (state.previous.isEmpty()) {
                    Text(stringResource(R.string.prices_previous_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.previous.take(PREVIOUS_IN_STRIP), key = { it.price.id ?: 0 }) { PreviousCard(it, Modifier.animateItem()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun KiloPrice(price: PriceSetting, onUpdate: () -> Unit) {
    val none = price.id == null
    Row(Modifier.fillMaxWidth().heightIn(min = 64.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(priceLabel(price), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (none) {
                Text(stringResource(R.string.settings_no_price), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 20.sp))
            } else {
                val amount = money(price.cost)
                val perKg = stringResource(R.string.common_per_kg_suffix)
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 22.sp)) { append(amount) }
                        append(perKg)
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(stringResource(R.string.prices_since, shortDay(price.date)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        OutlinedButton(onClick = onUpdate, modifier = Modifier.heightIn(min = 48.dp)) {
            Icon(painterResource(R.drawable.ic_pencil), contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.home_update))
        }
    }
}

@Composable
private fun PreviousCard(entry: PriceHistoryEntry, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(140.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Text(priceLabel(entry.price), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
        Text(money(entry.price.cost), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 18.sp))
        entry.endDate?.let {
            Text(stringResource(R.string.prices_until, shortDay(it)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
