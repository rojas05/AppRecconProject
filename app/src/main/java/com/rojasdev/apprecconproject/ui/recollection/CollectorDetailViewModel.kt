package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.domain.model.parseDay
import com.rojasdev.apprecconproject.R
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.navigation.toRoute
import com.rojasdev.apprecconproject.ui.CollectorDetail
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.kgByDay
import com.rojasdev.apprecconproject.domain.model.lastDays
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.domain.model.NewCollection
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
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.rojasdev.apprecconproject.domain.usecase.RegisterCollectionUseCase
import javax.inject.Inject

data class PendingItem(
    val id: Int,
    /** Collection date "yyyy-MM-dd HH:mm:ss"; the screen formats it. */
    val date: String,
    val kg: Double,
    val total: Double,
    val price: Double,
    val withFeeding: Boolean
)

data class DetailUiState(
    val isLoading: Boolean = true,
    val name: String = "",
    val kg: Double = 0.0,
    val total: Double = 0.0,
    val items: List<PendingItem> = emptyList(),
    /** Kilos of the last 7 days, oldest first, with a one-letter weekday label each. */
    val chartKg: List<Double> = emptyList(),
    val chartLabels: List<String> = emptyList(),
    val averageKg: Double = 0.0,
    /** Weekday name of the best day; null when it is today ([bestDayIsToday]) or there is no data. */
    val bestDay: String? = null,
    val bestDayIsToday: Boolean = false,
    val priceWith: Int? = null,
    val priceWithout: Int? = null,
    val avatar: CollectorAvatar? = null,
    @StringRes val message: Int? = null
)

@HiltViewModel
class CollectorDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val collectorRepository: CollectorRepository,
    private val recollectionRepository: RecollectionRepository,
    private val settingsRepository: SettingsRepository,
    private val preferences: AppPreferencesRepository,
    private val registerCollection: RegisterCollectionUseCase
) : ViewModel() {

    private val collectorId: Int = savedStateHandle.toRoute<CollectorDetail>().id

    private val feedback = MutableStateFlow<Int?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    private val data: Flow<DetailUiState> = dayTicker().flatMapLatest { today ->
        combine(
            collectorRepository.observeCollector(collectorId),
            collectorRepository.observePendingCollections(collectorId),
            settingsRepository.observeActivePrice("yes"),
            settingsRepository.observeActivePrice("no"),
            preferences.collectorAvatars
        ) { collector, pending, yes, no, avatars ->
            val days = lastDays(today.toLocalDate())
            val perDay = kgByDay(pending.map { it.date to it.kg }, days)
            val withData = perDay.filter { it > 0 }
            val weekday = DateTimeFormatter.ofPattern("EEEE", Locale.forLanguageTag("es-CO"))
            val best = perDay.indices.maxByOrNull { perDay[it] }?.takeIf { perDay[it] > 0 }
            DetailUiState(
                isLoading = false,
                name = collector?.name.orEmpty(),
                kg = pending.sumOf { c -> c.kg },
                total = pending.sumOf { c -> c.total },
                items = pending.map { c ->
                    PendingItem(c.id, c.date, c.kg, c.total, c.price, c.feeding == "yes")
                },
                chartKg = perDay,
                chartLabels = days.map { d -> weekday.format(parseDay(d)).take(1).uppercase() },
                averageKg = if (withData.isEmpty()) 0.0 else withData.sum() / withData.size,
                bestDay = best?.takeIf { i -> i != days.lastIndex }?.let { i -> weekday.format(parseDay(days[i])) },
                bestDayIsToday = best == days.lastIndex,
                priceWith = yes?.cost,
                priceWithout = no?.cost,
                avatar = avatars[collectorId]
            )
        }
    }

    val uiState: StateFlow<DetailUiState> = combine(data, feedback) { d, message -> d.copy(message = message) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DetailUiState())

    /** Legacy update: new kilos and feeding setting, and the collection date becomes now. */
    fun update(collectionId: Int, kg: Double, withFeeding: Boolean) {
        viewModelScope.launch {
            val config = settingsRepository.getActivePrice(if (withFeeding) "yes" else "no")
            if (config?.id == null) {
                feedback.value = R.string.recollection_price_missing
                return@launch
            }
            recollectionRepository.updateCollection(collectionId, nowString(), collectorId, kg, config.id)
            feedback.value = R.string.collector_detail_updated
        }
    }

    /** Same rule as the Recolección list: a new collection for this collector, priced at today's active price. */
    fun register(kg: Double, withFeeding: Boolean) {
        viewModelScope.launch {
            feedback.value = if (registerCollection(collectorId, kg, withFeeding)) R.string.recollection_added else R.string.recollection_price_missing
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            collectorRepository.renameCollector(collectorId, clean)
            feedback.value = R.string.collector_detail_renamed
        }
    }

    fun setAvatar(avatar: CollectorAvatar) = preferences.setCollectorAvatar(collectorId, avatar)

    fun messageShown() { feedback.value = null }
}
