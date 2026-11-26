package com.rojasdev.apprecconproject.ui.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.DailyCollection
import com.rojasdev.apprecconproject.domain.model.DailyLabor
import com.rojasdev.apprecconproject.domain.model.MarkedDay
import com.rojasdev.apprecconproject.ui.common.compactMoney
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.monthNames
import com.rojasdev.apprecconproject.ui.common.monthYear
import com.rojasdev.apprecconproject.ui.common.shortDay
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.RecconYellow
import com.rojasdev.apprecconproject.ui.theme.Sora
import java.util.Calendar

/** V7 Informes · calendario: month grid with a red dot (collection) and a yellow dot (jornales), and the activities of the chosen day. */
@Composable
fun AnalyticsScreen(
    onBack: () -> Unit,
    onOpenReports: () -> Unit,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AnalyticsContent(
        uiState = uiState,
        onBack = onBack,
        onOpenReports = onOpenReports,
        onDateSelected = viewModel::onDateSelected,
        onMonthSelected = viewModel::selectMonth,
        onYearSelected = viewModel::selectYear
    )
}

@Composable
fun AnalyticsContent(
    uiState: AnalyticsUiState,
    onBack: () -> Unit,
    onOpenReports: () -> Unit,
    onDateSelected: (String) -> Unit,
    onMonthSelected: (Int) -> Unit,
    onYearSelected: (Int) -> Unit
) {
    val module = RecconTheme.colors.accounting
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            RecconTopBar(
                title = stringResource(R.string.reports_title),
                accent = module.accent,
                onBack = onBack,
                actions = {
                    TextButton(onClick = onOpenReports) {
                        Text(stringResource(R.string.calendar_generate_report), color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (uiState.selectedDate.isNotEmpty()) item { DayHeader(uiState.selectedDate, module.soft, module.onSoft) }
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
                ) {
                    CalendarCard(uiState, onDateSelected, onMonthSelected, onYearSelected, module.accent)
                }
            }
            item {
                Text(
                    stringResource(R.string.calendar_activities),
                    fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 17.sp,
                    modifier = Modifier.padding(horizontal = 20.dp)
                )
            }
            item { DayTotals(uiState) }
            val empty = uiState.dailyCollectionRecords.isEmpty() && uiState.dailyWorkRecords.isEmpty()
            if (empty && !uiState.isLoading) item { EmptyState(R.drawable.ill_robot, stringResource(R.string.analytics_empty_day)) }
            items(uiState.dailyCollectionRecords.size) { CollectionRecordItem(uiState.dailyCollectionRecords[it]) }
            items(uiState.dailyWorkRecords.size) { WorkRecordItem(uiState.dailyWorkRecords[it]) }
            item { Spacer(Modifier.size(24.dp)) }
        }
    }
}

@Composable
private fun DayHeader(date: String, soft: Color, figure: Color) {
    Row(
        Modifier.fillMaxWidth()
            .background(soft, RoundedCornerShape(bottomStart = 28.dp, bottomEnd = 28.dp))
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(shortDay(date), fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, color = figure)
        Text(monthYear(date), fontFamily = Outfit, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun CalendarCard(
    state: AnalyticsUiState,
    onDateSelected: (String) -> Unit,
    onMonthSelected: (Int) -> Unit,
    onYearSelected: (Int) -> Unit,
    accent: Color
) {
    Column(Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val months = monthNames()
            Picker(months.getOrElse(state.currentMonth - 1) { "" }, months, onSelect = { onMonthSelected(it + 1) })
            Text(stringResource(R.string.calendar_of_year), fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val thisYear = Calendar.getInstance().get(Calendar.YEAR)
            val years = (thisYear - 5..thisYear + 1).toList()
            Picker(state.currentYear.toString(), years.map { it.toString() }, onSelect = { onYearSelected(years[it]) })
        }
        Spacer(Modifier.size(8.dp))
        Row(Modifier.fillMaxWidth()) {
            stringArrayResource(R.array.analytics_weekday_initials).forEachIndexed { i, d ->
                Text(
                    d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                    fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                    color = if (i == 6) RecconRed else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        val cells: List<MarkedDay?> = List(state.leadingBlanks) { null } + state.calendarDays
        cells.chunked(7).forEach { week ->
            Row(Modifier.fillMaxWidth()) {
                week.forEach { day -> DayCell(day, day?.date == state.selectedDate, onDateSelected, accent, Modifier.weight(1f)) }
                repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(RecconRed, stringResource(R.string.calendar_legend_collection))
            Legend(RecconYellow, stringResource(R.string.calendar_legend_labor))
        }
    }
}

@Composable
private fun Picker(label: String, options: List<String>, onSelect: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, shape = RoundedCornerShape(14.dp)) {
            Text(label, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurface)
            Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            options.forEachIndexed { i, o -> DropdownMenuItem(text = { Text(o) }, onClick = { open = false; onSelect(i) }) }
        }
    }
}

@Composable
private fun DayCell(day: MarkedDay?, selected: Boolean, onSelect: (String) -> Unit, accent: Color, modifier: Modifier) {
    if (day == null) {
        Spacer(modifier.aspectRatio(1f))
        return
    }
    Column(
        modifier.aspectRatio(1f).padding(2.dp)
            .background(if (selected) accent else Color.Transparent, RoundedCornerShape(12.dp))
            .clickable { onSelect(day.date) },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            day.day.toString(), fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 15.sp,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
        Row(Modifier.padding(top = 2.dp).size(width = 12.dp, height = 5.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (day.hasCollection) Box(Modifier.size(5.dp).background(RecconRed, CircleShape))
            if (day.hasWork) Box(Modifier.size(5.dp).background(RecconYellow, CircleShape).border(0.5.dp, Color(0xFF735C00), CircleShape))
        }
    }
}

@Composable
private fun Legend(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).background(color, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, fontFamily = Outfit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DayTotals(state: AnalyticsUiState) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        TotalCard(
            stringResource(R.string.calendar_paid_kg, formatNumber(state.totalKg)),
            compactMoney(state.totalCollectionMoney), RecconTheme.colors.recollection.soft, RecconTheme.colors.recollection.onSoft, Modifier.weight(1f)
        )
        TotalCard(
            stringResource(R.string.calendar_labor_days, state.totalWorkDays.toInt()),
            compactMoney(state.totalWorkMoney), RecconTheme.colors.labor.soft, RecconTheme.colors.labor.onSoft, Modifier.weight(1f)
        )
    }
}

@Composable
private fun TotalCard(title: String, money: String, soft: Color, figure: Color, modifier: Modifier) {
    Column(modifier.background(soft, RoundedCornerShape(18.dp)).padding(14.dp)) {
        Text(title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = figure)
        Text(money, fontFamily = Outfit, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun RecordRow(name: String, detail: String, total: String, dot: Color) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(10.dp).background(dot, CircleShape))
        Column(Modifier.weight(1f)) {
            Text(name, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            Text(detail, fontFamily = Outfit, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(total, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun CollectionRecordItem(record: DailyCollection) = RecordRow(
    record.collectorName ?: stringResource(R.string.analytics_not_available),
    stringResource(R.string.calendar_paid_kg, formatNumber(record.kg)),
    compactMoney(record.total),
    RecconRed
)

@Composable
fun WorkRecordItem(record: DailyLabor) = RecordRow(
    record.collectorName ?: stringResource(R.string.analytics_not_available),
    record.activity ?: stringResource(R.string.analytics_default_activity),
    compactMoney(record.total),
    RecconYellow
)

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AnalyticsScreenPreview() {
    RecconTheme {
        AnalyticsContent(
            uiState = AnalyticsUiState(
                selectedDate = "2026-11-24",
                currentMonth = 11,
                currentYear = 2026,
                leadingBlanks = 6,
                calendarDays = List(30) { i -> MarkedDay("2026-11-%02d".format(i + 1), i + 1, i % 3 == 0, i % 5 == 0) },
                dailyCollectionRecords = listOf(DailyCollection("Rosa Muñoz", 72.0, 50400.0)),
                dailyWorkRecords = listOf(DailyLabor("Jairo Gómez", "Desyerbe", 150000.0)),
                totalKg = 72.0, totalCollectionMoney = 50400.0, totalWorkDays = 3.0, totalWorkMoney = 150000.0
            ),
            onBack = {}, onOpenReports = {}, onDateSelected = {}, onMonthSelected = {}, onYearSelected = {}
        )
    }
}
