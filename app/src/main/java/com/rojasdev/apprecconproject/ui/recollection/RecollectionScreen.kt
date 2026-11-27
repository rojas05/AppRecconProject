package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.animation.AnimatedVisibility
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.components.FadeThroughContent
import com.rojasdev.apprecconproject.ui.components.LoadingEmptyContent
import com.rojasdev.apprecconproject.ui.components.fabEnter
import com.rojasdev.apprecconproject.ui.components.fabExit
import com.rojasdev.apprecconproject.ui.components.LoadingState
import com.rojasdev.apprecconproject.domain.model.needsPriceSetup
import com.rojasdev.apprecconproject.ui.common.compactMoney
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.weekLabel
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.rememberVectorPainter

/** V2 / V4 / V11: collectors and paid collections, with the V3, V14, V15 sheets on top. */
@Composable
fun RecollectionScreen(
    onBack: () -> Unit,
    onOpenCollector: (Int) -> Unit,
    onGoReports: () -> Unit,
    onGoPrices: () -> Unit,
    onOpenReceipt: (collectorId: Int, weekStart: String) -> Unit,
    viewModel: RecollectionViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var registerFor by remember { mutableStateOf<CollectorRow?>(null) }
    var deleteFor by remember { mutableStateOf<CollectorRow?>(null) }
    var showNew by rememberSaveable { mutableStateOf(false) }
    var showPay by rememberSaveable { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val colors = RecconTheme.colors.recollection

    val message = state.message?.let { stringResource(it) }
    val messageKind = state.message?.let(::noticeKindFor) ?: NoticeKind.Success
    LaunchedEffect(message) {
        message?.let {
            snackbar.showNotice(it, messageKind)
            viewModel.messageShown()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { RecconSnackbarHost(snackbar, colors.accent, colors.onAccent) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                listOf(R.string.recollection_tab_collectors to rememberVectorPainter(Icons.Outlined.Groups), R.string.recollection_tab_paid to painterResource(R.drawable.ic_receipt))
                    .forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(stringResource(label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = colors.onSoft,
                                selectedTextColor = colors.onSoft,
                                indicatorColor = colors.soft
                            )
                        )
                    }
            }
        },
        floatingActionButton = {
            AnimatedVisibility(visible = tab == 0, enter = fabEnter(), exit = fabExit()) {
                ExtendedFloatingActionButton(
                    onClick = { showNew = true },
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    icon = { Icon(painterResource(R.drawable.ic_plus), contentDescription = null) },
                    text = { Text(stringResource(R.string.recollection_fab_collector), fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            RecollectionHeader(state, tab, onBack, onPay = { showPay = true })
            FadeThroughContent(tab) { current ->
                if (current == 0) {
                    CollectorList(
                        state = state,
                        onAdd = { showNew = true },
                        onOpen = onOpenCollector,
                        onRegister = { registerFor = it },
                        onDelete = { deleteFor = it }
                    )
                } else {
                    PaidList(state, onOpenReceipt, onSeeCollectors = { tab = 0 })
                }
            }
        }
    }

    registerFor?.let { row ->
        if (needsPriceSetup(state.priceWith, state.priceWithout)) {
            NoPriceDialog(onDismiss = { registerFor = null }, onGoPrices = onGoPrices)
            return@let
        }
        RegisterSheet(
            title = stringResource(R.string.recollection_register_title),
            subtitle = stringResource(R.string.recollection_register_subtitle, row.name),
            initialKg = "",
            initialFeeding = null,
            priceWith = state.priceWith,
            priceWithout = state.priceWithout,
            onDismiss = { registerFor = null },
            onConfirm = { kg, feeding ->
                viewModel.register(row.id, kg, feeding)
                registerFor = null
            }
        )
    }
    deleteFor?.let { row ->
        RecconDialog(
            onDismissRequest = { deleteFor = null },
            title = stringResource(R.string.recollection_delete_title, row.name),
            message = stringResource(R.string.recollection_delete_message),
            accent = MaterialTheme.colorScheme.error,
            onAccent = MaterialTheme.colorScheme.onError,
            art = DialogArt.Line(R.drawable.ic_trash),
            confirmLabel = stringResource(R.string.recollection_delete),
            onConfirm = { viewModel.deleteCollector(row.id); deleteFor = null },
            dismissLabel = stringResource(R.string.common_cancel)
        )
    }
    if (showNew) {
        NewCollectorSheet(onAdd = viewModel::addCollector, onDismiss = { showNew = false })
    }
    if (showPay) {
        PaySheet(rows = state.toPay, avatars = state.avatars, detailFor = viewModel::payDetail, onPay = viewModel::pay, onDismiss = { showPay = false })
    }
    LaunchedEffect(state.allPaid) { if (state.allPaid) showPay = false }
    if (state.allPaid) {
        RecconDialog(
            onDismissRequest = viewModel::allPaidHandled,
            title = stringResource(R.string.recollection_all_paid_title),
            message = stringResource(R.string.recollection_all_paid_message),
            accent = colors.accent,
            onAccent = colors.onAccent,
            art = DialogArt.Illustration(R.drawable.ill_empty_recollection),
            confirmLabel = stringResource(R.string.recollection_go_reports),
            onConfirm = { viewModel.allPaidHandled(); onGoReports() },
            dismissLabel = stringResource(R.string.recollection_back_home),
            onDismiss = { viewModel.allPaidHandled(); onBack() }
        )
    }
}

@Composable
private fun RecollectionHeader(state: RecollectionUiState, tab: Int, onBack: () -> Unit, onPay: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    ModuleHeader {
        Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.padding(start = 0.dp).size(48.dp)) {
                Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.recollection_back_home_cd))
            }
            Text(stringResource(R.string.recollection_title), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 28.sp, modifier = Modifier.padding(start = 4.dp))
            Spacer(Modifier.weight(1f))
            if (tab == 0 && state.toPay.isNotEmpty()) {
                Button(
                    onClick = onPay,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.onAccent, contentColor = colors.accent),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_list_check), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.recollection_pay), fontWeight = FontWeight.Bold)
                }
            }
        }
        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (tab == 0) {
                Icon(painterResource(R.drawable.ic_coffee_bag), contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(28.dp).padding(bottom = 4.dp))
                Text(
                    stringResource(R.string.common_kg_value, formatNumber(state.kgToday)),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                    color = colors.onAccent
                )
                Text(
                    stringResource(R.string.recollection_today_pending, money(state.pendingTotal)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onAccent.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            } else {
                Text(
                    compactMoney(state.paidThisMonth),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                    color = colors.onAccent
                )
                Text(
                    stringResource(R.string.recollection_paid_this_month),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onAccent.copy(alpha = 0.85f),
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun CollectorList(
    state: RecollectionUiState,
    onAdd: () -> Unit,
    onOpen: (Int) -> Unit,
    onRegister: (CollectorRow) -> Unit,
    onDelete: (CollectorRow) -> Unit
) {
    LoadingEmptyContent(
        loading = state.isLoading,
        empty = state.rows.isEmpty(),
        emptyContent = {
            val colors = RecconTheme.colors.recollection
            EmptyState(
                R.drawable.ill_empty_recollection, stringResource(R.string.recollection_empty_title),
                message = stringResource(R.string.recollection_empty_collectors),
                actionLabel = stringResource(R.string.recollection_empty_add), onAction = onAdd,
                accent = colors.accent, onAccent = colors.onAccent
            )
        }
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(state.rows, key = { it.id }) { row ->
            CollectorCard(row, state.avatars[row.id], onOpen = { onOpen(row.id) }, onRegister = { onRegister(row) }, onDelete = { onDelete(row) }, modifier = Modifier.animateItem())
        }
    }
    }
}

@Composable
private fun CollectorCard(row: CollectorRow, avatar: CollectorAvatar?, onOpen: () -> Unit, onRegister: () -> Unit, onDelete: () -> Unit, modifier: Modifier = Modifier) {
    val colors = RecconTheme.colors.recollection
    Surface(modifier = modifier, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
        Row(
            modifier = Modifier.padding(start = 14.dp, top = 12.dp, end = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f).clickable(onClickLabel = stringResource(R.string.recollection_open_detail, row.name), onClick = onOpen),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InitialAvatar(row.name, avatar = avatar)
                Column {
                    Text(row.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                    Text(
                        when {
                            !row.hasPending -> stringResource(R.string.recollection_no_pending)
                            row.kgToday > 0 -> stringResource(R.string.recollection_kg_today, formatNumber(row.kgToday))
                            else -> stringResource(R.string.recollection_no_record_today)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onAccent.copy(alpha = 0.85f)
                    )
                }
            }
            if (!row.hasPending) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_trash), contentDescription = stringResource(R.string.recollection_delete_cd, row.name))
                }
            }
            Button(
                onClick = onRegister,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.onAccent, contentColor = colors.accent),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.recollection_register_cd, row.name))
            }
        }
    }
}

@Composable
private fun PaidList(state: RecollectionUiState, onOpenReceipt: (Int, String) -> Unit, onSeeCollectors: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    LoadingEmptyContent(
        loading = state.isLoading,
        empty = state.paidWeeks.isEmpty(),
        emptyContent = {
            EmptyState(
                R.drawable.ill_empty_ledger, stringResource(R.string.recollection_empty_paid),
                actionLabel = stringResource(R.string.recollection_empty_see_collectors), onAction = onSeeCollectors, actionIcon = null,
                accent = colors.accent, onAccent = colors.onAccent
            )
        }
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.paidWeeks.forEach { week ->
            item(key = "w${week.start}") {
                Text(weekLabel(week.start, week.end), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), modifier = Modifier.animateItem())
            }
            items(week.items, key = { "${week.start}-${it.collectorId}" }) { paid ->
                Surface(
                    onClick = { onOpenReceipt(paid.collectorId, week.start) },
                    modifier = Modifier.animateItem(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            Modifier.size(46.dp).background(colors.soft, RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center
                        ) { Icon(painterResource(R.drawable.ic_list_check), contentDescription = null, tint = colors.onAccent) }
                        Column(Modifier.weight(1f)) {
                            Text(paid.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                            Text(
                                stringResource(R.string.common_kg_value, formatNumber(paid.kg)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onAccent.copy(alpha = 0.85f)
                            )
                            Text(
                                stringResource(R.string.receipt_view),
                                style = MaterialTheme.typography.labelLarge,
                                color = colors.onAccent
                            )
                        }
                        Text(money(paid.total), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                    }
                }
            }
        }
    }
    }
}
