package com.example.parkwiseai.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseTheme
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * Navigation item descriptor for [ParkWiseFloatingNavigationBar].
 *
 * @param subtleLimeAccent When true (used for QR Pass), displays a subtle lime icon tint when unselected
 *                         while still using the exact same icon size, alignment, and gliding pill when selected.
 */
data class ParkWiseNavItem(
    val id: String,
    val label: String,
    val icon: ImageVector,
    val subtleLimeAccent: Boolean = false
)

// Exact capsule specification colors
private val CapsuleDarkBg = Color(0xFF111C2E)
private val CapsuleDarkBorder = Color(0xFF2D3B50)
private val CapsuleLightBg = Color(0xFFFFFFFF)
private val CapsuleLightBorder = Color(0xFFDCE3EE)
private val CapsuleIndicatorLime = Color(0xFFC1FF57)
private val CapsuleSelectedIconInk = Color(0xFF0B1120)
private val CapsuleUnselectedDark = Color(0xFF94A3B8)
private val CapsuleUnselectedLight = Color(0xFF64748B)
private val CapsuleSelectedLabelLight = Color(0xFF2E5902)

/**
 * ParkWise AI Premium Floating Capsule Bottom Navigation Bar.
 *
 * Specifications:
 * - Symmetrical horizontal capsule (`36.dp` radius, `72.dp` min height, `16.dp` horizontal margin,
 *   `12.dp` bottom margin above system gesture/3-button navigation via `navigationBarsPadding()`,
 *   `6.dp` internal padding, `8.dp` subtle elevation).
 * - Five equal-width items (`Modifier.weight(1f)`), all `24.dp` icons on the exact same vertical centre
 *   line, all `11.sp` labels on the exact same baseline (`4.dp` icon-to-label gap).
 * - Single continuous gliding horizontal pill (`32.dp` height, `minOf(56.dp, itemWidth - 8.dp)` width,
 *   `16.dp` corner radius, `#C1FF57`) positioned strictly behind the selected ICON only (label stays below).
 * - Leading edge accelerates slightly ahead of trailing edge (max stretch capped at 15%),
 *   settling smoothly with `spring(dampingRatio = 0.82f, stiffness = 450f)`.
 * - Supports both tap selection, re-tap callback (`onReselect`, e.g. Home scroll-to-top),
 *   and horizontal drag preview across the capsule with haptic ticks.
 */
@Composable
fun ParkWiseFloatingNavigationBar(
    items: List<ParkWiseNavItem>,
    selectedIndex: Int,
    onSelect: (ParkWiseNavItem) -> Unit,
    modifier: Modifier = Modifier,
    onReselect: (ParkWiseNavItem) -> Unit = {}
) {
    if (items.isEmpty()) return

    val isDark = ParkWiseTheme.isDark
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val layoutDirection = LocalLayoutDirection.current
    val reducedMotion = rememberReducedMotion()
    val coroutineScope = rememberCoroutineScope()

    val containerBg = if (isDark) CapsuleDarkBg else CapsuleLightBg
    val containerBorder = if (isDark) CapsuleDarkBorder else CapsuleLightBorder
    val unselectedTint = if (isDark) CapsuleUnselectedDark else CapsuleUnselectedLight
    val selectedLabelColor = if (isDark) CapsuleIndicatorLime else CapsuleSelectedLabelLight
    val qrSubtleUnselectedTint = if (isDark) CapsuleIndicatorLime.copy(alpha = 0.82f) else Color(0xFF3F6212)

    val safeSelectedIndex = selectedIndex.coerceIn(0, items.lastIndex)
    val itemCount = items.size

    // Measured pixel width & coordinates of the inner padded container (zero hardcoded screen coordinates)
    var innerWidthPx by remember { mutableFloatStateOf(0f) }
    var innerBoxCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var iconRowTopPx by remember { mutableFloatStateOf(0f) }

    // Drag preview state
    var isDragging by remember { mutableStateOf(false) }
    var dragPreviewIndex by remember { mutableStateOf<Int?>(null) }
    var dragStretchBoost by remember { mutableFloatStateOf(1f) }

    val effectiveIndex = (dragPreviewIndex ?: safeSelectedIndex).coerceIn(0, items.lastIndex)

    val pillHeightPx = with(density) { 32.dp.toPx() }
    val pillCornerPx = with(density) { 16.dp.toPx() }
    val maxPillWidthPx = with(density) { 56.dp.toPx() }
    val minHorizontalClearancePx = with(density) { 8.dp.toPx() }

    val itemWidthPx = if (innerWidthPx > 0f) innerWidthPx / itemCount.toFloat() else 0f
    val indicatorWidthPx = if (itemWidthPx > 0f) {
        minOf(maxPillWidthPx, (itemWidthPx - minHorizontalClearancePx).coerceAtLeast(24f))
    } else 0f

    fun targetLeftForIndex(index: Int): Float {
        if (itemWidthPx <= 0f) return 0f
        val visualIdx = if (layoutDirection == LayoutDirection.Rtl) (itemCount - 1 - index) else index
        return (visualIdx * itemWidthPx) + (itemWidthPx - indicatorWidthPx) / 2f
    }

    // Dual-edge Animatables for ONE continuous gliding pill (leading edge leads, trailing follows)
    val leftEdgePx = remember { Animatable(0f) }
    val rightEdgePx = remember { Animatable(0f) }
    var hasInitialized by remember { mutableStateOf(false) }
    var movingRight by remember { mutableStateOf(true) }

    LaunchedEffect(safeSelectedIndex, innerWidthPx, layoutDirection, isDragging, reducedMotion) {
        if (isDragging || innerWidthPx <= 0f || indicatorWidthPx <= 0f) return@LaunchedEffect

        val targetLeft = targetLeftForIndex(safeSelectedIndex)
        val targetRight = targetLeft + indicatorWidthPx

        if (!hasInitialized || reducedMotion) {
            leftEdgePx.snapTo(targetLeft)
            rightEdgePx.snapTo(targetRight)
            hasInitialized = true
            return@LaunchedEffect
        }

        // Handle rotation / width changes smoothly without wild jumps
        val prevWidth = rightEdgePx.value - leftEdgePx.value
        if (prevWidth <= 1f) {
            leftEdgePx.snapTo(targetLeft)
            rightEdgePx.snapTo(targetRight)
            return@LaunchedEffect
        }

        movingRight = targetLeft >= leftEdgePx.value
        // Spec spring: dampingRatio = 0.82f, stiffness = 450f (leading edge slightly faster than trailing)
        val leadSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 520f)
        val trailSpec = spring<Float>(dampingRatio = 0.82f, stiffness = 395f)

        coroutineScope {
            if (movingRight) {
                launch { rightEdgePx.animateTo(targetRight, leadSpec) }
                launch { leftEdgePx.animateTo(targetLeft, trailSpec) }
            } else {
                launch { leftEdgePx.animateTo(targetLeft, leadSpec) }
                launch { rightEdgePx.animateTo(targetRight, trailSpec) }
            }
        }
    }

    val latestItems by rememberUpdatedState(items)
    val latestSelectedIndex by rememberUpdatedState(safeSelectedIndex)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnReselect by rememberUpdatedState(onReselect)
    val latestLayoutDirection by rememberUpdatedState(layoutDirection)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, bottom = 12.dp, top = 4.dp)
            .testTag("gliding_nav_bar"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 72.dp)
                .shadow(
                    elevation = 8.dp,
                    shape = RoundedCornerShape(36.dp),
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.45f else 0.14f)
                ),
            shape = RoundedCornerShape(36.dp),
            color = containerBg,
            border = BorderStroke(1.dp, containerBorder)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .onGloballyPositioned { coords ->
                        innerBoxCoords = coords
                        innerWidthPx = coords.size.width.toFloat()
                    }
                    // Smooth horizontal drag preview across the capsule without blocking taps
                    .pointerInput(itemCount, reducedMotion) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var dragX = down.position.x
                            val slop = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ ->
                                change.consume()
                                dragX = change.position.x
                            }
                            if (slop != null && innerWidthPx > 0f) {
                                isDragging = true
                                val currentCount = latestItems.size.coerceAtLeast(1)
                                val cellW = innerWidthPx / currentCount.toFloat()
                                val pillW = minOf(maxPillWidthPx, (cellW - minHorizontalClearancePx).coerceAtLeast(24f))

                                fun indexAtX(x: Float): Int {
                                    val visual = (x / cellW).toInt().coerceIn(0, currentCount - 1)
                                    return if (latestLayoutDirection == LayoutDirection.Rtl) {
                                        currentCount - 1 - visual
                                    } else {
                                        visual
                                    }
                                }

                                fun movePillToFinger(x: Float, deltaX: Float) {
                                    val clampedX = x.coerceIn(0f, innerWidthPx)
                                    val idx = indexAtX(clampedX)
                                    if (dragPreviewIndex != idx) {
                                        dragPreviewIndex = idx
                                        MicroHaptics.slotSelect(haptic)
                                    }
                                    if (deltaX != 0f) {
                                        movingRight = deltaX > 0f
                                    }
                                    // Subtle velocity-reactive liquid stretch capped strictly at 15%
                                    dragStretchBoost = (1f + (kotlin.math.abs(deltaX) / 90f).coerceIn(0f, 0.15f))
                                    val stretchedW = pillW * dragStretchBoost
                                    val minL = (cellW - pillW) / 2f
                                    val maxL = (innerWidthPx - minL - stretchedW).coerceAtLeast(minL)
                                    val left = (clampedX - stretchedW / 2f).coerceIn(minL, maxL)
                                    coroutineScope.launch {
                                        leftEdgePx.snapTo(left)
                                        rightEdgePx.snapTo(left + stretchedW)
                                    }
                                }

                                movePillToFinger(dragX, 0f)

                                val finishedNormally = horizontalDrag(slop.id) { change ->
                                    val dx = change.positionChange().x
                                    dragX = (dragX + dx).coerceIn(0f, innerWidthPx)
                                    change.consume()
                                    movePillToFinger(dragX, dx)
                                }

                                val landedIndex = dragPreviewIndex
                                isDragging = false
                                dragPreviewIndex = null
                                dragStretchBoost = 1f

                                if (finishedNormally && landedIndex != null) {
                                    val targetItem = latestItems.getOrNull(landedIndex)
                                    if (targetItem != null && landedIndex != latestSelectedIndex) {
                                        latestOnSelect(targetItem)
                                    } else {
                                        val snapL = targetLeftForIndex(latestSelectedIndex)
                                        coroutineScope.launch {
                                            launch { leftEdgePx.animateTo(snapL, spring(0.82f, 450f)) }
                                            launch { rightEdgePx.animateTo(snapL + pillW, spring(0.82f, 450f)) }
                                        }
                                    }
                                } else {
                                    // Cancelled gesture: smoothly spring back to current active tab
                                    val snapL = targetLeftForIndex(latestSelectedIndex)
                                    coroutineScope.launch {
                                        launch { leftEdgePx.animateTo(snapL, spring(0.82f, 450f)) }
                                        launch { rightEdgePx.animateTo(snapL + pillW, spring(0.82f, 450f)) }
                                    }
                                }
                            }
                        }
                    }
            ) {
                // Single continuous moving lime capsule indicator behind the selected ICON only
                Canvas(
                    modifier = Modifier
                        .matchParentSize()
                        .testTag("gliding_liquid_indicator")
                ) {
                    if (indicatorWidthPx <= 0f) return@Canvas
                    val rawL = leftEdgePx.value
                    val rawR = rightEdgePx.value
                    val rawW = (rawR - rawL).coerceAtLeast(indicatorWidthPx)
                    // Cap maximum liquid stretch strictly to 15% (1.15f) anchored to the leading edge
                    val maxStretchW = indicatorWidthPx * 1.15f
                    val clampedW = rawW.coerceAtMost(maxStretchW)
                    val drawL = if (rawW > maxStretchW) {
                        if (movingRight) rawR - clampedW else rawL
                    } else {
                        rawL
                    }
                    // Subtle liquid vertical squash while stretching horizontally mid-glide
                    val stretchFactor = (clampedW / indicatorWidthPx).coerceIn(1f, 1.15f)
                    val drawH = if (reducedMotion) pillHeightPx else (pillHeightPx / kotlin.math.sqrt(stretchFactor)).coerceIn(pillHeightPx * 0.90f, pillHeightPx)
                    // Align vertically with the measured icon container top (centered within 32dp slot)
                    val baseTopY = if (iconRowTopPx > 0f) {
                        iconRowTopPx
                    } else {
                        ((size.height - pillHeightPx - 18.dp.toPx()) / 2f).coerceAtLeast(2f)
                    }
                    val topY = baseTopY + (pillHeightPx - drawH) / 2f

                    drawRoundRect(
                        color = CapsuleIndicatorLime,
                        topLeft = Offset(drawL, topY),
                        size = Size(clampedW, drawH),
                        cornerRadius = CornerRadius(pillCornerPx, pillCornerPx)
                    )
                }

                // Five equal-width symmetrical navigation items
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items.forEachIndexed { idx, item ->
                        val isSelected = idx == effectiveIndex
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val iconScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 0.92f
                                isSelected -> 1.08f
                                else -> 1.0f
                            },
                            animationSpec = if (reducedMotion) snap() else spring(
                                dampingRatio = 0.65f,
                                stiffness = 480f
                            ),
                            label = "NavIconScale_$idx"
                        )

                        val iconTint by animateColorAsState(
                            targetValue = when {
                                isSelected -> CapsuleSelectedIconInk
                                item.subtleLimeAccent -> qrSubtleUnselectedTint
                                else -> unselectedTint
                            },
                            animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
                            label = "NavIconTint_$idx"
                        )

                        val labelColor by animateColorAsState(
                            targetValue = if (isSelected) selectedLabelColor else unselectedTint,
                            animationSpec = if (reducedMotion) snap() else tween(durationMillis = 180),
                            label = "NavLabelColor_$idx"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                                .testTag("nav_tab_${item.id}")
                                .semantics {
                                    selected = isSelected
                                    contentDescription = item.label
                                }
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    role = Role.Tab
                                ) {
                                    MicroHaptics.slotSelect(haptic)
                                    if (idx == latestSelectedIndex) {
                                        latestOnReselect(item)
                                    } else {
                                        latestOnSelect(item)
                                    }
                                }
                                .padding(vertical = 4.dp, horizontal = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            // Fixed 32dp icon slot ensures every icon shares the exact same vertical centre line
                            // and matches the 32dp gliding pill height behind it.
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp)
                                    .onGloballyPositioned { coords ->
                                        if (idx == 0) {
                                            val parent = innerBoxCoords
                                            if (parent != null && parent.isAttached && coords.isAttached) {
                                                iconRowTopPx = parent.localPositionOf(coords, Offset.Zero).y
                                            }
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier
                                        .size(24.dp)
                                        .graphicsLayer {
                                            scaleX = iconScale
                                            scaleY = iconScale
                                        }
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            // Consistent single-line label aligned on the exact same baseline across all 5 tabs
                            Text(
                                text = item.label,
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = labelColor,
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
}
