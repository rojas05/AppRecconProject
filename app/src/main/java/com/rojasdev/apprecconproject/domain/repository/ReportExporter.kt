package com.rojasdev.apprecconproject.domain.repository

import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.Report
import java.io.OutputStream

/** Turns a [Report] into a document. Reccon Pro can bind another implementation without touching the UI. */
interface ReportExporter {
    /** Writes an A4 PDF to [out]; the caller closes the stream. */
    suspend fun exportPdf(report: Report, out: OutputStream)

    /** Writes an .xlsx workbook to [out]; the caller closes the stream. */
    suspend fun exportXlsx(report: Report, out: OutputStream)

    /** Writes the signed payment receipt (V9) as a PDF to [out]; the caller closes the stream. */
    suspend fun exportReceiptPdf(receipt: Receipt, out: OutputStream)
}
