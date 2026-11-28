package com.rojasdev.apprecconproject.ui.configuration

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.PriceHistory
import com.rojasdev.apprecconproject.ui.Home
import com.rojasdev.apprecconproject.ui.PriceSetup
import com.rojasdev.apprecconproject.ui.Prices
import com.rojasdev.apprecconproject.ui.Settings
import com.rojasdev.apprecconproject.ui.Welcome

/** Ajustes de la app (V10), Precios (V16), Precios anteriores (V17), first-run PriceSetup; V18 is a sheet over V16. */
fun NavGraphBuilder.settingsGraph(navController: NavHostController) {
    composable<Settings> {
        ConfigurationScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpenPrices = dropUnlessResumed { navController.navigate(Prices) },
            // Prices are gone too: back to the first run, with nothing left behind it.
            onDataDeleted = { navController.navigate(Welcome) { popUpTo(navController.graph.id) { inclusive = true } } }
        )
    }
    composable<PriceSetup> {
        PriceSetupScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            // Welcome and the setup leave the back stack: no way back into them.
            onDone = { navController.navigate(Home) { popUpTo<Welcome> { inclusive = true } } }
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
