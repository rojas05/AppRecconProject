package com.rojasdev.apprecconproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.RecconModuleColors

/** One side tab of [ModuleBottomBar]. */
data class BarTab(val label: String, val icon: Painter)

/**
 * Hides the bottom bar while the list scrolls down and brings it back on scroll up (legacy
 * BottomAppBar hideOnScroll). Attach [connection] with `Modifier.nestedScroll` to the scrolling content.
 */
@Stable
class HideOnScrollState {
    var visible by mutableStateOf(true)
    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            if (available.y < -SCROLL_SLOP) visible = false else if (available.y > SCROLL_SLOP) visible = true
            return Offset.Zero
        }
    }

    private companion object {
        const val SCROLL_SLOP = 4f
    }
}

@Composable
fun rememberHideOnScroll(): HideOnScrollState = remember { HideOnScrollState() }

/**
 * The legacy module bar: two tabs with the add button raised in the middle (BottomAppBar + FAB
 * cradle of activity_recolection.xml). [actionVisible] false leaves the middle empty, for screens
 * whose empty state already shows its own add action. The whole bar slides away when [visible] is false.
 */
@Composable
fun ModuleBottomBar(
    tabs: List<BarTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    colors: RecconModuleColors,
    actionLabel: String,
    actionVisible: Boolean,
    onAction: () -> Unit,
    visible: Boolean = true
) {
    require(tabs.size == 2) { "ModuleBottomBar holds one tab on each side of the action" }
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
        exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
    ) {
        Box(contentAlignment = Alignment.TopCenter) {
            NavigationBar(Modifier.padding(top = ACTION_RAISE), containerColor = MaterialTheme.colorScheme.surface) {
                val itemColors = NavigationBarItemDefaults.colors(
                    selectedIconColor = colors.onSoft,
                    selectedTextColor = colors.onSoft,
                    indicatorColor = colors.soft
                )
                @Composable
                fun tab(index: Int) = NavigationBarItem(
                    selected = selected == index,
                    onClick = { onSelect(index) },
                    icon = { Icon(tabs[index].icon, contentDescription = null) },
                    label = { Text(tabs[index].label) },
                    colors = itemColors
                )
                tab(0)
                Box(Modifier.weight(1f).height(BAR_HEIGHT), contentAlignment = Alignment.BottomCenter) {
                    if (actionVisible) {
                        Text(
                            actionLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = colors.onSoft,
                            modifier = Modifier.padding(bottom = 16.dp).clearAndSetSemantics { }
                        )
                    }
                }
                tab(1)
            }
            if (actionVisible) {
                Surface(
                    onClick = onAction,
                    shape = CircleShape,
                    color = colors.tile,
                    contentColor = colors.onTile,
                    shadowElevation = 6.dp,
                    modifier = Modifier.size(ACTION_SIZE)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(painterResource(R.drawable.ic_plus), contentDescription = actionLabel, modifier = Modifier.size(30.dp))
                    }
                }
            }
        }
    }
}

private val ACTION_SIZE = 62.dp
private val ACTION_RAISE = 22.dp

// NavigationBar content height; the middle slot must not fill the Scaffold slot, which is the whole screen.
private val BAR_HEIGHT = 80.dp
