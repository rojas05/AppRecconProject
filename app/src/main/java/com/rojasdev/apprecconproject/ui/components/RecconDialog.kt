package com.rojasdev.apprecconproject.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.Sora

/** What the top of a [RecconDialog] shows: a line icon on a soft circle, or one of the board illustrations. */
sealed interface DialogArt {
    data class Line(@DrawableRes val icon: Int) : DialogArt
    data class Illustration(@DrawableRes val image: Int) : DialogArt
}

/**
 * The app's pop-up window in the "Cafetal vueltiao" style: module art on top, Sora title, plain message,
 * then the actions stacked full width (main action filled in the module colour) so they are easy to hit.
 * A null [confirmLabel] leaves only [dismissLabel], for pickers where choosing in [content] is the action.
 * [content] holds extra rows (a list to review before paying, a form) between the message and the actions.
 */
@Composable
fun RecconDialog(
    onDismissRequest: () -> Unit,
    title: String,
    accent: Color,
    confirmLabel: String?,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    art: DialogArt? = null,
    soft: Color = accent.copy(alpha = 0.14f),
    onAccent: Color = Color.White,
    message: String? = null,
    dismissLabel: String? = null,
    onDismiss: () -> Unit = onDismissRequest,
    confirmEnabled: Boolean = true,
    dismissOnOutside: Boolean = true,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    Dialog(onDismissRequest = onDismissRequest, properties = DialogProperties(dismissOnClickOutside = dismissOnOutside)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (art) {
                    is DialogArt.Line -> Box(Modifier.size(64.dp).clip(CircleShape).background(soft), contentAlignment = Alignment.Center) {
                        Icon(painterResource(art.icon), contentDescription = null, tint = accent, modifier = Modifier.size(30.dp))
                    }
                    is DialogArt.Illustration -> Image(painterResource(art.image), contentDescription = null, modifier = Modifier.size(width = 132.dp, height = 118.dp))
                    null -> Unit
                }
                Text(
                    title, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 25.sp,
                    textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurface
                )
                if (message != null) {
                    Text(
                        message, fontFamily = Outfit, fontSize = 15.sp, lineHeight = 21.sp,
                        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (content != null) Column(Modifier.fillMaxWidth(), content = content)
                Column(Modifier.fillMaxWidth().padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (confirmLabel != null) Button(
                        onClick = onConfirm,
                        enabled = confirmEnabled,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = onAccent),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) { Text(confirmLabel, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                    if (dismissLabel != null) {
                        TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                            Text(dismissLabel, fontFamily = Outfit, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
