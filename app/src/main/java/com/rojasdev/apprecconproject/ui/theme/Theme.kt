package com.rojasdev.apprecconproject.ui.theme

import android.content.res.Configuration
import android.view.ContextThemeWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources

object RecconTheme {
    val colors: RecconColors
        @Composable
        @ReadOnlyComposable
        get() = LocalRecconColors.current
}

@Composable
fun RecconTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val recconColors = if (darkTheme) DarkRecconColors else LightRecconColors

    NightResources(darkTheme) {
        CompositionLocalProvider(
            LocalRecconColors provides recconColors,
            LocalReducedMotion provides rememberReducedMotion()
        ) {
            MaterialTheme(
                colorScheme = colorScheme,
                typography = RecconTypography,
                shapes = RecconShapes,
                content = content
            )
        }
    }
}

/**
 * Android picks `-night` resources (illustrations, logo) from the system mode, not from the theme chosen in Ajustes.
 * When they differ, the content gets a context whose configuration carries the chosen mode, so a light app on a dark
 * phone shows the light drawables. It wraps the activity, so code that looks for it still finds it.
 */
@Composable
private fun NightResources(dark: Boolean, content: @Composable () -> Unit) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val night = if (dark) Configuration.UI_MODE_NIGHT_YES else Configuration.UI_MODE_NIGHT_NO
    if (configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == night) {
        content()
        return
    }
    val themed = remember(context, configuration, night) {
        val override = Configuration(configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        }
        ContextThemeWrapper(context, context.theme).apply { applyOverrideConfiguration(override) }
    }
    CompositionLocalProvider(
        LocalContext provides themed,
        LocalConfiguration provides themed.resources.configuration,
        LocalResources provides themed.resources,
        content = content
    )
}
