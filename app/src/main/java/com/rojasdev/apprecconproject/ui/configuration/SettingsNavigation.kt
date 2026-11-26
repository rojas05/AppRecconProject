package com.rojasdev.apprecconproject.ui.configuration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.Routes

object SettingsRoutes {
    const val PRICES = "precios"
    const val PRICE_HISTORY = "precios/historial"
}

/** Configuración (V10, entry "configuracion"), Precios (V16), Precios anteriores (V17); V18 is a sheet over V10/V16. */
fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable(Routes.SETTINGS) {
        ConfigurationScreen(
            onBack = { navController.popBackStack() },
            onOpenPrices = { navController.navigate(SettingsRoutes.PRICES) }
        )
    }
    composable(SettingsRoutes.PRICES) {
        PricesScreen(
            onBack = { navController.popBackStack() },
            onOpenHistory = { navController.navigate(SettingsRoutes.PRICE_HISTORY) }
        )
    }
    composable(SettingsRoutes.PRICE_HISTORY) {
        PriceHistoryScreen(onBack = { navController.popBackStack() })
    }
}
