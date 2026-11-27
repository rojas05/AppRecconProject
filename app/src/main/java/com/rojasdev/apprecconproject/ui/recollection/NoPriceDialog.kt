package com.rojasdev.apprecconproject.ui.recollection

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rojasdev.apprecconproject.R

/** Shown instead of the register sheet while a per-kilo price is missing (same pattern as the Jornales dialog). */
@Composable
fun NoPriceDialog(onDismiss: () -> Unit, onGoPrices: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.no_price_title)) },
        text = { Text(stringResource(R.string.no_price_message)) },
        confirmButton = { TextButton(onClick = { onDismiss(); onGoPrices() }) { Text(stringResource(R.string.no_price_go)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel)) } }
    )
}
