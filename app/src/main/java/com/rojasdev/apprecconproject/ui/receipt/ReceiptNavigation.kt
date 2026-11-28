package com.rojasdev.apprecconproject.ui.receipt

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.ReceiptRoute

/** V9 route: [ReceiptRoute] with kind "recoleccion" or "jornal". */
fun NavGraphBuilder.receiptGraph(navController: NavHostController) {
    composable<ReceiptRoute> {
        ReceiptScreen(onBack = dropUnlessResumed { navController.popBackStack() })
    }
}

/** [justPaid]: opened right after paying, so the receipt greets with the "Pago registrado" notice. */
fun NavHostController.openCollectionReceipt(collectorId: Int, weekStart: String, justPaid: Boolean = false) =
    navigate(ReceiptRoute(ReceiptViewModel.KIND_COLLECTION, collectorId, weekStart, justPaid))

fun NavHostController.openLaborReceipt(workerId: Int, weekStart: String, justPaid: Boolean = false) =
    navigate(ReceiptRoute(ReceiptViewModel.KIND_LABOR, workerId, weekStart, justPaid))
