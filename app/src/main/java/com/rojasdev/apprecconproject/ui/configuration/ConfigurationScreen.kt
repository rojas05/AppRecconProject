package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.Icons
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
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
import androidx.compose.material3.SnackbarHostState
import com.rojasdev.apprecconproject.ui.components.NoticeKind
import com.rojasdev.apprecconproject.ui.components.RecconSnackbarHost
import com.rojasdev.apprecconproject.ui.components.noticeKindFor
import com.rojasdev.apprecconproject.ui.components.showNotice
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import androidx.compose.foundation.layout.Box
import com.rojasdev.apprecconproject.ui.components.LoadingOverlay
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.DayKind
import com.rojasdev.apprecconproject.domain.model.ThemeMode
import com.rojasdev.apprecconproject.domain.model.dayKind
import com.rojasdev.apprecconproject.ui.common.longDate
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** V10 · Ajustes de la app: theme, app icon and backup, plus a way into Precios. Prices live in [PricesScreen]. */
@Composable
fun ConfigurationScreen(
    onBack: () -> Unit,
    onOpenPrices: () -> Unit,
    viewModel: ConfigurationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME), viewModel::exportBackup)

    LaunchedEffect(state.message) {
        state.message?.let {
            snackbar.showNotice(resources.getString(it), noticeKindFor(it))
            viewModel.messageShown()
        }
    }

    Box {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { RecconSnackbarHost(snackbar, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary) },
        topBar = {
            RecconTopBar(
                stringResource(R.string.settings_app_title), MaterialTheme.colorScheme.primary, onBack,
                icon = rememberVectorPainter(Icons.Outlined.Settings)
            )
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(top = 18.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            SettingsCard(stringResource(R.string.settings_prices_card)) {
                PriceRow(stringResource(R.string.prices_title), stringResource(R.string.settings_prices_hint), icon = R.drawable.ic_tag_price, onClick = onOpenPrices)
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
    LoadingOverlay(state.exporting, stringResource(R.string.settings_backup_saving))
    }
}

private const val BACKUP_MIME = "application/octet-stream"

private fun backupFileName() = "reccon-copia-${LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US))}.db"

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
