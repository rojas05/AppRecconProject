package com.rojasdev.apprecconproject.ui.labor

import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.rojasdev.apprecconproject.ui.components.BarTab
import com.rojasdev.apprecconproject.ui.components.ModuleBottomBar
import com.rojasdev.apprecconproject.ui.components.rememberHideOnScroll
import com.rojasdev.apprecconproject.domain.model.LaborWorkerGroup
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.ModuleBand
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.ui.recollection.payDateTime
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.laborWorkerGroups
import com.rojasdev.apprecconproject.domain.model.laborAmount
import androidx.compose.animation.AnimatedVisibility
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.components.FadeThroughContent
import com.rojasdev.apprecconproject.ui.components.LoadingEmptyContent
import com.rojasdev.apprecconproject.ui.components.fabEnter
import com.rojasdev.apprecconproject.ui.components.fabExit
import com.rojasdev.apprecconproject.ui.components.LoadingState
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.weekLabel
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** "$ 50.000" with a no-break space, so the sign never wraps away from the amount. */
internal fun money(value: Double) = "$ ${formatNumber(value)}"

/** V5 Jornales (jornales by day) and its "Pagados" tab, with the V6 sheet on top. */
@Composable
fun LaborScreen(
    onBack: () -> Unit,
    onGoReports: () -> Unit,
    onGoPrices: () -> Unit,
    onOpenReceipt: (workerId: Int, weekStart: String) -> Unit,
    onPaid: (workerId: Int, weekStart: String) -> Unit,
    viewModel: LaborViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showPay by rememberSaveable { mutableStateOf(false) }
    var showNoPrices by rememberSaveable { mutableStateOf(false) }
    var invoiceFor by rememberSaveable { mutableStateOf<Int?>(null) }
    var lockedWorker by rememberSaveable { mutableStateOf<Int?>(null) }
    var editing by remember { mutableStateOf<LaborRow?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val colors = RecconTheme.colors.labor
    val todayName = remember { DateTimeFormatter.ofPattern("EEEE d", Locale.forLanguageTag("es-CO")).format(LocalDate.now()) }
    val subtitle = stringResource(R.string.labor_today_subtitle, todayName)

    val message = state.message?.let { stringResource(it) }
    val messageKind = state.message?.let(::noticeKindFor) ?: NoticeKind.Success
    LaunchedEffect(message) {
        message?.let {
            snackbar.showNotice(it, messageKind)
            viewModel.messageShown()
        }
    }
    LaunchedEffect(state.paidReceipt) {
        state.paidReceipt?.let {
            onPaid(it.workerId, it.weekStart)
            viewModel.receiptHandled()
        }
    }
    val hide = rememberHideOnScroll()
    LaunchedEffect(tab) { hide.visible = true }
    val groups = remember(state.pending, state.workers) { laborWorkerGroups(state.pending, state.workers.associate { it.id to it.name }) }
    val addJornal = { if (state.activities.isEmpty()) showNoPrices = true else showAdd = true }
    LaunchedEffect(state.allPaid) { if (state.allPaid) showPay = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { RecconSnackbarHost(snackbar, colors.accent, colors.onAccent) },
        bottomBar = {
            ModuleBottomBar(
                tabs = listOf(
                    BarTab(stringResource(R.string.labor_tab_labor), painterResource(R.drawable.ic_clock)),
                    BarTab(stringResource(R.string.labor_tab_paid), painterResource(R.drawable.ic_receipt))
                ),
                selected = tab,
                onSelect = { tab = it },
                colors = colors,
                actionLabel = stringResource(R.string.labor_fab),
                actionVisible = !(tab == 0 && !state.isLoading && groups.isEmpty()),
                onAction = addJornal,
                visible = hide.visible
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding()).nestedScroll(hide.connection)) {
            LaborHeader(state, tab, onBack, onPay = { showPay = true })
            FadeThroughContent(tab) { current ->
                if (current == 0) PendingList(
                    state,
                    groups,
                    onEdit = { editing = it },
                    onAddFor = { id -> if (state.activities.isEmpty()) showNoPrices = true else lockedWorker = id },
                    onAdd = addJornal
                ) else PaidList(state, onOpenReceipt, onSeeLabor = { tab = 0 })
            }
        }
    }

    if (showAdd || editing != null || lockedWorker != null) {
        val row = editing
        AddJornalSheet(
            workers = state.workers,
            activities = state.activities,
            editing = row,
            lockedWorkerId = lockedWorker,
            subtitle = if (row == null) subtitle else "${row.workerName} · ${row.date.take(10)}",
            onAddWorker = viewModel::addWorker,
            onDeleteWorker = viewModel::deleteWorker,
            onRenameWorker = viewModel::renameWorker,
            onConfirm = { workerId, days, activity ->
                if (row == null) viewModel.addJornal(workerId, days, activity)
                else viewModel.updateJornal(row.id, days, activity)
                showAdd = false
                editing = null
                lockedWorker = null
            },
            onDismiss = { showAdd = false; editing = null; lockedWorker = null }
        )
    }
    if (showPay) LaborPaySheet(
        rows = state.toPay,
        onChoose = { showPay = false; invoiceFor = it.workerId },
        onDismiss = { showPay = false }
    )
    invoiceFor?.let { id ->
        val rows = state.pending.filter { it.workerId == id }
        if (rows.isEmpty()) invoiceFor = null
        else LaborInvoiceSheet(
            workerName = rows.first().workerName,
            pending = rows,
            onPay = { invoiceFor = null; viewModel.pay(id) },
            onDismiss = { invoiceFor = null }
        )
    }
    if (showNoPrices) {
        RecconDialog(
            onDismissRequest = { showNoPrices = false },
            title = stringResource(R.string.labor_no_prices_title),
            message = stringResource(R.string.labor_no_prices_message),
            accent = colors.accent,
            onAccent = colors.onAccent,
            soft = colors.soft,
            art = DialogArt.Line(R.drawable.ic_tag_price),
            confirmLabel = stringResource(R.string.labor_go_settings),
            onConfirm = { showNoPrices = false; onGoPrices() },
            dismissLabel = stringResource(R.string.common_cancel)
        )
    }
    if (state.allPaid) {
        RecconDialog(
            onDismissRequest = viewModel::allPaidHandled,
            title = stringResource(R.string.labor_all_paid_title),
            message = stringResource(R.string.labor_all_paid_message),
            accent = colors.accent,
            onAccent = colors.onAccent,
            art = DialogArt.Illustration(R.drawable.ill_empty_labor),
            confirmLabel = stringResource(R.string.labor_go_reports),
            onConfirm = { viewModel.allPaidHandled(); onGoReports() },
            dismissLabel = stringResource(R.string.labor_back_home),
            onDismiss = { viewModel.allPaidHandled(); onBack() }
        )
    }
}

@Composable
private fun LaborHeader(state: LaborUiState, tab: Int, onBack: () -> Unit, onPay: () -> Unit) {
    val colors = RecconTheme.colors.labor
    ModuleBand(colors.accent, onAccent = colors.onAccent) {
        Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.labor_back_home_cd))
            }
            Spacer(Modifier.width(4.dp))
            Icon(painterResource(R.drawable.ic_clock), contentDescription = null, modifier = Modifier.size(26.dp))
            Spacer(Modifier.width(10.dp))
            Text(stringResource(R.string.labor_title), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 28.sp)
            Spacer(Modifier.weight(1f))
            AnimatedVisibility(visible = tab == 0 && state.toPay.isNotEmpty(), enter = fabEnter(), exit = fabExit()) {
                Button(
                    onClick = onPay,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.onAccent, contentColor = colors.accent),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_list_check), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.labor_pay), fontWeight = FontWeight.Bold)
                }
            }
        }
        val paidDays = state.paidWeeks.sumOf { w -> w.items.sumOf { it.days } }
        val paidTotal = state.paidWeeks.sumOf { w -> w.items.sumOf { it.total } }
        Row(Modifier.padding(start = 16.dp, top = 6.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("${if (tab == 0) state.today.days else paidDays}", style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp))
            Text(
                if (tab == 0) stringResource(R.string.labor_today_summary, money(state.today.amount)) else stringResource(R.string.labor_paid_summary, money(paidTotal)),
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onAccent.copy(alpha = 0.85f),
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
    }
}

@Composable
private fun JornalIcon() {
    val colors = RecconTheme.colors.labor
    Box(Modifier.size(46.dp).background(colors.soft, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
        Icon(painterResource(R.drawable.ic_clock), contentDescription = null, tint = colors.onSoft)
    }
}

@Composable
private fun PendingList(state: LaborUiState, groups: List<LaborWorkerGroup>, onEdit: (LaborRow) -> Unit, onAddFor: (Int) -> Unit, onAdd: () -> Unit) {
    val colors = RecconTheme.colors.labor
    LoadingEmptyContent(
        loading = state.isLoading,
        empty = groups.isEmpty(),
        emptyContent = {
            EmptyState(
                R.drawable.ill_empty_labor, stringResource(R.string.labor_empty_title), message = stringResource(R.string.labor_empty),
                actionLabel = stringResource(R.string.labor_empty_add), onAction = onAdd,
                accent = colors.accent, onAccent = colors.onAccent
            )
        }
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(groups, key = { it.workerId }) { group ->
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.animateItem()) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        InitialAvatar(group.name, size = 48.dp)
                        Column(Modifier.weight(1f)) {
                            Text(group.name, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold))
                            Text(
                                if (group.rows.isEmpty()) stringResource(R.string.labor_worker_idle)
                                else stringResource(R.string.labor_worker_summary, pluralStringResource(R.plurals.labor_jornales, group.days, group.days), money(group.total)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = { onAddFor(group.workerId) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = colors.tile, contentColor = colors.onTile),
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.size(48.dp)
                        ) { Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.labor_add_for_cd, group.name)) }
                    }
                    group.rows.forEach { row ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .clickable(onClickLabel = stringResource(R.string.labor_update_cd, row.workerName)) { onEdit(row) }
                                .heightIn(min = 48.dp).padding(horizontal = 4.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(row.activity, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
                                Text(
                                    payDateTime(row.date),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    stringResource(
                                        R.string.labor_row_calc,
                                        pluralStringResource(R.plurals.labor_jornales, row.days, row.days),
                                        money(row.price.toDouble())
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(money(laborAmount(row.days, row.price)), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PaidList(state: LaborUiState, onOpenReceipt: (Int, String) -> Unit, onSeeLabor: () -> Unit) {
    val colors = RecconTheme.colors.labor
    LoadingEmptyContent(
        loading = state.isLoading,
        empty = state.paidWeeks.isEmpty(),
        emptyContent = {
            EmptyState(
                R.drawable.ill_empty_ledger, stringResource(R.string.labor_empty_paid),
                actionLabel = stringResource(R.string.labor_empty_see), onAction = onSeeLabor, actionIcon = null,
                accent = colors.accent, onAccent = colors.onAccent
            )
        }
    ) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.paidWeeks.forEach { week ->
            item(key = "w${week.start}") {
                Text(weekLabel(week.start, week.end), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold), modifier = Modifier.animateItem())
            }
            items(week.items, key = { "${week.start}-${it.workerId}" }) { paid ->
                Surface(
                    onClick = { onOpenReceipt(paid.workerId, week.start) },
                    modifier = Modifier.animateItem(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JornalIcon()
                        Column(Modifier.weight(1f)) {
                            Text(paid.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                            Text(
                                pluralStringResource(R.plurals.labor_jornales, paid.days, paid.days),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                stringResource(R.string.receipt_view),
                                style = MaterialTheme.typography.labelLarge,
                                color = RecconTheme.colors.labor.onSoft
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

/** Round avatar: the worker illustration or, when tiny, the worker's initial. */
@Composable
internal fun InitialAvatar(name: String, size: Dp = 44.dp) {
    val colors = RecconTheme.colors.labor
    if (size >= 32.dp) {
        Image(painterResource(R.drawable.ill_avatar_worker), contentDescription = null, modifier = Modifier.size(size).clip(CircleShape))
        return
    }
    Box(Modifier.size(size).clip(CircleShape).background(colors.soft), contentAlignment = Alignment.Center) {
        Text(
            name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.4f).sp),
            color = colors.onSoft
        )
    }
}
