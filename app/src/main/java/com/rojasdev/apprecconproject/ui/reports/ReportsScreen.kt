package com.rojasdev.apprecconproject.ui.reports

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.rojasdev.apprecconproject.ui.components.NoticeKind
import com.rojasdev.apprecconproject.ui.components.RecconSnackbarHost
import com.rojasdev.apprecconproject.ui.components.noticeKindFor
import com.rojasdev.apprecconproject.ui.components.showNotice
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.components.LoadingOverlay
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.ReportPeriod
import com.rojasdev.apprecconproject.domain.repository.StoredReport
import com.rojasdev.apprecconproject.ui.common.MIME_PDF
import com.rojasdev.apprecconproject.ui.common.MIME_XLSX
import com.rojasdev.apprecconproject.ui.common.compactMoney
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.monthYear
import com.rojasdev.apprecconproject.ui.common.openFile
import com.rojasdev.apprecconproject.ui.common.shareFile
import com.rojasdev.apprecconproject.ui.common.weekRange
import com.rojasdev.apprecconproject.ui.theme.Ink
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.animateGrowIn
import com.rojasdev.apprecconproject.ui.theme.animatedAmount
import com.rojasdev.apprecconproject.ui.theme.smoothSize
import com.rojasdev.apprecconproject.ui.theme.Paper
import com.rojasdev.apprecconproject.ui.theme.RecconGreen
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.RecconYellow
import com.rojasdev.apprecconproject.ui.theme.Sora
import java.io.File
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.vector.rememberVectorPainter

private val spanish: Locale = Locale.forLanguageTag("es-CO")

private fun mimeOf(name: String) = if (name.endsWith(".xlsx")) MIME_XLSX else MIME_PDF

private fun share(context: Context, report: StoredReport, chooserTitle: String) =
    shareFile(context, File(report.path), mimeOf(report.name), chooserTitle)

/** V8 Informes · Crear informe tab: weekly, monthly or annual report with a preview, PDF/Excel generation, save and share. */
@Composable
fun ReportsScreen(
    onOpenPdf: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val colors = RecconTheme.colors.accounting
    var pendingSave by remember { mutableStateOf<StoredReport?>(null) }

    fun onPicked(uri: android.net.Uri?) {
        val file = pendingSave
        pendingSave = null
        val out = if (uri != null && file != null) context.contentResolver.openOutputStream(uri) else null
        if (out != null && file != null) viewModel.saveCopy(file, out) else if (uri != null) viewModel.saveFailed()
    }

    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_PDF)) { onPicked(it) }
    val saveXlsx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_XLSX)) { onPicked(it) }

    val message = state.message?.let { stringResource(it) }
    val messageKind = state.message?.let(::noticeKindFor) ?: NoticeKind.Success
    val shareLabel = stringResource(R.string.reports_share_action)
    val openLabel = stringResource(R.string.reports_open_action)
    val chooserTitle = stringResource(R.string.reports_share_chooser)
    val noExcelApp = stringResource(R.string.reports_no_excel_app)
    val scope = rememberCoroutineScope()

    // PDF opens in the app's own viewer; Excel goes to whatever app the phone has for it.
    fun open(report: StoredReport) {
        if (!report.name.endsWith(".xlsx")) return onOpenPdf(report.path)
        if (!openFile(context, File(report.path), MIME_XLSX)) scope.launch {
            if (snackbar.showNotice(noExcelApp, NoticeKind.Error, actionLabel = shareLabel) == SnackbarResult.ActionPerformed) share(context, report, chooserTitle)
        }
    }
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        val ready = state.ready
        val result = snackbar.showNotice(message, messageKind, actionLabel = if (ready != null) openLabel else null)
        if (result == SnackbarResult.ActionPerformed && ready != null) open(ready)
        viewModel.messageShown()
    }

    // The enclosing Informes screen owns the top bar, the tabs and the system insets.
    Box(modifier) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { RecconSnackbarHost(snackbar, colors.accent, colors.onAccent) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { KindSelector(state.kind, viewModel::selectKind) }
            item { PreviewCard(state) }
            if (state.report != null && state.totals.collectors == 0 && state.totals.laborDays == 0) {
                item { EmptyState(R.drawable.ill_empty_ledger, stringResource(R.string.ledger_empty_title), message = stringResource(R.string.ledger_empty_message)) }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { viewModel.generate(xlsx = false) },
                        enabled = state.report != null && !state.busy,
                        colors = ButtonDefaults.buttonColors(containerColor = RecconGreen, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(painterResource(R.drawable.ic_pdf_file), contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.reports_generate_pdf), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { viewModel.generate(xlsx = true) },
                        enabled = state.report != null && !state.busy,
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Outlined.TableChart, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.reports_generate_excel), fontWeight = FontWeight.Bold)
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(R.drawable.ic_list), contentDescription = null, tint = MaterialTheme.colorScheme.onBackground, modifier = Modifier.size(20.dp))
                    Text(
                        stringResource(R.string.reports_generated),
                        fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
            if (state.generated.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.reports_generated_empty),
                        fontFamily = Outfit, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(state.generated, key = { it.path }) { file ->
                GeneratedRow(
                    modifier = Modifier.animateItem(),
                    file = file,
                    softColor = colors.soft,
                    onOpen = { open(file) },
                    onShare = { share(context, file, chooserTitle) },
                    onSave = {
                        pendingSave = file
                        (if (file.name.endsWith(".xlsx")) saveXlsx else savePdf).launch(file.name)
                    }
                )
            }
        }
    }
    LoadingOverlay(visible = state.busy, text = stringResource(R.string.reports_creating))
    }
}

@Composable
private fun KindSelector(selected: ReportKind, onSelect: (ReportKind) -> Unit) {
    Surface(shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Row(Modifier.fillMaxWidth().padding(4.dp)) {
            listOf(
                ReportKind.Weekly to R.string.reports_kind_weekly,
                ReportKind.Monthly to R.string.reports_kind_monthly,
                ReportKind.Annual to R.string.reports_kind_annual
            ).forEach { (kind, label) ->
                val on = kind == selected
                Box(
                    Modifier.weight(1f).clip(RoundedCornerShape(11.dp))
                        .background(if (on) RecconGreen else Color.Transparent)
                        .clickable { onSelect(kind) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(label),
                        fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 14.sp,
                        color = if (on) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun periodText(period: ReportPeriod): String = when (period.kind) {
    ReportKind.Weekly -> weekRange(period.start, period.end, stringResource(R.string.common_day_month_pattern)).let {
        stringResource(R.string.common_week_range, it.first, it.second)
    }
    ReportKind.Monthly -> monthYear(period.start).replaceFirstChar { it.titlecase(spanish) }
    ReportKind.Annual -> stringResource(R.string.reports_year_label, period.start.take(4))
}

/** The "sheet" of the signed report: period, totals and the kilos per day, week or month. */
@Composable
private fun PreviewCard(state: ReportsUiState) {
    val report = state.report
    Surface(shape = RoundedCornerShape(18.dp), color = Ink, modifier = Modifier.fillMaxWidth().smoothSize()) {
        Column(Modifier.padding(18.dp)) {
            Text(
                stringResource(R.string.reports_preview).uppercase(),
                fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, color = RecconYellow
            )
            if (report != null) {
                Text(periodText(report.period), fontFamily = Outfit, fontSize = 13.sp, color = Paper.copy(alpha = 0.8f))
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(painterResource(R.drawable.ic_coffee_bag), contentDescription = null, tint = RecconYellow, modifier = Modifier.size(28.dp))
                Text(
                    stringResource(R.string.reports_kg_unit, formatNumber(animatedAmount(state.totals.kg))),
                    fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, color = RecconYellow
                )
            }
            Text(
                stringResource(
                    when (state.kind) {
                        ReportKind.Weekly -> R.string.reports_hero_weekly
                        ReportKind.Monthly -> R.string.reports_hero_monthly
                        ReportKind.Annual -> R.string.reports_hero_annual
                    }
                ),
                fontFamily = Outfit, fontSize = 12.sp, color = Paper.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Figure(stringResource(R.string.reports_to_pay), compactMoney(animatedAmount(state.totals.collectionTotal)), Modifier.weight(1f))
                Figure(stringResource(R.string.reports_collectors), state.totals.collectors.toString(), Modifier.weight(1f))
                Figure(
                    stringResource(R.string.reports_labor),
                    stringResource(R.string.reports_labor_value, state.totals.laborDays, compactMoney(state.totals.laborTotal)),
                    Modifier.weight(1.3f)
                )
            }
            Spacer(Modifier.height(16.dp))
            Bars(state.bars)
        }
    }
}

@Composable
private fun Figure(label: String, value: String, modifier: Modifier) {
    Column(modifier) {
        Text(label, fontFamily = Outfit, fontSize = 11.sp, color = Paper.copy(alpha = 0.7f))
        Text(value, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Paper)
    }
}

@Composable
private fun Bars(values: List<Double>) {
    val max = (values.maxOrNull() ?: 0.0).takeIf { it > 0 } ?: 1.0
    Row(Modifier.fillMaxWidth().height(56.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        values.forEachIndexed { i, v ->
            val h = key(i) { animateGrowIn((4 + 52 * (v / max)).toFloat()) }
            Box(
                Modifier.weight(1f).height(h.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (v == max && v > 0) RecconRed else RecconGreen.copy(alpha = if (v > 0) 1f else 0.35f))
            )
        }
    }
}

@Composable
private fun GeneratedRow(modifier: Modifier, file: StoredReport, softColor: Color, onOpen: () -> Unit, onShare: () -> Unit, onSave: () -> Unit) {
    val meta = stringResource(
        R.string.reports_file_meta,
        DateTimeFormatter.ofPattern("d MMM, h:mm a", spanish).format(Instant.ofEpochMilli(file.modified).atZone(ZoneId.systemDefault())),
        maxOf(1L, file.bytes / 1024).toInt()
    )
    val isExcel = file.name.endsWith(".xlsx")
    Surface(
        shape = RoundedCornerShape(14.dp), color = MaterialTheme.colorScheme.surface,
        modifier = modifier.fillMaxWidth().heightIn(min = 64.dp).clip(RoundedCornerShape(14.dp))
            .clickable(onClickLabel = stringResource(R.string.reports_open_row_label), onClick = onOpen)
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(softColor), contentAlignment = Alignment.Center) {
                Icon(
                    if (file.name.endsWith(".xlsx")) rememberVectorPainter(Icons.Outlined.TableChart) else painterResource(R.drawable.ic_pdf_file),
                    contentDescription = null, tint = RecconGreen
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text(reportTitle(file.name), fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 2, textAlign = TextAlign.Start)
                Text(
                    stringResource(if (isExcel) R.string.reports_type_excel else R.string.reports_type_pdf) + " · " + meta,
                    fontFamily = Outfit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(stringResource(R.string.reports_open_cta), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RecconTheme.colors.accounting.onSoft)
            }
            IconButton(onClick = onSave) {
                Icon(painterResource(R.drawable.ic_download), contentDescription = stringResource(R.string.reports_save_cd), tint = RecconGreen)
            }
            IconButton(onClick = onShare) {
                Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.reports_share_cd), tint = RecconGreen)
            }
        }
    }
}
