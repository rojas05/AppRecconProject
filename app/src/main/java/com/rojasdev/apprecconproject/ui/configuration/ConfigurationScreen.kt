package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import com.rojasdev.apprecconproject.ui.components.SectionTitle
import com.rojasdev.apprecconproject.ui.theme.*

@Composable
fun ConfigurationScreen(
    onBack: () -> Unit,
    viewModel: ConfigurationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showUpdateDialog by remember { mutableStateOf<PriceSetting?>(null) }
    var showAddWorkDialog by remember { mutableStateOf(false) }

    if (showUpdateDialog != null) {
        UpdatePriceDialog(
            setting = showUpdateDialog!!,
            onDismiss = { showUpdateDialog = null },
            onConfirm = { newPrice ->
                viewModel.updatePrice(showUpdateDialog!!, newPrice)
                showUpdateDialog = null
            }
        )
    }

    if (showAddWorkDialog) {
        AddWorkPriceDialog(
            onDismiss = { showAddWorkDialog = false },
            onConfirm = { name, price ->
                viewModel.addWorkPrice(name, price)
                showAddWorkDialog = false
            }
        )
    }

    ConfigurationContent(
        uiState = uiState,
        onBack = onBack,
        onUpdatePrice = { showUpdateDialog = it },
        onAddWork = { showAddWorkDialog = true }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigurationContent(
    uiState: ConfigurationUiState,
    onBack: () -> Unit,
    onUpdatePrice: (PriceSetting) -> Unit,
    onAddWork: () -> Unit
) {
    Scaffold(
        topBar = {
            RecconTopBar(
                title = stringResource(R.string.settings_title),
                accent = Color(0xFF434342), // Dark gray from legacy
                onBack = onBack
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFFE7E7E7)) // gray_light
                .verticalScroll(rememberScrollState())
        ) {
            // 1. Recolección Section (Rojo)
            SectionTitle(stringResource(R.string.settings_section_recollection), ThunderbirdLegacy)

            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // First run: no price yet, the card registers it (Id = null, see ConfigurationViewModel.updatePrice).
                (uiState.priceYesAliment ?: PriceSetting(null, "yes", 0, "active", "")).let {
                    ActivePriceCard(it, stringResource(R.string.settings_with_feeding_short), painterResource(id = R.drawable.ic_kilogramo), ThunderbirdLegacy, Modifier.weight(1f)) { onUpdatePrice(it) }
                }
                (uiState.priceNoAliment ?: PriceSetting(null, "no", 0, "active", "")).let {
                    ActivePriceCard(it, stringResource(R.string.settings_without_feeding_short), painterResource(id = R.drawable.ic_bolsa_de_cafe), ThunderbirdLegacy, Modifier.weight(1f)) { onUpdatePrice(it) }
                }
            }

            Spacer(Modifier.height(24.dp))

            // 2. Trabajos Section (Naranja)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitle(stringResource(R.string.settings_section_labor), OrangeLegacy)
                if (uiState.canAddWorkPrice) {
                    TextButton(onClick = onAddWork, modifier = Modifier.padding(end = Spacing.md)) {
                        Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp), tint = OrangeLegacy)
                        Spacer(Modifier.width(4.dp))
                        Text(stringResource(R.string.settings_add), color = OrangeLegacy, fontFamily = Sora, fontWeight = FontWeight.Black)
                    }
                }
            }

            if (uiState.workPrices.isEmpty()) {
                EmptyState(stringResource(R.string.settings_no_work_prices))
            } else {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    uiState.workPrices.forEach { price ->
                        WorkPriceItem(price) { onUpdatePrice(price) }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            // 3. Historial Section (Gris)
            SectionTitle(stringResource(R.string.settings_section_history), MaterialTheme.colorScheme.onSurfaceVariant)
            
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth().height(100.dp)
            ) {
                items(uiState.archivedPrices) { price ->
                    HistoryPriceCard(price)
                }
            }
            
            Spacer(Modifier.height(24.dp))

            AppIconPicker(modifier = Modifier.padding(horizontal = 16.dp))

            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun ActivePriceCard(
    setting: PriceSetting,
    label: String,
    icon: androidx.compose.ui.graphics.painter.Painter,
    accent: Color,
    modifier: Modifier,
    onUpdate: () -> Unit
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(shape = CircleShape, color = accent.copy(alpha = 0.1f), modifier = Modifier.size(40.dp)) {
                Icon(icon, null, modifier = Modifier.padding(8.dp), tint = accent)
            }
            Spacer(Modifier.height(Spacing.sm))
            Text(label, style = MaterialTheme.typography.labelSmall, fontFamily = Sora, color = Color.Gray)
            Text(stringResource(R.string.common_money_compact, setting.cost), style = MaterialTheme.typography.headlineMedium, fontFamily = Sora, fontWeight = FontWeight.Black, color = accent)
            Spacer(Modifier.height(Spacing.sm))
            Button(
                onClick = onUpdate,
                modifier = Modifier.fillMaxWidth().height(36.dp),
                contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text(stringResource(R.string.settings_change), fontSize = 10.sp, fontFamily = Sora, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
fun WorkPriceItem(price: PriceSetting, onUpdate: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onUpdate() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(id = R.drawable.ic_recolector), null, tint = OrangeLegacy, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(price.name, fontFamily = Sora, fontWeight = FontWeight.Black)
                Text(stringResource(R.string.settings_valid_since, price.date), style = MaterialTheme.typography.labelSmall, fontFamily = Sora, color = Color.Gray)
            }
            Text(stringResource(R.string.common_money_compact, price.cost), fontFamily = Sora, fontWeight = FontWeight.Black, color = OrangeLegacy, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun HistoryPriceCard(price: PriceSetting) {
    Card(
        modifier = Modifier.width(150.dp),
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                when (price.name) {
                    "yes" -> stringResource(R.string.settings_with_feeding_short)
                    "no" -> stringResource(R.string.settings_without_feeding_short)
                    else -> price.name
                },
                style = MaterialTheme.typography.labelSmall,
                fontFamily = Sora,
                fontWeight = FontWeight.Black,
                maxLines = 1
            )
            Text(stringResource(R.string.common_money_compact, price.cost), style = MaterialTheme.typography.titleMedium, fontFamily = Sora, fontWeight = FontWeight.Black, color = Color.DarkGray)
            Text(price.date, style = MaterialTheme.typography.labelSmall, fontFamily = Sora, color = Color.Gray, fontSize = 9.sp)
        }
    }
}

@Composable
fun UpdatePriceDialog(setting: PriceSetting, onDismiss: () -> Unit, onConfirm: (Int) -> Unit) {
    var price by remember { mutableStateOf(setting.cost.toString()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_update_price_title)) },
        text = {
            OutlinedTextField(
                value = price,
                onValueChange = { price = it },
                label = { Text(stringResource(R.string.settings_new_value)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true
            )
        },
        confirmButton = {
            Button(onClick = { price.toIntOrNull()?.let { onConfirm(it) } }) { Text(stringResource(R.string.settings_update_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel_caps)) } }
    )
}

@Composable
fun AddWorkPriceDialog(onDismiss: () -> Unit, onConfirm: (String, Int) -> Unit) {
    var name by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_new_work_price_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(stringResource(R.string.settings_activity_hint)) })
                OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text(stringResource(R.string.settings_value_hint)) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            }
        },
        confirmButton = {
            Button(onClick = { 
                val p = price.toIntOrNull()
                if (name.isNotBlank() && p != null) onConfirm(name, p) 
            }) { Text(stringResource(R.string.settings_add_confirm)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.common_cancel_caps)) } }
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun ConfigurationScreenPreview() {
    RecconTheme {
        ConfigurationContent(
            uiState = ConfigurationUiState(
                priceYesAliment = PriceSetting(1, "yes", 500, "active", "2026-01-01"),
                priceNoAliment = PriceSetting(2, "no", 600, "active", "2026-01-01"),
                workPrices = listOf(PriceSetting(3, "Jornal Diario", 45000, "active", "2026-01-01")),
                archivedPrices = listOf(PriceSetting(4, "yes", 450, "archived", "2025-12-01")),
                canAddWorkPrice = true
            ),
            onBack = {},
            onUpdatePrice = {},
            onAddWork = {}
        )
    }
}
