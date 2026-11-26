package com.rojasdev.apprecconproject.ui.configuration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.PriceFilter
import com.rojasdev.apprecconproject.domain.model.PriceHistoryEntry
import com.rojasdev.apprecconproject.domain.model.PriceMonth
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.model.buildPriceHistory
import com.rojasdev.apprecconproject.domain.model.canAddWorkPrice
import com.rojasdev.apprecconproject.domain.model.filterBy
import com.rojasdev.apprecconproject.domain.model.groupByMonth
import com.rojasdev.apprecconproject.domain.model.remainingWorkPrices
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class PricesUiState(
    val priceYes: PriceSetting? = null,
    val priceNo: PriceSetting? = null,
    val workPrices: List<PriceSetting> = emptyList(),
    /** Superseded prices, newest first (V16 strip). */
    val previous: List<PriceHistoryEntry> = emptyList(),
    /** V17 timeline for [filter]. */
    val months: List<PriceMonth> = emptyList(),
    val filter: PriceFilter = PriceFilter.ALL,
    val canAddWorkPrice: Boolean = true,
    val remainingWorkPrices: Int = 0,
    val isLoading: Boolean = false
)

/** Shared by V10 (summary), V16 (prices), V17 (history) and the V18 update sheet. */
@HiltViewModel
class PricesViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val filter = MutableStateFlow(PriceFilter.ALL)

    private val data = combine(
        settingsRepository.observeActivePrice("yes"),
        settingsRepository.observeActivePrice("no"),
        settingsRepository.observeActiveWorkPrices(),
        settingsRepository.observeArchivedPrices()
    ) { yes, no, work, archived -> listOf(listOfNotNull(yes, no), work, archived) }

    val uiState: StateFlow<PricesUiState> = combine(data, filter) { (kilo, work, archived), selected ->
        val history = buildPriceHistory(kilo + work + archived)
        PricesUiState(
            priceYes = kilo.firstOrNull { it.name == "yes" },
            priceNo = kilo.firstOrNull { it.name == "no" },
            workPrices = work,
            previous = history.filterNot { it.isCurrent },
            months = groupByMonth(history.filterBy(selected)),
            filter = selected,
            canAddWorkPrice = canAddWorkPrice(work.size),
            remainingWorkPrices = remainingWorkPrices(work.size)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PricesUiState(isLoading = true))

    fun setFilter(value: PriceFilter) {
        filter.value = value
    }

    /** Archives [current] (none on first run: the price is being registered) and stores [newCost]. */
    fun updatePrice(current: PriceSetting, newCost: Int) {
        viewModelScope.launch { settingsRepository.updatePrice(current, newCost) }
    }

    fun addWorkPrice(activityName: String, cost: Int) {
        viewModelScope.launch { settingsRepository.addWorkPrice(activityName.trim(), cost) }
    }
}
