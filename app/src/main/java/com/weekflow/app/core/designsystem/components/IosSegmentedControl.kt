package com.weekflow.app.core.designsystem.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.LocalAppSurfaceStyle
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.domain.model.AppSurfaceStyle

@Composable
fun IosSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onItemSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val haptic = LocalHapticFeedback.current
    val isGlassLike = surfaceStyle != AppSurfaceStyle.SOLID

    val trackColor = when {
        isGlassLike && iosColors.isDark -> Color(0x991E2028)
        isGlassLike && !iosColors.isDark -> Color(0x99DDE2EC)
        iosColors.isDark -> Color(0xFF242428)
        else -> Color(0xFFE5E5EB)
    }
    val trackBorderColor = when {
        !isGlassLike -> Color.Transparent
        iosColors.isDark -> Color.White.copy(alpha = 0.09f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val thumbBrush = when {
        surfaceStyle == AppSurfaceStyle.GLASS && iosColors.isDark -> Brush.verticalGradient(
            listOf(Color(0xFF424552), Color(0xFF323540))
        )
        surfaceStyle == AppSurfaceStyle.FROSTED && iosColors.isDark -> Brush.verticalGradient(
            listOf(Color(0xFF3E4049), Color(0xFF34363E))
        )
        iosColors.isDark -> Brush.verticalGradient(listOf(Color(0xFF3E3E44), Color(0xFF3E3E44)))
        else -> Brush.verticalGradient(listOf(Color.White, Color(0xFFF9FAFD)))
    }
    val thumbBorderColor = when {
        surfaceStyle == AppSurfaceStyle.GLASS && iosColors.isDark -> Color.White.copy(alpha = 0.18f)
        iosColors.isDark -> Color.White.copy(alpha = 0.12f)
        else -> Color.Black.copy(alpha = 0.05f)
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(trackColor)
            .then(
                if (isGlassLike) Modifier.border(0.6.dp, trackBorderColor, RoundedCornerShape(10.dp))
                else Modifier
            )
            .padding(2.dp)
    ) {
        val segmentWidth = maxWidth / items.size
        val indicatorOffset by animateDpAsState(
            targetValue = segmentWidth * selectedIndex,
            animationSpec = spring(dampingRatio = 0.8f, stiffness = 400f),
            label = "SegmentIndicatorOffset"
        )

        // Animated Slider thumb
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(segmentWidth)
                .fillMaxHeight()
                .shadow(elevation = if (iosColors.isDark) 1.dp else 2.dp, shape = RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .background(thumbBrush)
                .border(0.5.dp, thumbBorderColor, RoundedCornerShape(8.dp))
        )

        // Segments row
        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { index, title ->
                val isSelected = index == selectedIndex
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(7.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (index != selectedIndex) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onItemSelected(index)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isSelected) iosColors.textPrimary else iosColors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
        }
    }
}
