package com.rojasdev.apprecconproject.ui.reports

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.rojasdev.apprecconproject.ui.ReportViewer
import com.rojasdev.apprecconproject.domain.repository.ReportStore
import com.rojasdev.apprecconproject.domain.repository.StoredReport
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import javax.inject.Inject

sealed interface ViewerState {
    data object Loading : ViewerState
    data object Failed : ViewerState
    data class Ready(val file: File, val pages: Int) : ViewerState
}

/** Opens one PDF of the reports folder with the platform [PdfRenderer] and renders its pages on demand. */
@HiltViewModel
class ReportViewerViewModel @Inject constructor(
    handle: SavedStateHandle,
    @ApplicationContext context: Context,
    private val store: ReportStore
) : ViewModel() {

    private val _state = MutableStateFlow<ViewerState>(ViewerState.Loading)
    val state: StateFlow<ViewerState> = _state

    /** PdfRenderer lets one page be open at a time, so every access goes through this lock. */
    private val lock = Mutex()
    private var descriptor: ParcelFileDescriptor? = null
    private var renderer: PdfRenderer? = null
    @Volatile private var closed = false
    private val cache = LruCache<Int, Bitmap>(4)

    init {
        val path = handle.toRoute<ReportViewer>().path
        viewModelScope.launch(Dispatchers.IO) {
            _state.value = try {
                val file = resolveReportFile(File(context.filesDir, "informes"), path)
                if (file == null || file.extension != "pdf") {
                    ViewerState.Failed
                } else lock.withLock {
                    val fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                    descriptor = fd
                    val r = PdfRenderer(fd).also { renderer = it }
                    if (r.pageCount == 0) ViewerState.Failed else ViewerState.Ready(file, r.pageCount)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) { // corrupt, encrypted or unreadable file
                ViewerState.Failed
            }
        }
    }

    /** White page bitmap [widthPx] wide, or null if it cannot be drawn. */
    suspend fun page(index: Int, widthPx: Int): Bitmap? = withContext(Dispatchers.Default) {
        lock.withLock {
            cache.get(index)?.let { return@withLock it }
            val r = renderer?.takeIf { !closed } ?: return@withLock null
            try {
                r.openPage(index).use { p ->
                    val bitmap = Bitmap.createBitmap(widthPx, (widthPx.toLong() * p.height / p.width).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(Color.WHITE)
                    p.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    bitmap.also { cache.put(index, it) }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
        }
    }

    /** Copies the open report to the document the user picked in the system file dialog; true when it worked. */
    suspend fun saveCopy(file: File, out: OutputStream): Boolean = try {
        out.use { store.copy(StoredReport(file.name, file.absolutePath, file.length(), file.lastModified()), it) }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    override fun onCleared() {
        closed = true
        // A render in flight closes nothing; the lock is free in the normal case of leaving the screen.
        if (lock.tryLock()) {
            try {
                renderer?.close()
                descriptor?.close()
            } finally {
                lock.unlock()
            }
        }
    }
}
