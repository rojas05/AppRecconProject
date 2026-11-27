package com.rojasdev.apprecconproject.ui.receipt

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import com.rojasdev.apprecconproject.ui.components.NoticeKind
import com.rojasdev.apprecconproject.ui.components.RecconSnackbarHost
import com.rojasdev.apprecconproject.ui.components.noticeKindFor
import com.rojasdev.apprecconproject.ui.components.showNotice
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.data.export.ReportStamp
import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.ReceiptKind
import com.rojasdev.apprecconproject.domain.model.receiptFileName
import com.rojasdev.apprecconproject.ui.common.MIME_PDF
import com.rojasdev.apprecconproject.ui.common.timeLabel
import com.rojasdev.apprecconproject.ui.common.compactMoney
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.shareFile
import com.rojasdev.apprecconproject.ui.common.longDate
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.common.weekdayName
import com.rojasdev.apprecconproject.ui.common.weekRange
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.components.FadeThroughContent
import com.rojasdev.apprecconproject.ui.components.LoadingOverlay
import com.rojasdev.apprecconproject.ui.components.LoadingState
import com.rojasdev.apprecconproject.ui.components.ErrorState
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.Sora
import java.io.File
import androidx.compose.ui.res.painterResource

/** V9 Comprobante de pago: the signed receipt of one weekly payment, to share or save as PDF. */
@Composable
fun ReceiptScreen(onBack: () -> Unit, viewModel: ReceiptViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    val receipt = state.receipt
    val module = if (receipt?.kind == ReceiptKind.Labor) RecconTheme.colors.labor else RecconTheme.colors.recollection

    val chooserTitle = stringResource(R.string.receipt_share_chooser)
    LaunchedEffect(state.toShare) {
        val file = state.toShare ?: return@LaunchedEffect
        shareFile(context, File(file.path), MIME_PDF, chooserTitle)
        viewModel.shareHandled()
    }
    val message = state.message?.let { stringResource(it) }
    val messageKind = state.message?.let(::noticeKindFor) ?: NoticeKind.Success
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        snackbar.showNotice(message, messageKind)
        viewModel.messageShown()
    }
    val savePdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(MIME_PDF)) { uri ->
        val out = uri?.let { context.contentResolver.openOutputStream(it) }
        if (out != null) viewModel.savePdf(out) else if (uri != null) viewModel.saveFailed()
    }

    Box(Modifier.fillMaxSize()) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { RecconSnackbarHost(snackbar, module.accent, module.onAccent) },
        topBar = { RecconTopBar(title = stringResource(R.string.receipt_title), accent = module.accent, onBack = onBack, icon = painterResource(R.drawable.ic_receipt)) }
    ) { padding ->
        if (receipt == null) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                FadeThroughContent(state.isLoading) { loading ->
                    if (loading) LoadingState() else ErrorState(stringResource(R.string.receipt_not_found))
                }
            }
            return@Scaffold
        }
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ReceiptSheet(receipt, module.onSoft)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = viewModel::share,
                    enabled = !state.busy,
                    colors = ButtonDefaults.buttonColors(containerColor = RecconTheme.colors.accounting.accent, contentColor = Color.White),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Outlined.Share, contentDescription = stringResource(R.string.receipt_share_cd), modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.receipt_share), fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = { savePdf.launch(receiptFileName(receipt)) },
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(painterResource(R.drawable.ic_pdf_file), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.receipt_pdf), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    LoadingOverlay(visible = state.busy, text = stringResource(R.string.receipt_creating))
    }
}

@Composable
private fun ReceiptSheet(r: Receipt, figure: Color) {
    Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 22.dp)) {
            Text("Reccon", fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = RecconRed)
            Text(stringResource(R.string.receipt_title), fontFamily = Outfit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            InfoRow(
                stringResource(if (r.kind == ReceiptKind.Collection) R.string.receipt_collector else R.string.receipt_worker),
                r.person
            )
            InfoRow(stringResource(R.string.receipt_week), weekRange(r.start, r.end, stringResource(R.string.common_day_month_pattern)).let { stringResource(R.string.report_period_range, it.first, it.second) })
            HorizontalDivider(Modifier.padding(top = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                stringResource(R.string.receipt_history), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                color = figure, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
            )
            r.days.forEachIndexed { i, day ->
                val zebra = if (i % 2 == 0) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.Transparent
                Column(Modifier.fillMaxWidth().background(zebra, RoundedCornerShape(12.dp)).padding(horizontal = 10.dp, vertical = 8.dp)) {
                    Text(
                        stringResource(R.string.receipt_day_label, weekdayName(day.date), shortDay(day.date)),
                        fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 15.sp
                    )
                    day.rows.forEach { row ->
                        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            val detail = if (r.kind == ReceiptKind.Collection)
                                    stringResource(
                                        R.string.receipt_row_collection, formatNumber(row.quantity),
                                        stringResource(if (row.label == "yes") R.string.report_feeding_yes else R.string.report_feeding_no),
                                        compactMoney(row.price.toDouble())
                                    )
                                else stringResource(
                                    R.string.receipt_row_labor, row.label,
                                    pluralStringResource(R.plurals.receipt_jornales, row.quantity.toInt(), row.quantity.toInt()),
                                    compactMoney(row.price.toDouble())
                                )
                            Text(
                                row.time?.let { stringResource(R.string.receipt_row_with_time, timeLabel(it), detail) } ?: detail,
                                fontFamily = Outfit, fontSize = 14.sp, modifier = Modifier.weight(1f)
                            )
                            Text(compactMoney(row.total), fontFamily = Sora, fontSize = 14.sp, textAlign = TextAlign.End)
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (r.kind == ReceiptKind.Collection) stringResource(R.string.receipt_day_subtotal_kg, formatNumber(day.quantity))
                            else pluralStringResource(R.plurals.receipt_jornales, day.quantity.toInt(), day.quantity.toInt()),
                            fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = figure, modifier = Modifier.weight(1f)
                        )
                        Text(compactMoney(day.total), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = figure, textAlign = TextAlign.End)
                    }
                }
            }
            Text(
                stringResource(R.string.receipt_summary), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                color = figure, modifier = Modifier.padding(top = 14.dp, bottom = 2.dp)
            )
            r.lines.forEach { line ->
                Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (r.kind == ReceiptKind.Collection) stringResource(
                            R.string.receipt_summary_collection,
                            stringResource(if (line.label == "yes") R.string.report_feeding_yes else R.string.report_feeding_no),
                            compactMoney(line.price.toDouble()), formatNumber(line.quantity)
                        ) else stringResource(
                            R.string.receipt_summary_labor, line.label, compactMoney(line.price.toDouble()),
                            pluralStringResource(R.plurals.receipt_jornales, line.quantity.toInt(), line.quantity.toInt())
                        ),
                        fontFamily = Outfit, fontSize = 14.sp, modifier = Modifier.weight(1f)
                    )
                    Text(compactMoney(line.total), fontFamily = Sora, fontSize = 14.sp, textAlign = TextAlign.End)
                }
            }
            HorizontalDivider(Modifier.padding(top = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                if (r.kind == ReceiptKind.Collection) stringResource(R.string.receipt_total_kg, formatNumber(r.quantity))
                else stringResource(R.string.receipt_total_days, pluralStringResource(R.plurals.receipt_jornales, r.quantity.toInt(), r.quantity.toInt())),
                fontFamily = Outfit, fontSize = 15.sp, modifier = Modifier.padding(top = 12.dp)
            )
            Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.receipt_total_earned), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Text(compactMoney(r.total), fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = figure)
            }
            Row(Modifier.fillMaxWidth().padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.receipt_signed), fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        stringResource(R.string.report_processed_long, longDate(r.processedAt)),
                        fontFamily = Outfit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Stamp()
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(label, fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(value, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 14.sp)
    }
}

/** The Reccon "Sello v5" jute stamp (Sellos.html), slightly tilted, drawn by the same code as the PDF. */
@Composable
private fun Stamp() {
    val context = LocalContext.current
    Canvas(Modifier.size(96.dp, 120.dp).rotate(-8f)) {
        drawIntoCanvas { ReportStamp.draw(it.nativeCanvas, context, 0f, 0f, size.width) }
    }
}
