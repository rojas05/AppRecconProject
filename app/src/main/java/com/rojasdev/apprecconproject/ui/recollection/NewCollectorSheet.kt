package com.rojasdev.apprecconproject.ui.recollection

import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import androidx.compose.ui.res.painterResource

/**
 * V14: add several collectors in a row. Each save shows "Trabajador X guardado" (legacy snackbar text)
 * and clears the field; the last button reads "Finalizar" once something was added.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NewCollectorSheet(onAdd: (String, CollectorAvatar) -> Unit, onDismiss: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    var name by remember { mutableStateOf("") }
    var avatar by remember { mutableStateOf<CollectorAvatar?>(null) }
    val added = remember { mutableStateListOf<String>() }
    val save = {
        val clean = name.trim()
        val chosen = avatar
        if (clean.isNotEmpty() && chosen != null) {
            onAdd(clean, chosen)
            added += clean
            name = ""
            avatar = null
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    ) {
        Column(
            modifier = Modifier.imePadding().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(40.dp).background(colors.accent, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) { Icon(painterResource(R.drawable.ic_collector), contentDescription = null, tint = colors.onAccent) }
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.new_collector_title), style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp))
                    Text(stringResource(R.string.new_collector_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(48.dp)) {
                    Icon(painterResource(R.drawable.ic_cross), contentDescription = stringResource(R.string.common_close))
                }
            }
            added.lastOrNull()?.let { last ->
                Surface(shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            stringResource(R.string.new_collector_saved, last),
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.collector_detail_worker_name)) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    focusedLabelColor = colors.onSoft,
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Text(stringResource(R.string.avatar_question), style = MaterialTheme.typography.titleSmall)
            AvatarChoice(selected = avatar, onSelect = { avatar = it })
            if (added.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.new_collector_added_now), style = MaterialTheme.typography.bodySmall, modifier = Modifier.align(Alignment.CenterVertically))
                    added.forEach { InitialChip(it) }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = save,
                    enabled = name.isNotBlank() && avatar != null,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent, contentColor = colors.onAccent),
                    modifier = Modifier.weight(1f).height(52.dp)
                ) { Text(stringResource(R.string.common_save), fontWeight = FontWeight.Bold) }
                if (added.isNotEmpty()) {
                    Button(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.weight(1f).height(52.dp)
                    ) { Text(stringResource(R.string.new_collector_finish), fontWeight = FontWeight.Bold) }
                }
            }
        }
    }
}

@Composable
private fun InitialChip(name: String) {
    val colors = RecconTheme.colors.recollection
    Surface(shape = RoundedCornerShape(16.dp), color = colors.soft) {
        Row(
            Modifier.height(32.dp).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            InitialAvatar(name, size = 20.dp, filled = true)
            Text(name, style = MaterialTheme.typography.titleSmall.copy(fontSize = 14.sp), color = colors.onSoft)
        }
    }
}
