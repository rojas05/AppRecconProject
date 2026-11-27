package com.rojasdev.apprecconproject.ui.receipt

import com.rojasdev.apprecconproject.ui.common.atLeast
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.rojasdev.apprecconproject.ui.ReceiptRoute
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.Receipt
import com.rojasdev.apprecconproject.domain.model.collectionReceipt
import com.rojasdev.apprecconproject.domain.model.laborReceipt
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.model.receiptFileName
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.LaborRepository
import com.rojasdev.apprecconproject.domain.repository.ReportExporter
import com.rojasdev.apprecconproject.domain.repository.ReportStore
import com.rojasdev.apprecconproject.domain.repository.StoredReport
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.OutputStream
import javax.inject.Inject

data class ReceiptUiState(
    val isLoading: Boolean = true,
    val receipt: Receipt? = null,
    val busy: Boolean = false,
    @StringRes val message: Int? = null,
    /** PDF written for sharing; the screen opens the share sheet and calls [ReceiptViewModel.shareHandled]. */
    val toShare: StoredReport? = null
)

/** V9: one payment of a collector ("recoleccion") or a worker ("jornal") for the week starting at `weekStart`. */
@HiltViewModel
class ReceiptViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val collectors: CollectorRepository,
    private val labor: LaborRepository,
    private val exporter: ReportExporter,
    private val store: ReportStore
) : ViewModel() {
    private val _state = MutableStateFlow(ReceiptUiState())
    val uiState: StateFlow<ReceiptUiState> = _state.asStateFlow()

    init {
        val (kind, id, weekStart, justPaid) = savedState.toRoute<ReceiptRoute>()
        viewModelScope.launch {
            val now = nowString()
            val receipt = if (kind == KIND_LABOR) laborReceipt(labor.getRows(paid = true), id, weekStart, now)
            else collectionReceipt(collectors.getPaidCollections(), id, weekStart, now)
            val greeting = if (justPaid && receipt != null) R.string.receipt_paid_notice else null
            _state.update { it.copy(isLoading = false, receipt = receipt, message = greeting) }
        }
    }

    fun share() {
        val receipt = _state.value.receipt ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val stored = atLeast { store.save(receiptFileName(receipt)) { exporter.exportReceiptPdf(receipt, it) } }
                _state.update { it.copy(busy = false, toShare = stored) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(busy = false, message = R.string.receipt_error) }
            }
        }
    }

    /** Writes the PDF into the document the user picked with the system file dialog. */
    fun savePdf(out: OutputStream) {
        val receipt = _state.value.receipt ?: return out.close()
        viewModelScope.launch {
            try {
                out.use { exporter.exportReceiptPdf(receipt, it) }
                _state.update { it.copy(message = R.string.receipt_saved) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(message = R.string.receipt_error) }
            }
        }
    }

    fun saveFailed() = _state.update { it.copy(message = R.string.receipt_error) }

    fun shareHandled() = _state.update { it.copy(toShare = null) }

    fun messageShown() = _state.update { it.copy(message = null) }

    companion object {
        const val KIND_COLLECTION = "recoleccion"
        const val KIND_LABOR = "jornal"
    }
}
