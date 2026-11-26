package com.rojasdev.apprecconproject.ui.recollection

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

/** Every Recolección route (V2, V3, V4, V11, V13–V15). Entry route: "recoleccion". */
fun NavGraphBuilder.recollectionGraph(navController: NavHostController) {
    composable("recoleccion") {
        RecollectionScreen(
            onBack = { navController.popBackStack() },
            onOpenCollector = { navController.navigate("recoleccion/recolector/$it") },
            onGoReports = { navController.navigate("informes") }
        )
    }
    composable(
        "recoleccion/recolector/{id}",
        arguments = listOf(navArgument("id") { type = NavType.IntType })
    ) {
        CollectorDetailScreen(onBack = { navController.popBackStack() })
    }
}
