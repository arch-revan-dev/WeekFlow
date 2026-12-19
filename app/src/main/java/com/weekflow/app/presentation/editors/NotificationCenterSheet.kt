package com.weekflow.app.presentation.editors

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.IosRed
import com.weekflow.app.core.designsystem.LocalAppSurfaceStyle
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.components.IosSegmentedControl
import com.weekflow.app.core.designsystem.iosSwitchColors
import com.weekflow.app.core.designsystem.weekFlowCardSurface
import com.weekflow.app.core.notifications.NotificationHelper
import com.weekflow.app.core.util.ColorParser
import com.weekflow.app.core.util.DateTimeUtils
import com.weekflow.app.domain.model.NotificationLogCategory
import com.weekflow.app.domain.model.NotificationLogEntry
import com.weekflow.app.domain.model.UserPreferences
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationCenterSheet(
    logs: List<NotificationLogEntry>,
    preferences: UserPreferences,
    onMarkRead: (String) -> Unit,
    onMarkAllRead: () -> Unit,
    onDeleteEntry: (String) -> Unit,
    onClearAll: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onToggleLogEnabled: (Boolean) -> Unit,
    onToggleLogSystem: (Boolean) -> Unit,
    onToggleLogUserChanges: (Boolean) -> Unit,
    onToggleLogUpdates: (Boolean) -> Unit,
    onChangeRetentionDays: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val haptic = LocalHapticFeedback.current
    val isDark = iosColors.isDark

    // 0 = Все, 1 = Уведомления, 2 = Изменения, 3 = Обновления
    var selectedFilter by remember { mutableIntStateOf(0) }
    var showInlineSettings by remember { mutableStateOf(false) }

    val unreadCount = remember(logs) { logs.count { !it.isRead } }
    val filteredLogs = remember(logs, selectedFilter) {
        when (selectedFilter) {
            1 -> logs.filter { it.category.isSystemNotification }
            2 -> logs.filter { it.category == NotificationLogCategory.USER_CHANGE }
            3 -> logs.filter { it.category == NotificationLogCategory.UPDATE }
            else -> logs
        }
    }

    val zone = remember { ZoneId.systemDefault() }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm") }
    val today = remember { LocalDate.now() }
    val yesterday = remember { today.minusDays(1) }

    val groupedByDay = remember(filteredLogs) {
        filteredLogs.groupBy { entry ->
            Instant.ofEpochMilli(entry.timestampMillis).atZone(zone).toLocalDate()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = iosColors.card,
        tonalElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 340.dp, max = 660.dp)
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Центр событий",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = iosColors.textPrimary
                    )
                    if (unreadCount > 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosBlue.copy(alpha = if (isDark) 0.20f else 0.12f))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "$unreadCount",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = IosBlue
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (unreadCount > 0) {
                        HeaderMiniIcon(
                            icon = Icons.Rounded.DoneAll,
                            contentDescription = "Прочитать все",
                            tint = IosBlue,
                            containerColor = IosBlue.copy(alpha = if (isDark) 0.18f else 0.11f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onMarkAllRead()
                            }
                        )
                    }
                    HeaderMiniIcon(
                        icon = Icons.Rounded.Tune,
                        contentDescription = "Настройки журнала",
                        tint = if (showInlineSettings) IosBlue else iosColors.textPrimary,
                        active = showInlineSettings,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showInlineSettings = !showInlineSettings
                        }
                    )
                    if (logs.isNotEmpty()) {
                        HeaderMiniIcon(
                            icon = Icons.Rounded.DeleteOutline,
                            contentDescription = "Очистить журнал",
                            tint = IosRed,
                            containerColor = IosRed.copy(alpha = if (isDark) 0.16f else 0.10f),
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onClearAll()
                            }
                        )
                    }
                    HeaderMiniIcon(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = iosColors.textSecondary,
                        onClick = onDismiss
                    )
                }
            }

            // Flexible inline settings panel
            AnimatedVisibility(visible = showInlineSettings) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(iosColors.cardSecondary.copy(alpha = if (isDark) 0.65f else 0.78f))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "ГИБКАЯ НАСТРОЙКА ЖУРНАЛА",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = iosColors.textSecondary
                    )
                    LogToggleRow(
                        label = "Вести журнал событий",
                        checked = preferences.notificationLogEnabled,
                        onCheckedChange = onToggleLogEnabled
                    )
                    if (preferences.notificationLogEnabled) {
                        LogToggleRow(
                            label = "Системные уведомления",
                            checked = preferences.logSystemNotifications,
                            onCheckedChange = onToggleLogSystem
                        )
                        LogToggleRow(
                            label = "Мои изменения (задачи, пары, события)",
                            checked = preferences.logUserChanges,
                            onCheckedChange = onToggleLogUserChanges
                        )
                        LogToggleRow(
                            label = "Уведомления об обновлениях",
                            checked = preferences.logUpdateNotifications,
                            onCheckedChange = onToggleLogUpdates
                        )
                        val retentionValues = listOf(7, 30, 90, 0)
                        val selectedIdx = retentionValues.indexOf(preferences.notificationLogRetentionDays).let {
                            if (it >= 0) it else 1
                        }
                        Text(
                            text = "Хранить историю",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = iosColors.textSecondary
                        )
                        IosSegmentedControl(
                            items = listOf("7 дн.", "30 дн.", "90 дн.", "Всегда"),
                            selectedIndex = selectedIdx,
                            onItemSelected = { idx ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onChangeRetentionDays(retentionValues[idx])
                            }
                        )
                    }
                }
            }

            // Filter chips row
            val sysCount = remember(logs) { logs.count { it.category.isSystemNotification } }
            val changesCount = remember(logs) { logs.count { it.category == NotificationLogCategory.USER_CHANGE } }
            val updatesCount = remember(logs) { logs.count { it.category == NotificationLogCategory.UPDATE } }
            val filters = listOf(
                "Все (${logs.size})",
                "Уведомления ($sysCount)",
                "Изменения ($changesCount)",
                "Обновления ($updatesCount)"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filters.forEachIndexed { index, label ->
                    val isSelected = selectedFilter == index
                    val chipShape = RoundedCornerShape(12.dp)
                    Box(
                        modifier = Modifier
                            .clip(chipShape)
                            .background(
                                if (isSelected) IosBlue.copy(alpha = if (isDark) 0.22f else 0.13f)
                                else if (isDark) Color.White.copy(alpha = 0.08f)
                                else Color.Black.copy(alpha = 0.055f)
                            )
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedFilter = index
                            }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) IosBlue else iosColors.textSecondary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // Content list
            if (filteredLogs.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(vertical = 36.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(iosColors.cardSecondary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = iosColors.textSecondary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Text(
                        text = if (preferences.notificationLogEnabled) "Пока нет записей" else "Журнал отключён",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = iosColors.textPrimary
                    )
                    Text(
                        text = if (preferences.notificationLogEnabled) {
                            "Здесь будут отображаться все уведомления, обновления и ваши изменения."
                        } else {
                            "Включите запись в настройках журнала выше (значок ползунков)."
                        },
                        fontSize = 12.5.sp,
                        color = iosColors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    contentPadding = PaddingValues(bottom = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    groupedByDay.forEach { (date, dayEntries) ->
                        val headerText = when {
                            date.isEqual(today) -> "СЕГОДНЯ"
                            date.isEqual(yesterday) -> "ВЧЕРА"
                            else -> DateTimeUtils.formatDateWithDay(date).uppercase()
                        }
                        item(key = "day_$date") {
                            Text(
                                text = headerText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = iosColors.textSecondary,
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                            )
                        }
                        items(dayEntries, key = { it.id }) { entry ->
                            val accent = ColorParser.parseHexColor(entry.category.colorHex, IosBlue)
                            val timeStr = remember(entry.timestampMillis) {
                                Instant.ofEpochMilli(entry.timestampMillis).atZone(zone).format(timeFormatter)
                            }
                            val cardShape = RoundedCornerShape(16.dp)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weekFlowCardSurface(
                                        shape = cardShape,
                                        solidBackground = if (!entry.isRead) {
                                            accent.copy(alpha = if (isDark) 0.12f else 0.07f)
                                        } else {
                                            iosColors.cardSecondary.copy(alpha = if (isDark) 0.58f else 0.72f)
                                        },
                                        solidBorderColor = null,
                                        isDark = isDark,
                                        surfaceStyle = surfaceStyle
                                    )
                                    .clickable {
                                        if (!entry.isRead) onMarkRead(entry.id)
                                        if (entry.actionPayload == NotificationHelper.ACTION_OPEN_UPDATE) {
                                            onDismiss()
                                            onOpenUpdateSheet()
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = if (isDark) 0.18f else 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = categoryIcon(entry.category),
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (!entry.isRead) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(6.dp)
                                                        .clip(CircleShape)
                                                        .background(IosBlue)
                                                )
                                            }
                                            Text(
                                                text = entry.title,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = iosColors.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = timeStr,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = iosColors.textSecondary
                                        )
                                    }

                                    if (entry.body.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = entry.body,
                                            fontSize = 12.sp,
                                            lineHeight = 16.sp,
                                            color = iosColors.textSecondary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = entry.category.displayName,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = accent
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (isDark) Color.White.copy(alpha = 0.08f)
                                                    else Color.Black.copy(alpha = 0.05f)
                                                )
                                                .clickable {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    onDeleteEntry(entry.id)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Удалить запись",
                                                tint = iosColors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderMiniIcon(
    icon: ImageVector,
    contentDescription: String,
    tint: Color,
    active: Boolean = false,
    containerColor: Color? = null,
    onClick: () -> Unit
) {
    val iosColors = LocalIosColors.current
    val isDark = iosColors.isDark
    val resolvedBg = containerColor ?: if (active) {
        IosBlue.copy(alpha = if (isDark) 0.20f else 0.12f)
    } else {
        if (isDark) Color.White.copy(alpha = 0.09f) else Color.Black.copy(alpha = 0.06f)
    }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(resolvedBg)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun LogToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val iosColors = LocalIosColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            color = iosColors.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = iosSwitchColors()
        )
    }
}

private fun categoryIcon(category: NotificationLogCategory): ImageVector = when (category) {
    NotificationLogCategory.LESSON -> Icons.Rounded.Schedule
    NotificationLogCategory.EVENT -> Icons.Rounded.CalendarMonth
    NotificationLogCategory.TASK -> Icons.Rounded.CheckCircle
    NotificationLogCategory.REGULAR -> Icons.Rounded.Alarm
    NotificationLogCategory.SUMMARY -> Icons.Rounded.Summarize
    NotificationLogCategory.UPDATE -> Icons.Rounded.SystemUpdate
    NotificationLogCategory.USER_CHANGE -> Icons.Rounded.EditNote
}
