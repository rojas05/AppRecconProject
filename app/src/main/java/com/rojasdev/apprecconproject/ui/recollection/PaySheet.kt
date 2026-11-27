package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.Flow
import com.rojasdev.apprecconproject.domain.model.CollectionPayDetail
import com.rojasdev.apprecconproject.domain.model.CollectionPayLine
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.common.timeLabel
import com.rojasdev.apprecconproject.ui.common.weekdayName
import com.rojasdev.apprecconproject.domain.model.timeOfDay
import com.rojasdev.apprecconproject.ui.components.InvoiceLine
import com.rojasdev.apprecconproject.ui.components.InvoiceSheet
import com.rojasdev.apprecconproject.ui.components.invoiceDay
import androidx.compose.ui.res.pluralStringResource
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/**
 * "Pagar": the legacy "Pagos" list. Each collector with unpaid collections shows kilos and total;
 * tapping one hands it to [onChoose], which opens that collector's [PayInvoiceSheet].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaySheet(rows: List<PayRow>, avatars: Map<Int, CollectorAvatar>, onChoose: (PayRow) -> Unit, onDismiss: () -> Unit) {
    val colors = RecconTheme.colors.recollection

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
            Text(stringResource(R.string.recollection_pay), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
            Text(stringResource(R.string.pay_sheet_choose), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            LazyColumn(Modifier.heightIn(max = 420.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(rows, key = { it.id }) { row ->
                    Surface(
                        onClick = { onChoose(row) },
                        modifier = Modifier.animateItem(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InitialAvatar(row.name, avatar = avatars[row.id])
                            Column(Modifier.weight(1f)) {
                                Text(row.name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp))
                                Text(
                                    stringResource(R.string.common_kg_value, formatNumber(row.kg)),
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

/** The pending records of [row] as an invoice grouped by day; [onPay] pays them, [onDismiss] cancels. */
@Composable
fun PayInvoiceSheet(row: PayRow, detailFor: (Int) -> Flow<CollectionPayDetail>, onPay: () -> Unit, onDismiss: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    val detail by remember(row.id) { detailFor(row.id) }
        .collectAsState(initial = CollectionPayDetail(emptyList(), row.kg, row.total))
    val feedingYes = stringResource(R.string.report_feeding_yes)
    val feedingNo = stringResource(R.string.report_feeding_no)
    // Composable strings are resolved here, the invoice builder below is not composable.
    val days = detail.lines.groupBy { it.date.take(10) }.map { (day, lines) ->
        Triple(
            day,
            stringResource(R.string.receipt_day_label, weekdayName(day), shortDay(day)),
            lines.map { line ->
                InvoiceLine(
                    key = line.id,
                    time = timeOfDay(line.date)?.let(::timeLabel),
                    title = if (line.withFeeding) feedingYes else feedingNo,
                    detail = stringResource(R.string.recollection_invoice_detail, formatNumber(line.kg), formatNumber(line.price)),
                    amount = money(line.amount)
                )
            } to lines.sumOf { it.amount }
        )
    }
    InvoiceSheet(
        colors = colors,
        icon = R.drawable.ic_list_check,
        title = stringResource(R.string.pay_sheet_confirm_title, row.name),
        subtitle = pluralStringResource(R.plurals.recollection_invoice_subtitle, detail.lines.size, detail.lines.size, formatNumber(detail.kg)),
        summaryLabel = stringResource(R.string.recollection_invoice_total_kg),
        summaryValue = stringResource(R.string.common_kg_value, formatNumber(detail.kg)),
        totalLabel = stringResource(R.string.recollection_invoice_total),
        total = money(detail.total),
        payLabel = stringResource(R.string.recollection_pay),
        cancelLabel = stringResource(R.string.common_cancel),
        onPay = onPay,
        onDismiss = onDismiss
    ) {
        days.forEachIndexed { index, (day, title, linesAndSum) ->
            invoiceDay(day, title, money(linesAndSum.second), linesAndSum.first, zebra = index % 2 == 0)
        }
    }
}

/** Legacy viewHolderCancelCollection: feeding and price, kilos, and what the record earned ("Ganado"). */
@Composable
private fun PayLineRow(line: CollectionPayLine) {
    // One column: date and time on top, details below, "Ganado" on its own line at the end, so nothing is squeezed.
    Column(Modifier.fillMaxWidth()) {
            Text(payDateTime(line.date), style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
            Text(
                stringResource(
                    if (line.withFeeding) R.string.recollection_pay_feeding_yes else R.string.recollection_pay_feeding_no,
                    formatNumber(line.price)
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                stringResource(R.string.common_kg_value, formatNumber(line.kg)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        Text(
            stringResource(R.string.recollection_pay_ganado, money(line.amount)),
            style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
            modifier = Modifier.align(Alignment.End)
        )
    }
}
