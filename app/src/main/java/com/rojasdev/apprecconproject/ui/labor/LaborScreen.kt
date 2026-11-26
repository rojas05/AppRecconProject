package com.rojasdev.apprecconproject.ui.labor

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.outlined.Receipt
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
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.dayLabel
import com.rojasdev.apprecconproject.domain.model.groupByDay
import com.rojasdev.apprecconproject.domain.model.laborAmount
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.main.formatNumber
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

internal fun money(value: Double) = "$ ${formatNumber(value)}"

/** V5 Jornales (jornales by day) and its "Pagados" tab, with the V6 sheet on top. */
@Composable
fun LaborScreen(
    onBack: () -> Unit,
    onGoReports: () -> Unit,
    onGoSettings: () -> Unit,
    viewModel: LaborViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    var showPay by rememberSaveable { mutableStateOf(false) }
    var showNoPrices by rememberSaveable { mutableStateOf(false) }
    var editing by remember { mutableStateOf<LaborRow?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val colors = RecconTheme.colors.labor
    val subtitle = remember { "Hoy, " + SimpleDateFormat("EEEE d", Locale.forLanguageTag("es-CO")).format(Date()) }

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(it)
            viewModel.messageShown()
        }
    }
    LaunchedEffect(state.allPaid) { if (state.allPaid) showPay = false }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                listOf("Jornales" to Icons.Default.Schedule, "Pagados" to Icons.Outlined.Receipt)
                    .forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = tab == index,
                            onClick = { tab = index },
                            icon = { Icon(icon, contentDescription = null) },
                            label = { Text(label) },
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
            if (tab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { if (state.activities.isEmpty()) showNoPrices = true else showAdd = true },
                    containerColor = colors.accent,
                    contentColor = colors.onAccent,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Jornal", fontWeight = FontWeight.Bold) }
                )
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(bottom = padding.calculateBottomPadding())) {
            LaborHeader(state, tab, onBack, onPay = { showPay = true })
            if (tab == 0) PendingList(state, onEdit = { editing = it }) else PaidList(state)
        }
    }

    if (showAdd || editing != null) {
        val row = editing
        AddJornalSheet(
            workers = state.workers,
            activities = state.activities,
            editing = row,
            subtitle = if (row == null) subtitle else "${row.name_recolector} · ${row.Fecha.take(10)}",
            onAddWorker = viewModel::addWorker,
            onDeleteWorker = viewModel::deleteWorker,
            onConfirm = { workerId, days, activity ->
                if (row == null) viewModel.addJornal(workerId, days, activity)
                else viewModel.updateJornal(row.PK_ID_Trabajo, days, activity)
                showAdd = false
                editing = null
            },
            onDismiss = { showAdd = false; editing = null }
        )
    }
    if (showPay) LaborPaySheet(rows = state.toPay, onPay = viewModel::pay, onDismiss = { showPay = false })
    if (showNoPrices) {
        AlertDialog(
            onDismissRequest = { showNoPrices = false },
            title = { Text("Configura primero los precios") },
            text = { Text("Para registrar un jornal necesitas al menos una actividad con su precio en Configuración.") },
            confirmButton = { TextButton(onClick = { showNoPrices = false; onGoSettings() }) { Text("Ir a Configuración") } },
            dismissButton = { TextButton(onClick = { showNoPrices = false }) { Text("Cancelar") } }
        )
    }
    if (state.allPaid) {
        AlertDialog(
            onDismissRequest = viewModel::allPaidHandled,
            title = { Text("¡Jornales completados con éxito!") },
            text = { Text("Generar nuevo informe.") },
            confirmButton = { TextButton(onClick = { viewModel.allPaidHandled(); onGoReports() }) { Text("Ir a informes") } },
            dismissButton = { TextButton(onClick = { viewModel.allPaidHandled(); onBack() }) { Text("Volver a inicio") } }
        )
    }
}

@Composable
private fun LaborHeader(state: LaborUiState, tab: Int, onBack: () -> Unit, onPay: () -> Unit) {
    val colors = RecconTheme.colors.labor
    Box(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp)).background(colors.soft)
    ) {
        Image(
            painter = painterResource(R.drawable.texture_contours),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(colors.onSoft),
            modifier = Modifier.matchParentSize().alpha(0.18f)
        )
        Column(
            Modifier.statusBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(Modifier.height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver al inicio")
                }
                Box(Modifier.size(36.dp).background(colors.accent, RoundedCornerShape(12.dp)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Text("Jornales", style = MaterialTheme.typography.titleLarge.copy(fontSize = 21.sp))
                Spacer(Modifier.weight(1f))
                if (tab == 0 && state.toPay.isNotEmpty()) {
                    Button(
                        onClick = onPay,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        contentPadding = PaddingValues(horizontal = 14.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pagar", fontWeight = FontWeight.Bold)
                    }
                }
            }
            val paidDays = state.paidWeeks.sumOf { w -> w.items.sumOf { it.days } }
            val paidTotal = state.paidWeeks.sumOf { w -> w.items.sumOf { it.total } }
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "${if (tab == 0) state.today.days else paidDays}",
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 32.sp),
                    color = colors.onSoft
                )
                Text(
                    if (tab == 0) "jornales hoy · ${money(state.today.amount)}" else "jornales pagados · ${money(paidTotal)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun JornalIcon() {
    val colors = RecconTheme.colors.labor
    Box(Modifier.size(46.dp).background(colors.soft, RoundedCornerShape(16.dp)), contentAlignment = Alignment.Center) {
        Icon(Icons.Default.Schedule, contentDescription = null, tint = colors.onSoft)
    }
}

@Composable
private fun PendingList(state: LaborUiState, onEdit: (LaborRow) -> Unit) {
    if (!state.isLoading && state.pending.isEmpty()) {
        EmptyState("Registra los jornales de tu equipo con el botón «Jornal»")
        return
    }
    val today = remember { Calendar.getInstance() }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        groupByDay(state.pending).forEach { (day, rows) ->
            item(key = "d$day") {
                Text(dayLabel(day, today), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
            items(rows, key = { it.PK_ID_Trabajo }) { row ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clickable(onClickLabel = "Actualizar jornal de ${row.name_recolector}") { onEdit(row) }
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JornalIcon()
                        Column(Modifier.weight(1f)) {
                            Text(row.actividad, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                            Text(
                                "${row.name_recolector} · ${row.cantidad} · ${money(row.Precio.toDouble())}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(money(laborAmount(row.cantidad, row.Precio)), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                    }
                }
            }
        }
    }
}

@Composable
private fun PaidList(state: LaborUiState) {
    if (!state.isLoading && state.paidWeeks.isEmpty()) {
        EmptyState("Aún no hay jornales pagados")
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        state.paidWeeks.forEach { week ->
            item(key = "w${week.start}") {
                Text(week.label, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold))
            }
            items(week.items, key = { "${week.start}-${it.workerId}" }) { paid ->
                Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                    Row(
                        Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        JornalIcon()
                        Column(Modifier.weight(1f)) {
                            Text(paid.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                            Text(
                                "${paid.days} jornales",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(money(paid.total), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                    }
                }
            }
        }
    }
}

/** Round avatar with the worker's initial. */
@Composable
internal fun InitialAvatar(name: String, size: Dp = 44.dp) {
    val colors = RecconTheme.colors.labor
    Box(Modifier.size(size).clip(CircleShape).background(colors.soft), contentAlignment = Alignment.Center) {
        Text(
            name.trim().take(1).uppercase(),
            style = MaterialTheme.typography.titleMedium.copy(fontSize = (size.value * 0.4f).sp),
            color = colors.onSoft
        )
    }
}
