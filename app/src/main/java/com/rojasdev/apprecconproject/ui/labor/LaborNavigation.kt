package com.rojasdev.apprecconproject.ui.labor

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.receipt.openLaborReceipt

/** Every Jornales route (V5, V6; V6 is a sheet over V5). Entry route: "labor". */
fun NavGraphBuilder.laborGraph(navController: NavHostController) {
    composable("labor") {
        LaborScreen(
            onBack = { navController.popBackStack() },
            onGoReports = { navController.navigate("informes") },
            onGoSettings = { navController.navigate("configuracion") },
            onOpenReceipt = { id, week -> navController.openLaborReceipt(id, week) }
        )
    }
}
