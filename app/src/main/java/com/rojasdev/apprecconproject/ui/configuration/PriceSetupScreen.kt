package com.rojasdev.apprecconproject.ui.configuration

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.parsePrice
import com.rojasdev.apprecconproject.domain.model.priceDigits
import com.rojasdev.apprecconproject.ui.theme.Sora

/**
 * First run (S28), after the welcome screen: the two per-kilo prices are required, in the legacy AlertSettings
 * order (sin alimentación first). One button saves both and opens Inicio.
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

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).imePadding()) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SettingsHeader(stringResource(R.string.setup_title), onBack)
                Text(stringResource(R.string.setup_why), style = MaterialTheme.typography.bodyLarge)
                PriceField(stringResource(R.string.setup_label_without), without) { without = priceDigits(it) }
                PriceField(stringResource(R.string.setup_label_with), with) { with = priceDigits(it) }
                Text(
                    stringResource(R.string.setup_note),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.tertiaryContainer, RoundedCornerShape(14.dp))
                        .padding(12.dp)
                )
            }
            Button(
                onClick = { saving = true; viewModel.save(withoutCost!!, withCost!!) },
                enabled = withoutCost != null && withCost != null && !saving,
                modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp).height(56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary)
            ) { Text(stringResource(R.string.setup_save), fontWeight = FontWeight.Bold, fontSize = 17.sp) }
        }
    }
}

@Composable
private fun PriceField(label: String, value: String, onChange: (String) -> Unit) {
    val invalid = value.isNotEmpty() && parsePrice(value) == null
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        prefix = { Text("$ ") },
        suffix = { Text(stringResource(R.string.common_per_kg_suffix)) },
        isError = invalid,
        supportingText = if (invalid) ({ Text(stringResource(R.string.setup_error)) }) else null,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge.copy(fontFamily = Sora, fontWeight = FontWeight.Bold),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = Modifier.fillMaxWidth()
    )
}
