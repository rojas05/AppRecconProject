package com.rojasdev.apprecconproject.ui.recollection

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.domain.model.CollectorAvatar
import com.rojasdev.apprecconproject.ui.theme.RecconTheme

/** Two large cards: "Recolector" / "Recolectora". Selected = thicker accent border + check, not colour alone. */
@Composable
internal fun AvatarChoice(selected: CollectorAvatar?, onSelect: (CollectorAvatar) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        AvatarCard(CollectorAvatar.MALE, R.drawable.ill_avatar_collector_m, R.string.avatar_male, selected == CollectorAvatar.MALE, onSelect, Modifier.weight(1f))
        AvatarCard(CollectorAvatar.FEMALE, R.drawable.ill_avatar_collector_f, R.string.avatar_female, selected == CollectorAvatar.FEMALE, onSelect, Modifier.weight(1f))
    }
}

@Composable
private fun AvatarCard(
    avatar: CollectorAvatar,
    drawable: Int,
    label: Int,
    isSelected: Boolean,
    onSelect: (CollectorAvatar) -> Unit,
    modifier: Modifier
) {
    val accent = RecconTheme.colors.recollection.accent
    Surface(
        modifier = modifier.heightIn(min = 48.dp).selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(avatar) }),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isSelected) 3.dp else 1.dp, if (isSelected) accent else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Box {
            Column(Modifier.fillMaxWidth().padding(vertical = 14.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(drawable), contentDescription = null, modifier = Modifier.size(72.dp).clip(CircleShape))
                Text(stringResource(label), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (isSelected) {
                Icon(Icons.Default.CheckCircle, contentDescription = stringResource(R.string.avatar_selected_cd), tint = accent, modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(24.dp))
            }
        }
    }
}

/** Small dialog to choose or change the avatar of an existing collector. */
@Composable
internal fun AvatarDialog(current: CollectorAvatar?, onChoose: (CollectorAvatar) -> Unit, onDismiss: () -> Unit) {
    val colors = RecconTheme.colors.recollection
    RecconDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.avatar_question),
        accent = colors.accent,
        onAccent = colors.onAccent,
        confirmLabel = null,
        onConfirm = {},
        dismissLabel = stringResource(R.string.common_cancel),
        content = { AvatarChoice(selected = current, onSelect = { onChoose(it); onDismiss() }) }
    )
}
