package com.rojasdev.apprecconproject.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R

/** Titles and figures. */
val Sora = FontFamily(
    Font(R.font.sora_regular, FontWeight.Normal),
    Font(R.font.sora_semibold, FontWeight.SemiBold),
    Font(R.font.sora_bold, FontWeight.Bold),
    Font(R.font.sora_extrabold, FontWeight.ExtraBold)
)

/** Body text. */
val Outfit = FontFamily(
    Font(R.font.outfit_regular, FontWeight.Normal),
    Font(R.font.outfit_medium, FontWeight.Medium),
    Font(R.font.outfit_semibold, FontWeight.SemiBold),
    Font(R.font.outfit_bold, FontWeight.Bold)
)

/** "Reccon" wordmark only. */
val Fredoka = FontFamily(Font(R.font.fredoka_bold, FontWeight.Bold))

private fun sora(size: Int, line: Int, weight: FontWeight = FontWeight.Bold) =
    TextStyle(fontFamily = Sora, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private fun outfit(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = Outfit, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

val RecconTypography = Typography(
    displayLarge = sora(46, 50, FontWeight.ExtraBold),
    displayMedium = sora(40, 46, FontWeight.ExtraBold),
    displaySmall = sora(34, 40, FontWeight.ExtraBold),
    headlineLarge = sora(30, 36),
    headlineMedium = sora(26, 32),
    headlineSmall = sora(24, 30),
    titleLarge = sora(20, 26),
    titleMedium = sora(17, 24),
    titleSmall = sora(15, 20, FontWeight.SemiBold),
    bodyLarge = outfit(16, 24),
    bodyMedium = outfit(14, 20),
    bodySmall = outfit(13, 18),
    labelLarge = outfit(15, 20, FontWeight.SemiBold),
    labelMedium = outfit(13, 16, FontWeight.Medium),
    labelSmall = outfit(11, 14, FontWeight.Medium)
)
