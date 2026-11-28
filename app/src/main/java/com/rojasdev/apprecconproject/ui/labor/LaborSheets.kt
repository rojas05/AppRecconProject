package com.rojasdev.apprecconproject.ui.labor

import com.rojasdev.apprecconproject.domain.model.timeOfDay
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.common.timeLabel
import com.rojasdev.apprecconproject.ui.common.weekdayName
import com.rojasdev.apprecconproject.ui.components.InvoiceLine
import com.rojasdev.apprecconproject.ui.components.InvoiceSheet
import com.rojasdev.apprecconproject.ui.components.invoiceDay
import com.rojasdev.apprecconproject.domain.model.laborPayDetail
import com.rojasdev.apprecconproject.ui.recollection.payDateTime
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.motionSpec
import com.rojasdev.apprecconproject.ui.theme.smoothSize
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.domain.model.LaborPayRow
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.laborAmount
import com.rojasdev.apprecconproject.domain.model.stepDays
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.rememberVectorPainter

/**
 * V6 "Agregar jornal" (also the legacy alertUpdateWork when [editing] is set: the worker stays fixed).
 * Activity = one of the active work prices; days stepper starts at 1 (legacy) and never goes below it.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddJornalSheet(
    workers: List<WorkerRow>,
    activities: List<PriceSetting>,
    editing: LaborRow?,
    lockedWorkerId: Int? = null,
    subtitle: String,
    onAddWorker: (String) -> Unit,
    onDeleteWorker: (Int) -> Unit,
    onRenameWorker: (Int, String) -> Unit,
    onConfirm: (workerId: Int, days: Int, activity: PriceSetting) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = RecconTheme.colors.labor
    val fixed = editing != null || lockedWorkerId != null
    var workerId by rememberSaveable { mutableStateOf(editing?.workerId ?: lockedWorkerId) }
    var activityId by rememberSaveable {
        mutableStateOf(activities.firstOrNull { it.id == editing?.priceId }?.id ?: activities.firstOrNull()?.id)
    }
    var days by rememberSaveable { mutableIntStateOf(editing?.days ?: 1) }
    var picking by rememberSaveable { mutableStateOf(!fixed) }
    var newName by rememberSaveable { mutableStateOf("") }
    var deleteFor by remember { mutableStateOf<WorkerRow?>(null) }
    var renameFor by remember { mutableStateOf<WorkerRow?>(null) }
    var known by remember { mutableStateOf(workers.map { it.id }.toSet()) }

    // A worker just created from this sheet gets selected.
    LaunchedEffect(workers) {
        workers.firstOrNull { it.id !in known }?.let { workerId = it.id; picking = false }
        known = workers.map { it.id }.toSet()
    }

    val activity = activities.firstOrNull { it.id == activityId }
    val workerName = workers.firstOrNull { it.id == workerId }?.name ?: editing?.workerName

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier.imePadding().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 22.dp).smoothSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.size(40.dp).background(colors.tile, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_hoe), contentDescription = null, tint = colors.onTile)
                }
                Column {
                    Text(
                        stringResource(if (editing == null) R.string.labor_sheet_add else R.string.labor_sheet_update),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp)
                    )
                    Text(workerName ?: subtitle, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp), color = if (workerName != null) colors.onSoft else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Worker: fixed while editing (legacy), otherwise a field that opens the picker.
            Surface(
                onClick = { picking = !picking },
                enabled = !fixed,
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    InitialAvatar(workerName ?: "?")
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.labor_worker), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(workerName ?: stringResource(R.string.labor_pick_worker), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                    }
                    if (!fixed) {
                        Icon(
                            if (picking) rememberVectorPainter(Icons.Default.ExpandLess) else painterResource(R.drawable.ic_chevron_forward),
                            contentDescription = stringResource(if (picking) R.string.labor_close_workers_cd else R.string.labor_pick_worker_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (picking && !fixed) {
                LazyColumn(Modifier.heightIn(max = 200.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(workers, key = { it.id }) { w ->
                        Row(Modifier.animateItem(), verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                onClick = { workerId = w.id; picking = false },
                                shape = RoundedCornerShape(16.dp),
                                color = if (w.id == workerId) colors.soft else MaterialTheme.colorScheme.surface,
                                modifier = Modifier.weight(1f).heightIn(min = 48.dp)
                            ) {
                                Row(
                                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    InitialAvatar(w.name, size = 32.dp)
                                    Text(w.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
                                }
                            }
                            IconButton(onClick = { renameFor = w }, modifier = Modifier.size(48.dp)) {
                                Icon(painterResource(R.drawable.ic_pencil), contentDescription = stringResource(R.string.labor_rename_cd, w.name))
                            }
                            if (!w.hasPending) {
                                IconButton(onClick = { deleteFor = w }, modifier = Modifier.size(48.dp)) {
                                    Icon(painterResource(R.drawable.ic_trash), contentDescription = stringResource(R.string.labor_delete_cd, w.name))
                                }
                            }
                        }
                    }
                }
                val addWorker = {
                    if (newName.isNotBlank()) {
                        onAddWorker(newName.trim())
                        newName = ""
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(stringResource(R.string.labor_new_worker)) },
                        singleLine = true,
                        shape = RoundedCornerShape(18.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { addWorker() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accent,
                            focusedLabelColor = colors.onSoft,
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = addWorker,
                        enabled = newName.isNotBlank(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.size(56.dp)
                    ) { Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.labor_add_worker_cd)) }
                }
            }

            Text(stringResource(R.string.labor_activity), style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                activities.forEach { item ->
                    val selected = item.id == activityId
                    val reduced = LocalReducedMotion.current
                    val chipColor by animateColorAsState(if (selected) colors.accent else MaterialTheme.colorScheme.background, motionSpec(reduced, Motion.Short, Motion.Standard), label = "chip")
                    val chipContent by animateColorAsState(if (selected) colors.onAccent else MaterialTheme.colorScheme.onBackground, motionSpec(reduced, Motion.Short, Motion.Standard), label = "chipContent")
                    Surface(
                        onClick = { activityId = item.id },
                        shape = RoundedCornerShape(14.dp),
                        color = chipColor,
                        contentColor = chipContent,
                        border = if (selected) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(item.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
                            Text(money(item.cost.toDouble()), style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp), color = chipContent.copy(alpha = 0.8f))
                        }
                    }
                }
            }

            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 18.dp, top = 10.dp, end = 12.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(stringResource(R.string.labor_days_title), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
                    Surface(
                        onClick = { days = stepDays(days, -1) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(48.dp)
                    ) { Box(contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_minus), contentDescription = stringResource(R.string.labor_less_cd)) } }
                    Text(
                        "$days",
                        style = MaterialTheme.typography.titleLarge.copy(fontSize = 26.sp),
                        modifier = Modifier.padding(horizontal = 14.dp)
                    )
                    Surface(
                        onClick = { days = stepDays(days, 1) },
                        shape = RoundedCornerShape(16.dp),
                        color = colors.accent,
                        contentColor = colors.onAccent,
                        modifier = Modifier.size(48.dp)
                    ) { Box(contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_plus), contentDescription = stringResource(R.string.labor_more_cd)) } }
                }
            }

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    if (activity == null) "" else stringResource(R.string.labor_days_price, days, money(activity.cost.toDouble())),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    money(if (activity == null) 0.0 else laborAmount(days, activity.cost)),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 20.sp)
                )
            }

            Button(
                onClick = {
                    val w = workerId
                    if (w != null && activity != null) onConfirm(w, days, activity)
                },
                enabled = workerId != null && activity != null,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) { Text(stringResource(R.string.labor_done), style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold)) }
        }
    }
    deleteFor?.let { w ->
        RecconDialog(
            onDismissRequest = { deleteFor = null },
            title = stringResource(R.string.labor_delete_title, w.name),
            message = stringResource(R.string.labor_delete_message),
            accent = MaterialTheme.colorScheme.error,
            onAccent = MaterialTheme.colorScheme.onError,
            art = DialogArt.Line(R.drawable.ic_trash),
            confirmLabel = stringResource(R.string.labor_delete),
            onConfirm = {
                if (workerId == w.id) workerId = null
                onDeleteWorker(w.id)
                deleteFor = null
            },
            dismissLabel = stringResource(R.string.common_cancel)
        )
    }
    // Legacy ActivityDetalleWork "edit" menu: a misspelt worker can be renamed instead of deleted.
    renameFor?.let { w ->
        var name by rememberSaveable(w.id) { mutableStateOf(w.name) }
        RecconDialog(
            onDismissRequest = { renameFor = null },
            title = stringResource(R.string.collector_detail_rename),
            accent = colors.accent,
            onAccent = colors.onAccent,
            confirmLabel = stringResource(R.string.common_save),
            confirmEnabled = name.isNotBlank(),
            onConfirm = { onRenameWorker(w.id, name); renameFor = null },
            dismissLabel = stringResource(R.string.common_cancel)
        ) {
            OutlinedTextField(
                value = name, onValueChange = { name = it }, singleLine = true,
                label = { Text(stringResource(R.string.collector_detail_worker_name)) },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** "Pagar": workers with unpaid jornales; choosing one hands over to the invoice sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LaborPaySheet(rows: List<LaborPayRow>, onChoose: (LaborPayRow) -> Unit, onDismiss: () -> Unit) {
    val colors = RecconTheme.colors.labor

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(stringResource(R.string.labor_pay), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
            Text(stringResource(R.string.labor_pay_choose), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.workerId }) { row ->
                    Surface(onClick = { onChoose(row) }, modifier = Modifier.animateItem(), shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InitialAvatar(row.name)
                            Column(Modifier.weight(1f)) {
                                Text(row.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                                Text(
                                    pluralStringResource(R.plurals.labor_jornales, row.days, row.days),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(money(row.total), style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp), color = colors.onSoft)
                        }
                    }
                }
            }
        }
    }
}

/** Pay confirmation as an invoice: the worker's pending jornales by day, fixed total and Pagar. */
@Composable
fun LaborInvoiceSheet(workerName: String, pending: List<LaborRow>, onPay: () -> Unit, onDismiss: () -> Unit) {
    val detail = remember(pending) { laborPayDetail(pending) }
    // Strings resolve here: the invoiceDay lambda below is not composable.
    val days = detail.lines.groupBy { it.date.take(10) }.toList().map { (day, lines) ->
        Triple(
            stringResource(R.string.receipt_day_label, weekdayName(day), shortDay(day)),
            money(lines.sumOf { it.amount }),
            lines.map { line ->
                InvoiceLine(
                    key = line.id,
                    time = timeOfDay(line.date)?.let(::timeLabel),
                    title = line.activity,
                    detail = stringResource(
                        R.string.labor_row_calc,
                        pluralStringResource(R.plurals.labor_jornales, line.days, line.days),
                        money(line.price.toDouble())
                    ),
                    amount = money(line.amount)
                )
            }
        ) to day
    }
    InvoiceSheet(
        colors = RecconTheme.colors.labor,
        icon = R.drawable.ic_list_check,
        title = stringResource(R.string.labor_pay_confirm_title, workerName),
        subtitle = pluralStringResource(R.plurals.labor_jornales, detail.days, detail.days),
        summaryLabel = stringResource(R.string.labor_invoice_days),
        summaryValue = detail.days.toString(),
        totalLabel = stringResource(R.string.labor_invoice_total),
        total = money(detail.total),
        payLabel = stringResource(R.string.labor_pay),
        cancelLabel = stringResource(R.string.common_cancel),
        onPay = onPay,
        onDismiss = onDismiss
    ) {
        days.forEachIndexed { index, (d, day) ->
            invoiceDay(key = day, title = d.first, subtotal = d.second, lines = d.third, zebra = index % 2 == 0)
        }
    }
}
