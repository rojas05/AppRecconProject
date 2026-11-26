package com.rojasdev.apprecconproject.ui.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rojasdev.apprecconproject.domain.usecase.GetAnalyticsDataUseCase
import com.rojasdev.apprecconproject.domain.model.DailyCollection
import com.rojasdev.apprecconproject.domain.model.DailyLabor
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.text.SimpleDateFormat
import java.util.*
import javax.inject.Inject

data class CalendarDay(
    val date: String,
    val dayOfMonth: String,
    val isSelected: Boolean = false,
    val hasCollection: Boolean = false,
    val hasWork: Boolean = false,
    val isCurrentMonth: Boolean = true
)

data class AnalyticsUiState(
    val selectedDate: String = "",
    val currentMonth: Int = 0, // 1-12
    val currentYear: Int = 0,
    val monthName: String = "",
    val calendarDays: List<CalendarDay> = emptyList(),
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

    private val selectedDate = MutableStateFlow(SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()))

    /** Visible month as (year, month 1-12). */
    private val month = MutableStateFlow(Calendar.getInstance().let { it.get(Calendar.YEAR) to it.get(Calendar.MONTH) + 1 })

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<AnalyticsUiState> = combine(
        selectedDate,
        month,
        getAnalyticsDataUseCase.observeDatesWithActivity(),
        selectedDate.flatMapLatest { getAnalyticsDataUseCase.observeDailyData(it) }
    ) { date, (year, monthOfYear), (collectionDates, workDates), data ->
        val first = Calendar.getInstance().apply { set(year, monthOfYear - 1, 1) }
        val days = (1..first.getActualMaximum(Calendar.DAY_OF_MONTH)).map { i ->
            val dateStr = String.format("%04d-%02d-%02d", year, monthOfYear, i)
            CalendarDay(
                date = dateStr,
                dayOfMonth = i.toString(),
                isSelected = dateStr == date,
                hasCollection = dateStr in collectionDates,
                hasWork = dateStr in workDates
            )
        }
        AnalyticsUiState(
            selectedDate = date,
            currentMonth = monthOfYear,
            currentYear = year,
            monthName = SimpleDateFormat("MMMM", Locale("es", "ES")).format(first.time).uppercase(),
            calendarDays = days,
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

    fun nextMonth() = month.update { (y, m) -> if (m == 12) y + 1 to 1 else y to m + 1 }

    fun previousMonth() = month.update { (y, m) -> if (m == 1) y - 1 to 12 else y to m - 1 }
}
