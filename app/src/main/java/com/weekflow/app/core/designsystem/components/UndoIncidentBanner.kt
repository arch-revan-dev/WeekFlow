package com.weekflow.app.core.designsystem.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.IosOrange
import com.weekflow.app.core.designsystem.LocalAppSurfaceStyle
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.weekFlowCardSurface
import com.weekflow.app.domain.model.AppSurfaceStyle
import com.weekflow.app.domain.repository.UndoSnapshotInfo

@Composable
fun UndoIncidentBanner(
    snapshot: UndoSnapshotInfo,
    onUndoClick: () -> Unit,
    onDismissClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val haptic = LocalHapticFeedback.current
    val isDark = iosColors.isDark
    val isGlass = surfaceStyle == AppSurfaceStyle.GLASS
    val shape = RoundedCornerShape(15.dp)

    val solidBg = if (isDark) Color(0xFF1D202B) else Color(0xFFF4F7FF)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .weekFlowCardSurface(
                shape = shape,
                solidBackground = solidBg,
                solidBorderColor = IosOrange.copy(alpha = if (isDark) 0.30f else 0.24f),
                isDark = isDark,
                surfaceStyle = surfaceStyle
            )
            .then(
                if (isGlass) {
                    Modifier.border(
                        width = 0.75.dp,
                        color = IosOrange.copy(alpha = if (isDark) 0.32f else 0.22f),
                        shape = shape
                    )
                } else {
                    Modifier
                }
            )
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
                    .background(IosOrange.copy(alpha = if (isDark) 0.18f else 0.14f))
                    .border(
                        width = 0.75.dp,
                        color = IosOrange.copy(alpha = if (isDark) 0.32f else 0.24f),
                        shape = RoundedCornerShape(10.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = null,
                    tint = IosOrange,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = snapshot.actionLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = iosColors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Нажмите «Вернуть», чтобы отменить",
                    fontSize = 11.sp,
                    color = iosColors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            val btnShape = RoundedCornerShape(10.dp)
            Box(
                modifier = Modifier
                    .clip(btnShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(IosBlue, IosBlue.copy(alpha = 0.88f))
                        )
                    )
                    .border(
                        width = 0.75.dp,
                        color = Color.White.copy(alpha = 0.24f),
                        shape = btnShape
                    )
                    .clickable {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onUndoClick()
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Вернуть",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
            }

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
