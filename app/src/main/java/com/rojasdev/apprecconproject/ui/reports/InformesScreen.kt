package com.rojasdev.apprecconproject.ui.reports

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.ui.theme.Outfit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.ReportsTab
import com.rojasdev.apprecconproject.ui.analytics.AnalyticsScreen
import com.rojasdev.apprecconproject.ui.components.FadeThroughContent
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/**
 * Informes, as the legacy ActivityInformes: one screen, one top bar, and two tabs at the bottom,
 * "Calendario" (registros por día) and "Crear informe" (PDF/Excel). Each tab keeps its own ViewModel.
 */
@Composable
fun InformesScreen(initialTab: ReportsTab, onBack: () -> Unit, onOpenReport: (String) -> Unit) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val module = RecconTheme.colors.accounting
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { RecconTopBar(title = stringResource(R.string.reports_title), accent = module.accent, onBack = onBack, icon = painterResource(R.drawable.ic_calendar)) },
        bottomBar = {
            val divider = MaterialTheme.colorScheme.outlineVariant
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                modifier = Modifier.height(80.dp).drawBehind { drawLine(divider, Offset(0f, 0f), Offset(size.width, 0f), 2f) }
            ) {
                listOf(
                    Triple(ReportsTab.Calendar, R.string.reports_tab_calendar, R.drawable.ic_calendar),
                    Triple(ReportsTab.Create, R.string.reports_tab_create, R.drawable.ic_pdf_file)
                ).forEach { (target, label, icon) ->
                    NavigationBarItem(
                        selected = tab == target,
                        onClick = { tab = target },
                        icon = { Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(26.dp)) },
                        alwaysShowLabel = true,
                        label = {
                            Text(
                                stringResource(label), fontFamily = Outfit, fontSize = 13.sp,
                                fontWeight = if (tab == target) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = module.accent,
                            selectedTextColor = module.accent,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            indicatorColor = module.soft
                        )
                    )
                }
            }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            FadeThroughContent(tab) { current ->
                when (current) {
                    ReportsTab.Calendar -> AnalyticsScreen(onCreateReport = { tab = ReportsTab.Create })
                    ReportsTab.Create -> ReportsScreen(onOpenPdf = onOpenReport)
                }
            }
        }
    }
}
