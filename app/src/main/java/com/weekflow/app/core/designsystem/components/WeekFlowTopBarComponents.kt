package com.weekflow.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosRed
import com.weekflow.app.core.designsystem.LocalIosColors

@Composable
fun WeekFlowScreenTitle(
    text: String,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    Text(
        text = text,
        fontSize = 20.sp,
        lineHeight = 24.sp,
        fontWeight = FontWeight.SemiBold,
        color = iosColors.textPrimary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Quiet, borderless two-line header stack: full screen/month title on top,
 * compact clickable preset trigger (+ optional cycle badge) underneath so the title never truncates.
 */
@Composable
fun WeekFlowHeaderWithPreset(
    title: String,
    presetEmoji: String,
    presetLabel: String,
    presetColor: Color,
    onPresetClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryBadge: String? = null
) {
    val iosColors = LocalIosColors.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        WeekFlowScreenTitle(text = title)
        PresetSelectorChip(
            iconEmoji = presetEmoji,
            label = presetLabel,
            color = presetColor,
            secondaryBadge = secondaryBadge,
            onClick = onPresetClick
        )
    }
}

@Composable
fun PresetSelectorChip(
    iconEmoji: String,
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryBadge: String? = null
) {
    val iosColors = LocalIosColors.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (iconEmoji.isNotBlank()) {
            Text(text = iconEmoji, fontSize = 11.sp, lineHeight = 14.sp)
        } else {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Text(
            text = label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false)
        )
        if (!secondaryBadge.isNullOrBlank()) {
            Text(
                text = "· $secondaryBadge",
                fontSize = 12.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Normal,
                color = iosColors.textSecondary,
                maxLines = 1,
                softWrap = false
            )
        }
        Icon(
            imageVector = Icons.Rounded.KeyboardArrowDown,
            contentDescription = "Пресеты",
            tint = color.copy(alpha = 0.85f),
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * Clean, borderless iOS-style glyph action button with a generous touch target and zero circular clutter.
 */
@Composable
fun TopBarActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    isActive: Boolean = false,
    showBadgeDot: Boolean = false
) {
    val iosColors = LocalIosColors.current
    val iconTint = when {
        isPrimary -> iosColors.accent
        isActive -> iosColors.accent
        else -> iosColors.textSecondary
    }
    val iconSize = if (isPrimary) 24.dp else 21.dp

    Box(
        modifier = modifier
            .size(width = 36.dp, height = 44.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(iconSize)
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 10.dp, end = 6.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(IosRed)
                    .border(1.5.dp, iosColors.background, CircleShape)
            )
        }
    }
}
