package com.rojasdev.apprecconproject.ui.configuration

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.PriceSetting
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PriceSetupViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _saved = MutableStateFlow(false)
    /** True once both prices are stored. */
    val saved: StateFlow<Boolean> = _saved

    /** Same write as updating a price: archives the old one (if any) and inserts the active one. */
    fun save(withoutFeeding: Int, withFeeding: Int) {
        viewModelScope.launch {
            for ((name, cost) in listOf("no" to withoutFeeding, "yes" to withFeeding)) {
                val current = settingsRepository.getActivePrice(name)
                if (current?.cost != cost) settingsRepository.updatePrice(current ?: PriceSetting(null, name, 0, "active", ""), cost)
            }
            _saved.value = true
        }
    }
}
