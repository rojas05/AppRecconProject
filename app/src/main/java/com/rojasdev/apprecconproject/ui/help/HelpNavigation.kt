package com.rojasdev.apprecconproject.ui.help

import androidx.lifecycle.compose.dropUnlessResumed
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.rojasdev.apprecconproject.ui.Help

/** Ayuda y soporte: WhatsApp support, how-to guide, "Apoye a Reccon" interstitial. */
fun NavGraphBuilder.helpGraph(navController: NavHostController, adsReady: Boolean) {
    composable<Help> {
        HelpScreen(onBack = dropUnlessResumed { navController.popBackStack() }, adsReady = adsReady)
    }
}
