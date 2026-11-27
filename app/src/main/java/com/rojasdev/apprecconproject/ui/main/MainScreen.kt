package com.rojasdev.apprecconproject.ui.main

import java.time.LocalDate
import com.rojasdev.apprecconproject.ui.Reports
import com.rojasdev.apprecconproject.ui.Destination
import com.rojasdev.apprecconproject.ui.Help
import com.rojasdev.apprecconproject.ui.Labor
import com.rojasdev.apprecconproject.ui.Prices
import com.rojasdev.apprecconproject.ui.Recollection
import com.rojasdev.apprecconproject.ui.Settings
import com.rojasdev.apprecconproject.ui.common.dateLabel
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.AD_UNIT_HOME
import com.rojasdev.apprecconproject.ui.components.AdBanner
import com.rojasdev.apprecconproject.ui.common.formatNumber
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.theme.Ink
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.animateGrowIn
import com.rojasdev.apprecconproject.ui.theme.animatedAmount
import com.rojasdev.apprecconproject.ui.theme.entrance
import com.rojasdev.apprecconproject.ui.theme.pressScale
import com.rojasdev.apprecconproject.ui.theme.Paper
import com.rojasdev.apprecconproject.ui.theme.RecconGreen
import com.rojasdev.apprecconproject.ui.theme.RecconModuleColors
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.RecconYellow
import com.rojasdev.apprecconproject.ui.theme.Sora

/** V1 · Inicio (docs/producto/disenos/V1-Inicio.html, dark: V12). */
@Composable
fun MainScreen(
    onNavigate: (Destination) -> Unit,
    adsReady: Boolean,
    viewModel: MainViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    MainContent(onNavigate = onNavigate, uiState = uiState, adsReady = adsReady)
}

@Composable
fun MainContent(onNavigate: (Destination) -> Unit, uiState: MainUiState, adsReady: Boolean = false) {
    val datePattern = stringResource(R.string.common_date_pattern)
    // The entrance plays the first time Inicio is shown, not when coming back to it or on rotation.
    var entered by rememberSaveable { mutableStateOf(false) }
    val play = remember { !entered }
    LaunchedEffect(Unit) { entered = true }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (adsReady) {
                AdBanner(AD_UNIT_HOME, Modifier.navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 10.dp))
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HomeTopBar(onHelp = { onNavigate(Help) }, onSettings = { onNavigate(Settings) })
            Column {
                Text(remember(uiState.day) { dateLabel(uiState.day, datePattern) }, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(stringResource(uiState.greeting), style = MaterialTheme.typography.headlineSmall)
            }
            Box(Modifier.entrance(Motion.staggerDelay(0), enabled = play)) { TodayHeroCard(uiState) }
            Box(Modifier.entrance(Motion.staggerDelay(1), enabled = play)) { PriceCard(uiState, onUpdate = { onNavigate(Prices) }) }
            Text(stringResource(R.string.home_modules), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), modifier = Modifier.padding(top = 4.dp))
            Box(Modifier.entrance(Motion.staggerDelay(2), enabled = play)) { RecollectionTile(uiState, onClick = { onNavigate(Recollection) }) }
            Row(Modifier.entrance(Motion.staggerDelay(3), enabled = play), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SmallModuleTile(
                    title = stringResource(R.string.home_labor_title),
                    figure = "${uiState.laborToday}",
                    caption = stringResource(R.string.home_labor_caption, formatNumber(uiState.laborTodayMoney)),
                    icon = R.drawable.ic_clock,
                    colors = RecconTheme.colors.labor,
                    onClick = { onNavigate(Labor) },
                    modifier = Modifier.weight(1f)
                )
                SmallModuleTile(
                    title = stringResource(R.string.home_reports_title),
                    figure = stringResource(R.string.common_kg_value, formatNumber(uiState.kgThisWeek)),
                    caption = stringResource(R.string.home_reports_caption),
                    icon = R.drawable.ic_calendar,
                    colors = RecconTheme.colors.accounting,
                    onClick = { onNavigate(Reports()) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun HomeTopBar(onHelp: () -> Unit, onSettings: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Image(painterResource(R.drawable.reccon_logo_mark), contentDescription = null, modifier = Modifier.size(32.dp, 35.dp))
        Text(stringResource(R.string.app_name), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 27.sp, color = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.weight(1f))
        IconButton(onClick = onHelp) {
            Icon(painterResource(R.drawable.ic_headset), contentDescription = stringResource(R.string.home_help_cd))
        }
        IconButton(onClick = onSettings, modifier = Modifier.offset(x = 12.dp)) {
            Icon(Icons.Outlined.Settings, contentDescription = stringResource(R.string.home_settings_cd))
        }
    }
}

/** Contour-line texture of the identity, tinted for the ground it sits on. */
@Composable
private fun ContourTexture(tint: Color, modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(R.drawable.texture_contours),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        colorFilter = ColorFilter.tint(tint),
        modifier = modifier
    )
}

private val heroLeaf = PathParser()
    .parsePathString("M 13.3 76.7 C 45.2 92.4 94.8 53.9 106.7 11.3 C 65.3 11.8 11.2 43.9 13.3 76.7 Z").toPath()
private val heroLeafVein = PathParser().parsePathString("M 13.3 76.7 Q 62.1 47.1 106.7 11.3").toPath()

@Composable
private fun TodayHeroCard(uiState: MainUiState) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Ink)
    ) {
        ContourTexture(Paper, Modifier.matchParentSize())
        Canvas(Modifier.align(Alignment.TopEnd).offset(x = 18.dp, y = (-26).dp).size(120.dp, 88.dp)) {
            val k = size.width / 120f
            scale(k, k, pivot = Offset.Zero) {
                drawPath(heroLeaf, RecconGreen)
                drawPath(heroLeaf, Paper, style = Stroke(width = 2f))
                drawPath(heroLeafVein, Paper.copy(alpha = 0.6f), style = Stroke(width = 2f))
            }
        }
        val kgSuffix = stringResource(R.string.common_kg_suffix)
        Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 16.dp)) {
            Text(stringResource(R.string.home_collected_today), style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp), color = Paper)
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    buildAnnotatedString {
                        append(formatNumber(animatedAmount(uiState.kgToday)))
                        withStyle(SpanStyle(fontSize = 22.sp)) { append(kgSuffix) }
                    },
                    style = MaterialTheme.typography.displayLarge,
                    color = RecconYellow,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    WeekBars(uiState.kgLast7Days)
                    Text(stringResource(R.string.home_last_7_days), fontSize = 11.sp, color = Paper.copy(alpha = 0.8f))
                }
            }
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeroChip(stringResource(R.string.home_collectors_count, uiState.activeCollectors))
                HeroChip(stringResource(R.string.home_pending_payment, formatNumber(uiState.pendingPayment)))
            }
        }
    }
}

/** Seven mini bars, today highlighted in yellow. */
@Composable
private fun WeekBars(kg: List<Double>) {
    val max = kg.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val grown = kg.mapIndexed { i, value -> key(i) { animateGrowIn((value / max).toFloat()) } }
    Canvas(Modifier.size(100.dp, 40.dp)) {
        val barWidth = 9.dp.toPx()
        val step = 15.dp.toPx()
        kg.forEachIndexed { i, _ ->
            val h = grown[i] * size.height
            drawRoundRect(
                color = if (i == kg.lastIndex) RecconYellow else Paper.copy(alpha = 0.35f),
                topLeft = Offset(i * step, size.height - h),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(3.dp.toPx())
            )
        }
    }
}

@Composable
private fun HeroChip(text: String) {
    Box(
        modifier = Modifier
            .heightIn(min = 30.dp)
            .background(Paper.copy(alpha = 0.14f), RoundedCornerShape(15.dp))
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 13.sp, color = Paper)
    }
}

@Composable
private fun PriceCard(uiState: MainUiState, onUpdate: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(bottom = 10.dp)) {
            Icon(painterResource(R.drawable.ic_tag_price), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.home_price_per_kilo), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp), modifier = Modifier.weight(1f))
            if (!uiState.pricesMissing) Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onUpdate)
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 4.dp)
            ) {
                Icon(painterResource(R.drawable.ic_pencil), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(stringResource(R.string.home_update), style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), color = MaterialTheme.colorScheme.primary)
            }
        }
        if (uiState.pricesMissing) {
            Text(stringResource(R.string.home_prices_missing), style = MaterialTheme.typography.titleMedium.copy(fontFamily = Sora, fontSize = 20.sp), color = MaterialTheme.colorScheme.error)
            Text(stringResource(R.string.home_prices_missing_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
            Button(
                onClick = onUpdate,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) { Text(stringResource(R.string.home_prices_configure), fontWeight = FontWeight.Bold) }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PricePerKilo(stringResource(R.string.common_with_feeding), uiState.priceYesAliment, Modifier.weight(1f))
                Box(Modifier.width(1.dp).height(48.dp).background(MaterialTheme.colorScheme.outlineVariant))
                PricePerKilo(stringResource(R.string.common_without_feeding), uiState.priceNoAliment, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun PricePerKilo(label: String, price: Int, modifier: Modifier) {
    val money = stringResource(R.string.common_money, formatNumber(price.toDouble()))
    val perKg = stringResource(R.string.common_per_kg_suffix)
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 22.sp)) {
                    append(money)
                }
                withStyle(SpanStyle(fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)) { append(perKg) }
            },
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun ModuleIcon(@DrawableRes icon: Int, colors: RecconModuleColors, box: Dp, iconSize: Dp) {
    Box(
        modifier = Modifier.size(box).background(colors.accent, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(iconSize))
    }
}

@Composable
private fun ModuleCard(colors: RecconModuleColors, onClick: () -> Unit, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.soft)
            .clickable(interactionSource = interaction, indication = LocalIndication.current, role = Role.Button, onClick = onClick)
    ) {
        ContourTexture(MaterialTheme.colorScheme.onBackground.copy(alpha = 0.25f), Modifier.matchParentSize())
        Box(Modifier.padding(16.dp)) { content() }
    }
}

@Composable
private fun RecollectionTile(uiState: MainUiState, onClick: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    ModuleCard(colors, onClick, Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ModuleIcon(R.drawable.ic_coffee_cherry, colors, box = 52.dp, iconSize = 26.dp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.home_recollection_title), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
                Text(
                    stringResource(R.string.home_recollection_caption, uiState.activeCollectors, formatNumber(uiState.kgToday)),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            CollectorAvatars(uiState.collectorInitials, uiState.activeCollectors, colors)
            Icon(
                painterResource(R.drawable.ic_chevron_forward),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** Up to three overlapping initials and the "+N" of the rest. */
@Composable
private fun CollectorAvatars(initials: List<String>, total: Int, colors: RecconModuleColors) {
    if (initials.isEmpty()) return
    val palette = remember { listOf(RecconRed to Paper, RecconYellow to Ink, RecconGreen to Color.White) }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy((-10).dp)) {
        initials.forEachIndexed { i, letter ->
            val (bg, fg) = palette[i % palette.size]
            Box(
                modifier = Modifier
                    .border(2.dp, colors.soft, CircleShape)
                    .padding(2.dp)
                    .size(30.dp)
                    .background(bg, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(letter, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = fg)
            }
        }
        val rest = total - initials.size
        if (rest > 0) {
            Text(
                "+$rest",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = colors.onSoft,
                modifier = Modifier.padding(start = 16.dp)
            )
        }
    }
}

@Composable
private fun SmallModuleTile(
    title: String,
    figure: String,
    caption: String,
    @DrawableRes icon: Int,
    colors: RecconModuleColors,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ModuleCard(colors, onClick, modifier) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                ModuleIcon(icon, colors, box = 44.dp, iconSize = 22.dp)
                Icon(
                    painterResource(R.drawable.ic_chevron_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(figure, fontFamily = Sora, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, color = colors.onSoft, modifier = Modifier.padding(top = 2.dp))
                Text(caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private val previewState = MainUiState(
    isLoading = false,
    day = LocalDate.of(2026, 11, 24),
    greeting = R.string.common_greeting_morning,
    kgLast7Days = listOf(1050.0, 1150.0, 1000.0, 1250.0, 0.0, 1056.0, 1248.0),
    kgThisWeek = 7053.0,
    activeCollectors = 12,
    collectorInitials = listOf("R", "J", "L"),
    pendingPayment = 873600.0,
    priceYesAliment = 700,
    priceNoAliment = 900,
    laborToday = 8,
    laborTodayMoney = 405000.0
)

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MainScreenPreview() {
    RecconTheme(darkTheme = false) { MainContent(onNavigate = {}, uiState = previewState) }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun MainScreenDarkPreview() {
    RecconTheme(darkTheme = true) { MainContent(onNavigate = {}, uiState = previewState) }
}
