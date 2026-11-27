package com.rojasdev.apprecconproject.ui.reports

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
        topBar = { RecconTopBar(title = stringResource(R.string.reports_title), accent = module.accent, onBack = onBack) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                listOf(
                    Triple(ReportsTab.Calendar, R.string.reports_tab_calendar, R.drawable.ic_calendar),
                    Triple(ReportsTab.Create, R.string.reports_tab_create, R.drawable.ic_pdf_file)
                ).forEach { (target, label, icon) ->
                    NavigationBarItem(
                        selected = tab == target,
                        onClick = { tab = target },
                        icon = { Icon(painterResource(icon), contentDescription = null) },
                        label = { Text(stringResource(label)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = module.onSoft,
                            selectedTextColor = module.onSoft,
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
