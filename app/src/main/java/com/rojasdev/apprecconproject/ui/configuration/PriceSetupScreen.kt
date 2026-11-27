package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.PriceKind
import com.rojasdev.apprecconproject.domain.model.parsePrice
import com.rojasdev.apprecconproject.domain.model.priceDigits
import com.rojasdev.apprecconproject.ui.theme.Fredoka
import com.rojasdev.apprecconproject.ui.theme.Ink
import com.rojasdev.apprecconproject.ui.theme.Paper
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.Sora

/**
 * First run (S28, S34), after the welcome screen: the two per-kilo prices are required, in the legacy AlertSettings
 * order (sin alimentación first). A brand band on top, one card per price with its art and colour, and one
 * button that saves both and opens Inicio.
 */
@Composable
fun PriceSetupScreen(onBack: () -> Unit, onDone: () -> Unit, viewModel: PriceSetupViewModel = hiltViewModel()) {
    var without by rememberSaveable { mutableStateOf("") }
    var with by rememberSaveable { mutableStateOf("") }
    var saving by rememberSaveable { mutableStateOf(false) }
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val withoutCost = parsePrice(without)
    val withCost = parsePrice(with)

    LaunchedEffect(saved) { if (saved) onDone() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            BrandBand(onBack)
            Column(Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PriceCard(PriceKind.WITHOUT_FEEDING, stringResource(R.string.setup_label_without), without) { without = priceDigits(it) }
                PriceCard(PriceKind.WITH_FEEDING, stringResource(R.string.setup_label_with), with) { with = priceDigits(it) }
                ImportantNote()
            }
        }
        Button(
            onClick = { saving = true; viewModel.save(withoutCost!!, withCost!!) },
            enabled = withoutCost != null && withCost != null && !saving,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
        ) { Text(stringResource(R.string.setup_save), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
    }
    }
}

/** Red (Ink in dark) band with the contour lines of the welcome screen, the logo and the title. */
@Composable
private fun BrandBand(onBack: () -> Unit) {
    val ground = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) Ink else RecconRed
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(bottomStart = 32.dp, bottomEnd = 32.dp)).background(ground)) {
        Image(
            painterResource(R.drawable.texture_contours_tall),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = ColorFilter.tint(Paper),
            modifier = Modifier.matchParentSize()
        )
        Column(Modifier.statusBarsPadding().padding(start = 4.dp, end = 20.dp, bottom = 22.dp)) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.common_back_cd), tint = Paper)
            }
            Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.reccon_logo_ground), contentDescription = null, modifier = Modifier.size(52.dp, 57.dp))
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.setup_title), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 32.sp, color = Paper)
            }
            Text(
                stringResource(R.string.setup_why),
                style = MaterialTheme.typography.bodyLarge,
                color = Paper.copy(alpha = 0.9f),
                modifier = Modifier.padding(start = 16.dp, top = 12.dp)
            )
        }
    }
}

@Composable
private fun PriceCard(kind: PriceKind, label: String, value: String, onChange: (String) -> Unit) {
    val style = priceStyle(kind)
    val invalid = value.isNotEmpty() && parsePrice(value) == null
    val filled = parsePrice(value) != null
    Column(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .border(BorderStroke(if (filled) 2.dp else 1.dp, if (filled) style.accent else MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(24.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PriceTile(style, size = 64.dp)
            Spacer(Modifier.width(14.dp))
            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp), modifier = Modifier.weight(1f))
        }
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            prefix = { Text("$ ", fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 24.sp, color = style.text) },
            suffix = { Text(stringResource(R.string.common_per_kg_suffix), fontFamily = Sora, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant) },
            placeholder = { Text("0", fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 28.sp, color = MaterialTheme.colorScheme.outline) },
            isError = invalid,
            supportingText = if (invalid) ({ Text(stringResource(R.string.setup_error)) }) else null,
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = style.accent, focusedContainerColor = style.soft.copy(alpha = 0.5f)),
            textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 28.sp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** "¡Importante!" as a soft yellow callout. */
@Composable
private fun ImportantNote() {
    val colors = RecconTheme.colors.labor
    Row(
        Modifier.fillMaxWidth().background(colors.soft, RoundedCornerShape(18.dp)).padding(14.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(painterResource(R.drawable.ic_alert), contentDescription = null, tint = colors.onSoft, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(stringResource(R.string.setup_note_title), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = colors.onSoft)
            Text(stringResource(R.string.setup_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}
