package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.domain.model.toIso
import com.rojasdev.apprecconproject.R
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.CollectionPayDetail
import com.rojasdev.apprecconproject.domain.model.collectionPayDetail
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.rojasdev.apprecconproject.domain.model.weekStart
import com.rojasdev.apprecconproject.domain.model.PaidRow
import com.rojasdev.apprecconproject.domain.model.PaidWeek
import com.rojasdev.apprecconproject.domain.model.canDeleteCollector
import com.rojasdev.apprecconproject.domain.model.groupPaidByWeek
import com.rojasdev.apprecconproject.domain.model.NewCollection
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.RecollectionRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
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
import com.rojasdev.apprecconproject.domain.usecase.RegisterCollectionUseCase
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
    val avatars: Map<Int, CollectorAvatar> = emptyMap(),
    @StringRes val message: Int? = null,
    /** True right after the last pending collection was paid (legacy "go to informes?" prompt). */
    val allPaid: Boolean = false,
    /** One-shot: set after a payment finished, so the screen opens that week's receipt. */
    val paidReceipt: PaidReceipt? = null
)

/** The receipt to open right after paying: [weekStart] is the Monday of the newest paid record. */
data class PaidReceipt(val collectorId: Int, val weekStart: String)

@HiltViewModel
class RecollectionViewModel @Inject constructor(
    private val collectorRepository: CollectorRepository,
    private val recollectionRepository: RecollectionRepository,
    private val settingsRepository: SettingsRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val preferences: AppPreferencesRepository,
    private val registerCollection: RegisterCollectionUseCase
) : ViewModel() {

    /** One-off feedback (snackbar message, "all paid" prompt) layered over the observed data. */
    private data class Feedback(@StringRes val message: Int? = null, val allPaid: Boolean = false, val paidReceipt: PaidReceipt? = null)

    private val feedback = MutableStateFlow(Feedback())

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<RecollectionUiState> = dayTicker().flatMapLatest { now ->
        val today = now.toLocalDate().toIso()
        combine(
            combine(
                collectorRepository.observeCollectors(),
                recollectionRepository.observePendingCollectorIds(),
                recollectionRepository.observeKgByCollector(today)
            ) { collectors, pendingIds, kgList ->
                val kgByCollector = kgList.associate { it.collectorId to it.kg }
                collectors.map { c ->
                    CollectorRow(c.id, c.name, kgByCollector[c.id] ?: 0.0, !canDeleteCollector(c.id, pendingIds))
                } to kgByCollector.values.sum()
            },
            collectorRepository.observeCollectorsWithTotal(),
            collectorRepository.observePaidCollections(),
            analyticsRepository.observePendingPayment(),
            combine(
                settingsRepository.observeActivePrice("yes"),
                settingsRepository.observeActivePrice("no"),
                preferences.collectorAvatars
            ) { yes, no, avatars -> Triple(yes?.cost, no?.cost, avatars) }
        ) { rowsAndKg, totals, paidCollections, pendingTotal, prices ->
            val paid = paidCollections.map { PaidRow(it.collectorId, it.collectorName, it.date, it.kg, it.total) }
            RecollectionUiState(
                isLoading = false,
                rows = rowsAndKg.first,
                kgToday = rowsAndKg.second,
                pendingTotal = pendingTotal,
                toPay = totals.map { t -> PayRow(t.collectorId, t.name, t.kg, t.total) },
                paidWeeks = groupPaidByWeek(paid),
                paidThisMonth = paid.filter { r -> r.date.startsWith(today.take(7)) }.sumOf { r -> r.total },
                priceWith = prices.first,
                priceWithout = prices.second,
                avatars = prices.third
            )
        }
    }

    val uiState: StateFlow<RecollectionUiState> = combine(data, feedback) { d, f ->
        d.copy(message = f.message, allPaid = f.allPaid, paidReceipt = f.paidReceipt)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecollectionUiState())

    fun addCollector(name: String, avatar: CollectorAvatar) {
        viewModelScope.launch {
            val id = collectorRepository.addCollector(name.trim())
            preferences.setCollectorAvatar(id, avatar)
        }
    }

    fun deleteCollector(id: Int) {
        viewModelScope.launch {
            // Re-check against the database: only collectors without pending collections may go.
            if (canDeleteCollector(id, recollectionRepository.getPendingCollectorIds())) {
                collectorRepository.deleteCollector(id)
                preferences.clearCollectorAvatar(id)
                feedback.update { it.copy(message = R.string.recollection_deleted) }
            }
        }
    }

    fun register(collectorId: Int, kg: Double, withFeeding: Boolean) {
        viewModelScope.launch {
            val saved = registerCollection(collectorId, kg, withFeeding)
            feedback.update { it.copy(message = if (saved) R.string.recollection_added else R.string.recollection_price_missing) }
        }
    }

    /** Legacy order: collector first, then its collections. */
    fun pay(collectorId: Int) {
        viewModelScope.launch {
            // The week comes from the pending lines, which are gone once paid.
            val newest = payDetail(collectorId).first().lines.lastOrNull()
            recollectionRepository.payCollector(collectorId)
            val none = recollectionRepository.getPendingCollectorIds().isEmpty()
            feedback.update {
                it.copy(
                    // The receipt greets with its own paid notice.
                    message = if (newest == null) R.string.recollection_paid else null,
                    allPaid = none,
                    paidReceipt = newest?.let { line -> PaidReceipt(collectorId, weekStart(line.date)) }
                )
            }
        }
    }

    /** Unpaid collections of one collector for the pay confirmation, oldest first. */
    fun payDetail(collectorId: Int): Flow<CollectionPayDetail> =
        collectorRepository.observePendingCollections(collectorId).map(::collectionPayDetail)

    fun messageShown() = feedback.update { it.copy(message = null) }

    fun paidReceiptHandled() = feedback.update { it.copy(paidReceipt = null) }

    fun allPaidHandled() = feedback.update { it.copy(allPaid = false) }
}
