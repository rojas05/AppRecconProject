package com.rojasdev.apprecconproject.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.IntOffset
import com.rojasdev.apprecconproject.ui.common.rememberResumedCheck
import androidx.lifecycle.compose.dropUnlessResumed
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.motionSpec
import androidx.compose.runtime.LaunchedEffect
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.rojasdev.apprecconproject.ui.configuration.settingsGraph
import com.rojasdev.apprecconproject.ui.help.helpGraph
import com.rojasdev.apprecconproject.ui.labor.laborGraph
import com.rojasdev.apprecconproject.ui.main.MainScreen
import com.rojasdev.apprecconproject.ui.receipt.receiptGraph
import com.rojasdev.apprecconproject.ui.recollection.recollectionGraph
import com.rojasdev.apprecconproject.ui.reports.InformesScreen
import com.rojasdev.apprecconproject.ui.reports.reportViewerGraph
import com.rojasdev.apprecconproject.ui.welcome.WelcomeScreen

/**
 * @param openRoute route asked by a notification (the report reminder opens Informes on Crear informe).
 * @param adsReady true once the AdMob consent allows requesting ads.
 */
@Composable
fun AppNavigation(startDestination: Destination, openRoute: Destination?, adsReady: Boolean) {
    val navController = rememberNavController()

    LaunchedEffect(openRoute) {
        if (openRoute != null && startDestination == Home) navController.navigate(openRoute)
    }

    // Parallax slide with an overlapping crossfade: the new screen glides in a quarter of the width while the old one
    // drifts an eighth the other way, both decelerating, so there is never a blank frame between them.
    // Pop mirrors it, which is what the predictive back gesture drags on Android 14+.
    val reduced = LocalReducedMotion.current
    val fade = motionSpec<Float>(reduced, Motion.MediumLong, Motion.Standard)
    val slide = motionSpec<IntOffset>(reduced, Motion.MediumLong, Motion.EmphasizedDecelerate)

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { slideInHorizontally(slide) { it / 4 } + fadeIn(fade) },
        exitTransition = { slideOutHorizontally(slide) { -it / 8 } + fadeOut(fade) },
        popEnterTransition = { slideInHorizontally(slide) { -it / 8 } + fadeIn(fade) },
        popExitTransition = { slideOutHorizontally(slide) { it / 4 } + fadeOut(fade) }
    ) {
        composable<Welcome>(
            exitTransition = { fadeOut(fade) }
        ) {
            WelcomeScreen(onStart = dropUnlessResumed {
                // Same as the legacy first run: register the two kilo prices before using the modules.
                navController.navigate(PriceSetup)
            })
        }
        // Fade through from Welcome: the new root fades in (with a slight scale) after the old one is gone.
        composable<Home>(
            enterTransition = { fadeIn(fade) + scaleIn(motionSpec(reduced, Motion.MediumLong), initialScale = 0.94f) }
        ) {
            val isResumed = rememberResumedCheck()
            MainScreen(onNavigate = { if (isResumed()) navController.navigate(it) }, adsReady = adsReady)
        }
        recollectionGraph(navController)
        laborGraph(navController)
        receiptGraph(navController)
        reportViewerGraph(navController)
        composable<Reports> { entry ->
            val isResumed = rememberResumedCheck()
            InformesScreen(
                initialTab = entry.toRoute<Reports>().tab,
                onOpenReport = { path -> if (isResumed()) navController.navigate(ReportViewer(path)) },
                onBack = dropUnlessResumed { navController.popBackStack() }
            )
        }
        settingsGraph(navController)
        helpGraph(navController, adsReady)
    }
}
