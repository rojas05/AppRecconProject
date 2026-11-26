package com.rojasdev.apprecconproject.ui.main

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.daysIntoWeek
import com.rojasdev.apprecconproject.domain.model.lastDays
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import com.rojasdev.apprecconproject.ui.common.greetingRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class MainUiState(
    val isLoading: Boolean = true,
    val dayMillis: Long = 0L,
    @StringRes val greeting: Int = R.string.common_greeting_morning,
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

    val uiState: StateFlow<MainUiState>
        field = MutableStateFlow(MainUiState())

    /** Called each time Inicio is shown, so the totals include what other screens saved. */
    fun refresh() {
        viewModelScope.launch {
            val now = Calendar.getInstance()
            val days = lastDays(now)
            val kg = days.map { analyticsRepository.getKgOn(it) }
            val labor = analyticsRepository.getLaborOn(days.last())
            val collectors = collectorRepository.getCollectors()

            uiState.value = MainUiState(
                isLoading = false,
                dayMillis = now.timeInMillis,
                greeting = greetingRes(now.get(Calendar.HOUR_OF_DAY)),
                kgLast7Days = kg,
                kgThisWeek = kg.takeLast(daysIntoWeek(now)).sum(),
                activeCollectors = collectors.size,
                collectorInitials = collectors.take(3).map { it.name.trim().take(1).uppercase() },
                pendingPayment = analyticsRepository.getPendingPayment(),
                priceYesAliment = settingsRepository.getActivePrice("yes")?.cost ?: 0,
                priceNoAliment = settingsRepository.getActivePrice("no")?.cost ?: 0,
                laborToday = labor.days,
                laborTodayMoney = labor.amount
            )
        }
    }
}
