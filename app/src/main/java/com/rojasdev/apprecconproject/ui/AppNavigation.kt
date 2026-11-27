package com.rojasdev.apprecconproject.ui

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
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

    // Shared axis X (Material motion): 30 dp slide + fade. Pop mirrors it, which is what the
    // predictive back gesture drags on Android 14+.
    val reduced = LocalReducedMotion.current
    val shift = with(LocalDensity.current) { 30.dp.roundToPx() }
    val fadeOut = motionSpec<Float>(reduced, Motion.FadeOut, Motion.EmphasizedAccelerate)
    val fadeIn = motionSpec<Float>(reduced, Motion.FadeIn, Motion.EmphasizedDecelerate, Motion.FadeOut)
    val slideIn = motionSpec<IntOffset>(reduced, Motion.Medium, Motion.EmphasizedDecelerate)
    val slideOut = motionSpec<IntOffset>(reduced, Motion.Medium, Motion.EmphasizedAccelerate)

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = { slideInHorizontally(slideIn) { shift } + fadeIn(fadeIn) },
        exitTransition = { slideOutHorizontally(slideOut) { -shift } + fadeOut(fadeOut) },
        popEnterTransition = { slideInHorizontally(slideIn) { -shift } + fadeIn(fadeIn) },
        popExitTransition = { slideOutHorizontally(slideOut) { shift } + fadeOut(fadeOut) }
    ) {
        composable<Welcome>(
            exitTransition = { fadeOut(fadeOut) }
        ) {
            WelcomeScreen(onStart = dropUnlessResumed {
                // Same as the legacy first run: register the two kilo prices before using the modules.
                navController.navigate(PriceSetup)
            })
        }
        // Fade through from Welcome: the new root fades in (with a slight scale) after the old one is gone.
        composable<Home>(
            enterTransition = { fadeIn(fadeIn) + scaleIn(motionSpec(reduced, Motion.Medium), initialScale = 0.92f) }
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
