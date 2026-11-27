package com.rojasdev.apprecconproject.ui.reports

import com.rojasdev.apprecconproject.ui.common.atLeast
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Report
import com.rojasdev.apprecconproject.domain.model.ReportKind
import com.rojasdev.apprecconproject.domain.model.ReportTotals
import com.rojasdev.apprecconproject.domain.model.bucketKg
import com.rojasdev.apprecconproject.domain.model.reportFileName
import com.rojasdev.apprecconproject.domain.model.reportTotals
import com.rojasdev.apprecconproject.domain.repository.ReportExporter
import com.rojasdev.apprecconproject.domain.repository.ReportRepository
import com.rojasdev.apprecconproject.domain.repository.ReportStore
import com.rojasdev.apprecconproject.domain.repository.StoredReport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.OutputStream
import javax.inject.Inject

data class ReportsUiState(
    val kind: ReportKind = ReportKind.Weekly,
    val report: Report? = null,
    val totals: ReportTotals = ReportTotals(0, 0.0, 0.0, 0, 0.0),
    /** Kilos per bucket of the period (days, weeks or months). */
    val bars: List<Double> = emptyList(),
    val generated: List<StoredReport> = emptyList(),
    val busy: Boolean = false,
    @StringRes val message: Int? = null,
    /** The file generated last; the snackbar offers to share it. */
    val ready: StoredReport? = null
)

@HiltViewModel
class ReportsViewModel @Inject constructor(
    private val repository: ReportRepository,
    private val exporter: ReportExporter,
    private val store: ReportStore
) : ViewModel() {

    private data class Transient(val busy: Boolean = false, @StringRes val message: Int? = null, val ready: StoredReport? = null)

    private val kind = MutableStateFlow(ReportKind.Weekly)
    private val generated = MutableStateFlow<List<StoredReport>>(emptyList())
    private val transient = MutableStateFlow(Transient())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val report = kind.flatMapLatest { repository.observeReport(it) }

    val uiState: StateFlow<ReportsUiState> = combine(kind, report, generated, transient) { k, r, files, t ->
        ReportsUiState(k, r, reportTotals(r), bucketKg(r), files, t.busy, t.message, t.ready)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ReportsUiState())

    init {
        refreshFiles()
    }

    private fun refreshFiles() {
        viewModelScope.launch(Dispatchers.IO) { generated.value = store.list() }
    }

    fun selectKind(value: ReportKind) {
        kind.value = value
    }

    /** Writes the current report as a PDF or an Excel file into the app's folder and lists it. */
    fun generate(xlsx: Boolean) {
        val current = uiState.value.report ?: return
        if (transient.value.busy) return
        transient.update { Transient(busy = true) }
        viewModelScope.launch {
            try {
                val stored = atLeast {
                    store.save(reportFileName(current.period, if (xlsx) "xlsx" else "pdf")) { out ->
                        if (xlsx) exporter.exportXlsx(current, out) else exporter.exportPdf(current, out)
                    }
                }
                generated.value = store.list()
                transient.value = Transient(message = R.string.reports_done, ready = stored)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                transient.value = Transient(message = R.string.reports_error)
            }
        }
    }

    /** Copies a generated file to the document the user picked with the system file dialog. */
    fun saveCopy(report: StoredReport, out: OutputStream) {
        viewModelScope.launch {
            try {
                out.use { store.copy(report, it) }
                transient.value = Transient(message = R.string.reports_saved)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                transient.value = Transient(message = R.string.reports_save_error)
            }
        }
    }

    fun saveFailed() {
        transient.value = Transient(message = R.string.reports_save_error)
    }

    fun messageShown() {
        transient.update { it.copy(message = null, ready = null) }
    }
}
