package com.rojasdev.apprecconproject.ui.recollection

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/** Shown instead of the register sheet while a per-kilo price is missing (same pattern as the Jornales dialog). */
@Composable
fun NoPriceDialog(onDismiss: () -> Unit, onGoPrices: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    RecconDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.no_price_title),
        message = stringResource(R.string.no_price_message),
        accent = colors.accent,
        onAccent = colors.onAccent,
        art = DialogArt.Line(R.drawable.ic_tag_price),
        confirmLabel = stringResource(R.string.no_price_go),
        onConfirm = { onDismiss(); onGoPrices() },
        dismissLabel = stringResource(R.string.common_cancel)
    )
}
