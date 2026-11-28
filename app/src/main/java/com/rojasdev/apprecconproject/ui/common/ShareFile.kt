package com.rojasdev.apprecconproject.ui.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

const val FILE_AUTHORITY = "com.rojasdev.apprecconproject.fileprovider"
const val MIME_PDF = "application/pdf"
const val MIME_XLSX = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"

/** Opens the system share sheet for a file of the app's own storage (exposed through the FileProvider). */
fun shareFile(context: Context, file: File, mime: String, chooserTitle: String) {
    val uri = FileProvider.getUriForFile(context, FILE_AUTHORITY, file)
    val send = Intent(Intent.ACTION_SEND).apply {
        type = mime
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(send, chooserTitle))
}

/** Opens a file of the app's own storage with the viewer app of the phone; false when none can open [mime]. */
fun openFile(context: Context, file: File, mime: String): Boolean {
    val uri = FileProvider.getUriForFile(context, FILE_AUTHORITY, file)
    val view = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, mime)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    return try {
        context.startActivity(view)
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
