package com.rojasdev.apprecconproject.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ── "Cafetal vueltiao" brand palette (docs/producto/03-identidad-y-disenos.md) ──
val RecconRed = Color(0xFFA60E18)       // Logo, Recolección
val RecconYellow = Color(0xFFFACC15)    // App icon, Jornales, hero figures
val RecconGreen = Color(0xFF065C19)     // Primary buttons, Informes, logo leaves
val Paper = Color(0xFFF7F3EC)           // Light background, text on dark grounds
val Ink = Color(0xFF0F1C12)             // Dark grounds (hero card, dark theme)
val TextStrong = Color(0xFF0F172A)
val TextMuted = Color(0xFF475569)
val Hairline = Color(0xFFE8E2D6)
val DashedBorder = Color(0xFFCFC7B8)

// Dark theme counterparts (V11 / V12)
val InkCard = Color(0xFF18261C)
val InkHairline = Color(0xFF26352B)
val PaperMuted = Color(0xFFCBD5C0)
val RedOnDark = Color(0xFFFF8980)
val YellowOnDark = Color(0xFFF5D75E)
/** Deep ochre: Jornales icon tiles on light grounds (yellow icon, ≥3:1 against the tile and the card). */
val LaborDeep = Color(0xFF4E3D00)
val GreenOnDark = Color(0xFF8AD986)

// Older names still used by screens that are not redesigned yet (tasks T4–T7).
val ThunderbirdLegacy = RecconRed
val HippieGreenLegacy = RecconGreen
val OrangeLegacy = Color(0xFF735C00)
val CinnabarLegacy = Color(0xFFE63933)
val TomThumbLegacy = RecconGreen
val RedAccent = RecconRed
val OrangeAccent = OrangeLegacy
val GreenAccent = RecconGreen

val LightColorScheme = lightColorScheme(
    primary = RecconGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE3F2E1),
    onPrimaryContainer = RecconGreen,
    secondary = RecconRed,
    onSecondary = Paper,
    secondaryContainer = Color(0xFFFBE9E7),
    onSecondaryContainer = RecconRed,
    tertiary = RecconYellow,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFFFFF4C7),
    onTertiaryContainer = Color(0xFF735C00),
    background = Paper,
    onBackground = TextStrong,
    surface = Color.White,
    onSurface = TextStrong,
    surfaceVariant = Color(0xFFEDE8DF),
    onSurfaceVariant = TextMuted,
    outline = DashedBorder,
    outlineVariant = Hairline
)

val DarkColorScheme = darkColorScheme(
    primary = GreenOnDark,
    onPrimary = Ink,
    primaryContainer = Color(0xFF17301D),
    onPrimaryContainer = GreenOnDark,
    secondary = RedOnDark,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF3A1A1C),
    onSecondaryContainer = RedOnDark,
    tertiary = YellowOnDark,
    onTertiary = Ink,
    tertiaryContainer = Color(0xFF3A3110),
    onTertiaryContainer = YellowOnDark,
    background = Ink,
    onBackground = Paper,
    surface = InkCard,
    onSurface = Paper,
    surfaceVariant = InkHairline,
    onSurfaceVariant = PaperMuted,
    outline = Color(0xFF4A5A4E),
    outlineVariant = InkHairline
)

// ── One colour per module ─────────────────────────────────
data class RecconModuleColors(
    val accent: Color,   // icon tile background
    val onAccent: Color, // icon on the tile
    val soft: Color,     // card background
    val onSoft: Color,   // emphasized figures on the card
    /** Icon tile on light cards and bands; differs from [accent] only where the accent is too light (yellow). */
    val tile: Color = accent,
    val onTile: Color = onAccent
)

data class RecconColors(
    val recollection: RecconModuleColors,
    val labor: RecconModuleColors,
    val accounting: RecconModuleColors
)

val LightRecconColors = RecconColors(
    recollection = RecconModuleColors(RecconRed, Paper, Color(0xFFFBE9E7), RecconRed),
    labor = RecconModuleColors(RecconYellow, Ink, Color(0xFFFFF4C7), Color(0xFF735C00), tile = LaborDeep, onTile = RecconYellow),
    accounting = RecconModuleColors(RecconGreen, Color.White, Color(0xFFE3F2E1), RecconGreen)
)

val DarkRecconColors = RecconColors(
    recollection = RecconModuleColors(RecconRed, Paper, Color(0xFF3A1A1C), RedOnDark),
    labor = RecconModuleColors(RecconYellow, Ink, Color(0xFF3A3110), YellowOnDark),
    accounting = RecconModuleColors(RecconGreen, Color.White, Color(0xFF17301D), GreenOnDark)
)

val LocalRecconColors = staticCompositionLocalOf { LightRecconColors }
