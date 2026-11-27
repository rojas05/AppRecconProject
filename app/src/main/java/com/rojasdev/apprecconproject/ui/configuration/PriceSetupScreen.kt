package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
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
    var editingWith by rememberSaveable { mutableStateOf(false) }
    var saving by rememberSaveable { mutableStateOf(false) }
    val saved by viewModel.saved.collectAsStateWithLifecycle()
    val withoutCost = parsePrice(without)
    val withCost = parsePrice(with)

    LaunchedEffect(saved) { if (saved) onDone() }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
    Column(Modifier.fillMaxSize().navigationBarsPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            BrandBand(onBack)
            Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PriceCard(PriceKind.WITHOUT_FEEDING, stringResource(R.string.setup_label_without), without, editingWith.not()) { editingWith = false }
                PriceCard(PriceKind.WITH_FEEDING, stringResource(R.string.setup_label_with), with, editingWith) { editingWith = true }
                // Legacy alertSettings explained why this step cannot be skipped; one compact line keeps that.
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painterResource(R.drawable.ic_alert), contentDescription = null, tint = RecconTheme.colors.labor.onSoft, modifier = Modifier.size(18.dp))
                    Text(stringResource(R.string.setup_note_short), style = MaterialTheme.typography.bodyMedium, color = RecconTheme.colors.labor.onSoft)
                }
            }
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val accent = priceStyle(if (editingWith) PriceKind.WITH_FEEDING else PriceKind.WITHOUT_FEEDING).accent
            PriceKeypad(
                if (editingWith) with else without,
                { if (editingWith) with = it else without = it },
                accent
            )
            Button(
                onClick = { saving = true; viewModel.save(withoutCost!!, withCost!!) },
                enabled = withoutCost != null && withCost != null && !saving,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) { Text(stringResource(R.string.setup_save), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        }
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
        Column(Modifier.statusBarsPadding().padding(start = 4.dp, end = 20.dp, bottom = 14.dp)) {
            IconButton(onClick = onBack) {
                Icon(painterResource(R.drawable.ic_chevron_back), contentDescription = stringResource(R.string.common_back_cd), tint = Paper)
            }
            Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Image(painterResource(R.drawable.reccon_logo_ground), contentDescription = null, modifier = Modifier.size(44.dp, 48.dp))
                Spacer(Modifier.width(14.dp))
                Text(stringResource(R.string.setup_title), fontFamily = Fredoka, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, color = Paper)
            }
            Text(
                stringResource(R.string.setup_why),
                style = MaterialTheme.typography.bodyMedium,
                color = Paper.copy(alpha = 0.9f),
                modifier = Modifier.padding(start = 16.dp, top = 6.dp)
            )
        }
    }
}

/** Tappable price read-out: its art, label and the typed value; the selected one is the one the keypad edits. */
@Composable
private fun PriceCard(kind: PriceKind, label: String, value: String, selected: Boolean, onSelect: () -> Unit) {
    val style = priceStyle(kind)
    Row(
        Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(24.dp))
            .border(BorderStroke(if (selected) 2.dp else 1.dp, if (selected) style.accent else MaterialTheme.colorScheme.outlineVariant), RoundedCornerShape(24.dp))
            .clip(RoundedCornerShape(24.dp))
            .clickable(role = Role.Button, onClick = onSelect)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PriceTile(style, size = 56.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
            PriceDisplay(value, style.accent, style.text, perKilo = true, selected = selected)
        }
    }
}
