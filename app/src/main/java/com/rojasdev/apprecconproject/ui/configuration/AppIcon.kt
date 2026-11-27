package com.rojasdev.apprecconproject.ui.configuration

import androidx.annotation.StringRes
import androidx.compose.ui.res.stringResource
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.Ink
import com.rojasdev.apprecconproject.ui.theme.LocalReducedMotion
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.motionSpec
import com.rojasdev.apprecconproject.ui.theme.RecconRed
import com.rojasdev.apprecconproject.ui.theme.RecconYellow

/**
 * The three launcher icons; each one is an activity-alias in AndroidManifest.xml. Red (the default, S36) lives on
 * ".MainActivity", the published app's launcher component, so updating never removes a home-screen shortcut.
 */
enum class AppIcon(val alias: String, @StringRes val label: Int, val background: Color, @DrawableRes val foreground: Int) {
    YELLOW(".IconYellow", R.string.settings_icon_yellow, RecconYellow, R.drawable.ic_reccon_foreground),
    RED(".MainActivity", R.string.settings_icon_red, RecconRed, R.drawable.ic_reccon_foreground_red),
    INK(".IconInk", R.string.settings_icon_ink, Ink, R.drawable.ic_reccon_foreground_ink);

    private fun component(context: Context) = ComponentName(context.packageName, context.packageName + alias)

    companion object {
        /** The alias the manifest enables by default (red, S36). */
        val DEFAULT = RED

        /**
         * The icon in use given each alias' component state. An alias nobody has touched
         * (COMPONENT_ENABLED_STATE_DEFAULT) follows the manifest, so only [DEFAULT] counts as enabled then.
         */
        fun resolve(stateOf: (AppIcon) -> Int): AppIcon = entries.firstOrNull {
            when (stateOf(it)) {
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> it == DEFAULT
                else -> false
            }
        } ?: DEFAULT

        fun current(context: Context): AppIcon = resolve { context.packageManager.getComponentEnabledSetting(it.component(context)) }

        /** Enables [icon] first and then disables the others, so the app is never left without a launcher entry. */
        fun select(context: Context, icon: AppIcon) {
            val pm = context.packageManager
            pm.setComponentEnabledSetting(icon.component(context), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
            entries.filter { it != icon }.forEach {
                pm.setComponentEnabledSetting(it.component(context), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
            }
        }
    }
}

/** V10 · "Ícono de la app": three previews, the chosen one ringed in green. */
@Composable
fun AppIconPicker(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var selected by remember { mutableStateOf(AppIcon.current(context)) }

    Column(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        Text(stringResource(R.string.settings_icon_title), style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp))
        Text(
            stringResource(R.string.settings_icon_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp, bottom = 10.dp)
        )
        Row(Modifier.selectableGroup(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AppIcon.entries.forEach { icon ->
                val isSelected = icon == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(22.dp))
                        .selectable(selected = isSelected, role = Role.RadioButton) {
                            if (!isSelected) {
                                AppIcon.select(context, icon)
                                selected = icon
                            }
                        }
                        .padding(bottom = 4.dp)
                ) {
                    val reduced = LocalReducedMotion.current
                    val ring by animateColorAsState(if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent, motionSpec(reduced, Motion.ShortMedium, Motion.Standard), label = "ring")
                    val ringWidth by animateDpAsState(if (isSelected) 3.dp else 1.dp, motionSpec(reduced, Motion.ShortMedium, Motion.Standard), label = "ringWidth")
                    Box(
                        Modifier
                            .border(ringWidth, ring, RoundedCornerShape(22.dp))
                            .padding(6.dp)
                    ) {
                        AppIconPreview(icon)
                    }
                    Text(stringResource(icon.label), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

/** The adaptive icon as a squircle: background colour + the 108 dp foreground cropped to its visible 72 dp. */
@Composable
private fun AppIconPreview(icon: AppIcon) {
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(26))
            .background(icon.background),
        contentAlignment = Alignment.Center
    ) {
        Image(painterResource(icon.foreground), contentDescription = null, modifier = Modifier.requiredSize(84.dp))
    }
}
