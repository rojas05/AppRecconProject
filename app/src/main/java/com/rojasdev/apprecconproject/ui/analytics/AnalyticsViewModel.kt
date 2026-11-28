package com.rojasdev.apprecconproject.ui.analytics

import com.rojasdev.apprecconproject.domain.model.dayInMonth
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.model.toIso
import com.rojasdev.apprecconproject.domain.usecase.GetAnalyticsDataUseCase
import com.rojasdev.apprecconproject.domain.model.DailyCollection
import com.rojasdev.apprecconproject.domain.model.DailyLabor
import com.rojasdev.apprecconproject.domain.model.MarkedDay
import com.rojasdev.apprecconproject.domain.model.leadingBlanks
import com.rojasdev.apprecconproject.domain.model.markedDays
import com.rojasdev.apprecconproject.domain.model.parseDay
import com.rojasdev.apprecconproject.domain.model.weekOf
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.LocalDate
import java.time.YearMonth
import java.util.*
import javax.inject.Inject

data class AnalyticsUiState(
    val selectedDate: String = "",
    val currentMonth: Int = 0, // 1-12
    val currentYear: Int = 0,
    /** Empty cells before the 1st (Monday-first grid). */
    val leadingBlanks: Int = 0,
    val calendarDays: List<MarkedDay> = emptyList(),
    /** The Monday-first week of [selectedDate], marks included even when it crosses into another month. */
    val weekDays: List<MarkedDay> = emptyList(),
    val dailyCollectionRecords: List<DailyCollection> = emptyList(),
    val dailyWorkRecords: List<DailyLabor> = emptyList(),
    val totalKg: Double = 0.0,
    val totalCollectionMoney: Double = 0.0,
    val totalWorkDays: Double = 0.0,
    val totalWorkMoney: Double = 0.0,
    val isLoading: Boolean = false
)

@HiltViewModel
class AnalyticsViewModel @Inject constructor(
    getAnalyticsDataUseCase: GetAnalyticsDataUseCase
) : ViewModel() {

    private val selectedDate = MutableStateFlow(LocalDate.now().toIso())

    /** Visible month as (year, month 1-12). */
    private val month = MutableStateFlow(YearMonth.now().let { it.year to it.monthValue })

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AnalyticsUiState> = combine(
        month,
        getAnalyticsDataUseCase.observeDatesWithActivity(),
        // The date travels with its data, so the day panel never shows a new date over the old day's rows.
        selectedDate.flatMapLatest { date -> getAnalyticsDataUseCase.observeDailyData(date).map { date to it } }
    ) { (year, monthOfYear), (collectionDates, workDates), (date, data) ->
        AnalyticsUiState(
            selectedDate = date,
            currentMonth = monthOfYear,
            currentYear = year,
            leadingBlanks = leadingBlanks(year, monthOfYear),
            calendarDays = markedDays(year, monthOfYear, collectionDates.toSet(), workDates.toSet()),
            weekDays = if (date.isEmpty()) emptyList() else weekOf(parseDay(date)).map {
                val iso = it.toIso()
                MarkedDay(iso, it.dayOfMonth, iso in collectionDates, iso in workDates)
            },
            dailyCollectionRecords = data.collectionRecords,
            dailyWorkRecords = data.workRecords,
            totalKg = data.totalKg,
            totalCollectionMoney = data.totalCollectionMoney,
            totalWorkDays = data.totalWorkDays,
            totalWorkMoney = data.totalWorkMoney,
            isLoading = false
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AnalyticsUiState(isLoading = true))

    fun onDateSelected(date: String) {
        selectedDate.value = date
    }

    fun selectMonth(monthOfYear: Int) = showMonth(month.value.first, monthOfYear)

    fun selectYear(year: Int) = showMonth(year, month.value.second)

    fun nextMonth() = month.value.let { (y, m) -> if (m == 12) showMonth(y + 1, 1) else showMonth(y, m + 1) }

    fun previousMonth() = month.value.let { (y, m) -> if (m == 1) showMonth(y - 1, 12) else showMonth(y, m - 1) }

    /** Moves the grid and the chosen day together, so the week view and the day panel follow the month picked. */
    private fun showMonth(year: Int, monthOfYear: Int) {
        month.value = year to monthOfYear
        selectedDate.value = dayInMonth(parseDay(selectedDate.value), year, monthOfYear).toIso()
    }

    /** Week mode arrows: moves the chosen day by whole weeks and brings the month/year selectors along. */
    fun shiftWeek(weeks: Int) {
        val target = parseDay(selectedDate.value).plusWeeks(weeks.toLong())
        month.value = target.year to target.monthValue
        selectedDate.value = target.toIso()
    }
}
