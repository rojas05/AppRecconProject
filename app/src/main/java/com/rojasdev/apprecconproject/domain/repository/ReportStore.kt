package com.rojasdev.apprecconproject.domain.repository

import java.io.OutputStream

/** A report file the app wrote to its own storage. */
data class StoredReport(val name: String, val path: String, val bytes: Long, val modified: Long)

/** The app's own folder of generated reports (newest first). */
interface ReportStore {
    fun list(): List<StoredReport>

    /** Creates (or replaces) [name] and fills it with [write]. */
    suspend fun save(name: String, write: suspend (OutputStream) -> Unit): StoredReport

    suspend fun copy(report: StoredReport, out: OutputStream)
}
