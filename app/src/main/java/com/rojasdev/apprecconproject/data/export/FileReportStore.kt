package com.rojasdev.apprecconproject.data.export

import android.content.Context
import com.rojasdev.apprecconproject.domain.repository.ReportStore
import com.rojasdev.apprecconproject.domain.repository.StoredReport
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import javax.inject.Inject

/** Reports live in `filesDir/informes`, a path the FileProvider already exposes (`files-path path="."`). */
class FileReportStore @Inject constructor(
    @ApplicationContext private val context: Context
) : ReportStore {
    private val dir get() = File(context.filesDir, "informes")

    private fun File.toStored() = StoredReport(name, absolutePath, length(), lastModified())

    override fun list(): List<StoredReport> =
        dir.listFiles { f -> f.isFile && (f.extension == "pdf" || f.extension == "xlsx") }
            .orEmpty().sortedByDescending { it.lastModified() }.map { it.toStored() }

    override suspend fun save(name: String, write: suspend (OutputStream) -> Unit): StoredReport =
        withContext(Dispatchers.IO) {
            dir.mkdirs()
            val file = File(dir, name.replace(Regex("[\\\\/:*?\"<>|]"), "_"))
            val tmp = File(dir, file.name + ".tmp")
            try {
                tmp.outputStream().use { write(it) }
                tmp.renameTo(file) || error("rename failed")
            } finally {
                tmp.delete()
            }
            file.toStored()
        }

    override suspend fun copy(report: StoredReport, out: OutputStream) = withContext(Dispatchers.IO) {
        File(report.path).inputStream().use { it.copyTo(out) }
        Unit
    }
}
