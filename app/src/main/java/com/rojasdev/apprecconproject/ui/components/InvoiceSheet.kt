package com.rojasdev.apprecconproject.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.ui.theme.RecconModuleColors

/** Header of the module sheets (register, new activity, pay): icon tile, title and a subtitle line. */
@Composable
fun SheetHeader(@DrawableRes icon: Int, title: String, subtitle: String, colors: RecconModuleColors) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(40.dp).background(colors.tile, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
            Icon(painterResource(icon), contentDescription = null, tint = colors.onTile)
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
            Text(subtitle, style = MaterialTheme.typography.titleSmall.copy(fontSize = 16.sp), color = colors.onSoft)
        }
    }
}

/** One record of an invoice day: time, what it was, the detail of quantity × price, and what it earned. */
data class InvoiceLine(val key: Any, val time: String?, val title: String, val detail: String, val amount: String)

/** A day of the invoice: "Lunes 24 nov" with its subtotal, then its records. Call inside [InvoiceSheet] content. */
fun LazyListScope.invoiceDay(key: Any, title: String, subtotal: String, lines: List<InvoiceLine>, zebra: Boolean) {
    item(key = key) {
        val ground = if (zebra) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.Transparent
        Column(
            Modifier.fillMaxWidth().background(ground, RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
                Text(subtotal, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp))
            }
            lines.forEach { line ->
                Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            listOfNotNull(line.time, line.title).joinToString(" · "),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                        Text(line.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(line.amount, style = MaterialTheme.typography.bodyMedium, softWrap = false)
                }
            }
        }
    }
}

/**
 * Pay confirmation in the style of the register sheets: header, the invoice paper that scrolls
 * (days and records from [content], usually [invoiceDay]), then fixed totals and the Pagar action,
 * so the amount to pay and the button never leave the screen.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceSheet(
    colors: RecconModuleColors,
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    summaryLabel: String,
    summaryValue: String,
    totalLabel: String,
    total: String,
    payLabel: String,
    cancelLabel: String,
    onPay: () -> Unit,
    onDismiss: () -> Unit,
    content: LazyListScope.() -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        // The sheet stops at 65% of the screen (drag handle included) so the module stays in sight; longer
        // invoices scroll inside the paper while the totals and the buttons stay put.
        val maxContent = LocalConfiguration.current.screenHeightDp.dp * MAX_SHEET_FRACTION - DRAG_HANDLE_HEIGHT
        Column(
            Modifier.heightIn(max = maxContent).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SheetHeader(icon, title, subtitle, colors)
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().weight(1f, fill = false)
            ) {
                LazyColumn(
                    Modifier.heightIn(min = 96.dp),
                    contentPadding = PaddingValues(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    content = content
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row {
                    Text(summaryLabel, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(summaryValue, style = MaterialTheme.typography.bodyLarge)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(totalLabel, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Text(total, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold), color = colors.onSoft)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1f).height(56.dp)) {
                    Text(cancelLabel, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                Button(
                    onClick = onPay,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(2f).height(56.dp)
                ) { Text(payLabel, style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold)) }
            }
        }
    }
}

private const val MAX_SHEET_FRACTION = 0.65f
// Material 3 default drag handle: 4dp bar with 22dp above and below.
private val DRAG_HANDLE_HEIGHT = 48.dp
