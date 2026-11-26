package com.rojasdev.apprecconproject.ui.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.data.repository.CollectorRepository
import com.rojasdev.apprecconproject.data.repository.SettingsRepository
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import javax.inject.Inject

data class MainUiState(
    val isLoading: Boolean = true,
    val dateLabel: String = "",
    val greeting: String = "",
    val kgLast7Days: List<Double> = List(7) { 0.0 }, // oldest first, last = today
    val kgThisWeek: Double = 0.0,
    val activeCollectors: Int = 0,
    val collectorInitials: List<String> = emptyList(),
    val pendingPayment: Double = 0.0,
    val priceYesAliment: Int = 0,
    val priceNoAliment: Int = 0,
    val laborToday: Int = 0,
    val laborTodayMoney: Double = 0.0
) {
    val kgToday: Double get() = kgLast7Days.last()
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val collectorRepository: CollectorRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState

    /** Called each time Inicio is shown, so the totals include what other screens saved. */
    fun refresh() {
        viewModelScope.launch {
            val now = Calendar.getInstance()
            val days = lastDays(now)
            val kg = days.map { analyticsRepository.getKgOn(it) }
            val labor = analyticsRepository.getLaborOn(days.last())
            val collectors = collectorRepository.getCollectors()

            _uiState.value = MainUiState(
                isLoading = false,
                dateLabel = dateLabel(now),
                greeting = greeting(now.get(Calendar.HOUR_OF_DAY)),
                kgLast7Days = kg,
                kgThisWeek = kg.takeLast(daysIntoWeek(now)).sum(),
                activeCollectors = collectors.size,
                collectorInitials = collectors.take(3).map { it.name.trim().take(1).uppercase() },
                pendingPayment = analyticsRepository.getPendingPayment(),
                priceYesAliment = settingsRepository.getActivePrice("yes")?.cost ?: 0,
                priceNoAliment = settingsRepository.getActivePrice("no")?.cost ?: 0,
                laborToday = labor.days,
                laborTodayMoney = labor.money
            )
        }
    }
}

private val spanish: Locale = Locale.forLanguageTag("es-CO")

/** The last [n] days up to [today], oldest first, in the stored yyyy-MM-dd format. */
internal fun lastDays(today: Calendar, n: Int = 7): List<String> {
    val iso = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    return (n - 1 downTo 0).map { back ->
        iso.format((today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -back) }.time)
    }
}

/** Days elapsed in the Monday-based week, today included: 1 on Monday … 7 on Sunday. */
internal fun daysIntoWeek(today: Calendar): Int = (today.get(Calendar.DAY_OF_WEEK) + 5) % 7 + 1

internal fun greeting(hour: Int): String = when {
    hour < 12 -> "Buenos días"
    hour < 19 -> "Buenas tardes"
    else -> "Buenas noches"
}

/** "Martes 24 de noviembre". */
internal fun dateLabel(day: Calendar): String =
    SimpleDateFormat("EEEE d 'de' MMMM", spanish).format(day.time).replaceFirstChar { it.titlecase(spanish) }

/** Colombian grouping: 1248 -> "1.248", 12.5 -> "12,5". */
internal fun formatNumber(value: Double): String =
    DecimalFormat("#,##0.#", DecimalFormatSymbols(spanish)).format(value)
