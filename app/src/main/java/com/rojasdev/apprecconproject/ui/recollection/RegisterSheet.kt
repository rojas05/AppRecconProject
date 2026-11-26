package com.rojasdev.apprecconproject.ui.recollection

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.ui.res.painterResource
import com.rojasdev.apprecconproject.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.filled.Scale
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.domain.model.applyKey
import com.rojasdev.apprecconproject.domain.model.collectionTotal
import com.rojasdev.apprecconproject.domain.model.parseKg
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/**
 * V3: kilos + with/without feeding + numeric keypad. Also used by V13 "Actualizar"
 * (prefilled). Like legacy, the feeding choice is required and prices come from the active setting.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RegisterSheet(
    title: String,
    subtitle: String,
    initialKg: String,
    initialFeeding: Boolean?,
    priceWith: Int?,
    priceWithout: Int?,
    onDismiss: () -> Unit,
    onConfirm: (kg: Double, withFeeding: Boolean) -> Unit
) {
    val colors = RecconTheme.colors.recollection
    var kgText by rememberSaveable { mutableStateOf(initialKg) }
    var feeding by rememberSaveable { mutableStateOf(initialFeeding) }
    val kg = parseKg(kgText)
    val price = when (feeding) { true -> priceWith; false -> priceWithout; null -> null }
    val ready = kg != null && price != null
    val kgSuffix = stringResource(R.string.common_kg_suffix)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(40.dp).background(colors.accent, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(Icons.Default.Scale, contentDescription = null, tint = colors.onAccent) }
                Column {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Surface(shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surface) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(stringResource(R.string.register_kg_title), style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(bottom = 8.dp))
                    Text(
                        buildAnnotatedString {
                            append(kgText.ifEmpty { "0" })
                            withStyle(SpanStyle(fontSize = 20.sp, color = MaterialTheme.colorScheme.onSurface)) { append(kgSuffix) }
                        },
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 44.sp),
                        color = colors.onSoft
                    )
                }
            }
            Text(stringResource(R.string.register_feeding), style = MaterialTheme.typography.titleSmall)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FeedingChoice(stringResource(R.string.register_with), R.drawable.ic_meal, priceWith, feeding == true, Modifier.weight(1f)) { feeding = true }
                FeedingChoice(stringResource(R.string.register_without), R.drawable.ic_meal_off, priceWithout, feeding == false, Modifier.weight(1f)) { feeding = false }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(stringResource(R.string.register_payment), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp))
                Text(
                    if (kg != null && price != null) money(collectionTotal(kg, price)) else stringResource(R.string.common_money, "0"),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp)
                )
            }
            Keypad { key -> kgText = applyKey(kgText, key) }
            Button(
                onClick = { onConfirm(kg!!, feeding!!) },
                enabled = ready,
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                modifier = Modifier.fillMaxWidth().height(58.dp)
            ) { Text(stringResource(R.string.register_done), style = MaterialTheme.typography.titleSmall.copy(fontSize = 17.sp, fontWeight = FontWeight.Bold)) }
        }
    }
}

@Composable
private fun FeedingChoice(label: String, @DrawableRes icon: Int, price: Int?, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    Surface(
        modifier = modifier.height(52.dp),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) colors.soft else MaterialTheme.colorScheme.surface,
        border = BorderStroke(2.dp, if (selected) colors.accent else MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(20.dp), tint = if (selected) colors.onSoft else MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.register_feeding_choice, label, price?.let { money(it.toDouble()) } ?: stringResource(R.string.register_no_price)),
                style = MaterialTheme.typography.titleSmall,
                color = if (selected) colors.onSoft else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

/** 3×4 numeric keypad; a null key is backspace. */
@Composable
private fun Keypad(onKey: (Char?) -> Unit) {
    val rows = listOf(listOf('1', '2', '3'), listOf('4', '5', '6'), listOf('7', '8', '9'), listOf(',', '0', null))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { key ->
                    Surface(
                        modifier = Modifier.weight(1f).height(54.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        onClick = { onKey(key) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (key == null) Icon(Icons.AutoMirrored.Outlined.Backspace, contentDescription = stringResource(R.string.register_backspace_cd))
                            else Text(key.toString(), style = MaterialTheme.typography.titleMedium.copy(fontSize = 22.sp))
                        }
                    }
                }
            }
        }
    }
}
