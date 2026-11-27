package com.rojasdev.apprecconproject.ui.reports

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.ReportViewer

/** The in-app PDF viewer; the NavHost defaults provide its transitions. */
fun NavGraphBuilder.reportViewerGraph(navController: NavHostController) {
    composable<ReportViewer> {
        ReportViewerScreen(onBack = dropUnlessResumed { navController.popBackStack() })
    }
}
