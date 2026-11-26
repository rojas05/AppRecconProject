package com.rojasdev.apprecconproject.ui.recollection

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.CollectorDetail
import com.rojasdev.apprecconproject.ui.Recollection
import com.rojasdev.apprecconproject.ui.Reports
import com.rojasdev.apprecconproject.ui.receipt.openCollectionReceipt

/** Every Recolección route (V2, V3, V4, V11, V13–V15). Entry route: "recoleccion". */
fun NavGraphBuilder.recollectionGraph(navController: NavHostController) {
    composable<Recollection> {
        RecollectionScreen(
            onBack = { navController.popBackStack() },
            onOpenCollector = { navController.navigate(CollectorDetail(it)) },
            onGoReports = { navController.navigate(Reports) },
            onOpenReceipt = { id, week -> navController.openCollectionReceipt(id, week) }
        )
    }
    composable<CollectorDetail> {
        CollectorDetailScreen(onBack = { navController.popBackStack() })
    }
}
