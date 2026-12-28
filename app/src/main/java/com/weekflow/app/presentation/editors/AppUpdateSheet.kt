package com.weekflow.app.presentation.editors

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.IosGreen
import com.weekflow.app.core.designsystem.IosOrange
import com.weekflow.app.core.designsystem.IosRed
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.components.AppNoticeBanner
import com.weekflow.app.core.update.AppUpdateInfo
import com.weekflow.app.core.update.AppUpdateState
import com.weekflow.app.core.update.GitHubUpdateManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateSheet(
    updateState: AppUpdateState,
    currentVersion: String,
    onCheckNow: () -> Unit,
    onDownloadAndInstall: (AppUpdateInfo) -> Unit,
    onRetryInstall: () -> Unit,
    onOpenInstallPermission: () -> Unit,
    onOpenReleasePage: (String) -> Unit,
    onSkipVersion: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val iosColors = LocalIosColors.current
    val haptic = LocalHapticFeedback.current
    val isDark = iosColors.isDark

    val info: AppUpdateInfo? = when (updateState) {
        is AppUpdateState.Available -> updateState.info
        is AppUpdateState.Downloading -> updateState.info
        is AppUpdateState.ReadyToInstall -> updateState.info
        is AppUpdateState.InstallPermissionRequired -> updateState.info
        is AppUpdateState.Error -> updateState.info
        else -> null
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(IosGreen.copy(alpha = if (isDark) 0.18f else 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SystemUpdate,
                            contentDescription = null,
                            tint = IosGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (info != null) "Обновление WeekFlow" else "Проверка обновлений",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = iosColors.textPrimary
                        )
                        Text(
                            text = if (info != null) {
                                "v$currentVersion → ${info.tagName}"
                            } else {
                                "Установлена версия v$currentVersion"
                            },
                            fontSize = 12.5.sp,
                            color = iosColors.textSecondary
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            if (isDark) Color.White.copy(alpha = 0.09f)
                            else Color.Black.copy(alpha = 0.06f)
                        )
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = iosColors.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            when (updateState) {
                is AppUpdateState.Checking -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(iosColors.cardSecondary.copy(alpha = 0.6f))
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.5.dp,
                            color = IosBlue
                        )
                        Text(
                            text = "Проверяем новые релизы на GitHub…",
                            fontSize = 14.sp,
                            color = iosColors.textPrimary
                        )
                    }
                }

                is AppUpdateState.UpToDate -> {
                    AppNoticeBanner(
                        icon = Icons.Rounded.CheckCircle,
                        title = "У вас последняя версия",
                        subtitle = "WeekFlow v${updateState.currentVersion} актуален",
                        accentColor = IosGreen
                    )
                }

                is AppUpdateState.Error -> {
                    AppNoticeBanner(
                        icon = Icons.Rounded.WarningAmber,
                        title = "Ошибка обновления",
                        subtitle = updateState.message,
                        accentColor = IosRed,
                        actionLabel = "Повторить",
                        onActionClick = onCheckNow
                    )
                }

                is AppUpdateState.InstallPermissionRequired -> {
                    AppNoticeBanner(
                        icon = Icons.Rounded.Security,
                        title = "Нужно разрешение на установку APK",
                        subtitle = "Включите установку из этого источника для WeekFlow, затем вернитесь и нажмите «Установить».",
                        accentColor = IosOrange,
                        actionLabel = "Настройки",
                        onActionClick = onOpenInstallPermission
                    )
                }

                else -> Unit
            }

            if (info != null) {
                // Meta row: release date + APK size
                val metaParts = buildList {
                    if (info.publishedAtIso.isNotBlank()) add(info.publishedAtIso)
                    val sizeStr = GitHubUpdateManager.formatBytes(info.apkSizeBytes)
                    if (sizeStr.isNotBlank()) add("APK • $sizeStr")
                }
                if (metaParts.isNotEmpty()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        metaParts.forEach { chip ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        if (isDark) Color.White.copy(alpha = 0.08f)
                                        else Color.Black.copy(alpha = 0.055f)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = chip,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = iosColors.textSecondary
                                )
                            }
                        }
                    }
                }

                // Micro-Changelog Card
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(iosColors.cardSecondary.copy(alpha = if (isDark) 0.62f else 0.75f))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NewReleases,
                            contentDescription = null,
                            tint = iosColors.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Что нового",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = iosColors.textPrimary
                        )
                    }

                    val highlights = info.microChangelog.ifEmpty {
                        listOf("Улучшения стабильности, интерфейса и производительности.")
                    }
                    highlights.forEach { bullet ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 6.dp)
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(IosBlue)
                            )
                            Text(
                                text = bullet,
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                color = iosColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Download progress
                if (updateState is AppUpdateState.Downloading) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(IosBlue.copy(alpha = if (isDark) 0.14f else 0.09f))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Скачивание APK…",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = IosBlue
                            )
                            val sizeProgress = if (updateState.totalBytes > 0) {
                                "${updateState.progressPercent}% • ${GitHubUpdateManager.formatBytes(updateState.downloadedBytes)} / ${GitHubUpdateManager.formatBytes(updateState.totalBytes)}"
                            } else {
                                "${updateState.progressPercent}%"
                            }
                            Text(
                                text = sizeProgress,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textSecondary
                            )
                        }
                        LinearProgressIndicator(
                            progress = { updateState.progressPercent / 100f },
                            color = IosBlue,
                            trackColor = iosColors.card,
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                    }
                }

                // Primary CTA
                val ctaShape = RoundedCornerShape(14.dp)
                val isDownloading = updateState is AppUpdateState.Downloading
                val isReady = updateState is AppUpdateState.ReadyToInstall || updateState is AppUpdateState.InstallPermissionRequired
                val ctaLabel = when {
                    isDownloading -> "Загрузка (${(updateState as AppUpdateState.Downloading).progressPercent}%)…"
                    isReady -> "Установить APK"
                    info.apkDownloadUrl != null -> "Скачать и установить"
                    else -> "Открыть на GitHub"
                }
                val ctaIcon = when {
                    isReady -> Icons.Rounded.InstallMobile
                    info.apkDownloadUrl != null -> Icons.Rounded.Download
                    else -> Icons.AutoMirrored.Rounded.OpenInNew
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(ctaShape)
                        .background(
                            if (isDownloading) IosBlue.copy(alpha = 0.50f) else IosBlue
                        )
                        .clickable(enabled = !isDownloading) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            when {
                                isReady -> onRetryInstall()
                                info.apkDownloadUrl != null -> onDownloadAndInstall(info)
                                else -> onOpenReleasePage(info.releaseHtmlUrl)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = ctaIcon,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = ctaLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                // Secondary actions row
                val neutralPillBg = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.055f)
                val pillShape = RoundedCornerShape(12.dp)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(IosBlue.copy(alpha = if (isDark) 0.18f else 0.11f))
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onOpenReleasePage(info.releaseHtmlUrl)
                            }
                            .padding(horizontal = 11.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Полный changelog",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosBlue,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(neutralPillBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSkipVersion(info.versionName)
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Пропустить",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(pillShape)
                                .background(
                                    if (isDark) Color.White.copy(alpha = 0.11f)
                                    else Color.Black.copy(alpha = 0.075f)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDismiss()
                                }
                                .padding(horizontal = 11.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Позже",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = iosColors.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            } else if (updateState !is AppUpdateState.Checking) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(IosBlue)
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCheckNow()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Проверить ещё раз",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
