package com.weekflow.app.core.designsystem.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.LocalAppSurfaceStyle
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.weekFlowCardSurface
import com.weekflow.app.domain.model.AppSurfaceStyle

/**
 * Refined, surface-aware date return bar shown when the user navigates away from today.
 */
@Composable
fun DateReturnBanner(
    dateSummary: String,
    onGoToToday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val haptic = LocalHapticFeedback.current
    val isDark = iosColors.isDark
    val shape = RoundedCornerShape(14.dp)

    val solidBg = if (isDark) Color(0xFF1A1E28) else Color(0xFFF3F7FF)
    val solidBorder = IosBlue.copy(alpha = if (isDark) 0.24f else 0.18f)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .weekFlowCardSurface(
                shape = shape,
                solidBackground = solidBg,
                solidBorderColor = solidBorder,
                isDark = isDark,
                surfaceStyle = surfaceStyle
            )
            .padding(start = 10.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(IosBlue.copy(alpha = if (isDark) 0.16f else 0.11f))
                    .border(
                        width = 0.75.dp,
                        color = IosBlue.copy(alpha = if (isDark) 0.26f else 0.18f),
                        shape = RoundedCornerShape(8.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Event,
                    contentDescription = null,
                    tint = IosBlue,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = dateSummary,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = iosColors.textPrimary.copy(alpha = 0.88f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        TodayPillChip(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onGoToToday()
            }
        )
    }
}

/**
 * Compact, polished "Сегодня" return chip with hairline rim and subtle return icon.
 */
@Composable
fun TodayPillChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    val isDark = iosColors.isDark
    val pillShape = RoundedCornerShape(10.dp)

    Row(
        modifier = modifier
            .clip(pillShape)
            .background(
                Brush.verticalGradient(
                    colors = if (isDark) {
                        listOf(IosBlue.copy(alpha = 0.22f), IosBlue.copy(alpha = 0.14f))
                    } else {
                        listOf(IosBlue.copy(alpha = 0.14f), IosBlue.copy(alpha = 0.09f))
                    }
                )
            )
            .border(
                BorderStroke(0.75.dp, IosBlue.copy(alpha = if (isDark) 0.36f else 0.26f)),
                pillShape
            )
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Replay,
            contentDescription = null,
            tint = IosBlue,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = "Сегодня",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = IosBlue,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Unified, surface-aware callout banner for warnings, updates, permissions, and status notices.
 */
@Composable
fun AppNoticeBanner(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    accentColor: Color = IosBlue,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    onDismissClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val haptic = LocalHapticFeedback.current
    val isDark = iosColors.isDark
    val isGlass = surfaceStyle == AppSurfaceStyle.GLASS
    val shape = RoundedCornerShape(15.dp)

    val solidBg = if (isDark) {
        Color(0xFF1C1F2A)
    } else {
        accentColor.copy(alpha = 0.07f)
    }

    val clickableMod = if (onClick != null) {
        Modifier.clickable {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .weekFlowCardSurface(
                shape = shape,
                solidBackground = solidBg,
                solidBorderColor = accentColor.copy(alpha = if (isDark) 0.30f else 0.22f),
                isDark = isDark,
                surfaceStyle = surfaceStyle
            )
            .then(
                if (isGlass) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = accentColor.copy(alpha = if (isDark) 0.34f else 0.24f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
            .then(clickableMod)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = if (isDark) 0.18f else 0.13f))
                    .border(
                        width = 0.75.dp,
                        color = accentColor.copy(alpha = if (isDark) 0.30f else 0.22f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = iosColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        fontSize = 11.5.sp,
                        lineHeight = 15.sp,
                        color = iosColors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!actionLabel.isNullOrBlank() && onActionClick != null) {
                Spacer(modifier = Modifier.width(8.dp))
                val btnShape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .clip(btnShape)
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(accentColor, accentColor.copy(alpha = 0.88f))
                            )
                        )
                        .border(
                            width = 0.75.dp,
                            color = Color.White.copy(alpha = 0.24f),
                            shape = btnShape
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onActionClick()
                        }
                        .padding(horizontal = 11.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = actionLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (onDismissClick != null) {
                Spacer(modifier = Modifier.width(6.dp))
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(iosColors.cardSecondary.copy(alpha = if (isDark) 0.70f else 0.85f))
                        .border(
                            width = 0.75.dp,
                            color = iosColors.separator.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDismissClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Скрыть",
                        tint = iosColors.textSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}
