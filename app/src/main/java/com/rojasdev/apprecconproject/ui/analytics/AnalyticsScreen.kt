package com.rojasdev.apprecconproject.ui.analytics

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.rojasdev.apprecconproject.domain.model.toIso
import com.rojasdev.apprecconproject.ui.theme.smoothSize
import java.time.LocalDate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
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
import com.rojasdev.apprecconproject.domain.model.parseDay
import com.rojasdev.apprecconproject.ui.common.compactMoney
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.common.monthNames
import com.rojasdev.apprecconproject.ui.common.monthYear
import com.rojasdev.apprecconproject.ui.common.weekdayName
import com.rojasdev.apprecconproject.ui.components.EmptyState
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.RecconYellow
import com.rojasdev.apprecconproject.ui.theme.Sora
import com.rojasdev.apprecconproject.ui.theme.motionSpec
import java.time.Year
import com.rojasdev.apprecconproject.ui.common.timeLabel

/**
 * V7 Informes · Calendario tab (legacy FragmentWorkReport): month grid with a red dot (collection) and a yellow
 * dot (jornales), and under it the day panel with every record of the chosen day.
 */
@Composable
fun AnalyticsScreen(
    onCreateReport: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AnalyticsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    AnalyticsContent(
        uiState = uiState,
        onCreateReport = onCreateReport,
        onDateSelected = viewModel::onDateSelected,
        onMonthSelected = viewModel::selectMonth,
        onYearSelected = viewModel::selectYear,
        onShiftWeek = viewModel::shiftWeek,
        modifier = modifier
    )
}

@Composable
fun AnalyticsContent(
    uiState: AnalyticsUiState,
    onCreateReport: () -> Unit,
    onDateSelected: (String) -> Unit,
    onMonthSelected: (Int) -> Unit,
    onYearSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onShiftWeek: (Int) -> Unit = {}
) {
    val module = RecconTheme.colors.accounting
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
            ) {
                CalendarCard(uiState, onDateSelected, onMonthSelected, onYearSelected, onShiftWeek, module.accent)
            }
        }
        item { DayPanel(uiState) }
        item {
            // Filled like the board's primary buttons: an outlined green label vanished on the dark theme.
            Button(
                onClick = onCreateReport,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = module.accent, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).heightIn(min = 52.dp)
            ) {
                Text(stringResource(R.string.reports_calendar_create_cta), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * The legacy "actividades realizadas" block. It is keyed by the chosen day and crossfades with a short rise, while
 * its height eases to the new size, so tapping another day never makes the page jump.
 */
@Composable
private fun DayPanel(state: AnalyticsUiState) {
    val reduced = LocalReducedMotion.current
    val rise = with(LocalDensity.current) { 12.dp.roundToPx() }
    AnimatedContent(
        targetState = state,
        contentKey = { it.selectedDate },
        transitionSpec = {
            ContentTransform(
                targetContentEnter = fadeIn(motionSpec(reduced, Motion.ShortMedium, Motion.EmphasizedDecelerate, Motion.Short)) +
                    slideInVertically(motionSpec(reduced, Motion.Medium, Motion.EmphasizedDecelerate)) { rise },
                initialContentExit = fadeOut(motionSpec(reduced, Motion.Short, Motion.EmphasizedAccelerate)),
                sizeTransform = SizeTransform(clip = false) { _, _ -> motionSpec(reduced, Motion.Medium, Motion.Standard) }
            )
        },
        label = "dayPanel"
    ) { day ->
        if (day.selectedDate.isEmpty()) Spacer(Modifier.size(1.dp)) else DayContent(day)
    }
}

@Composable
private fun DayContent(state: AnalyticsUiState) {
    val module = RecconTheme.colors.accounting
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DayHeader(state.selectedDate, module.soft, module.onSoft)
        if (state.dailyCollectionRecords.isEmpty() && state.dailyWorkRecords.isEmpty()) {
            EmptyState(R.drawable.ill_robot, stringResource(R.string.analytics_empty_day))
            return
        }
        if (state.dailyCollectionRecords.isNotEmpty()) {
            SectionTotals(
                stringResource(R.string.calendar_legend_collection), R.drawable.ic_coffee_cherry, RecconTheme.colors.recollection.accent,
                stringResource(R.string.reports_day_collected_total, formatNumber(state.totalKg)),
                compactMoney(state.totalCollectionMoney),
                RecconTheme.colors.recollection.soft, RecconTheme.colors.recollection.onSoft
            )
            state.dailyCollectionRecords.forEach { CollectionRecordItem(it) }
        }
        if (state.dailyWorkRecords.isNotEmpty()) {
            SectionTotals(
                stringResource(R.string.calendar_legend_labor), R.drawable.ic_hoe, RecconTheme.colors.labor.onSoft,
                stringResource(R.string.reports_day_labor_total, formatNumber(state.totalWorkDays)),
                compactMoney(state.totalWorkMoney),
                RecconTheme.colors.labor.soft, RecconTheme.colors.labor.onSoft
            )
            state.dailyWorkRecords.forEach { WorkRecordItem(it) }
        }
    }
}

/** Legacy day header: the big day number, then weekday and month. */
@Composable
private fun DayHeader(date: String, soft: Color, figure: Color) {
    Row(
        Modifier.fillMaxWidth().background(soft, RoundedCornerShape(20.dp)).padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(parseDay(date).dayOfMonth.toString(), fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = 44.sp, color = figure)
        Column {
            Text(weekdayName(date), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = figure)
            Text(monthYear(date), fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun CalendarCard(
    state: AnalyticsUiState,
    onDateSelected: (String) -> Unit,
    onMonthSelected: (Int) -> Unit,
    onYearSelected: (Int) -> Unit,
    onShiftWeek: (Int) -> Unit,
    accent: Color
) {
    // Compact mode keeps only the week of the chosen day; it survives rotation.
    var compact by rememberSaveable { mutableStateOf(false) }
    val today = remember { LocalDate.now().toIso() }
    Column(Modifier.padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val months = monthNames()
            Picker(months.getOrElse(state.currentMonth - 1) { "" }, months, onSelect = { onMonthSelected(it + 1) })
            Text(stringResource(R.string.calendar_of_year), fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val thisYear = Year.now().value
            val years = (thisYear - 5..thisYear + 1).toList()
            Picker(state.currentYear.toString(), years.map { it.toString() }, onSelect = { onYearSelected(years[it]) })
        }
        Spacer(Modifier.size(8.dp))
        val line = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
        Column(
            Modifier.fillMaxWidth().smoothSize()
                .clip(RoundedCornerShape(14.dp))
                .border(1.dp, line, RoundedCornerShape(14.dp))
        ) {
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                stringArrayResource(R.array.analytics_weekday_initials).forEachIndexed { i, d ->
                    Text(
                        d, modifier = Modifier.weight(1f), textAlign = TextAlign.Center,
                        fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 12.sp,
                        color = if (i == 6) RecconRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            val rows: List<List<MarkedDay?>> = if (compact && state.weekDays.isNotEmpty()) {
                listOf(state.weekDays)
            } else {
                (List<MarkedDay?>(state.leadingBlanks) { null } + state.calendarDays).chunked(7)
            }
            rows.forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    val cells = week + List<MarkedDay?>(7 - week.size) { null }
                    cells.forEachIndexed { col, day ->
                        DayCell(
                            day, day?.date == state.selectedDate, day?.date == today, onDateSelected, accent, line,
                            drawEnd = col < 6, modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Legend(R.drawable.ic_coffee_cherry, RecconTheme.colors.recollection.accent, stringResource(R.string.calendar_legend_collection))
            Legend(R.drawable.ic_hoe, RecconTheme.colors.labor.onSoft, stringResource(R.string.calendar_legend_labor))
        }
        Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (compact) {
                IconButton(onClick = { onShiftWeek(-1) }, Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_chevron_back), stringResource(R.string.calendar_previous_week))
                }
            }
            TextButton(onClick = { compact = !compact }, Modifier.heightIn(min = 48.dp)) {
                Text(
                    stringResource(if (compact) R.string.calendar_show_month else R.string.calendar_show_week),
                    fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 14.sp
                )
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.rotate(if (compact) 0f else 180f))
            }
            if (compact) {
                IconButton(onClick = { onShiftWeek(1) }, Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_chevron_forward), stringResource(R.string.calendar_next_week))
                }
            }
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
private fun DayCell(
    day: MarkedDay?, selected: Boolean, today: Boolean, onSelect: (String) -> Unit,
    accent: Color, line: Color, drawEnd: Boolean, modifier: Modifier
) {
    // Hairlines (bottom + end of every cell) turn the grid into a paper calendar; the card border closes it.
    val cell = modifier.aspectRatio(1f).drawBehind {
        val w = size.width
        val h = size.height
        drawLine(line, Offset(0f, h), Offset(w, h), 1f)
        if (drawEnd) drawLine(line, Offset(w, 0f), Offset(w, h), 1f)
    }
    if (day == null) {
        Spacer(cell)
        return
    }
    val description = when {
        day.hasCollection && day.hasWork -> stringResource(R.string.calendar_day_both, day.day)
        day.hasCollection -> stringResource(R.string.calendar_day_collection, day.day)
        day.hasWork -> stringResource(R.string.calendar_day_labor, day.day)
        else -> day.day.toString()
    }
    Column(
        cell.padding(3.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent else Color.Transparent)
            .then(if (today && !selected) Modifier.border(1.5.dp, accent, RoundedCornerShape(10.dp)) else Modifier)
            .clickable { onSelect(day.date) }
            .semantics(mergeDescendants = true) { contentDescription = description },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            day.day.toString(), fontFamily = Outfit, fontWeight = if (today) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 15.sp,
            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
        )
        Row(Modifier.padding(top = 2.dp).height(13.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            if (day.hasCollection) {
                Icon(painterResource(R.drawable.ic_coffee_cherry), null, Modifier.size(13.dp), tint = if (selected) Color.White else RecconTheme.colors.recollection.accent)
            }
            if (day.hasWork) {
                Icon(painterResource(R.drawable.ic_hoe), null, Modifier.size(13.dp), tint = if (selected) Color.White else RecconTheme.colors.labor.onSoft)
            }
        }
    }
}

@Composable
private fun Legend(icon: Int, tint: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(painterResource(icon), contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, fontFamily = Outfit, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun SectionTotals(title: String, icon: Int, iconTint: Color, total: String, money: String, soft: Color, figure: Color) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(painterResource(icon), contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            Text(title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 17.sp)
        }
        Column(Modifier.fillMaxWidth().padding(top = 8.dp).background(soft, RoundedCornerShape(16.dp)).padding(14.dp)) {
            Text(total, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = figure)
            Text(
                stringResource(R.string.reports_day_paid_total, money),
                fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun RecordRow(name: String, details: List<String>, total: String, dot: Color) {
    Row(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(16.dp)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(Modifier.size(10.dp).background(dot, CircleShape))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            details.forEach {
                Text(it, fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Text(total, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    }
}

@Composable
fun CollectionRecordItem(record: DailyCollection) = RecordRow(
    record.collectorName ?: stringResource(R.string.analytics_not_available),
    listOfNotNull(
        record.time?.let(::timeLabel),
        stringResource(R.string.reports_row_kg_price, formatNumber(record.kg), compactMoney(record.price)),
        stringResource(if (record.withFeeding) R.string.report_feeding_yes else R.string.report_feeding_no)
    ),
    compactMoney(record.total),
    RecconRed
)

@Composable
fun WorkRecordItem(record: DailyLabor) = RecordRow(
    record.collectorName ?: stringResource(R.string.analytics_not_available),
    listOfNotNull(
        record.time?.let(::timeLabel),
        record.activity ?: stringResource(R.string.analytics_default_activity),
        pluralStringResource(R.plurals.reports_row_jornales, record.days.toInt(), record.days.toInt(), compactMoney(record.price))
    ),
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
                dailyCollectionRecords = listOf(DailyCollection("Rosa Muñoz", 72.0, 50400.0, 700.0, true, java.time.LocalTime.of(7, 45))),
                dailyWorkRecords = listOf(DailyLabor("Jairo Gómez", "Desyerbe", 150000.0, 3.0, 50000.0, null)),
                totalKg = 72.0, totalCollectionMoney = 50400.0, totalWorkDays = 3.0, totalWorkMoney = 150000.0
            ),
            onCreateReport = {}, onDateSelected = {}, onMonthSelected = {}, onYearSelected = {}
        )
    }
}
