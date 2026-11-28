package com.rojasdev.apprecconproject.ui.labor

import androidx.lifecycle.compose.dropUnlessResumed
import com.rojasdev.apprecconproject.ui.common.rememberResumedCheck
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.Labor
import com.rojasdev.apprecconproject.ui.Reports
import com.rojasdev.apprecconproject.ui.ReportsTab
import com.rojasdev.apprecconproject.ui.Prices
import com.rojasdev.apprecconproject.ui.receipt.openLaborReceipt

/** Every Jornales route (V5, V6; V6 is a sheet over V5). Entry route: "labor". */
fun NavGraphBuilder.laborGraph(navController: NavHostController) {
    composable<Labor> {
        val isResumed = rememberResumedCheck()
        LaborScreen(
            onBack = dropUnlessResumed { navController.popBackStack() },
            onGoReports = dropUnlessResumed { navController.navigate(Reports(ReportsTab.Create)) },
            onGoPrices = dropUnlessResumed { navController.navigate(Prices) },
            onOpenReceipt = { id, week -> if (isResumed()) navController.openLaborReceipt(id, week) },
            onPaid = { id, week -> if (isResumed()) navController.openLaborReceipt(id, week, justPaid = true) }
        )
    }
}
