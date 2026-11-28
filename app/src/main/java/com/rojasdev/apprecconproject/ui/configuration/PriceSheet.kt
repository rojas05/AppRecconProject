package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.KEY_BACKSPACE
import com.rojasdev.apprecconproject.domain.model.PriceKind
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.keypadInput
import com.rojasdev.apprecconproject.domain.model.kind
import com.rojasdev.apprecconproject.domain.model.parsePrice
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.theme.Sora

/** What the V18 sheet edits: an existing (or first-run, id = null) price, or a new jornal activity. */
sealed interface PriceEdit {
    data class Update(val price: PriceSetting) : PriceEdit
    data object NewWork : PriceEdit
}

/** Shows the V18 sheet for [edit] (nothing when null) and sends the result to [viewModel]. */
@Composable
internal fun PriceEditHost(edit: PriceEdit?, viewModel: PricesViewModel, onDismiss: () -> Unit) {
    when (edit) {
        null -> Unit
        is PriceEdit.Update -> PriceSheet(edit.price, nameEditable = false, onDismiss = onDismiss) { _, cost ->
            viewModel.updatePrice(edit.price, cost)
            onDismiss()
        }
        PriceEdit.NewWork -> PriceSheet(null, nameEditable = true, onDismiss = onDismiss) { name, cost ->
            viewModel.addWorkPrice(name, cost)
            onDismiss()
        }
    }
}

/** V18 · "Actualizar precio": same look as the first-run setup (colour band, big read-out, app keypad). */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PriceSheet(current: PriceSetting?, nameEditable: Boolean, onDismiss: () -> Unit, onSave: (String, Int) -> Unit) {
    var digits by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    val cost = parsePrice(digits)
    val perKilo = current != null && current.kind != PriceKind.WORK
    val hasCurrent = current?.id != null
    val style = priceStyle(current?.kind ?: PriceKind.WORK)
    // One keyboard at a time: while the system keyboard types the activity name, it takes the keypad's place.
    val showKeypad = !(nameEditable && WindowInsets.isImeVisible)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = null
    ) {
        Column(Modifier.navigationBarsPadding().verticalScroll(rememberScrollState())) {
            val keyboard = LocalSoftwareKeyboardController.current
            // Clearing focus is not enough: the sheet hands it straight back to the name field. Parking it on the price closes the keyboard.
            val priceFocus = remember { FocusRequester() }
            val closeKeyboard = { priceFocus.requestFocus(); keyboard?.hide() }
            val title = when {
                current == null -> stringResource(R.string.prices_new_activity)
                current.kind == PriceKind.WITH_FEEDING -> stringResource(R.string.prices_kilo_with)
                current.kind == PriceKind.WITHOUT_FEEDING -> stringResource(R.string.prices_kilo_without)
                else -> stringResource(R.string.prices_sheet_title_work, current.name)
            }
            Row(
                Modifier.fillMaxWidth().background(style.accent).padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                PriceTile(style, size = 56.dp)
                Spacer(Modifier.width(14.dp))
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp), color = style.onAccent, modifier = Modifier.weight(1f))
            }
            Column(Modifier.padding(horizontal = 20.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (nameEditable) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(stringResource(R.string.prices_activity_hint)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { closeKeyboard() }),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Text(
                        if (hasCurrent) stringResource(R.string.prices_current_since, money(current!!.cost), stringResource(R.string.prices_since, shortDay(current.date)))
                        else stringResource(R.string.prices_no_current),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (hasCurrent) Text(
                        stringResource(R.string.prices_goes_to_history, money(current!!.cost)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(stringResource(R.string.prices_new_price), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PriceDisplay(digits, style.accent, style.text, perKilo, selected = true, modifier = Modifier.focusRequester(priceFocus).focusable(), onClick = { closeKeyboard() })
                if (showKeypad) PriceKeypad(digits, { digits = it }, style.accent)
                Button(
                    onClick = { onSave(name, cost!!) },
                    enabled = cost != null && (!nameEditable || name.isNotBlank()),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = style.accent, contentColor = style.onAccent)
                ) {
                    Text(stringResource(R.string.prices_save), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
        }
    }
}
