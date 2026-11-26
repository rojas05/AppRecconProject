package com.rojasdev.apprecconproject.ui.configuration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.DayKind
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import com.rojasdev.apprecconproject.domain.model.dayKind
import com.rojasdev.apprecconproject.ui.common.longDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** V10 · Configuración: prices, theme, app icon and backup. */
@Composable
fun ConfigurationScreen(
    onBack: () -> Unit,
    onOpenPrices: () -> Unit,
    viewModel: ConfigurationViewModel = hiltViewModel(),
    pricesViewModel: PricesViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val prices by pricesViewModel.uiState.collectAsStateWithLifecycle()
    var edit by remember { mutableStateOf<PriceEdit?>(null) }
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME), viewModel::exportBackup)

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showSnackbar(resources.getString(it))
            viewModel.messageShown()
        }
    }

    PriceEditHost(edit, pricesViewModel) { edit = null }

    Scaffold(containerColor = MaterialTheme.colorScheme.background, snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsHeader(stringResource(R.string.settings_title), onBack)

            SettingsCard(stringResource(R.string.settings_price_per_kilo), action = stringResource(R.string.settings_see_prices), onAction = onOpenPrices, icon = R.drawable.ic_tag_price) {
                // First run: no price yet, the row registers it (id = null, see SettingsRepository.updatePrice).
                (prices.priceYes ?: PriceSetting(null, "yes", 0, "active", "")).let { yes ->
                    PriceRow(stringResource(R.string.common_with_feeding), kiloValue(yes), icon = R.drawable.ic_meal) { edit = PriceEdit.Update(yes) }
                }
                (prices.priceNo ?: PriceSetting(null, "no", 0, "active", "")).let { no ->
                    PriceRow(stringResource(R.string.common_without_feeding), kiloValue(no), icon = R.drawable.ic_meal_off) { edit = PriceEdit.Update(no) }
                }
            }

            SettingsCard(stringResource(R.string.settings_work_prices), action = stringResource(R.string.settings_see_prices), onAction = onOpenPrices) {
                if (prices.workPrices.isEmpty()) {
                    Text(stringResource(R.string.settings_no_work_prices), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                }
                prices.workPrices.forEach { work -> PriceRow(work.name, money(work.cost)) { edit = PriceEdit.Update(work) } }
            }

            SettingsCard(stringResource(R.string.settings_theme)) {
                ThemePicker(state.themeMode, viewModel::setTheme)
            }

            AppIconPicker()

            SettingsCard(stringResource(R.string.settings_data)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 56.dp)) {
                    Icon(painterResource(R.drawable.ic_backup), contentDescription = null, modifier = Modifier.size(24.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.settings_backup), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(lastBackupLabel(state.lastBackupDate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Button(
                        onClick = { backupLauncher.launch(backupFileName()) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
                    ) { Text(stringResource(R.string.settings_backup_export)) }
                }
            }
        }
    }
}

private const val BACKUP_MIME = "application/octet-stream"

private fun backupFileName() = "reccon-copia-${LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))}.db"

@Composable
private fun kiloValue(price: PriceSetting) = if (price.id == null) stringResource(R.string.settings_no_price) else money(price.cost)

@Composable
private fun lastBackupLabel(date: String?): String {
    if (date == null) return stringResource(R.string.settings_backup_never)
    val whenLabel = when (val kind = dayKind(date, LocalDate.now())) {
        DayKind.Today -> stringResource(R.string.settings_backup_today)
        DayKind.Yesterday -> stringResource(R.string.settings_backup_yesterday)
        is DayKind.Weekday -> longDate(kind.date)
    }
    return stringResource(R.string.settings_backup_last, whenLabel)
}

/** Claro / Oscuro / Sistema as one radio group. */
@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Row(Modifier.selectableGroup().fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(ThemeMode.LIGHT to R.string.settings_theme_light, ThemeMode.DARK to R.string.settings_theme_dark, ThemeMode.SYSTEM to R.string.settings_theme_system).forEach { (mode, label) ->
            val isSelected = mode == selected
            Text(
                stringResource(label),
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .selectable(selected = isSelected, role = Role.RadioButton) { onSelect(mode) }
                    .heightIn(min = 48.dp)
                    .padding(vertical = 14.dp)
            )
        }
    }
}
