package com.example.parkwiseai.ui.motion

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.ui.components.LocalNavigateHome
import com.example.parkwiseai.ui.components.QuickHomeButton
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Scroll-state helper computing collapsed header threshold without recomposition thrash.
 */
@Composable
fun rememberIsScrolled(scrollState: ScrollState, thresholdPx: Int = 44): Boolean {
    return remember(scrollState, thresholdPx) {
        derivedStateOf { scrollState.value > thresholdPx }
    }.value
}

@Composable
fun rememberIsScrolled(listState: LazyListState, thresholdPx: Int = 44): Boolean {
    return remember(listState, thresholdPx) {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > thresholdPx
        }
    }.value
}

/**
 * Smart scrolling collapsing header (#24):
 * - Smoothly transitions between an expanded 28sp SemiBold screen title with optional subtitle
 *   and a compact sticky 18sp SemiBold top bar with subtle 1dp bottom border on scroll.
 * - Honors reduced motion & animations-off preferences immediately.
 */
@Composable
fun SmartScrollingHeader(
    title: String,
    isCollapsed: Boolean,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBackClick: (() -> Unit)? = null,
    showHomeShortcut: Boolean = true,
    onHomeClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    val colors = ParkWiseTheme.colors
    val animationsOff = rememberAnimationsOff()
    val reducedMotion = rememberReducedMotion()
    val navigateHome = LocalNavigateHome.current
    val resolvedHomeAction = if (showHomeShortcut) (onHomeClick ?: navigateHome) else null

    val verticalPadding by animateDpAsState(
        targetValue = if (isCollapsed) 8.dp else 14.dp,
        animationSpec = if (animationsOff) tween(0) else ParkWiseMotion.cardSelectTween(reducedMotion),
        label = "smart_header_pad"
    )
    val titleSize by animateFloatAsState(
        targetValue = if (isCollapsed) 18f else 28f,
        animationSpec = if (animationsOff) tween(0) else ParkWiseMotion.cardSelectTween(reducedMotion),
        label = "smart_header_title_size"
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .animateContentSize(
                animationSpec = if (animationsOff) tween(0) else tween(ParkWiseMotion.CONTENT_RESIZE_MS)
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = ParkWiseDimens.ScreenHorizontalPadding,
                    vertical = verticalPadding
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBackClick != null) {
                IconButton(
                    onClick = onBackClick,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.primaryText
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = titleSize.sp,
                    lineHeight = (titleSize + 6f).sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                AnimatedVisibility(
                    visible = !isCollapsed && !subtitle.isNullOrBlank(),
                    enter = if (animationsOff) fadeIn(tween(0)) else fadeIn(tween(180)) + expandVertically(tween(180)),
                    exit = if (animationsOff) fadeOut(tween(0)) else fadeOut(tween(140)) + shrinkVertically(tween(140))
                ) {
                    Text(
                        text = subtitle.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }

            if (trailing != null) {
                Spacer(modifier = Modifier.width(8.dp))
                trailing()
            }

            if (resolvedHomeAction != null) {
                Spacer(modifier = Modifier.width(8.dp))
                QuickHomeButton(onClick = resolvedHomeAction)
            }
        }

        if (isCollapsed) {
            HorizontalDivider(
                thickness = 1.dp,
                color = colors.border.copy(alpha = 0.85f)
            )
        }
    }
}
