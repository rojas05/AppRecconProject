package com.rojasdev.apprecconproject.ui.recollection

import androidx.lifecycle.compose.dropUnlessResumed
import com.rojasdev.apprecconproject.ui.common.rememberResumedCheck
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.CollectorDetail
import com.rojasdev.apprecconproject.ui.Prices
import com.rojasdev.apprecconproject.ui.Recollection
import com.rojasdev.apprecconproject.ui.Reports
import com.rojasdev.apprecconproject.ui.ReportsTab
import com.rojasdev.apprecconproject.ui.receipt.openCollectionReceipt

/** Every Recolección route (V2, V3, V4, V11, V13–V15). Entry route: "recoleccion". */
fun NavGraphBuilder.recollectionGraph(navController: NavHostController) {
    composable<Recollection> {
        val isResumed = rememberResumedCheck()
        RecollectionScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            onOpenCollector = { if (isResumed()) navController.navigate(CollectorDetail(it)) },
            onGoReports = dropUnlessResumed { navController.navigate(Reports(ReportsTab.Create)) },
            onGoPrices = { if (isResumed()) navController.navigate(Prices) },
            onOpenReceipt = { id, week -> if (isResumed()) navController.openCollectionReceipt(id, week) },
            onPaid = { id, week -> if (isResumed()) navController.openCollectionReceipt(id, week, justPaid = true) }
        )
    }
    composable<CollectorDetail> {
        CollectorDetailScreen(onBack = dropUnlessResumed { navController.popBackStack() })
    }
}
