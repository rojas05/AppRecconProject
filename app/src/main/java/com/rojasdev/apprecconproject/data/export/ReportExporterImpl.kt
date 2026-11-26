package com.rojasdev.apprecconproject.data.export

import android.content.Context
import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.repository.ReportExporter
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import javax.inject.Inject

class ReportExporterImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : ReportExporter {
    override suspend fun exportPdf(report: Report, out: OutputStream) =
        withContext(Dispatchers.IO) { PdfReportWriter(context).write(report, out) }

    override suspend fun exportXlsx(report: Report, out: OutputStream) =
        withContext(Dispatchers.IO) { XlsxWriter.write(reportSheets(context, report), out) }

    override suspend fun exportReceiptPdf(receipt: Receipt, out: OutputStream) =
        withContext(Dispatchers.IO) { ReceiptPdfWriter(context).write(receipt, out) }
}
