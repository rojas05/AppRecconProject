package com.rojasdev.apprecconproject.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.rojasdev.apprecconproject.ui.analytics.AnalyticsScreen
import com.rojasdev.apprecconproject.ui.configuration.settingsGraph
import com.rojasdev.apprecconproject.ui.help.helpGraph
import com.rojasdev.apprecconproject.ui.labor.laborGraph
import com.rojasdev.apprecconproject.ui.main.MainScreen
import com.rojasdev.apprecconproject.ui.receipt.receiptGraph
import com.rojasdev.apprecconproject.ui.recollection.recollectionGraph
import com.rojasdev.apprecconproject.ui.reports.ReportsScreen
import com.rojasdev.apprecconproject.ui.welcome.WelcomeScreen

object Routes {
    const val WELCOME = "bienvenida"
    const val MAIN = "main"
    const val SETTINGS = "configuracion"
    const val REPORTS_CALENDAR = "analytics"
}

/**
 * @param openRoute route asked by a notification (the report reminder opens [Routes.REPORTS_CALENDAR]).
 * @param adsReady true once the AdMob consent allows requesting ads.
 */
@Composable
fun AppNavigation(startDestination: String, openRoute: String?, adsReady: Boolean) {
    val navController = rememberNavController()

    LaunchedEffect(openRoute) {
        if (openRoute != null && startDestination == Routes.MAIN) navController.navigate(openRoute)
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Routes.WELCOME) {
            WelcomeScreen(onStart = {
                // Same as the legacy first run: register the prices before using the modules.
                navController.navigate(Routes.MAIN) { popUpTo(Routes.WELCOME) { inclusive = true } }
                navController.navigate(Routes.SETTINGS)
            })
        }
        composable(Routes.MAIN) {
            MainScreen(onNavigate = { navController.navigate(it) }, adsReady = adsReady)
        }
        recollectionGraph(navController)
        laborGraph(navController)
        receiptGraph(navController)
        composable(Routes.REPORTS_CALENDAR) {
            AnalyticsScreen(
                onBack = { navController.popBackStack() },
                onOpenReports = { navController.navigate("informes") }
            )
        }
        composable("informes") {
            ReportsScreen(onBack = { navController.popBackStack() })
        }
        settingsGraph(navController)
        helpGraph(navController, adsReady)
    }
}
