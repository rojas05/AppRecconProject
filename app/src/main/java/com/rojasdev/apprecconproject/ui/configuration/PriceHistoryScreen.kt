package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.domain.model.PriceFilter
import com.rojasdev.apprecconproject.domain.model.PriceHistoryEntry
import com.rojasdev.apprecconproject.domain.model.PriceKind
import com.rojasdev.apprecconproject.domain.model.kind
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.monthYear
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.Sora
import java.util.Locale

/** V17 · Precios anteriores: timeline per month with each price and its rise. */
@Composable
fun PriceHistoryScreen(onBack: () -> Unit, viewModel: PricesViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).navigationBarsPadding().padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { SettingsHeader(stringResource(R.string.prices_previous), onBack) }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(PriceFilter.ALL to R.string.prices_filter_all, PriceFilter.COLLECTION to R.string.prices_filter_collection, PriceFilter.LABOR to R.string.prices_filter_labor).forEach { (filter, label) ->
                        FilterChip(selected = state.filter == filter, onClick = { viewModel.setFilter(filter) }, label = { Text(stringResource(label)) })
                    }
                }
            }
            if (state.months.isEmpty() && !state.isLoading) {
                item { EmptyState(R.drawable.ill_empty_ledger, stringResource(R.string.prices_previous_empty)) }
            }
            state.months.forEach { month ->
                item(key = "m-${month.key}") {
                    Text(
                        monthYear("${month.key}-01").replaceFirstChar { it.titlecase(Locale.forLanguageTag("es-CO")) },
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                items(month.entries, key = { it.price.id ?: 0 }) { HistoryCard(it, Modifier.animateItem()) }
            }
            item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = 16.dp)) }
        }
    }
}

@Composable
private fun HistoryCard(entry: PriceHistoryEntry, modifier: Modifier = Modifier) {
    val price = entry.price
    val work = price.kind == PriceKind.WORK
    val kind = stringResource(if (work) R.string.prices_kind_labor else R.string.prices_kind_collection)
    val range = if (entry.isCurrent || entry.endDate == null) stringResource(R.string.prices_from, shortDay(price.date))
    else stringResource(R.string.prices_range, shortDay(price.date), shortDay(entry.endDate!!))
    val colors = if (work) RecconTheme.colors.labor else RecconTheme.colors.recollection
    Row(
        modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(priceLabel(price), style = MaterialTheme.typography.bodyLarge)
                if (entry.isCurrent) {
                    Text(
                        stringResource(R.string.prices_current_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text("$range · $kind", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Column(horizontalAlignment = Alignment.End) {
            val amount = money(price.cost)
            val perKg = stringResource(R.string.common_per_kg_suffix)
            Text(
                buildAnnotatedString {
                    withStyle(SpanStyle(fontFamily = Sora, fontSize = 18.sp)) { append(amount) }
                    if (!work) append(perKg)
                },
                style = MaterialTheme.typography.titleMedium
            )
            val rise = entry.rise
            val chip = when {
                rise == null -> stringResource(R.string.prices_new)
                rise > 0 -> stringResource(R.string.prices_rise, formatNumber(rise.toDouble()))
                rise < 0 -> stringResource(R.string.prices_drop, formatNumber(-rise.toDouble()))
                else -> null
            }
            if (chip != null) {
                Text(
                    chip,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.onSoft,
                    modifier = Modifier.padding(top = 4.dp).background(colors.soft, RoundedCornerShape(8.dp)).padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }
    }
}
