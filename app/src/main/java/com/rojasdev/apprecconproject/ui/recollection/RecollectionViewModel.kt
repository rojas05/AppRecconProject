package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.R
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.PaidRow
import com.rojasdev.apprecconproject.domain.model.PaidWeek
import com.rojasdev.apprecconproject.domain.model.canDeleteCollector
import com.rojasdev.apprecconproject.domain.model.groupPaidByWeek
import com.rojasdev.apprecconproject.domain.model.NewCollection
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.RecollectionRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject

/** One line of the V2 list. */
data class CollectorRow(val id: Int, val name: String, val kgToday: Double, val hasPending: Boolean)

/** A collector with unpaid collections, as listed by "Pagar". */
data class PayRow(val id: Int, val name: String, val kg: Double, val total: Double)

data class RecollectionUiState(
    val isLoading: Boolean = true,
    val rows: List<CollectorRow> = emptyList(),
    val kgToday: Double = 0.0,
    val pendingTotal: Double = 0.0,
    val toPay: List<PayRow> = emptyList(),
    val paidWeeks: List<PaidWeek> = emptyList(),
    val paidThisMonth: Double = 0.0,
    val priceWith: Int? = null,
    val priceWithout: Int? = null,
    @StringRes val message: Int? = null,
    /** True right after the last pending collection was paid (legacy "go to informes?" prompt). */
    val allPaid: Boolean = false
)

@HiltViewModel
class RecollectionViewModel @Inject constructor(
    private val collectorRepository: CollectorRepository,
    private val recollectionRepository: RecollectionRepository,
    private val settingsRepository: SettingsRepository,
    private val analyticsRepository: AnalyticsRepository
) : ViewModel() {

    val uiState: StateFlow<RecollectionUiState>
        field = MutableStateFlow(RecollectionUiState())

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val collectors = collectorRepository.getCollectors()
            val pendingIds = recollectionRepository.getPendingCollectorIds()
            val kgByCollector = recollectionRepository.getKgByCollector(today).associate { it.collectorId to it.kg }
            val totals = collectorRepository.getCollectorsWithTotal()
            val paid = collectorRepository.getPaidCollections().map {
                PaidRow(it.collectorId, it.collectorName, it.date, it.kg, it.total)
            }
            uiState.update {
                it.copy(
                    isLoading = false,
                    rows = collectors.map { c ->
                        CollectorRow(c.id, c.name, kgByCollector[c.id] ?: 0.0, !canDeleteCollector(c.id, pendingIds))
                    },
                    kgToday = kgByCollector.values.sum(),
                    pendingTotal = analyticsRepository.getPendingPayment(),
                    toPay = totals.map { t -> PayRow(t.collectorId, t.name, t.kg, t.total) },
                    paidWeeks = groupPaidByWeek(paid),
                    paidThisMonth = paid.filter { r -> r.date.startsWith(today.take(7)) }.sumOf { r -> r.total },
                    priceWith = settingsRepository.getActivePrice("yes")?.cost,
                    priceWithout = settingsRepository.getActivePrice("no")?.cost
                )
            }
        }
    }

    fun addCollector(name: String) {
        viewModelScope.launch {
            collectorRepository.addCollector(name.trim())
            load()
        }
    }

    fun deleteCollector(id: Int) {
        viewModelScope.launch {
            // Re-check against the database: only collectors without pending collections may go.
            if (canDeleteCollector(id, recollectionRepository.getPendingCollectorIds())) {
                collectorRepository.deleteCollector(id)
                uiState.update { it.copy(message = R.string.recollection_deleted) }
            }
            load()
        }
    }

    fun register(collectorId: Int, kg: Double, withFeeding: Boolean) {
        viewModelScope.launch {
            val config = settingsRepository.getActivePrice(if (withFeeding) "yes" else "no")
            if (config?.id == null) {
                uiState.update { it.copy(message = R.string.recollection_price_missing) }
                return@launch
            }
            recollectionRepository.addRecollection(
                NewCollection(collectorId, kg, nowString(), config.id)
            )
            uiState.update { it.copy(message = R.string.recollection_added) }
            load()
        }
    }

    /** Legacy order: collector first, then its collections. */
    fun pay(collectorId: Int) {
        viewModelScope.launch {
            collectorRepository.markPaid(collectorId)
            recollectionRepository.archiveCollection(collectorId)
            val none = recollectionRepository.getPendingCollectorIds().isEmpty()
            uiState.update { it.copy(message = R.string.recollection_paid, allPaid = none) }
            load()
        }
    }

    fun messageShown() = uiState.update { it.copy(message = null) }

    fun allPaidHandled() = uiState.update { it.copy(allPaid = false) }
}
