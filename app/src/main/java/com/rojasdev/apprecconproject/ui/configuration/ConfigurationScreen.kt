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
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.ui.components.RollingText
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Sora
import com.rojasdev.apprecconproject.ui.theme.motionSpec
import kotlinx.coroutines.delay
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
    onDataDeleted: () -> Unit,
    viewModel: ConfigurationViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val resources = LocalResources.current
    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(BACKUP_MIME), viewModel::exportBackup)
    // A backup is a plain .db file with no registered MIME type, so any file may be picked; the restore checks it.
    var pendingRestore by rememberSaveable { mutableStateOf<Uri?>(null) }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { pendingRestore = it }
    var deleteStep by rememberSaveable { mutableStateOf(DeleteStep.NONE) }

    LaunchedEffect(state.dataDeleted) { if (state.dataDeleted) onDataDeleted() }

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
                DataRow(R.drawable.ic_backup, stringResource(R.string.settings_backup), lastBackupLabel(state.lastBackupDate), stringResource(R.string.settings_backup_export)) {
                    backupLauncher.launch(backupFileName())
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DataRow(R.drawable.ic_download, stringResource(R.string.settings_restore), stringResource(R.string.settings_restore_hint), stringResource(R.string.settings_restore_import), outlined = true) {
                    restoreLauncher.launch(arrayOf("*/*"))
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                DataRow(R.drawable.ic_trash, stringResource(R.string.settings_delete_all), stringResource(R.string.settings_delete_all_hint), stringResource(R.string.settings_delete_all_action), danger = true) {
                    viewModel.requestDeleteAll { deleteStep = DeleteStep.WARNING }
                }
            }
        }
    }
    LoadingOverlay(state.busy != null, state.busy?.let { stringResource(it) }.orEmpty())
    }

    pendingRestore?.let { uri ->
        RecconDialog(
            onDismissRequest = { pendingRestore = null },
            title = stringResource(R.string.settings_restore_confirm_title),
            message = stringResource(R.string.settings_restore_confirm_message),
            accent = MaterialTheme.colorScheme.primary,
            onAccent = MaterialTheme.colorScheme.onPrimary,
            art = DialogArt.Line(R.drawable.ic_download),
            confirmLabel = stringResource(R.string.settings_restore_confirm),
            onConfirm = { pendingRestore = null; viewModel.restoreBackup(uri) },
            dismissLabel = stringResource(R.string.common_cancel)
        )
    }
    when (deleteStep) {
        DeleteStep.NONE -> Unit
        DeleteStep.WARNING -> RecconDialog(
            onDismissRequest = { deleteStep = DeleteStep.NONE },
            title = stringResource(R.string.settings_delete_title),
            message = stringResource(R.string.settings_delete_message),
            accent = MaterialTheme.colorScheme.error,
            onAccent = MaterialTheme.colorScheme.onError,
            art = DialogArt.Line(R.drawable.ic_alert),
            confirmLabel = stringResource(R.string.settings_delete_confirm),
            onConfirm = { deleteStep = DeleteStep.COUNTDOWN },
            dismissLabel = stringResource(R.string.common_cancel)
        )
        DeleteStep.COUNTDOWN -> DeleteCountdown(
            onFinished = { deleteStep = DeleteStep.NONE; viewModel.deleteAll() },
            onStop = { deleteStep = DeleteStep.NONE; viewModel.deleteStopped() }
        )
    }
}

private enum class DeleteStep { NONE, WARNING, COUNTDOWN }

/** Legacy alertCountDown: 20 s to change your mind; «Detener» (or back) cancels, zero deletes. */
private const val DELETE_COUNTDOWN_SECONDS = 20

@Composable
private fun DeleteCountdown(onFinished: () -> Unit, onStop: () -> Unit) {
    var left by rememberSaveable { mutableIntStateOf(DELETE_COUNTDOWN_SECONDS) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1_000)
            left--
        }
        onFinished()
    }
    val danger = MaterialTheme.colorScheme.error
    val progress by animateFloatAsState(
        left / DELETE_COUNTDOWN_SECONDS.toFloat(),
        motionSpec(LocalReducedMotion.current, 1_000, LinearEasing),
        label = "countdown"
    )
    RecconDialog(
        onDismissRequest = onStop,
        title = stringResource(R.string.settings_delete_countdown_title),
        message = stringResource(R.string.settings_delete_countdown_message),
        accent = danger,
        onAccent = MaterialTheme.colorScheme.onError,
        confirmLabel = null,
        onConfirm = {},
        dismissLabel = stringResource(R.string.settings_delete_stop),
        dismissOnOutside = false
    ) {
        Box(Modifier.size(132.dp).align(Alignment.CenterHorizontally), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxSize(),
                color = danger,
                trackColor = danger.copy(alpha = 0.15f),
                strokeWidth = 8.dp
            )
            RollingText("$left", TextStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 44.sp), danger)
        }
    }
}

/** One line of the Datos card: icon, title and hint, and its action button (filled, outlined or in the alert tone). */
@Composable
private fun DataRow(
    @DrawableRes icon: Int,
    title: String,
    hint: String,
    action: String,
    outlined: Boolean = false,
    danger: Boolean = false,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 64.dp).padding(vertical = 4.dp)) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp), tint = if (danger) scheme.error else scheme.onSurfaceVariant)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = if (danger) scheme.error else scheme.onSurface)
            Text(hint, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        when {
            danger -> OutlinedButton(onClick = onClick, border = BorderStroke(1.5.dp, scheme.error), colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.error)) { Text(action) }
            outlined -> OutlinedButton(onClick = onClick, border = BorderStroke(1.5.dp, scheme.primary), colors = ButtonDefaults.outlinedButtonColors(contentColor = scheme.primary)) { Text(action) }
            else -> Button(onClick = onClick, colors = ButtonDefaults.buttonColors(containerColor = scheme.primary, contentColor = scheme.onPrimary)) { Text(action) }
        }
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
