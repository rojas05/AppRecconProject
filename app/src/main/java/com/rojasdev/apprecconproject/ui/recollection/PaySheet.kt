package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.R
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
import androidx.compose.runtime.getValue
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
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/**
 * "Pagar": the legacy "Pagos" list. Each collector with unpaid collections shows kilos and total;
 * tapping one asks for confirmation (legacy alertCancelCollection) and then pays that collector.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PaySheet(rows: List<PayRow>, onPay: (Int) -> Unit, onDismiss: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    var confirm by remember { mutableStateOf<PayRow?>(null) }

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
                        onClick = { confirm = row },
                        modifier = Modifier.animateItem(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            InitialAvatar(row.name)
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
    confirm?.let { row ->
        AlertDialog(
            onDismissRequest = { confirm = null },
            title = { Text(stringResource(R.string.pay_sheet_confirm_title, row.name)) },
            text = { Text(stringResource(R.string.pay_sheet_confirm_message, formatNumber(row.kg), money(row.total))) },
            confirmButton = { TextButton(onClick = { onPay(row.id); confirm = null }) { Text(stringResource(R.string.recollection_pay)) } },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(R.string.common_cancel)) } }
        )
    }
}
