package com.rojasdev.apprecconproject.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.Outfit

/** What a notice tells the farmer: it worked, something is missing or failed, or just information. */
enum class NoticeKind { Success, Error, Info }

private class NoticeVisuals(
    override val message: String,
    val kind: NoticeKind,
    override val actionLabel: String?,
    override val duration: SnackbarDuration
) : SnackbarVisuals {
    override val withDismissAction = false
}

/** Shows a Reccon notice. Long by default (a notice with an action never auto-hides before it is read). */
suspend fun SnackbarHostState.showNotice(
    message: String,
    kind: NoticeKind = NoticeKind.Success,
    actionLabel: String? = null,
    // Long (about 10 s in Material 3) even with an action: there is no close button, so it must leave on its own;
    // the action stays reachable elsewhere (e.g. the generated report in the list).
    duration: SnackbarDuration = SnackbarDuration.Long
): SnackbarResult = showSnackbar(NoticeVisuals(message, kind, actionLabel, duration))

private val failureMessages = setOf(
    R.string.recollection_price_missing,
    R.string.receipt_error,
    R.string.reports_error,
    R.string.reports_save_error,
    R.string.settings_backup_failed,
    R.string.settings_restore_invalid,
    R.string.settings_restore_damaged,
    R.string.settings_restore_newer,
    R.string.settings_restore_failed,
    R.string.settings_delete_blocked,
    R.string.settings_delete_failed
)

private val infoMessages = setOf(R.string.recollection_deleted, R.string.labor_worker_deleted, R.string.settings_delete_stopped)

/** Decides the notice kind of a ViewModel message so ViewModels stay free of UI concerns. */
fun noticeKindFor(@StringRes message: Int): NoticeKind = when (message) {
    in failureMessages -> NoticeKind.Error
    in infoMessages -> NoticeKind.Info
    else -> NoticeKind.Success
}

/**
 * Material 3 [Snackbar] host in the Reccon style: success in the module colour with a check, errors in the
 * alert tone with a warning icon, info in the inverse surface. Icon + text, never colour alone.
 */
@Composable
fun RecconSnackbarHost(
    hostState: SnackbarHostState,
    accent: Color,
    onAccent: Color,
    modifier: Modifier = Modifier
) {
    SnackbarHost(hostState, modifier) { data ->
        val kind = (data.visuals as? NoticeVisuals)?.kind ?: NoticeKind.Info
        val scheme = MaterialTheme.colorScheme
        val (container, content, icon) = when (kind) {
            NoticeKind.Success -> Triple(accent, onAccent, R.drawable.ic_check_circle)
            NoticeKind.Error -> Triple(scheme.errorContainer, scheme.onErrorContainer, R.drawable.ic_alert)
            NoticeKind.Info -> Triple(scheme.inverseSurface, scheme.inverseOnSurface, R.drawable.ic_info)
        }
        // Swipe either way to hide the notice; a fresh state per notice so the next one starts centred.
        key(data) {
            val swipe = rememberSwipeToDismissBoxState()
            LaunchedEffect(swipe.currentValue) {
                if (swipe.currentValue != SwipeToDismissBoxValue.Settled) data.dismiss()
            }
            SwipeToDismissBox(state = swipe, backgroundContent = {}) {
                Snackbar(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(16.dp),
                    containerColor = container,
                    contentColor = content,
                    actionContentColor = content,
                    action = data.visuals.actionLabel?.let { label ->
                        {
                            TextButton(
                                onClick = data::performAction,
                                colors = ButtonDefaults.textButtonColors(contentColor = content)
                            ) {
                                Text(label, fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
                        Text(
                            data.visuals.message,
                            modifier = Modifier.padding(start = 12.dp),
                            fontFamily = Outfit,
                            fontSize = 15.sp,
                            lineHeight = 21.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
