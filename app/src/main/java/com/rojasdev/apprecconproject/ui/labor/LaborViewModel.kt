package com.rojasdev.apprecconproject.ui.labor

import com.rojasdev.apprecconproject.R
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.LaborPaidWeek
import com.rojasdev.apprecconproject.domain.model.LaborPayRow
import com.rojasdev.apprecconproject.domain.model.LaborRow
import com.rojasdev.apprecconproject.domain.model.LaborTotals
import com.rojasdev.apprecconproject.domain.model.canDeleteCollector
import com.rojasdev.apprecconproject.domain.model.laborPaidWeeks
import com.rojasdev.apprecconproject.domain.model.laborTotals
import com.rojasdev.apprecconproject.domain.model.payRows
import com.rojasdev.apprecconproject.domain.model.NewLabor
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.repository.LaborRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import com.rojasdev.apprecconproject.ui.common.dayTicker
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import javax.inject.Inject

/** A worker of the V6 picker; [hasPending] workers cannot be deleted (legacy rule). */
data class WorkerRow(val id: Int, val name: String, val hasPending: Boolean)

data class LaborUiState(
    val isLoading: Boolean = true,
    val workers: List<WorkerRow> = emptyList(),
    val activities: List<PriceSetting> = emptyList(),
    val pending: List<LaborRow> = emptyList(),
    val today: LaborTotals = LaborTotals(0, 0.0),
    val toPay: List<LaborPayRow> = emptyList(),
    val paidWeeks: List<LaborPaidWeek> = emptyList(),
    @StringRes val message: Int? = null,
    /** True right after the last pending jornal was paid (legacy "go to informes?" prompt). */
    val allPaid: Boolean = false,
)

@HiltViewModel
class LaborViewModel @Inject constructor(
    private val repository: LaborRepository
) : ViewModel() {

    /** One-off feedback (snackbar message, "all paid" prompt) layered over the observed data. */
    private data class Feedback(@StringRes val message: Int? = null, val allPaid: Boolean = false)

    private val feedback = MutableStateFlow(Feedback())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<LaborUiState> = dayTicker().flatMapLatest { now ->
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(now.time)
        combine(
            repository.observeRows(paid = false),
            repository.observeRows(paid = true),
            repository.observePendingWorkerIds(),
            repository.observeWorkers(),
            repository.observeActivities()
        ) { pendingRows, paidRows, pendingIds, workers, activities ->
            LaborUiState(
                isLoading = false,
                workers = workers.map { w -> WorkerRow(w.id, w.name, !canDeleteCollector(w.id, pendingIds)) },
                activities = activities,
                pending = pendingRows,
                today = laborTotals((pendingRows + paidRows).filter { r -> r.date.startsWith(today) }),
                toPay = payRows(pendingRows),
                paidWeeks = laborPaidWeeks(paidRows)
            )
        }
    }

    val uiState: StateFlow<LaborUiState> = combine(data, feedback) { d, f ->
        d.copy(message = f.message, allPaid = f.allPaid)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LaborUiState())

    fun addWorker(name: String) {
        viewModelScope.launch {
            repository.addWorker(name.trim())
        }
    }

    fun deleteWorker(id: Int) {
        viewModelScope.launch {
            // Re-check against the database: only workers without pending jornales may go.
            if (canDeleteCollector(id, repository.getPendingWorkerIds())) {
                repository.deleteWorker(id)
                feedback.update { it.copy(message = R.string.labor_worker_deleted) }
            }
        }
    }

    fun addJornal(workerId: Int, days: Int, activity: PriceSetting) {
        viewModelScope.launch {
            repository.addJornal(NewLabor(workerId, days, activity.name, nowString(), activity.id!!))
            feedback.update { it.copy(message = R.string.labor_added) }
        }
    }

    fun updateJornal(id: Int, days: Int, activity: PriceSetting) {
        viewModelScope.launch {
            repository.updateJornal(id, days, activity)
            feedback.update { it.copy(message = R.string.labor_updated) }
        }
    }

    fun pay(workerId: Int) {
        viewModelScope.launch {
            repository.payWorker(workerId)
            val none = repository.getPendingWorkerIds().isEmpty()
            feedback.update { it.copy(message = R.string.labor_paid, allPaid = none) }
        }
    }

    fun messageShown() = feedback.update { it.copy(message = null) }

    fun allPaidHandled() = feedback.update { it.copy(allPaid = false) }
}
