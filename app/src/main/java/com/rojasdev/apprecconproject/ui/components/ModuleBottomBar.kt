package com.rojasdev.apprecconproject.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.RecconModuleColors
import kotlin.math.atan2
import kotlin.math.sqrt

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
 * The module bar: a floating pill with one tab on each side and the add button seated in a curved
 * cradle in the middle, like the legacy BottomAppBar (fabCradleMargin and fabCradleRoundedCornerRadius).
 * The selected tab sits in a pill that grows in and takes the module colour. [actionVisible] false
 * drops the button and closes the cradle, for screens whose empty state shows its own add action.
 * The whole bar slides away when [visible] is false.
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
        Box(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            val shape = remember(actionVisible) { CradleBarShape(cradle = actionVisible) }
            Surface(
                shape = shape,
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .padding(top = ACTION_ABOVE)
                    .fillMaxWidth()
                    .height(BAR_HEIGHT)
                    // Older Android versions draw no shadow for a notched outline: the hairline keeps the edge visible.
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), shape)
            ) {
                Row(
                    Modifier.selectableGroup().padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PillTab(tabs[0], selected == 0, colors, Modifier.weight(1f)) { onSelect(0) }
                    if (actionVisible) {
                        Box(Modifier.width(CRADLE_WIDTH).height(BAR_HEIGHT), contentAlignment = Alignment.BottomCenter) {
                            Text(
                                actionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = colors.onSoft,
                                maxLines = 1,
                                modifier = Modifier.padding(bottom = 8.dp).clearAndSetSemantics { }
                            )
                        }
                    } else {
                        Spacer(Modifier.width(8.dp))
                    }
                    PillTab(tabs[1], selected == 1, colors, Modifier.weight(1f)) { onSelect(1) }
                }
            }
            AnimatedVisibility(visible = actionVisible, enter = scaleIn() + fadeIn(), exit = scaleOut() + fadeOut()) {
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

/** A side tab: icon and label always visible; when selected, a soft pill grows in behind both. */
@Composable
private fun PillTab(tab: BarTab, selected: Boolean, colors: RecconModuleColors, modifier: Modifier, onClick: () -> Unit) {
    val progress by animateFloatAsState(if (selected) 1f else 0f, tween(PILL_MS), label = "pill")
    val content by animateColorAsState(
        if (selected) colors.onSoft else MaterialTheme.colorScheme.onSurfaceVariant, tween(PILL_MS), label = "pillContent"
    )
    val pill = colors.soft
    Box(modifier, contentAlignment = Alignment.Center) {
        // Icon over label: side by side, "Recolectores" would not fit half of a 360dp phone.
        Column(
            Modifier
                .clip(RoundedCornerShape(PILL_CORNER))
                .selectable(selected = selected, role = Role.Tab, onClick = onClick)
                .drawBehind {
                    // Grows from the centre (60% to full width) while it fades in: simple and calm.
                    val w = size.width * (0.6f + 0.4f * progress)
                    drawRoundRect(
                        color = pill.copy(alpha = pill.alpha * progress),
                        topLeft = Offset((size.width - w) / 2f, 0f),
                        size = Size(w, size.height),
                        cornerRadius = CornerRadius(PILL_CORNER.toPx())
                    )
                }
                .heightIn(min = 52.dp)
                .padding(horizontal = 14.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically)
        ) {
            Icon(tab.icon, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
            Text(
                tab.label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Pill outline with, when [cradle] is on, a round cut at the top centre that seats the add button,
 * its two lips rounded like the legacy fabCradleRoundedCornerRadius.
 */
private class CradleBarShape(private val cradle: Boolean) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val bar = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(BAR_CORNER.toPx()))) }
        if (!cradle) return Outline.Generic(bar)

        val r = (ACTION_SIZE / 2 + CRADLE_MARGIN).toPx()   // cut radius: the button plus its margin
        val cy = (ACTION_SIZE / 2 - ACTION_ABOVE).toPx()    // button centre, just below the top edge
        val f = CRADLE_CORNER.toPx()                        // lip rounding
        val cx = size.width / 2f
        // Each lip is rounded by a circle inside the bar that touches the top edge and the cut.
        val d = sqrt((r + f) * (r + f) - (f - cy) * (f - cy))
        fun deg(dy: Float, dx: Float) = Math.toDegrees(atan2(dy, dx).toDouble()).toFloat()
        val toCutFromLeft = deg(cy - f, d)       // left lip centre → cut centre
        val toCutFromRight = deg(cy - f, -d)     // right lip centre → cut centre
        val cutStart = deg(f - cy, -d)           // cut centre → left lip
        val cutEnd = deg(f - cy, d)              // cut centre → right lip

        // The piece to remove: from the left lip, down around the button, up to the right lip, closed along the top edge.
        val notch = Path().apply {
            moveTo(cx - d, 0f)
            arcTo(Rect(Offset(cx - d, f), f), -90f, toCutFromLeft + 90f, false)
            arcTo(Rect(Offset(cx, cy), r), cutStart, cutEnd - cutStart, false)
            arcTo(Rect(Offset(cx + d, f), f), toCutFromRight, -90f - toCutFromRight, false)
            lineTo(cx + d, -1f)
            lineTo(cx - d, -1f)
            close()
        }
        Outline.Generic(Path.combine(PathOperation.Difference, bar, notch))
    }
}

private const val PILL_MS = 220
private val ACTION_SIZE = 60.dp
/** How far the button rises above the bar's top edge. */
private val ACTION_ABOVE = 24.dp
private val CRADLE_MARGIN = 7.dp
private val CRADLE_CORNER = 10.dp
/** Width of the cut at the top edge, kept free between the tabs. */
private val CRADLE_WIDTH = ACTION_SIZE + CRADLE_MARGIN * 2 + CRADLE_CORNER * 2
private val BAR_HEIGHT = 72.dp
private val BAR_CORNER = 28.dp
private val PILL_CORNER = 20.dp
