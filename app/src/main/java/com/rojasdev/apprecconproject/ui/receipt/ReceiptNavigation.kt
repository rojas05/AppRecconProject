package com.rojasdev.apprecconproject.ui.receipt

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument

/** V9 route: "comprobante/{kind}/{id}/{weekStart}" with kind "recoleccion" or "jornal". */
fun NavGraphBuilder.receiptGraph(navController: NavHostController) {
    composable(
        "comprobante/{kind}/{id}/{weekStart}",
        arguments = listOf(
            navArgument("kind") { type = NavType.StringType },
            navArgument("id") { type = NavType.IntType },
            navArgument("weekStart") { type = NavType.StringType }
        )
    ) {
        ReceiptScreen(onBack = { navController.popBackStack() })
    }
}

fun NavHostController.openCollectionReceipt(collectorId: Int, weekStart: String) =
    navigate("comprobante/${ReceiptViewModel.KIND_COLLECTION}/$collectorId/$weekStart")

fun NavHostController.openLaborReceipt(workerId: Int, weekStart: String) =
    navigate("comprobante/${ReceiptViewModel.KIND_LABOR}/$workerId/$weekStart")
