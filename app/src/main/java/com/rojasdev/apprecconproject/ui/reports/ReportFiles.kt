package com.rojasdev.apprecconproject.ui.reports

import com.rojasdev.apprecconproject.domain.model.ReportKind
import java.io.File
import java.time.LocalDate

/**
 * The file at [path] when it is a report inside [informesDir] (canonical paths, so "../" and symlinks cannot
 * escape), else null. The path travels in the navigation route, so it is never trusted.
 */
internal fun resolveReportFile(informesDir: File, path: String): File? {
    val dir = informesDir.canonicalFile
    val file = File(path).canonicalFile
    val inside = file.parentFile == dir && file.isFile && (file.extension == "pdf" || file.extension == "xlsx")
    return file.takeIf { inside }
}

internal data class ReportFileName(val kind: ReportKind, val end: LocalDate, val xlsx: Boolean)

private val NAME = Regex("""Informe_(Semanal|Mensual|Anual)\((\d{4}-\d{2}-\d{2})\)\.(pdf|xlsx)""")

/** Reads back what `reportFileName` wrote: "Informe_Semanal(2026-11-29).pdf". */
internal fun parseReportFileName(name: String): ReportFileName? {
    val m = NAME.matchEntire(name) ?: return null
    val kind = when (m.groupValues[1]) {
        "Semanal" -> ReportKind.Weekly
        "Mensual" -> ReportKind.Monthly
        else -> ReportKind.Annual
    }
    val end = runCatching { LocalDate.parse(m.groupValues[2]) }.getOrNull() ?: return null
    return ReportFileName(kind, end, m.groupValues[3] == "xlsx")
}
