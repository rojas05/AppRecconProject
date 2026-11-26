package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.R
import androidx.annotation.StringRes
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.dayLabel
import com.rojasdev.apprecconproject.domain.model.kgByDay
import com.rojasdev.apprecconproject.domain.model.lastDays
import com.rojasdev.apprecconproject.domain.model.nowString
import com.rojasdev.apprecconproject.domain.model.timeLabel
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.RecollectionRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

data class PendingItem(
    val id: Int,
    val day: String,
    val time: String,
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
    @StringRes val message: Int? = null
)

@HiltViewModel
class CollectorDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val collectorRepository: CollectorRepository,
    private val recollectionRepository: RecollectionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val collectorId: Int = checkNotNull(savedStateHandle["id"])

    val uiState: StateFlow<DetailUiState>
        field = MutableStateFlow(DetailUiState())

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val collector = collectorRepository.getCollector(collectorId)
            val pending = collectorRepository.getPendingCollections(collectorId)
            val today = Calendar.getInstance()
            val days = lastDays(today)
            val perDay = kgByDay(pending.map { it.date to it.kg }, days)
            val withData = perDay.filter { it > 0 }
            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val weekday = SimpleDateFormat("EEEE", Locale.forLanguageTag("es-CO"))
            val best = perDay.indices.maxByOrNull { perDay[it] }?.takeIf { perDay[it] > 0 }
            uiState.update {
                it.copy(
                    isLoading = false,
                    name = collector?.name.orEmpty(),
                    kg = pending.sumOf { c -> c.kg },
                    total = pending.sumOf { c -> c.total },
                    items = pending.map { c ->
                        PendingItem(
                            c.id, dayLabel(c.date, today), timeLabel(c.date),
                            c.kg, c.total, c.price, c.feeding == "yes"
                        )
                    },
                    chartKg = perDay,
                    chartLabels = days.map { d -> weekday.format(iso.parse(d)!!).take(1).uppercase() },
                    averageKg = if (withData.isEmpty()) 0.0 else withData.sum() / withData.size,
                    bestDay = best?.takeIf { i -> i != days.lastIndex }?.let { i -> weekday.format(iso.parse(days[i])!!) },
                    bestDayIsToday = best == days.lastIndex,
                    priceWith = settingsRepository.getActivePrice("yes")?.cost,
                    priceWithout = settingsRepository.getActivePrice("no")?.cost
                )
            }
        }
    }

    /** Legacy update: new kilos and feeding setting, and the collection date becomes now. */
    fun update(collectionId: Int, kg: Double, withFeeding: Boolean) {
        viewModelScope.launch {
            val config = settingsRepository.getActivePrice(if (withFeeding) "yes" else "no")
            if (config?.id == null) {
                uiState.update { it.copy(message = R.string.recollection_price_missing) }
                return@launch
            }
            recollectionRepository.updateCollection(collectionId, nowString(), collectorId, kg, config.id)
            uiState.update { it.copy(message = R.string.collector_detail_updated) }
            load()
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            collectorRepository.renameCollector(collectorId, clean)
            uiState.update { it.copy(message = R.string.collector_detail_renamed) }
            load()
        }
    }

    fun messageShown() = uiState.update { it.copy(message = null) }
}
