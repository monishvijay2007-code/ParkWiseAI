package com.example.parkwiseai.ui.motion

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.parkwiseai.ui.theme.ParkWiseDimens
import com.example.parkwiseai.ui.theme.ParkWiseTheme

/**
 * Module 6: Skeleton Handoff System.
 * Dark skeleton colours: Base #182235, Highlight #27354B.
 * Respects reduced motion and stops animating immediately once content loads via Crossfade.
 */
@Composable
fun rememberSkeletonBrush(): Brush {
    val colors = ParkWiseTheme.colors
    val reducedMotion = rememberReducedMotion()
    val base = if (colors.isDark) Color(0xFF182235) else Color(0xFFE2E8F0)
    val highlight = if (colors.isDark) Color(0xFF27354B) else Color(0xFFF1F5F9)

    if (reducedMotion) {
        return Brush.linearGradient(listOf(base, base))
    }

    val transition = rememberInfiniteTransition(label = "pw_skeleton_shimmer")
    val shift by transition.animateFloat(
        initialValue = -320f,
        targetValue = 980f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pw_skeleton_shift"
    )
    return Brush.linearGradient(
        colors = listOf(base, highlight, base),
        start = Offset(shift, 0f),
        end = Offset(shift + 320f, 180f)
    )
}

@Composable
fun SkeletonBlock(
    modifier: Modifier = Modifier,
    brush: Brush = rememberSkeletonBrush(),
    cornerRadius: Dp = 10.dp
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(brush)
    )
}

/**
 * Smoothly crossfades between dimension-matched skeleton placeholders and real loaded content.
 */
@Composable
fun SkeletonHandoff(
    isLoading: Boolean,
    skeleton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    Crossfade(
        targetState = isLoading,
        animationSpec = ParkWiseMotion.screenTween(reducedMotion),
        modifier = modifier,
        label = "skeleton_handoff"
    ) { loading ->
        if (loading) skeleton() else content()
    }
}

@Composable
fun ParkingCardSkeleton(count: Int = 3, modifier: Modifier = Modifier) {
    val colors = ParkWiseTheme.colors
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            Surface(
                shape = ParkWiseDimens.CardShape,
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.65f).height(18.dp), brush)
                            Spacer(Modifier.height(8.dp))
                            SkeletonBlock(Modifier.fillMaxWidth(0.88f).height(13.dp), brush)
                        }
                        Spacer(Modifier.width(12.dp))
                        SkeletonBlock(Modifier.size(36.dp), brush, cornerRadius = 18.dp)
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBlock(Modifier.width(72.dp).height(26.dp), brush, cornerRadius = 50.dp)
                        SkeletonBlock(Modifier.width(96.dp).height(26.dp), brush, cornerRadius = 50.dp)
                        SkeletonBlock(Modifier.width(64.dp).height(26.dp), brush, cornerRadius = 50.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun EvStationCardSkeleton(count: Int = 3, modifier: Modifier = Modifier) {
    val colors = ParkWiseTheme.colors
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            Surface(
                shape = ParkWiseDimens.CardShape,
                color = colors.cardBackground,
                border = BorderStroke(1.dp, colors.border),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkeletonBlock(Modifier.size(44.dp), brush, cornerRadius = 14.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            SkeletonBlock(Modifier.fillMaxWidth(0.62f).height(17.dp), brush)
                            Spacer(Modifier.height(6.dp))
                            SkeletonBlock(Modifier.fillMaxWidth(0.42f).height(13.dp), brush)
                        }
                        SkeletonBlock(Modifier.width(56.dp).height(22.dp), brush, cornerRadius = 50.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkeletonBlock(Modifier.width(78.dp).height(24.dp), brush, cornerRadius = 50.dp)
                        SkeletonBlock(Modifier.width(70.dp).height(24.dp), brush, cornerRadius = 50.dp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkeletonBlock(Modifier.weight(1f).height(40.dp), brush, cornerRadius = 12.dp)
                        SkeletonBlock(Modifier.weight(1f).height(40.dp), brush, cornerRadius = 12.dp)
                    }
                }
            }
        }
    }
}

@Composable
fun FuelStationCardSkeleton(count: Int = 3, modifier: Modifier = Modifier) =
    EvStationCardSkeleton(count = count, modifier = modifier)

@Composable
fun HomeDashboardSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SkeletonBlock(Modifier.fillMaxWidth().height(152.dp), brush, cornerRadius = 20.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(4) {
                SkeletonBlock(Modifier.weight(1f).height(76.dp), brush, cornerRadius = 16.dp)
            }
        }
        SkeletonBlock(Modifier.fillMaxWidth().height(190.dp), brush, cornerRadius = 22.dp)
    }
}

@Composable
fun BookingHistorySkeleton(count: Int = 3, modifier: Modifier = Modifier) =
    ParkingCardSkeleton(count = count, modifier = modifier)

@Composable
fun ProfileSkeleton(modifier: Modifier = Modifier) {
    val colors = ParkWiseTheme.colors
    val brush = rememberSkeletonBrush()
    Surface(
        shape = ParkWiseDimens.CardShape,
        color = colors.cardBackground,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(brush))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                SkeletonBlock(Modifier.fillMaxWidth(0.55f).height(20.dp), brush)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.75f).height(14.dp), brush)
            }
        }
    }
}

@Composable
fun AiRecommendationSkeleton(count: Int = 3, modifier: Modifier = Modifier) =
    ParkingCardSkeleton(count = count, modifier = modifier)

@Composable
fun PermitWalletSkeleton(count: Int = 2, modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(count) {
            SkeletonBlock(Modifier.fillMaxWidth().height(194.dp), brush, cornerRadius = 20.dp)
        }
    }
}

@Composable
fun AvailabilityCardSkeleton(modifier: Modifier = Modifier) {
    val brush = rememberSkeletonBrush()
    SkeletonBlock(modifier.fillMaxWidth().height(124.dp), brush, cornerRadius = 20.dp)
}
