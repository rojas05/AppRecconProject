package com.rojasdev.apprecconproject.ui.recollection

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.data.repository.CollectorRepository
import com.rojasdev.apprecconproject.data.repository.RecollectionRepository
import com.rojasdev.apprecconproject.data.repository.SettingsRepository
import com.rojasdev.apprecconproject.domain.model.dayLabel
import com.rojasdev.apprecconproject.domain.model.kgByDay
import com.rojasdev.apprecconproject.domain.model.timeLabel
import com.rojasdev.apprecconproject.ui.main.lastDays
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
    val bestDay: String? = null,
    val priceWith: Int? = null,
    val priceWithout: Int? = null,
    val message: String? = null
)

@HiltViewModel
class CollectorDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val collectorRepository: CollectorRepository,
    private val recollectionRepository: RecollectionRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val collectorId: Int = checkNotNull(savedStateHandle["id"])

    private val _uiState = MutableStateFlow(DetailUiState())
    val uiState: StateFlow<DetailUiState> = _uiState

    init {
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val collector = collectorRepository.getCollector(collectorId)
            val pending = collectorRepository.getPendingCollections(collectorId)
            val today = Calendar.getInstance()
            val days = lastDays(today)
            val perDay = kgByDay(pending.map { it.Fecha to it.Cantidad }, days)
            val withData = perDay.filter { it > 0 }
            val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val weekday = SimpleDateFormat("EEEE", Locale.forLanguageTag("es-CO"))
            val best = perDay.indices.maxByOrNull { perDay[it] }?.takeIf { perDay[it] > 0 }
            _uiState.update {
                it.copy(
                    isLoading = false,
                    name = collector?.name.orEmpty(),
                    kg = pending.sumOf { c -> c.Cantidad },
                    total = pending.sumOf { c -> c.result },
                    items = pending.map { c ->
                        PendingItem(
                            c.PK_ID_Recoleccion, dayLabel(c.Fecha, today), timeLabel(c.Fecha),
                            c.Cantidad, c.result, c.Precio, c.Alimentacion == "yes"
                        )
                    },
                    chartKg = perDay,
                    chartLabels = days.map { d -> weekday.format(iso.parse(d)!!).take(1).uppercase() },
                    averageKg = if (withData.isEmpty()) 0.0 else withData.sum() / withData.size,
                    bestDay = best?.let { i -> if (i == days.lastIndex) "hoy" else weekday.format(iso.parse(days[i])!!) },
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
            if (config?.Id == null) {
                _uiState.update { it.copy(message = "Configura primero el precio del kilo") }
                return@launch
            }
            recollectionRepository.updateCollection(collectionId, nowString(), collectorId, kg, config.Id)
            _uiState.update { it.copy(message = "¡Recolección actualizada con éxito!") }
            load()
        }
    }

    fun rename(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            collectorRepository.renameCollector(collectorId, clean)
            _uiState.update { it.copy(message = "Nombre actualizado") }
            load()
        }
    }

    fun messageShown() = _uiState.update { it.copy(message = null) }
}
