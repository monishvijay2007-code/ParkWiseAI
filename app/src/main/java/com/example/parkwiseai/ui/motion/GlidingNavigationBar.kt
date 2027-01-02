package com.example.parkwiseai.ui.motion

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.ParkWiseFloatingNavigationBar
import com.example.parkwiseai.ui.components.ParkWiseNavItem
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

data class GlidingNavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val isProminentCenter: Boolean = false
)

private data class MeasuredChipBounds(
    val leftPx: Float,
    val widthPx: Float
) {
    val rightPx: Float get() = leftPx + widthPx
}

private val NavLimeIndicator = Color(0xFFC1FF57)
private val NavSelectedInk = Color(0xFF0B1120)

/**
 * Compatibility delegate preserving the [GlidingNavigationBar] API while rendering the upgraded
 * symmetrical [ParkWiseFloatingNavigationBar] capsule with compact icon-only gliding pill.
 */
@Composable
fun GlidingNavigationBar(
    tabs: List<GlidingNavTab>,
    selectedIndex: Int,
    onSelect: (GlidingNavTab) -> Unit,
    modifier: Modifier = Modifier,
    @Suppress("UNUSED_PARAMETER") indicatorAccent: Color = NavLimeIndicator,
    onReselect: (GlidingNavTab) -> Unit = {}
) {
    val mapped = remember(tabs) {
        tabs.map { tab ->
            ParkWiseNavItem(
                id = tab.id,
                label = tab.label,
                icon = tab.icon,
                subtleLimeAccent = tab.isProminentCenter
            )
        }
    }
    ParkWiseFloatingNavigationBar(
        items = mapped,
        selectedIndex = selectedIndex,
        onSelect = { item ->
            tabs.firstOrNull { it.id == item.id }?.let(onSelect)
        },
        onReselect = { item ->
            tabs.firstOrNull { it.id == item.id }?.let(onReselect)
        },
        modifier = modifier
    )
}

data class GlidingChipItem(
    val id: String,
    val label: String,
    val icon: ImageVector? = null,
    val accentColor: Color? = null
)

/**
 * Reusable Liquid Gliding Segmented Tab / Category Filter Strip.
 * Measures actual chip widths & positions with `onGloballyPositioned` and animates
 * separate leading/trailing edges for a smooth liquid pill across tabs.
 * Guarantees single-line text (`maxLines = 1`, `softWrap = false`) and 48dp touch targets.
 */
@Composable
fun GlidingSegmentedTabs(
    items: List<GlidingChipItem>,
    selectedId: String,
    onSelect: (GlidingChipItem) -> Unit,
    modifier: Modifier = Modifier,
    horizontalContentPadding: Dp = 0.dp
) {
    val colors = ParkWiseTheme.colors
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()
    val scrollState = rememberScrollState()

    val itemBounds = remember(items) { mutableStateMapOf<String, MeasuredChipBounds>() }
    val activeBounds = itemBounds[selectedId]
    val activeItem = items.firstOrNull { it.id == selectedId }
    val activeColor = activeItem?.accentColor ?: colors.primaryBlue

    val leftPx = remember { Animatable(0f) }
    val rightPx = remember { Animatable(0f) }
    var initialized by remember { mutableStateOf(false) }

    val animatedAccent by animateColorAsState(
        targetValue = activeColor,
        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
        label = "seg_accent"
    )

    LaunchedEffect(selectedId, activeBounds, reducedMotion) {
        val target = activeBounds ?: return@LaunchedEffect
        val targetL = target.leftPx
        val targetR = target.rightPx
        if (!initialized || reducedMotion) {
            leftPx.snapTo(targetL)
            rightPx.snapTo(targetR)
            initialized = true
        } else {
            val movingRight = targetL >= leftPx.value
            val fast = spring<Float>(dampingRatio = 0.82f, stiffness = 520f)
            val trail = spring<Float>(dampingRatio = 0.82f, stiffness = 380f)
            coroutineScope {
                if (movingRight) {
                    launch { rightPx.animateTo(targetR, fast) }
                    launch { leftPx.animateTo(targetL, trail) }
                } else {
                    launch { leftPx.animateTo(targetL, fast) }
                    launch { rightPx.animateTo(targetR, trail) }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(scrollState)
            .padding(horizontal = horizontalContentPadding)
    ) {
        Box(modifier = Modifier.wrapContentWidth()) {
            // Liquid gliding pill highlight behind the selected chip
            if (activeBounds != null) {
                val pillHeightPx = with(density) { 48.dp.toPx() }
                Canvas(
                    modifier = Modifier.matchParentSize()
                ) {
                    val l = leftPx.value
                    val r = rightPx.value
                    val w = (r - l).coerceAtLeast(0f)
                    if (w > 4f) {
                        val h = pillHeightPx.coerceAtMost(size.height)
                        val y = (size.height - h) / 2f
                        drawRoundRect(
                            color = animatedAccent,
                            topLeft = Offset(l, y),
                            size = Size(w, h),
                            cornerRadius = CornerRadius(h / 2f, h / 2f)
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { item ->
                    val isSelected = item.id == selectedId
                    val itemAccent = item.accentColor ?: colors.primaryBlue
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isSelected && (itemAccent == colors.accentLime || itemAccent == NavLimeIndicator) -> NavSelectedInk
                            isSelected -> Color.White
                            else -> colors.primaryText
                        },
                        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
                        label = "seg_text_${item.id}"
                    )
                    val iconTint by animateColorAsState(
                        targetValue = when {
                            isSelected && (itemAccent == colors.accentLime || itemAccent == NavLimeIndicator) -> NavSelectedInk
                            isSelected -> Color.White
                            else -> itemAccent
                        },
                        animationSpec = ParkWiseMotion.buttonTween(reducedMotion),
                        label = "seg_icon_${item.id}"
                    )

                    Row(
                        modifier = Modifier
                            .wrapContentWidth()
                            .heightIn(min = 48.dp)
                            .onGloballyPositioned { coords ->
                                itemBounds[item.id] = MeasuredChipBounds(
                                    leftPx = coords.positionInParent().x,
                                    widthPx = coords.size.width.toFloat()
                                )
                            }
                            .clip(RoundedCornerShape(50))
                            .background(if (isSelected) Color.Transparent else colors.cardBackground.copy(alpha = 0.94f))
                            .border(
                                width = 1.dp,
                                color = if (isSelected) Color.Transparent else colors.border,
                                shape = RoundedCornerShape(50)
                            )
                            .clickable {
                                MicroHaptics.slotSelect(haptic)
                                onSelect(item)
                            }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (item.icon != null) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = iconTint,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        Text(
                            text = item.label,
                            fontSize = 13.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
