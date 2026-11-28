package com.rojasdev.apprecconproject.ui.main

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.daysIntoWeek
import com.rojasdev.apprecconproject.domain.model.lastDays
import com.rojasdev.apprecconproject.domain.model.needsPriceSetup
import com.rojasdev.apprecconproject.domain.repository.AnalyticsRepository
import com.rojasdev.apprecconproject.domain.repository.CollectorRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import com.rojasdev.apprecconproject.ui.common.dayTicker
import com.rojasdev.apprecconproject.ui.common.greetingRes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class MainUiState(
    val isLoading: Boolean = true,
    val day: LocalDate = LocalDate.EPOCH,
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
    /** Prices are 0 until registered; hidden while loading so the card does not flash. */
    val pricesMissing: Boolean get() = !isLoading && needsPriceSetup(priceYesAliment, priceNoAliment)
}

@HiltViewModel
class MainViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    private val analyticsRepository: AnalyticsRepository,
    private val collectorRepository: CollectorRepository
) : ViewModel() {

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<MainUiState> = dayTicker().flatMapLatest { now ->
        val today = now.toLocalDate()
        val days = lastDays(today)
        combine(
            combine(days.map { analyticsRepository.observeKgOn(it) }) { it.toList() },
            analyticsRepository.observeLaborOn(days.last()),
            collectorRepository.observeCollectors(),
            analyticsRepository.observePendingPayment(),
            combine(
                settingsRepository.observeActivePrice("yes"),
                settingsRepository.observeActivePrice("no")
            ) { yes, no -> (yes?.cost ?: 0) to (no?.cost ?: 0) }
        ) { kg, labor, collectors, pending, prices ->
            MainUiState(
                isLoading = false,
                day = today,
                greeting = greetingRes(now.hour),
                kgLast7Days = kg,
                kgThisWeek = kg.takeLast(daysIntoWeek(today)).sum(),
                activeCollectors = collectors.size,
                collectorInitials = collectors.take(3).map { it.name.trim().take(1).uppercase() },
                pendingPayment = pending,
                priceYesAliment = prices.first,
                priceNoAliment = prices.second,
                laborToday = labor.days,
                laborTodayMoney = labor.amount
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MainUiState())
}
