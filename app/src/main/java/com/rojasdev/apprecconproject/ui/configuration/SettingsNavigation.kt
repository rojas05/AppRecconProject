package com.rojasdev.apprecconproject.ui.configuration

import androidx.lifecycle.compose.dropUnlessResumed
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
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpenPrices = dropUnlessResumed { navController.navigate(Prices) }
        )
    }
    composable<Prices> {
        PricesScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpenHistory = dropUnlessResumed { navController.navigate(PriceHistory) }
        )
    }
    composable<PriceHistory> {
        PriceHistoryScreen(onBack = dropUnlessResumed { navController.popBackStack() })
    }
}
