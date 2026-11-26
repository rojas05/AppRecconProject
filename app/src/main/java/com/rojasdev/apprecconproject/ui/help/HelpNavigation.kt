package com.rojasdev.apprecconproject.ui.help

import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable

const val HELP_ROUTE = "ayuda"

/** Ayuda y soporte: WhatsApp support, how-to guide, "Apoye a Reccon" interstitial. */
fun NavGraphBuilder.helpGraph(navController: NavHostController, adsReady: Boolean) {
    composable(HELP_ROUTE) {
        HelpScreen(onBack = { navController.popBackStack() }, adsReady = adsReady)
    }
}
