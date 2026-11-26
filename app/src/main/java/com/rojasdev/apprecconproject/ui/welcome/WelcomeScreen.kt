package com.rojasdev.apprecconproject.ui.welcome

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.theme.Ink
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.entrance
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.Paper
import com.rojasdev.apprecconproject.ui.theme.PaperMuted
import com.rojasdev.apprecconproject.ui.theme.RecconGreen
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.RecconYellow

/** Splash v5 · "Bienvenida, hojas sobre las curvas": shown on the first run, before registering prices. */
@Composable
fun WelcomeScreen(onStart: () -> Unit, dark: Boolean = isSystemInDarkTheme()) {
    val ground = if (dark) Ink else RecconRed
    val soft = if (dark) RecconYellow else Color(0xFFFFDAD6)
    val caption = if (dark) PaperMuted else Color(0xFFFFDAD6)

    Box(Modifier.fillMaxSize().background(ground)) {
        Image(
            painter = painterResource(R.drawable.texture_contours_tall),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(Paper),
            modifier = Modifier.fillMaxSize()
        )
        // Leaves drift in from the edges, then logo, wordmark, tagline, button and caption follow.
        CoffeeLeaves(Modifier.fillMaxSize().entrance(scaleFrom = 1.12f, offsetY = 0.dp, durationMs = Motion.Long))
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Image(
                painterResource(R.drawable.reccon_logo_ground),
                contentDescription = stringResource(R.string.welcome_logo_cd),
                modifier = Modifier.size(110.dp, 120.dp).entrance(Motion.staggerDelay(1), scaleFrom = 0.9f, offsetY = 0.dp, durationMs = Motion.MediumLong)
            )
            Text(
                stringResource(R.string.app_name),
                fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 58.sp, lineHeight = 58.sp, color = Paper,
                modifier = Modifier.entrance(Motion.staggerDelay(2))
            )
            Text(
                stringResource(R.string.welcome_tagline),
                fontFamily = Outfit,
                fontWeight = FontWeight.SemiBold,
                fontSize = 12.sp,
                letterSpacing = 0.2.em,
                color = soft,
                modifier = Modifier.entrance(Motion.staggerDelay(3))
            )
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(start = 24.dp, end = 24.dp, bottom = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Button(
                onClick = onStart,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RecconYellow, contentColor = Ink),
                modifier = Modifier.fillMaxWidth().height(54.dp).entrance(Motion.staggerDelay(4))
            ) {
                Text(stringResource(R.string.welcome_start), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 19.sp)
            }
            Text(
                stringResource(R.string.welcome_footer),
                fontSize = 13.sp,
                color = caption,
                textAlign = TextAlign.Center,
                modifier = Modifier.entrance(Motion.staggerDelay(5))
            )
        }
    }
}

/** Four coffee leaves over the contour lines, in the 300 × 650 coordinates of the board. */
private val leaves = listOf(
    "M -132.9 -46.0 C -144.2 48.6 -4.2 136.3 112.9 126.0 C 75.3 22.8 -52.6 -82.2 -132.9 -46.0 Z" to "M -132.9 -46.0 Q -15.8 48.3 112.9 126.0",
    "M 412.6 55.0 C 342.4 11.5 222.2 89.3 187.4 185.0 C 282.3 193.3 411.6 131.2 412.6 55.0 Z" to "M 412.6 55.0 Q 295.6 112.4 187.4 185.0",
    "M -102.6 742.8 C -8.2 780.6 120.9 660.6 142.6 537.2 C 25.8 547.4 -117.6 650.2 -102.6 742.8 Z" to "M -102.6 742.8 Q 26.9 648.2 142.6 537.2",
    "M 347.5 699.6 C 386.0 637.5 317.2 531.2 232.5 500.4 C 225.2 584.3 280.1 698.7 347.5 699.6 Z" to "M 347.5 699.6 Q 296.7 596.1 232.5 500.4"
).map { (leaf, vein) -> PathParser().parsePathString(leaf).toPath() to PathParser().parsePathString(vein).toPath() }

private val Vein = Color(0xFF0F7A2A)

@Composable
private fun CoffeeLeaves(modifier: Modifier) {
    Canvas(modifier) {
        // Same framing as the board's "object-fit: cover" over a 300 × 650 phone.
        val k = maxOf(size.width / 300f, size.height / 650f)
        translate((size.width - 300f * k) / 2, (size.height - 650f * k) / 2) {
            scale(k, k, pivot = Offset.Zero) {
                leaves.forEach { (leaf, vein) ->
                    drawPath(leaf, RecconGreen)
                    drawPath(vein, Vein, style = Stroke(width = 3f))
                }
            }
        }
    }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun WelcomeLightPreview() {
    RecconTheme(darkTheme = false) { WelcomeScreen(onStart = {}, dark = false) }
}

@Preview(widthDp = 360, heightDp = 780)
@Composable
private fun WelcomeDarkPreview() {
    RecconTheme(darkTheme = true) { WelcomeScreen(onStart = {}, dark = true) }
}
