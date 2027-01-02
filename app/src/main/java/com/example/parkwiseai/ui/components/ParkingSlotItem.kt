package com.example.parkwiseai.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Accessible
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.parkwiseai.data.model.ParkingSlot
import com.example.parkwiseai.ui.motion.MicroHaptics
import com.example.parkwiseai.ui.motion.ParkWiseMotion
import com.example.parkwiseai.ui.motion.rememberReducedMotion
import com.example.parkwiseai.ui.theme.ParkWiseTheme

@Composable
fun ParkingSlotItem(
    slot: ParkingSlot,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAiRecommended: Boolean = false
) {
    val colors = ParkWiseTheme.colors
    val status = slot.displayStatus
    val isOccupied = status == "OCCUPIED"
    val isReserved = status == "RESERVED"
    val isEv = slot.slotType.equals("EV", ignoreCase = true)
    val isAccessible = slot.isPriority || slot.slotType.equals("PRIORITY", ignoreCase = true)
    val isTwoWheeler = slot.slotType.equals("TWO_WHEELER", ignoreCase = true)

    val targetBg = when {
        isSelected -> colors.primaryBlue
        isAiRecommended && slot.isSelectable -> colors.accentLime.copy(alpha = 0.22f)
        isOccupied -> colors.slotOccupiedBg
        isReserved -> colors.slotReservedBg
        else -> colors.slotAvailableBg
    }
    val targetBorder = when {
        isSelected -> colors.accentLime
        isAiRecommended && slot.isSelectable -> colors.accentLime
        isOccupied -> colors.border
        isReserved -> colors.warning
        else -> colors.success
    }

    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val bg by animateColorAsState(targetBg, ParkWiseMotion.buttonTween(reducedMotion), label = "slot_bg")
    val border by animateColorAsState(targetBorder, ParkWiseMotion.buttonTween(reducedMotion), label = "slot_border")
    val scale by animateFloatAsState(
        targetValue = if (isSelected) 1.05f else 1f,
        animationSpec = ParkWiseMotion.snappySpring(reducedMotion),
        label = "slot_magnetic_scale"
    )

    Surface(
        modifier = modifier
            .height(92.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(enabled = slot.isSelectable) {
                MicroHaptics.slotSelect(haptic)
                onClick()
            },
        shape = RoundedCornerShape(14.dp),
        color = bg,
        border = BorderStroke(if (isSelected || isAiRecommended) 2.dp else 1.2.dp, border)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = slot.slotCode,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.White else colors.primaryText
                )
                when {
                    isSelected -> AnimatedVisibility(
                        visible = true,
                        enter = fadeIn(tween(150)) + scaleIn(initialScale = 0.5f)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = "Selected", tint = colors.accentLime, modifier = Modifier.size(15.dp))
                    }
                    isAiRecommended && slot.isSelectable -> Icon(Icons.Rounded.Star, contentDescription = "AI Pick", tint = colors.accentLimeOnSurface, modifier = Modifier.size(14.dp))
                    isReserved -> Icon(Icons.Rounded.Lock, contentDescription = "Reserved", tint = colors.warning, modifier = Modifier.size(14.dp))
                    isEv -> Icon(Icons.Rounded.ElectricBolt, contentDescription = "EV", tint = colors.accentLimeOnSurface, modifier = Modifier.size(14.dp))
                    isAccessible -> Icon(Icons.AutoMirrored.Rounded.Accessible, contentDescription = "Accessible", tint = colors.primaryBlue, modifier = Modifier.size(14.dp))
                }
            }

            if (isOccupied) {
                if (isTwoWheeler) {
                    TopViewBikeCanvas(
                        bodyColor = Color(0xFF64748B),
                        modifier = Modifier.size(width = 30.dp, height = 44.dp)
                    )
                } else {
                    TopViewCarCanvas(
                        bodyColor = Color(0xFF64748B),
                        isEv = isEv,
                        modifier = Modifier.size(width = 34.dp, height = 48.dp)
                    )
                }
            } else if (isSelected) {
                TopViewCarCanvas(
                    bodyColor = colors.accentLime,
                    isEv = isEv,
                    accentGlow = colors.accentLime,
                    modifier = Modifier.size(width = 34.dp, height = 48.dp)
                )
            } else {
                Text(
                    text = when {
                        isReserved -> "LOCKED"
                        isAiRecommended -> "AI PICK"
                        isEv -> "EV BAY"
                        isAccessible -> "ACCESS"
                        else -> "OPEN"
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        isReserved -> colors.warning
                        isAiRecommended -> colors.accentLimeOnSurface
                        else -> colors.success
                    }
                )
            }

            Text(
                text = "₹${slot.hourlyRate.toInt()}/h",
                fontSize = 10.sp,
                color = if (isSelected) Color.White.copy(alpha = 0.85f) else colors.secondaryText
            )
        }
    }
}
