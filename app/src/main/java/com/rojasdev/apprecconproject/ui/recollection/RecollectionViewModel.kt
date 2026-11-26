package com.rojasdev.apprecconproject.ui.recollection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.data.repository.CollectorRepository
import com.rojasdev.apprecconproject.data.repository.RecollectionRepository
import com.rojasdev.apprecconproject.data.repository.SettingsRepository
import com.rojasdev.apprecconproject.domain.model.PaidRow
import com.rojasdev.apprecconproject.domain.model.PaidWeek
import com.rojasdev.apprecconproject.domain.model.canDeleteCollector
import com.rojasdev.apprecconproject.domain.model.groupPaidByWeek
import com.rojasdev.apprecconproject.domain.usecase.GetCollectorsUseCase
import com.rojasdev.apprecconproject.domain.usecase.GetCollectorsWithTotalUseCase
import com.rojasdev.apprecconproject.legacy.data.dao.SettingDao
import com.rojasdev.apprecconproject.legacy.data.entities.RecollectionEntity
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
    val message: String? = null,
    /** True right after the last pending collection was paid (legacy "go to informes?" prompt). */
    val allPaid: Boolean = false
)

@HiltViewModel
class RecollectionViewModel @Inject constructor(
    private val getCollectors: GetCollectorsUseCase,
    private val getCollectorsWithTotal: GetCollectorsWithTotalUseCase,
    private val collectorRepository: CollectorRepository,
    private val recollectionRepository: RecollectionRepository,
    private val settingsRepository: SettingsRepository,
    private val settingDao: SettingDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(RecollectionUiState())
    val uiState: StateFlow<RecollectionUiState> = _uiState

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val collectors = getCollectors()
            val pendingIds = recollectionRepository.getPendingCollectorIds()
            val kgByCollector = recollectionRepository.getKgByCollector(today).associate { it.collectorId to it.kg }
            val totals = getCollectorsWithTotal()
            val paid = collectorRepository.getPaidCollections().map {
                PaidRow(it.PK_ID_Recolector, it.name_recolector, it.Fecha, it.Cantidad, it.result)
            }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    rows = collectors.map { c ->
                        val id = c.id!!
                        CollectorRow(id, c.name, kgByCollector[id] ?: 0.0, !canDeleteCollector(id, pendingIds))
                    },
                    kgToday = kgByCollector.values.sum(),
                    pendingTotal = settingDao.getTotalCollectionActive().firstOrNull()?.total ?: 0.0,
                    toPay = totals.map { t -> PayRow(t.PK_ID_Recolector, t.name_recolector.orEmpty(), t.kg_collection, t.price_total) },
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
                _uiState.update { it.copy(message = "Recolector eliminado") }
            }
            load()
        }
    }

    fun register(collectorId: Int, kg: Double, withFeeding: Boolean) {
        viewModelScope.launch {
            val config = settingsRepository.getActivePrice(if (withFeeding) "yes" else "no")
            if (config?.Id == null) {
                _uiState.update { it.copy(message = "Configura primero el precio del kilo") }
                return@launch
            }
            recollectionRepository.addRecollection(
                RecollectionEntity(null, kg, nowString(), "active", collectorId, config.Id)
            )
            _uiState.update { it.copy(message = "¡Nueva recolección agregada!") }
            load()
        }
    }

    /** Legacy order: collector first, then its collections. */
    fun pay(collectorId: Int) {
        viewModelScope.launch {
            collectorRepository.markPaid(collectorId)
            recollectionRepository.archiveCollection(collectorId)
            val none = recollectionRepository.getPendingCollectorIds().isEmpty()
            _uiState.update { it.copy(message = "Recolección pagada", allPaid = none) }
            load()
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }

    fun allPaidHandled() = _uiState.update { it.copy(allPaid = false) }
}

/** Same format the legacy screens store: "yyyy-MM-dd HH:mm:ss". */
internal fun nowString(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
