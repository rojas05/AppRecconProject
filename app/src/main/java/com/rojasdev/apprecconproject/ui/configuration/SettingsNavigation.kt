package com.rojasdev.apprecconproject.ui.configuration

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.PriceHistory
import com.rojasdev.apprecconproject.ui.Prices
import com.rojasdev.apprecconproject.ui.Settings

/** Configuración (V10, entry "configuracion"), Precios (V16), Precios anteriores (V17); V18 is a sheet over V10/V16. */
fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable<Settings> {
        ConfigurationScreen(
            onBack = { navController.popBackStack() },
            onOpenPrices = { navController.navigate(Prices) }
        )
    }
    composable<Prices> {
        PricesScreen(
            onBack = { navController.popBackStack() },
            onOpenHistory = { navController.navigate(PriceHistory) }
        )
    }
    composable<PriceHistory> {
        PriceHistoryScreen(onBack = { navController.popBackStack() })
    }
}
