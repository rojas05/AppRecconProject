package com.rojasdev.apprecconproject.ui.configuration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConfigurationUiState(
    val priceYesAliment: PriceSetting? = null,
    val priceNoAliment: PriceSetting? = null,
    val workPrices: List<PriceSetting> = emptyList(),
    val archivedPrices: List<PriceSetting> = emptyList(),
    val canAddWorkPrice: Boolean = true,
    val isLoading: Boolean = false
)

@HiltViewModel
class ConfigurationViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val uiState: StateFlow<ConfigurationUiState> = combine(
        settingsRepository.observeActivePrice("yes"),
        settingsRepository.observeActivePrice("no"),
        settingsRepository.observeActiveWorkPrices(),
        settingsRepository.observeArchivedPrices(),
        settingsRepository.observeWorkPriceCount()
    ) { yes, no, work, archived, workCount ->
        ConfigurationUiState(
            priceYesAliment = yes,
            priceNoAliment = no,
            workPrices = work,
            archivedPrices = archived,
            canAddWorkPrice = workCount <= 6,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ConfigurationUiState(isLoading = true))

    fun updatePrice(currentSetting: PriceSetting, newCost: Int) {
        viewModelScope.launch {
            // Archives the current price (none on first run: the price is being registered) and stores the new one.
            settingsRepository.updatePrice(currentSetting, newCost)
        }
    }

    fun addWorkPrice(activityName: String, cost: Int) {
        viewModelScope.launch {
            settingsRepository.addWorkPrice(activityName, cost)
        }
    }
}
