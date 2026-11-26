package com.rojasdev.apprecconproject.ui.labor

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.data.repository.LaborRepository
import com.rojasdev.apprecconproject.domain.model.LaborPaidWeek
import com.rojasdev.apprecconproject.domain.model.LaborPayRow
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.LaborTotals
import com.rojasdev.apprecconproject.domain.model.canDeleteCollector
import com.rojasdev.apprecconproject.domain.model.laborPaidWeeks
import com.rojasdev.apprecconproject.domain.model.laborTotals
import com.rojasdev.apprecconproject.domain.model.payRows
import com.rojasdev.apprecconproject.legacy.data.entities.SettingEntity
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/** A worker of the V6 picker; [hasPending] workers cannot be deleted (legacy rule). */
data class WorkerRow(val id: Int, val name: String, val hasPending: Boolean)

data class LaborUiState(
    val isLoading: Boolean = true,
    val workers: List<WorkerRow> = emptyList(),
    val activities: List<SettingEntity> = emptyList(),
    val pending: List<LaborRow> = emptyList(),
    val today: LaborTotals = LaborTotals(0, 0.0),
    val toPay: List<LaborPayRow> = emptyList(),
    val paidWeeks: List<LaborPaidWeek> = emptyList(),
    val message: String? = null,
    /** True right after the last pending jornal was paid (legacy "go to informes?" prompt). */
    val allPaid: Boolean = false,
)

@HiltViewModel
class LaborViewModel @Inject constructor(
    private val repository: LaborRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(LaborUiState())
    val uiState: StateFlow<LaborUiState> = _uiState

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val pendingRows = repository.getRows(paid = false)
            val paidRows = repository.getRows(paid = true)
            val pendingIds = repository.getPendingWorkerIds()
            _uiState.update {
                it.copy(
                    isLoading = false,
                    workers = repository.getWorkers().map { w ->
                        WorkerRow(w.id!!, w.name, !canDeleteCollector(w.id!!, pendingIds))
                    },
                    activities = repository.getActivities(),
                    pending = pendingRows,
                    today = laborTotals((pendingRows + paidRows).filter { r -> r.Fecha.startsWith(today) }),
                    toPay = payRows(pendingRows),
                    paidWeeks = laborPaidWeeks(paidRows)
                )
            }
        }
    }

    fun addWorker(name: String) {
        viewModelScope.launch {
            repository.addWorker(name.trim())
            load()
        }
    }

    fun deleteWorker(id: Int) {
        viewModelScope.launch {
            // Re-check against the database: only workers without pending jornales may go.
            if (canDeleteCollector(id, repository.getPendingWorkerIds())) {
                repository.deleteWorker(id)
                _uiState.update { it.copy(message = "Trabajador eliminado") }
            }
            load()
        }
    }

    fun addJornal(workerId: Int, days: Int, activity: SettingEntity) {
        viewModelScope.launch {
            repository.addJornal(workerId, days, activity, nowString())
            _uiState.update { it.copy(message = "¡Jornal agregado!") }
            load()
        }
    }

    fun updateJornal(id: Int, days: Int, activity: SettingEntity) {
        viewModelScope.launch {
            repository.updateJornal(id, days, activity)
            _uiState.update { it.copy(message = "Jornal actualizado") }
            load()
        }
    }

    fun pay(workerId: Int) {
        viewModelScope.launch {
            repository.payWorker(workerId)
            val none = repository.getPendingWorkerIds().isEmpty()
            _uiState.update { it.copy(message = "Jornales pagados", allPaid = none) }
            load()
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    fun allPaidHandled() = _uiState.update { it.copy(allPaid = false) }
}

/** Same format the legacy screens store: "yyyy-MM-dd HH:mm:ss". */
private fun nowString(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
