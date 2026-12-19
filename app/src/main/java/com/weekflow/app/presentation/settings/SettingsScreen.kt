package com.weekflow.app.presentation.settings

import android.Manifest
import android.app.AlarmManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.weekflow.app.BuildConfig
import com.weekflow.app.core.notifications.NotificationHelper
import com.weekflow.app.core.notifications.NotificationScheduler
import com.weekflow.app.core.update.AppUpdateState
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.IosGreen
import com.weekflow.app.core.designsystem.IosOrange
import com.weekflow.app.core.designsystem.IosRed
import com.weekflow.app.core.designsystem.LocalAppSurfaceStyle
import com.weekflow.app.core.designsystem.LocalBottomBarOverlayPadding
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.weekFlowCardSurface
import com.weekflow.app.core.designsystem.components.AppNoticeBanner
import com.weekflow.app.core.designsystem.components.IosCalendarDatePickerDialog
import com.weekflow.app.core.designsystem.components.IosDatePickerButton
import com.weekflow.app.core.designsystem.components.IosSegmentedControl
import com.weekflow.app.core.designsystem.components.IosWheelTimePickerDialog
import com.weekflow.app.core.designsystem.components.LessonSlotCard
import com.weekflow.app.core.designsystem.components.RegularRemindersSheet
import com.weekflow.app.core.designsystem.components.UndoIncidentBanner
import com.weekflow.app.core.designsystem.iosSwitchColors
import com.weekflow.app.core.util.ColorParser
import com.weekflow.app.data.serialization.ValidationResult
import com.weekflow.app.domain.model.Activity
import com.weekflow.app.domain.model.AppProfile
import com.weekflow.app.domain.model.AppSurfaceStyle
import com.weekflow.app.domain.model.AppThemeMode
import com.weekflow.app.domain.model.BottomBarStyle
import com.weekflow.app.domain.model.CardDensity
import com.weekflow.app.domain.model.ScheduleCardStyle
import com.weekflow.app.domain.model.Slot
import com.weekflow.app.domain.model.SlotWithDetails
import com.weekflow.app.domain.model.Task
import com.weekflow.app.domain.model.TaskPriority
import com.weekflow.app.domain.usecase.ImportMode
import com.weekflow.app.presentation.editors.PresetManagerSheet
import kotlinx.coroutines.flow.collectLatest
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onAddNewActivity: () -> Unit,
    onEditActivity: (activityId: String) -> Unit,
    unreadNotificationsCount: Int = 0,
    updateState: AppUpdateState = AppUpdateState.Idle,
    onOpenNotificationCenter: (() -> Unit)? = null,
    onOpenUpdateSheet: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val undoSnapshot by viewModel.lastUndoSnapshot.collectAsState()
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    var showProfileDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAddVacationDialog by remember { mutableStateOf(false) }
    var showSemesterDateDialog by remember { mutableStateOf(false) }
    var showEveningTimeDialog by remember { mutableStateOf(false) }
    var showMorningTaskTimeDialog by remember { mutableStateOf(false) }
    var showPresetSheet by remember { mutableStateOf(false) }
    var showRhythmSheet by remember { mutableStateOf(false) }

    if (showRhythmSheet) {
        RegularRemindersSheet(
            reminders = uiState.preferences.regularReminders,
            onUpdateReminders = { viewModel.updateRegularReminders(it) },
            onDismiss = { showRhythmSheet = false }
        )
    }

    if (showPresetSheet) {
        PresetManagerSheet(
            presets = uiState.presets,
            activePresetId = uiState.activePreset.id,
            allActivities = uiState.rawAllActivities,
            allSlots = uiState.rawAllSlots,
            allTasks = uiState.rawAllTasks,
            showAllPresetsTasks = uiState.preferences.showAllPresetsTasks,
            onSelectPreset = { preset ->
                viewModel.selectPreset(preset)
                showPresetSheet = false
            },
            onSavePreset = { preset -> viewModel.savePreset(preset) },
            onDuplicatePreset = { srcId, newPreset -> viewModel.duplicatePreset(srcId, newPreset) },
            onDeletePreset = { presetId -> viewModel.deletePreset(presetId) },
            onToggleShowAllPresetsTasks = { show -> viewModel.toggleShowAllPresetsTasks(show) },
            onDismiss = { showPresetSheet = false }
        )
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val notificationHelper = remember(context) { NotificationHelper(context) }
    val alarmManager = remember(context) { context.getSystemService(Context.ALARM_SERVICE) as AlarmManager }
    var hasNotifPermission by remember { mutableStateOf(notificationHelper.hasNotificationPermission()) }
    var canScheduleExact by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
        )
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val prevNotif = hasNotifPermission
                val prevExact = canScheduleExact
                val nowNotif = notificationHelper.hasNotificationPermission()
                val nowExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
                hasNotifPermission = nowNotif
                canScheduleExact = nowExact
                if ((!prevNotif && nowNotif || !prevExact && nowExact) && uiState.preferences.notificationsEnabled) {
                    viewModel.onToggleNotifications(true)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var lastPromptLaunchAtMs by remember { mutableLongStateOf(0L) }
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val nowGranted = granted || notificationHelper.hasNotificationPermission()
        hasNotifPermission = nowGranted
        if (nowGranted) {
            viewModel.onToggleNotifications(true)
        } else if (
            NotificationScheduler.shouldOpenNotificationSettingsInsteadOfPrompt(context) &&
            System.currentTimeMillis() - lastPromptLaunchAtMs < 400L
        ) {
            NotificationScheduler.openAppNotificationSettings(context)
        }
    }

    // Effects collector for Toasts and Share Sheet
    LaunchedEffect(Unit) {
        viewModel.uiEffect.collectLatest { effect ->
            when (effect) {
                is SettingsUiEffect.ShowToast -> {
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                }
                is SettingsUiEffect.ShareExportJson -> {
                    val sendIntent: Intent = Intent().apply {
                        action = Intent.ACTION_SEND
                        putExtra(Intent.EXTRA_TEXT, effect.jsonText)
                        type = "application/json"
                    }
                    val shareIntent = Intent.createChooser(sendIntent, "Экспорт расписания (JSON)")
                    context.startActivity(shareIntent)
                }
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = iosColors.background,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    Text(
                        text = "Настройки",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = iosColors.textPrimary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = iosColors.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding()),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 8.dp,
                bottom = 16.dp + LocalBottomBarOverlayPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (undoSnapshot != null) {
                item(key = "undo_banner") {
                    UndoIncidentBanner(
                        snapshot = undoSnapshot!!,
                        onUndoClick = { viewModel.restoreLastUndo() },
                        onDismissClick = { viewModel.dismissUndo() }
                    )
                }
            }
            // 1. Персонализация и Профиль
            item(key = "section_personalization") {
                SettingsSection(title = "ПЕРСОНАЛИЗАЦИЯ И ПРОФИЛЬ") {
                    SettingsRow(
                        label = "Активный пресет",
                        value = "${uiState.activePreset.iconEmoji} ${uiState.activePreset.name}",
                        onClick = { showPresetSheet = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        label = "Профиль пресета",
                        value = uiState.activePreset.appProfile.title,
                        onClick = { showProfileDialog = true }
                    )
                    SettingsDivider()
                    SettingsRow(
                        label = "Тема оформления",
                        value = uiState.preferences.themeMode.displayName,
                        onClick = { showThemeDialog = true }
                    )
                }
            }

            // 2. Оформление и кастомизация карточек (Weeklie Style)
            item(key = "section_appearance") {
                val previewDetails = remember {
                    SlotWithDetails(
                        slot = Slot(
                            id = "preview_slot",
                            activityTypeId = "preview_act",
                            dayOfWeek = 1,
                            startTime = "09:00",
                            endTime = "10:30",
                            customLocation = "Ауд. 312",
                            customInstructor = "Доц. Смирнов А.В.",
                            customType = "Семинар",
                            periodOrder = 1
                        ),
                        activity = Activity(
                            id = "preview_act",
                            name = "Информационные технологии",
                            shortName = "Информатика",
                            colorHex = "#007AFF"
                        ),
                        tasks = listOf(
                            Task(
                                id = "preview_task",
                                title = "Лабораторная работа №3",
                                dueDateIso = LocalDate.now().toString(),
                                priority = TaskPriority.HIGH
                            )
                        )
                    )
                }

                SettingsSection(title = "ОФОРМЛЕНИЕ И КАРТОЧКИ") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "Предпросмотр карточки",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = iosColors.textSecondary
                        )

                        // Live Card Preview
                        LessonSlotCard(
                            details = previewDetails,
                            cardStyle = uiState.preferences.cardStyle,
                            cardDensity = uiState.preferences.cardDensity,
                            cornerRadiusDp = uiState.preferences.cornerRadiusDp,
                            showProgressBar = uiState.preferences.showProgressBar,
                            isTwoWeekCycleEnabled = false,
                            onCardClick = {},
                            onAddTaskClick = {},
                            onTaskToggle = {}
                        )

                        // 1. Card Style Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Стиль карточки",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val styleOptions = listOf(
                                "Обводка" to ScheduleCardStyle.OUTLINED,
                                "Полоса" to ScheduleCardStyle.LEFT_ACCENT,
                                "Заливка" to ScheduleCardStyle.SOFT_TINT,
                                "Минимал" to ScheduleCardStyle.MINIMAL
                            )
                            val selectedStyleIndex = styleOptions.indexOfFirst { it.second == uiState.preferences.cardStyle }.coerceAtLeast(0)
                            IosSegmentedControl(
                                items = styleOptions.map { it.first },
                                selectedIndex = selectedStyleIndex,
                                onItemSelected = { index ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onCardStyleChanged(styleOptions[index].second)
                                }
                            )
                        }

                        // 2. Card Density Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Плотность сетки",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val densityOptions = listOf(
                                "Компакт" to CardDensity.COMPACT,
                                "Стандарт" to CardDensity.STANDARD,
                                "Простор" to CardDensity.COMFORTABLE
                            )
                            val selectedDensityIndex = densityOptions.indexOfFirst { it.second == uiState.preferences.cardDensity }.coerceAtLeast(0)
                            IosSegmentedControl(
                                items = densityOptions.map { it.first },
                                selectedIndex = selectedDensityIndex,
                                onItemSelected = { index ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onCardDensityChanged(densityOptions[index].second)
                                }
                            )
                        }

                        // 3. Corner Radius Selector
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Скругление углов",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val radiusOptions = listOf(8, 14, 20)
                            val selectedRadiusIndex = radiusOptions.indexOf(uiState.preferences.cornerRadiusDp).let { if (it >= 0) it else 1 }
                            IosSegmentedControl(
                                items = listOf("8 dp", "14 dp", "20 dp"),
                                selectedIndex = selectedRadiusIndex,
                                onItemSelected = { index ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onCornerRadiusChanged(radiusOptions[index])
                                }
                            )
                        }

                        // 4. Navigation Bar Shape Selector (compact, original names)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Навигация",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val navBarOptions = listOf(
                                "Полоса" to BottomBarStyle.CLASSIC,
                                "Капсула" to BottomBarStyle.PILL,
                                "Капсула +" to BottomBarStyle.PILL_FAB
                            )
                            val selectedNavBarIndex = navBarOptions.indexOfFirst { it.second == uiState.preferences.bottomBarStyle }.coerceAtLeast(0)
                            IosSegmentedControl(
                                items = navBarOptions.map { it.first },
                                selectedIndex = selectedNavBarIndex,
                                onItemSelected = { index ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onBottomBarStyleChanged(navBarOptions[index].second)
                                }
                            )
                        }

                        // 5. Global Surface & Glass Style Selector (independent from navigation bar shape)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Поверхность",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val surfaceOptions = listOf(
                                "Плотная" to AppSurfaceStyle.SOLID,
                                "Дымка" to AppSurfaceStyle.FROSTED,
                                "Стекло" to AppSurfaceStyle.GLASS
                            )
                            val selectedSurfaceIndex = surfaceOptions.indexOfFirst { it.second == uiState.preferences.surfaceStyle }.coerceAtLeast(0)
                            IosSegmentedControl(
                                items = surfaceOptions.map { it.first },
                                selectedIndex = selectedSurfaceIndex,
                                onItemSelected = { index ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onSurfaceStyleChanged(surfaceOptions[index].second)
                                }
                            )
                        }
                    }

                    SettingsDivider()
                    SettingsSwitchRow(
                        label = "Показывать перерывы",
                        checked = uiState.preferences.showBreaks,
                        onCheckedChange = { viewModel.onToggleShowBreaks(it) }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        label = "Полоса прогресса",
                        checked = uiState.preferences.showProgressBar,
                        onCheckedChange = { viewModel.onToggleShowProgressBar(it) }
                    )
                }
            }

            // 3. Уведомления и напоминания
            item(key = "section_notifications") {
                SettingsSection(title = "УВЕДОМЛЕНИЯ И НАПОМИНАНИЯ") {
                    SettingsSwitchRow(
                        label = "Уведомления",
                        checked = uiState.preferences.notificationsEnabled,
                        onCheckedChange = { viewModel.onToggleNotifications(it) }
                    )

                    if (uiState.preferences.notificationsEnabled) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                            SettingsDivider()
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                AppNoticeBanner(
                                    icon = Icons.Rounded.WarningAmber,
                                    title = "Нет разрешения на уведомления",
                                    subtitle = "Разрешите показ уведомлений, чтобы вовремя получать напоминания",
                                    accentColor = IosOrange,
                                    actionLabel = "Разрешить",
                                    onActionClick = {
                                        if (NotificationScheduler.shouldOpenNotificationSettingsInsteadOfPrompt(context)) {
                                            NotificationScheduler.openAppNotificationSettings(context)
                                        } else {
                                            NotificationScheduler.markNotificationPermissionRequested(context)
                                            lastPromptLaunchAtMs = System.currentTimeMillis()
                                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        }
                                    }
                                )
                            }
                        }

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExact) {
                            SettingsDivider()
                            Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                AppNoticeBanner(
                                    icon = Icons.Rounded.WarningAmber,
                                    title = "Нет разрешения на точные будильники",
                                    subtitle = "Без него Android может задерживать напоминания о занятиях",
                                    accentColor = IosOrange,
                                    actionLabel = "Разрешить",
                                    onActionClick = {
                                        try {
                                            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                                data = Uri.parse("package:${context.packageName}")
                                            }
                                            context.startActivity(intent)
                                        } catch (_: Exception) {}
                                    }
                                )
                            }
                        }

                        SettingsDivider()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Напоминать до начала",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val minutesOptions = listOf(5, 10, 15, 30)
                            val selectedMinIndex = minutesOptions.indexOf(uiState.preferences.notifyMinutesBefore).let { if (it >= 0) it else 1 }
                            IosSegmentedControl(
                                items = listOf("5 мин", "10 мин", "15 мин", "30 мин"),
                                selectedIndex = selectedMinIndex,
                                onItemSelected = { index ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onNotifyMinutesBeforeChanged(minutesOptions[index])
                                }
                            )
                        }

                        SettingsDivider()
                        SettingsSwitchRow(
                            label = "Вечерняя сводка",
                            checked = uiState.preferences.eveningSummaryEnabled,
                            onCheckedChange = { viewModel.onToggleEveningSummary(it) },
                            trailingBadge = if (uiState.preferences.eveningSummaryEnabled) uiState.preferences.eveningSummaryTime else null,
                            onTrailingBadgeClick = { showEveningTimeDialog = true }
                        )

                        SettingsDivider()
                        SettingsSwitchRow(
                            label = "Утренние задачи",
                            checked = uiState.preferences.taskRemindersEnabled,
                            onCheckedChange = { viewModel.onToggleTaskReminders(it) },
                            trailingBadge = if (uiState.preferences.taskRemindersEnabled) uiState.preferences.taskRemindersTime else null,
                            onTrailingBadgeClick = { showMorningTaskTimeDialog = true }
                        )

                        SettingsDivider()
                        val activeReminderCount = uiState.preferences.regularReminders.count { it.isEnabled }
                        SettingsButtonRow(
                            icon = Icons.Rounded.Notifications,
                            label = "Регулярные напоминания",
                            sublabel = if (activeReminderCount > 0) "Активно: $activeReminderCount" else null,
                            iconTint = IosBlue,
                            onClick = { showRhythmSheet = true }
                        )
                    }
                }
            }

            // 3b. Центр уведомлений и журнал событий
            item(key = "section_notification_log") {
                SettingsSection(title = "ЖУРНАЛ УВЕДОМЛЕНИЙ И ИЗМЕНЕНИЙ") {
                    if (onOpenNotificationCenter != null) {
                        SettingsButtonRow(
                            icon = Icons.Rounded.History,
                            label = "Центр событий и журнал",
                            sublabel = if (unreadNotificationsCount > 0) {
                                "Новых: $unreadNotificationsCount"
                            } else {
                                "История уведомлений и действий"
                            },
                            iconTint = IosBlue,
                            onClick = { onOpenNotificationCenter() }
                        )
                        SettingsDivider()
                    }
                    SettingsSwitchRow(
                        label = "Вести журнал событий",
                        checked = uiState.preferences.notificationLogEnabled,
                        onCheckedChange = { viewModel.onToggleNotificationLogEnabled(it) }
                    )
                    if (uiState.preferences.notificationLogEnabled) {
                        SettingsDivider()
                        SettingsSwitchRow(
                            label = "Уведомления и напоминания",
                            checked = uiState.preferences.logSystemNotifications,
                            onCheckedChange = { viewModel.onToggleLogSystemNotifications(it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            label = "Изменения пользователя",
                            checked = uiState.preferences.logUserChanges,
                            onCheckedChange = { viewModel.onToggleLogUserChanges(it) }
                        )
                        SettingsDivider()
                        SettingsSwitchRow(
                            label = "События обновлений",
                            checked = uiState.preferences.logUpdateNotifications,
                            onCheckedChange = { viewModel.onToggleLogUpdateNotifications(it) }
                        )
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Срок хранения записей",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val retentionOptions = listOf(7, 30, 90, 0)
                            val selectedRetentionIdx = retentionOptions
                                .indexOf(uiState.preferences.notificationLogRetentionDays)
                                .let { if (it >= 0) it else 1 }
                            IosSegmentedControl(
                                items = listOf("7 дн", "30 дн", "90 дн", "Всегда"),
                                selectedIndex = selectedRetentionIdx,
                                onItemSelected = { idx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onNotificationLogRetentionDaysChanged(retentionOptions[idx])
                                }
                            )
                        }
                    }
                }
            }

            // 3c. Автообновления с GitHub
            item(key = "section_updates") {
                val updateStatusText = when (updateState) {
                    is AppUpdateState.Checking -> "Проверка..."
                    is AppUpdateState.Available -> "Доступна ${updateState.info.tagName}"
                    is AppUpdateState.Downloading -> "Загрузка ${updateState.progressPercent}%"
                    is AppUpdateState.ReadyToInstall -> "Готово к установке ${updateState.info.tagName}"
                    is AppUpdateState.InstallPermissionRequired -> "Нужно разрешение на установку"
                    is AppUpdateState.UpToDate -> "Установлена последняя v${BuildConfig.VERSION_NAME}"
                    is AppUpdateState.Error -> "Ошибка проверки"
                    AppUpdateState.Idle -> "Текущая версия v${BuildConfig.VERSION_NAME}"
                }
                val hasUpdate = updateState is AppUpdateState.Available ||
                    updateState is AppUpdateState.ReadyToInstall ||
                    updateState is AppUpdateState.InstallPermissionRequired

                SettingsSection(title = "ОБНОВЛЕНИЯ (GITHUB)") {
                    if (onOpenUpdateSheet != null) {
                        SettingsButtonRow(
                            icon = Icons.Rounded.SystemUpdate,
                            label = if (hasUpdate) "Доступно обновление" else "Проверить обновления",
                            sublabel = updateStatusText,
                            iconTint = if (hasUpdate) IosGreen else IosBlue,
                            onClick = { onOpenUpdateSheet() }
                        )
                        SettingsDivider()
                    }
                    SettingsSwitchRow(
                        label = "Автопроверка обновлений",
                        checked = uiState.preferences.autoUpdateEnabled,
                        onCheckedChange = { viewModel.onToggleAutoUpdate(it) }
                    )
                    if (uiState.preferences.autoUpdateEnabled) {
                        SettingsDivider()
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Частота проверки",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = iosColors.textPrimary
                            )
                            val intervalOptions = listOf(0, 12, 24, 168)
                            val selectedIntervalIdx = intervalOptions
                                .indexOf(uiState.preferences.updateCheckIntervalHours)
                                .let { if (it >= 0) it else 2 }
                            IosSegmentedControl(
                                items = listOf("Запуск", "12 ч", "День", "Неделя"),
                                selectedIndex = selectedIntervalIdx,
                                onItemSelected = { idx ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.onUpdateCheckIntervalChanged(intervalOptions[idx])
                                }
                            )
                        }
                        SettingsDivider()
                        SettingsSwitchRow(
                            label = "Уведомлять о новых версиях",
                            checked = uiState.preferences.notifyOnUpdateAvailable,
                            onCheckedChange = { viewModel.onToggleNotifyOnUpdate(it) }
                        )
                    }
                }
            }

            // 4. Настройка недельного цикла
            item(key = "section_week_cycle") {
                SettingsSection(title = "НЕДЕЛЬНЫЙ ЦИКЛ") {
                    SettingsSwitchRow(
                        label = "Суббота — выходной",
                        checked = uiState.preferences.isSaturdayWeekend,
                        onCheckedChange = { viewModel.onToggleSaturdayWeekend(it) }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        label = "Двухнедельное расписание",
                        checked = uiState.preferences.isTwoWeekCycleEnabled,
                        onCheckedChange = { viewModel.onToggleTwoWeekCycle(it) }
                    )
                    if (uiState.preferences.isTwoWeekCycleEnabled) {
                        SettingsDivider()
                        SettingsRow(
                            label = "Дата начала семестра",
                            value = uiState.preferences.semesterStartDateIso,
                            onClick = {
                                showSemesterDateDialog = true
                            }
                        )
                        SettingsDivider()
                        SettingsButtonRow(
                            icon = Icons.Rounded.SwapHoriz,
                            label = "Поменять текущую неделю",
                            sublabel = if (uiState.preferences.invertWeekCycle) "Инвертировано" else null,
                            iconTint = IosBlue,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.onToggleInvertWeekCycle()
                            }
                        )
                    }
                }
            }

            // 3. ИИ и данные (JSON)
            item(key = "section_ai_json") {
                SettingsSection(title = "ИИ И ДАННЫЕ (JSON)") {
                    SettingsButtonRow(
                        icon = Icons.Rounded.ContentCopy,
                        label = "Скопировать промпт для ИИ",
                        iconTint = IosBlue,
                        onClick = { viewModel.copyAiPrompt(context) }
                    )
                    SettingsDivider()
                    SettingsButtonRow(
                        icon = Icons.Rounded.Download,
                        label = "Импортировать JSON",
                        iconTint = IosBlue,
                        onClick = {
                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            val clipText = clipboard.primaryClip?.getItemAt(0)?.text?.toString() ?: ""
                            viewModel.openImportDialog(clipText)
                        }
                    )
                    SettingsDivider()
                    SettingsButtonRow(
                        icon = Icons.Rounded.Share,
                        label = "Экспортировать JSON",
                        iconTint = IosBlue,
                        onClick = { viewModel.exportSchedule() }
                    )
                    if (undoSnapshot != null) {
                        SettingsDivider()
                        SettingsButtonRow(
                            icon = Icons.AutoMirrored.Rounded.Undo,
                            label = "Отменить: ${undoSnapshot!!.actionLabel}",
                            iconTint = IosBlue,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.restoreLastUndo()
                            }
                        )
                    }
                }
            }

            // 4. Праздники РФ и Каникулы
            item(key = "section_holidays") {
                SettingsSection(title = "ПРАЗДНИКИ И КАНИКУЛЫ") {
                    SettingsSwitchRow(
                        label = "Праздники РФ",
                        checked = uiState.preferences.showRussianHolidays,
                        onCheckedChange = { viewModel.onToggleRussianHolidays(it) }
                    )
                    SettingsDivider()
                    SettingsSwitchRow(
                        label = "Пропускать праздники в задачах",
                        checked = uiState.preferences.skipHolidaysInSmartHomework,
                        onCheckedChange = { viewModel.onToggleSkipHolidaysInHomework(it) }
                    )
                    SettingsDivider()
                    SettingsButtonRow(
                        icon = Icons.Rounded.Add,
                        label = "Добавить каникулы / отпуск",
                        iconTint = IosBlue,
                        onClick = { showAddVacationDialog = true }
                    )
                }
            }

            // List of custom vacations if any
            if (uiState.vacations.isNotEmpty()) {
                item(key = "vacations_header") {
                    Text(
                        text = "ПЕРИОДЫ КАНИКУЛ",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = iosColors.textSecondary,
                        modifier = Modifier.padding(start = 12.dp)
                    )
                }
                items(uiState.vacations, key = { "vac_${it.id}" }) { vac ->
                    val cardShape = RoundedCornerShape(16.dp)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weekFlowCardSurface(
                                shape = cardShape,
                                solidBackground = iosColors.card,
                                solidBorderColor = null,
                                isDark = iosColors.isDark,
                                surfaceStyle = surfaceStyle
                            )
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = vac.title,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = iosColors.textPrimary
                                )
                                Text(
                                    text = "${vac.startDateIso} — ${vac.endDateIso}",
                                    fontSize = 12.sp,
                                    color = iosColors.textSecondary
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IosRed.copy(alpha = if (iosColors.isDark) 0.16f else 0.10f))
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.deleteVacation(vac.id)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Удалить",
                                    tint = IosRed,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Каталог предметов
            item(key = "section_activities_header") {
                val activeProfile = uiState.activePreset.appProfile
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "КАТАЛОГ (${activeProfile.subjectTerm.uppercase()}: ${uiState.activities.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = iosColors.textSecondary
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(IosBlue.copy(alpha = if (iosColors.isDark) 0.18f else 0.11f))
                            .clickable { onAddNewActivity() }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "+ ${activeProfile.subjectTerm}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = IosBlue
                        )
                    }
                }
            }

            items(uiState.activities, key = { "act_${it.id}" }) { act ->
                val actColor = ColorParser.parseHexColor(act.colorHex)
                val cardShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weekFlowCardSurface(
                            shape = cardShape,
                            solidBackground = iosColors.card,
                            solidBorderColor = null,
                            isDark = iosColors.isDark,
                            surfaceStyle = surfaceStyle
                        )
                        .clickable { onEditActivity(act.id) }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(actColor)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = act.name,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = iosColors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = listOfNotNull(
                                        act.shortName.takeIf { it.isNotBlank() },
                                        act.defaultLocation?.takeIf { it.isNotBlank() }
                                    ).joinToString(" • "),
                                    fontSize = 12.sp,
                                    color = iosColors.textSecondary
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(IosRed.copy(alpha = if (iosColors.isDark) 0.16f else 0.10f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.deleteActivity(act.id)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Удалить",
                                tint = IosRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Modal Profile Dialog
    if (showProfileDialog) {
        AlertDialog(
            onDismissRequest = { showProfileDialog = false },
            containerColor = iosColors.card,
            title = { Text("Профиль пресета «${uiState.activePreset.name}»", color = iosColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppProfile.entries.forEach { profile ->
                        val isSelected = uiState.activePreset.appProfile == profile
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) IosBlue.copy(alpha = if (iosColors.isDark) 0.18f else 0.11f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.onProfileChanged(profile)
                                    showProfileDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = profile.title,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) IosBlue else iosColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = IosBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SettingsDialogPillButton(
                    text = "Закрыть",
                    onClick = { showProfileDialog = false }
                )
            }
        )
    }

    // Modal Theme Dialog
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            containerColor = iosColors.card,
            title = { Text("Тема оформления", color = iosColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AppThemeMode.entries.forEach { theme ->
                        val isSelected = uiState.preferences.themeMode == theme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) IosBlue.copy(alpha = if (iosColors.isDark) 0.18f else 0.11f)
                                    else Color.Transparent
                                )
                                .clickable {
                                    viewModel.onThemeChanged(theme)
                                    showThemeDialog = false
                                }
                                .padding(horizontal = 12.dp, vertical = 11.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = theme.displayName,
                                fontSize = 15.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) IosBlue else iosColors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (isSelected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = IosBlue)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SettingsDialogPillButton(
                    text = "Закрыть",
                    onClick = { showThemeDialog = false }
                )
            }
        )
    }

    // Modal Evening Summary Time Wheel Dialog
    if (showEveningTimeDialog) {
        IosWheelTimePickerDialog(
            title = "Время вечерней сводки",
            initialTime = uiState.preferences.eveningSummaryTime,
            onDismiss = { showEveningTimeDialog = false },
            onConfirm = { newTime ->
                viewModel.onEveningSummaryTimeChanged(newTime)
                showEveningTimeDialog = false
            }
        )
    }

    // Modal Morning Task Reminder Time Wheel Dialog
    if (showMorningTaskTimeDialog) {
        IosWheelTimePickerDialog(
            title = "Время напоминания о задачах",
            initialTime = uiState.preferences.taskRemindersTime,
            onDismiss = { showMorningTaskTimeDialog = false },
            onConfirm = { newTime ->
                viewModel.onTaskRemindersTimeChanged(newTime)
                showMorningTaskTimeDialog = false
            }
        )
    }

    // Modal Semester Start Date Calendar Dialog
    if (showSemesterDateDialog) {
        IosCalendarDatePickerDialog(
            title = "Дата начала семестра",
            initialDateIso = uiState.preferences.semesterStartDateIso,
            onDismiss = { showSemesterDateDialog = false },
            onConfirm = { newDateIso ->
                viewModel.onSemesterStartDateChanged(newDateIso)
                showSemesterDateDialog = false
            }
        )
    }

    // Modal Add Vacation Dialog
    if (showAddVacationDialog) {
        var vacTitle by remember { mutableStateOf("Осенние каникулы") }
        var vacStart by remember { mutableStateOf(LocalDate.now().toString()) }
        var vacEnd by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }

        AlertDialog(
            onDismissRequest = { showAddVacationDialog = false },
            containerColor = iosColors.card,
            title = { Text("Добавить каникулы", color = iosColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = vacTitle,
                        onValueChange = { vacTitle = it },
                        label = { Text("Название") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    IosDatePickerButton(
                        label = "Дата начала",
                        dateIso = vacStart,
                        onDateSelected = { vacStart = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    IosDatePickerButton(
                        label = "Дата окончания",
                        dateIso = vacEnd,
                        onDateSelected = { vacEnd = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SettingsDialogPillButton(
                    text = "Сохранить",
                    isPrimary = true,
                    enabled = vacTitle.isNotBlank() && vacStart.isNotBlank() && vacEnd.isNotBlank(),
                    onClick = {
                        if (vacTitle.isNotBlank() && vacStart.isNotBlank() && vacEnd.isNotBlank()) {
                            viewModel.addVacation(vacTitle.trim(), vacStart.trim(), vacEnd.trim())
                            showAddVacationDialog = false
                        }
                    }
                )
            },
            dismissButton = {
                SettingsDialogPillButton(
                    text = "Отмена",
                    onClick = { showAddVacationDialog = false }
                )
            }
        )
    }

    // Modal JSON Import Dialog
    if (uiState.isImportDialogVisible) {
        AlertDialog(
            onDismissRequest = { viewModel.closeImportDialog() },
            containerColor = iosColors.card,
            title = { Text("Импорт расписания", color = iosColors.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = uiState.importInputText,
                        onValueChange = { viewModel.onImportInputChanged(it) },
                        placeholder = { Text("Вставьте JSON или текст от нейросети...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                    )

                    // Validation status preview
                    when (val result = uiState.importValidationResult) {
                        is ValidationResult.Success -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IosGreen.copy(alpha = if (iosColors.isDark) 0.18f else 0.12f))
                                    .padding(10.dp)
                            ) {
                                Column {
                                    Text(
                                        text = "Готово к импорту:",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = IosGreen
                                    )
                                    Text(
                                        text = "Предметов: ${result.activitiesCount}, занятий: ${result.slotsCount}, событий: ${result.eventsCount}, задач: ${result.tasksCount}",
                                        fontSize = 12.sp,
                                        color = iosColors.textPrimary
                                    )
                                }
                            }
                        }
                        is ValidationResult.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(IosRed.copy(alpha = if (iosColors.isDark) 0.18f else 0.12f))
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = result.message,
                                    fontSize = 12.sp,
                                    color = IosRed
                                )
                            }
                        }
                        null -> {}
                    }

                    // Mode selection: Replace vs Merge (borderless tonal rows)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Режим импорта:",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = iosColors.textSecondary
                        )
                        val neutralRowBg = if (iosColors.isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f)
                        val selectedRowBg = IosBlue.copy(alpha = if (iosColors.isDark) 0.18f else 0.11f)
                        listOf(
                            ImportMode.REPLACE to "Заменить всё",
                            ImportMode.MERGE to "Объединить (Upsert)"
                        ).forEach { (mode, label) ->
                            val isSelected = uiState.selectedImportMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) selectedRowBg else neutralRowBg)
                                    .clickable { viewModel.setImportMode(mode) }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) IosBlue else iosColors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = IosBlue,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                SettingsDialogPillButton(
                    text = "Импортировать",
                    isPrimary = true,
                    enabled = uiState.importValidationResult is ValidationResult.Success,
                    onClick = { viewModel.executeImport() }
                )
            },
            dismissButton = {
                SettingsDialogPillButton(
                    text = "Отмена",
                    onClick = { viewModel.closeImportDialog() }
                )
            }
        )
    }
}

@Composable
private fun SettingsDialogPillButton(
    text: String,
    onClick: () -> Unit,
    isPrimary: Boolean = false,
    enabled: Boolean = true
) {
    val iosColors = LocalIosColors.current
    val bgColor = when {
        isPrimary && enabled -> IosBlue
        isPrimary -> IosBlue.copy(alpha = if (iosColors.isDark) 0.30f else 0.35f)
        iosColors.isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.Black.copy(alpha = 0.055f)
    }
    val textColor = when {
        isPrimary && enabled -> Color.White
        isPrimary -> Color.White.copy(alpha = 0.6f)
        else -> iosColors.textPrimary
    }

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .clickable(enabled = enabled) { onClick() }
            .padding(horizontal = 16.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor
        )
    }
}

@Composable
fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val iosColors = LocalIosColors.current
    val surfaceStyle = LocalAppSurfaceStyle.current
    val sectionShape = RoundedCornerShape(16.dp)

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = title,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = iosColors.textSecondary,
            modifier = Modifier.padding(start = 12.dp)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weekFlowCardSurface(
                    shape = sectionShape,
                    solidBackground = iosColors.card,
                    solidBorderColor = null,
                    isDark = iosColors.isDark,
                    surfaceStyle = surfaceStyle
                )
        ) {
            Column {
                content()
            }
        }
    }
}

@Composable
fun SettingsRow(
    label: String,
    value: String,
    onClick: () -> Unit
) {
    val iosColors = LocalIosColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            color = iosColors.textPrimary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = value,
                fontSize = 14.sp,
                color = iosColors.textSecondary
            )
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = iosColors.textSecondary.copy(alpha = 0.5f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
fun SettingsButtonRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    iconTint: Color,
    onClick: () -> Unit,
    sublabel: String? = null
) {
    val iosColors = LocalIosColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = if (iosColors.isDark) 0.18f else 0.11f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = iosColors.textPrimary
            )
            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel,
                    fontSize = 12.sp,
                    color = iosColors.textSecondary
                )
            }
        }

        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = iosColors.textSecondary.copy(alpha = 0.5f),
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    sublabel: String? = null,
    trailingBadge: String? = null,
    onTrailingBadgeClick: (() -> Unit)? = null
) {
    val iosColors = LocalIosColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = iosColors.textPrimary
            )
            if (!sublabel.isNullOrBlank()) {
                Text(
                    text = sublabel,
                    fontSize = 12.sp,
                    color = iosColors.textSecondary
                )
            }
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (!trailingBadge.isNullOrBlank() && onTrailingBadgeClick != null) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(IosBlue.copy(alpha = if (iosColors.isDark) 0.18f else 0.11f))
                        .clickable { onTrailingBadgeClick() }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = trailingBadge,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IosBlue
                    )
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = iosSwitchColors()
            )
        }
    }
}

@Composable
fun SettingsDivider() {
    val iosColors = LocalIosColors.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(0.5.dp)
            .background(iosColors.separator)
    )
}
