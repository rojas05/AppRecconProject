package com.rojasdev.apprecconproject.ui.recollection

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.res.painterResource
import com.rojasdev.apprecconproject.R
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.rojasdev.apprecconproject.ui.components.EmptyState
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.rojasdev.apprecconproject.ui.components.NoticeKind
import com.rojasdev.apprecconproject.ui.components.RecconSnackbarHost
import com.rojasdev.apprecconproject.ui.components.noticeKindFor
import com.rojasdev.apprecconproject.ui.components.showNotice
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.ui.common.dayLabel
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.timeLabel
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.components.RecconDialog

/** V13: collector detail with the 7-day chart and the pending collections ("Actualizar"). */
@Composable
fun CollectorDetailScreen(onBack: () -> Unit, viewModel: CollectorDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf<PendingItem?>(null) }
    var renaming by remember { mutableStateOf(false) }
    var registering by remember { mutableStateOf(false) }
    var choosingAvatar by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val kgSuffix = stringResource(R.string.common_kg_suffix)
    val colors = RecconTheme.colors.recollection

    if (choosingAvatar) AvatarDialog(state.avatar, onChoose = viewModel::setAvatar, onDismiss = { choosingAvatar = false })

    val message = state.message?.let { stringResource(it) }
    val messageKind = state.message?.let(::noticeKindFor) ?: NoticeKind.Success
    LaunchedEffect(message) {
        message?.let {
            snackbar.showNotice(it, messageKind)
            viewModel.messageShown()
        }
    }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, snackbarHost = { RecconSnackbarHost(snackbar, colors.accent, colors.onAccent) }) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            ModuleHeader {
                Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.collector_detail_back_cd))
                    }
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).clickable(onClickLabel = stringResource(R.string.avatar_change_cd, state.name)) { choosingAvatar = true },
                        contentAlignment = Alignment.Center
                    ) { InitialAvatar(state.name, size = 40.dp, filled = true, avatar = state.avatar) }
                    Text(state.name, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    Box {
                        var menu by remember { mutableStateOf(false) }
                        IconButton(onClick = { menu = true }, modifier = Modifier.size(48.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.collector_detail_more_cd))
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(text = { Text(stringResource(R.string.collector_detail_rename)) }, onClick = { menu = false; renaming = true })
                        }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, top = 2.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.collector_detail_collected), style = MaterialTheme.typography.bodyMedium, color = colors.onAccent.copy(alpha = 0.85f))
                        Text(
                            buildAnnotatedString {
                                append(formatNumber(state.kg))
                                withStyle(SpanStyle(fontSize = 16.sp)) { append(kgSuffix) }
                            },
                            style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp),
                            color = colors.onAccent
                        )
                    }
                    Box(Modifier.width(1.dp).height(52.dp).background(colors.onAccent.copy(alpha = 0.3f)))
                    Column(Modifier.weight(1f).padding(start = 4.dp)) {
                        Text(stringResource(R.string.collector_detail_total), style = MaterialTheme.typography.bodyMedium, color = colors.onAccent.copy(alpha = 0.85f))
                        Text(money(state.total), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 28.sp))
                    }
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { KgChart(state) }
                item {
                    Text(
                        stringResource(R.string.collector_detail_pending_title),
                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp),
                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                    )
                }
                if (!state.isLoading && state.items.isEmpty()) {
                    item {
                        EmptyState(
                            R.drawable.ill_empty_recollection, stringResource(R.string.collector_detail_no_pending),
                            modifier = Modifier.fillParentMaxHeight(0.6f),
                            actionLabel = stringResource(R.string.recollection_register_title), onAction = { registering = true },
                            accent = colors.accent, onAccent = colors.onAccent
                        )
                    }
                }
                items(state.items, key = { it.id }) { item -> PendingRow(item, Modifier.animateItem()) { editing = item } }
            }
        }
    }

    editing?.let { item ->
        val today = remember { java.time.LocalDate.now() }
        RegisterSheet(
            title = stringResource(R.string.collector_detail_update_title),
            subtitle = stringResource(R.string.collector_detail_update_subtitle, state.name, dayLabel(item.date, today), timeLabel(item.date)),
            initialKg = formatNumber(item.kg).replace(".", ""),
            initialFeeding = item.withFeeding,
            priceWith = state.priceWith,
            priceWithout = state.priceWithout,
            onDismiss = { editing = null },
            onConfirm = { kg, feeding ->
                viewModel.update(item.id, kg, feeding)
                editing = null
            }
        )
    }
    if (registering) {
        RegisterSheet(
            title = stringResource(R.string.recollection_register_title),
            subtitle = stringResource(R.string.recollection_register_subtitle, state.name),
            initialKg = "",
            initialFeeding = null,
            priceWith = state.priceWith,
            priceWithout = state.priceWithout,
            onDismiss = { registering = false },
            onConfirm = { kg, feeding ->
                viewModel.register(kg, feeding)
                registering = false
            }
        )
    }
    if (renaming) {
        var name by remember { mutableStateOf(state.name) }
        RecconDialog(
            onDismissRequest = { renaming = false },
            title = stringResource(R.string.collector_detail_rename),
            accent = colors.accent,
            onAccent = colors.onAccent,
            confirmLabel = stringResource(R.string.common_save),
            confirmEnabled = name.isNotBlank(),
            onConfirm = { viewModel.rename(name); renaming = false },
            dismissLabel = stringResource(R.string.common_cancel)
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text(stringResource(R.string.collector_detail_worker_name)) },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun KgChart(state: DetailUiState) {
    val colors = RecconTheme.colors.recollection
    val bar = colors.onSoft
    val track = colors.soft
    Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(stringResource(R.string.collector_detail_kg_per_day), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                Text(stringResource(R.string.collector_detail_last_7_days), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val max = (state.chartKg.maxOrNull() ?: 0.0).coerceAtLeast(1.0)
            Canvas(Modifier.fillMaxWidth().height(96.dp).padding(top = 10.dp)) {
                val n = state.chartKg.size.coerceAtLeast(1)
                val slot = size.width / n
                val w = slot * 0.5f
                state.chartKg.forEachIndexed { i, kg ->
                    val x = i * slot + (slot - w) / 2
                    drawRoundRect(track, Offset(x, 0f), Size(w, size.height), CornerRadius(8f))
                    val h = (size.height * (kg / max)).toFloat()
                    if (h > 0f) drawRoundRect(bar, Offset(x, size.height - h), Size(w, h), CornerRadius(8f))
                }
            }
            Row(Modifier.fillMaxWidth()) {
                state.chartLabels.forEach {
                    Text(it, Modifier.weight(1f), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.collector_detail_average, formatNumber(state.averageKg)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                (if (state.bestDayIsToday) stringResource(R.string.collector_detail_today) else state.bestDay)?.let {
                    Text(stringResource(R.string.collector_detail_best_day, it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PendingRow(item: PendingItem, modifier: Modifier, onUpdate: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    val day = dayLabel(item.date, remember { java.time.LocalDate.now() })
    val time = timeLabel(item.date)
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Row(
            Modifier.padding(start = 14.dp, top = 12.dp, end = 8.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(Modifier.width(62.dp)) {
                Text(day, style = MaterialTheme.typography.titleSmall)
                Text(time, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(R.string.collector_detail_item_summary, formatNumber(item.kg), money(item.total)), style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (item.withFeeding) colors.soft else MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(Modifier.padding(horizontal = 9.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            painterResource(if (item.withFeeding) R.drawable.ic_meal else R.drawable.ic_meal_off), contentDescription = null,
                            modifier = Modifier.size(14.dp), tint = if (item.withFeeding) colors.onSoft else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.collector_detail_feeding_price, stringResource(if (item.withFeeding) R.string.common_with_feeding else R.string.common_without_feeding), money(item.price)),
                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                            color = if (item.withFeeding) colors.onSoft else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            IconButton(onClick = onUpdate, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_pencil), contentDescription = stringResource(R.string.collector_detail_update_cd, day, time))
            }
        }
    }
}
