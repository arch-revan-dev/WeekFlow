package com.weekflow.app.presentation.navigation

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CalendarViewWeek
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CalendarViewWeek
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.IosGreen
import com.weekflow.app.core.designsystem.LocalAppSurfaceStyle
import com.weekflow.app.core.designsystem.LocalBottomBarOverlayPadding
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.components.AppNoticeBanner
import com.weekflow.app.core.designsystem.components.FocusTimerDialog
import com.weekflow.app.core.localization.LocalAppProfile
import com.weekflow.app.core.notifications.NotificationHelper
import com.weekflow.app.core.notifications.NotificationScheduler
import com.weekflow.app.core.update.AppUpdateState
import com.weekflow.app.core.update.GitHubUpdateManager
import com.weekflow.app.core.util.DateTimeUtils
import com.weekflow.app.domain.model.Activity
import com.weekflow.app.domain.model.AppSurfaceStyle
import com.weekflow.app.domain.model.BottomBarStyle
import com.weekflow.app.domain.model.CalendarEvent
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.weekflow.app.domain.model.Slot
import com.weekflow.app.domain.model.Task
import com.weekflow.app.domain.repository.NotificationLogRepository
import com.weekflow.app.domain.repository.PreferencesRepository
import com.weekflow.app.domain.repository.ScheduleRepository
import com.weekflow.app.domain.usecase.CalculateNextLessonDateUseCase
import com.weekflow.app.domain.usecase.DetectActiveOrRecentActivityUseCase
import com.weekflow.app.presentation.calendar.CalendarScreen
import com.weekflow.app.presentation.calendar.CalendarViewModel
import com.weekflow.app.presentation.editors.ActivityEditorSheet
import com.weekflow.app.presentation.editors.AppUpdateSheet
import com.weekflow.app.presentation.editors.EventEditorSheet
import com.weekflow.app.presentation.editors.NotificationCenterSheet
import com.weekflow.app.presentation.editors.SlotEditorSheet
import com.weekflow.app.presentation.editors.TaskDetailSheet
import com.weekflow.app.presentation.editors.TaskEditorSheet
import com.weekflow.app.presentation.schedule.ScheduleScreen
import com.weekflow.app.presentation.schedule.ScheduleViewModel
import com.weekflow.app.presentation.settings.SettingsScreen
import com.weekflow.app.presentation.settings.SettingsViewModel
import com.weekflow.app.presentation.tasks.TasksScreen
import com.weekflow.app.presentation.tasks.TasksViewModel
import com.weekflow.app.widget.WeekFlowWidgetUpdater
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject
import java.time.LocalDate

enum class NavigationTab(
    val title: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    SCHEDULE("Расписание", Icons.Rounded.CalendarViewWeek, Icons.Outlined.CalendarViewWeek),
    CALENDAR("Календарь", Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    TASKS("Задачи", Icons.Rounded.CheckCircle, Icons.Outlined.CheckCircle),
    SETTINGS("Настройки", Icons.Rounded.Settings, Icons.Outlined.Settings)
}

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data class AddSlot(
        val defaultDayOfWeek: Int,
        val defaultPeriodOrder: Int? = null,
        val defaultStartTime: String? = null,
        val defaultEndTime: String? = null,
        val defaultActivityId: String? = null
    ) : ActiveSheet
    data class EditSlot(
        val slotId: String,
        val dateIso: String,
        val defaultActivityId: String? = null
    ) : ActiveSheet
    data class AddTask(val activityId: String?, val slotId: String?, val date: LocalDate) : ActiveSheet
    data class ViewTask(val taskId: String, val fallbackTask: Task) : ActiveSheet
    data class EditTask(val task: Task) : ActiveSheet
    data class AddEvent(
        val dateIso: String,
        val defaultStartTime: String? = null,
        val defaultEndTime: String? = null,
        val defaultIsAllDay: Boolean = false
    ) : ActiveSheet
    data class EditEvent(val event: CalendarEvent) : ActiveSheet
    data object AddActivity : ActiveSheet
    data class EditActivity(val activityId: String) : ActiveSheet
}

@Composable
fun WeekFlowNavHost(
    modifier: Modifier = Modifier,
    initialAction: String? = null,
    onActionHandled: () -> Unit = {}
) {
    val iosColors = LocalIosColors.current
    val appProfile = LocalAppProfile.current
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val scheduleViewModel: ScheduleViewModel = koinViewModel()
    val calendarViewModel: CalendarViewModel = koinViewModel()
    val tasksViewModel: TasksViewModel = koinViewModel()
    val settingsViewModel: SettingsViewModel = koinViewModel()

    val scheduleRepository: ScheduleRepository = koinInject()
    val preferencesRepository: PreferencesRepository = koinInject()
    val notificationLogRepository: NotificationLogRepository = koinInject()
    val gitHubUpdateManager: GitHubUpdateManager = koinInject()
    val notificationScheduler: NotificationScheduler = koinInject()
    val calculateNextLessonDateUseCase: CalculateNextLessonDateUseCase = koinInject()
    val detectActiveOrRecentActivityUseCase: DetectActiveOrRecentActivityUseCase = koinInject()

    val scheduleUiState by scheduleViewModel.uiState.collectAsState()
    val tasksUiState by tasksViewModel.uiState.collectAsState()
    val updateState by gitHubUpdateManager.state.collectAsState()
    val notificationLogs by notificationLogRepository.getAllLogs().collectAsState(initial = emptyList())
    val unreadNotificationsCount by notificationLogRepository.getUnreadCount().collectAsState(initial = 0)
    val activeAppProfile = scheduleUiState.activePreset.appProfile

    var currentTab by remember { mutableStateOf(NavigationTab.SCHEDULE) }
    var activeSheet by remember { mutableStateOf<ActiveSheet>(ActiveSheet.None) }
    var returnSheetAfterActivity by remember { mutableStateOf<ActiveSheet?>(null) }
    var navFocusTimerTitle by remember { mutableStateOf<String?>(null) }
    var showUpdateSheet by remember { mutableStateOf(false) }
    var showNotificationCenter by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        gitHubUpdateManager.checkIfDue()
    }

    LaunchedEffect(
        scheduleUiState.activePreset.id,
        scheduleUiState.allSlots.size,
        scheduleUiState.allTasks.size,
        scheduleUiState.preferences.isTwoWeekCycleEnabled,
        scheduleUiState.preferences.invertWeekCycle
    ) {
        try {
            WeekFlowWidgetUpdater.forceUpdateAll(context)
        } catch (_: Exception) {}
    }

    LaunchedEffect(initialAction) {
        when (initialAction) {
            "com.weekflow.app.ACTION_ADD_TASK" -> {
                currentTab = NavigationTab.TASKS
                activeSheet = ActiveSheet.AddTask(
                    activityId = null,
                    slotId = null,
                    date = LocalDate.now()
                )
                onActionHandled()
            }
            NotificationHelper.ACTION_OPEN_UPDATE -> {
                showUpdateSheet = true
                if (updateState is AppUpdateState.Idle) {
                    gitHubUpdateManager.checkForUpdates(manual = true)
                }
                onActionHandled()
            }
        }
    }

    fun notifyWidgetUpdate() {
        scope.launch {
            try {
                WeekFlowWidgetUpdater.forceUpdateAll(context)
                notificationScheduler.rescheduleAllNotifications()
            } catch (_: Exception) {}
        }
    }

    fun postponeTaskSmart(task: Task) {
        tasksViewModel.postponeToNextLesson(task) { targetDate, subjectName ->
            val dateLabel = DateTimeUtils.formatDateWithDay(targetDate).lowercase()
            val toastText = if (!subjectName.isNullOrBlank()) {
                "Перенесено на $dateLabel ($subjectName)"
            } else {
                "Перенесено на $dateLabel"
            }
            Toast.makeText(context, toastText, Toast.LENGTH_SHORT).show()
            notifyWidgetUpdate()
        }
    }

    val bottomBarStyle = scheduleUiState.preferences.bottomBarStyle
    val surfaceStyle = LocalAppSurfaceStyle.current
    val isFloatingCapsule = bottomBarStyle != BottomBarStyle.CLASSIC
    val hazeState = rememberHazeState()
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomOverlayPadding = if (isFloatingCapsule) 82.dp + navBarBottomInset else 0.dp

    fun handleQuickAdd() {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        returnSheetAfterActivity = null
        when (currentTab) {
            NavigationTab.SCHEDULE -> {
                activeSheet = ActiveSheet.AddSlot(
                    defaultDayOfWeek = scheduleUiState.selectedDate.dayOfWeek.value
                )
            }
            NavigationTab.CALENDAR -> {
                activeSheet = ActiveSheet.AddEvent(
                    dateIso = calendarViewModel.uiState.value.selectedDate.toString()
                )
            }
            NavigationTab.TASKS -> {
                activeSheet = ActiveSheet.AddTask(
                    activityId = null,
                    slotId = null,
                    date = LocalDate.now()
                )
            }
            NavigationTab.SETTINGS -> {}
        }
    }

    CompositionLocalProvider(
        LocalAppProfile provides activeAppProfile,
        LocalBottomBarOverlayPadding provides bottomOverlayPadding
    ) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = iosColors.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (!isFloatingCapsule) {
                ClassicDockedBottomBar(
                    currentTab = currentTab,
                    surfaceStyle = surfaceStyle,
                    hazeState = hazeState,
                    onSelectTab = { tab ->
                        if (currentTab != tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentTab = tab
                        }
                    }
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = innerPadding.calculateBottomPadding())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .hazeSource(state = hazeState)
            ) {
            Crossfade(targetState = currentTab, label = "TabCrossfade") { tab ->
                when (tab) {
                    NavigationTab.SCHEDULE -> {
                        ScheduleScreen(
                            viewModel = scheduleViewModel,
                            onAddNewSlot = { day ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddSlot(defaultDayOfWeek = day)
                            },
                            onAddNewSlotWithPeriod = { day, periodOrder ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddSlot(
                                    defaultDayOfWeek = day,
                                    defaultPeriodOrder = periodOrder
                                )
                            },
                            onAddNewSlotWithTime = { day, startTime, endTime ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddSlot(
                                    defaultDayOfWeek = day,
                                    defaultStartTime = startTime,
                                    defaultEndTime = endTime
                                )
                            },
                            onEditSlot = { slotId, dateIso ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditSlot(slotId, dateIso)
                            },
                            onAddNewTaskForSlot = { actId, slotId, date ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddTask(actId, slotId, date)
                            },
                            onEditTask = { task ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.ViewTask(task.id, task)
                            },
                            onEditTaskDirect = { task ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditTask(task)
                            },
                            onPostponeTask = { task ->
                                postponeTaskSmart(task)
                            },
                            onAddNewEvent = { dateIso ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddEvent(dateIso)
                            },
                            onEditEvent = { event ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditEvent(event)
                            },
                            unreadNotificationsCount = unreadNotificationsCount,
                            onOpenNotificationCenter = { showNotificationCenter = true }
                        )
                    }
                    NavigationTab.CALENDAR -> {
                        CalendarScreen(
                            viewModel = calendarViewModel,
                            onAddNewEvent = { dateIso ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddEvent(dateIso)
                            },
                            onAddNewEventWithTime = { dateIso, startTime, endTime, isAllDay ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddEvent(
                                    dateIso = dateIso,
                                    defaultStartTime = startTime,
                                    defaultEndTime = endTime,
                                    defaultIsAllDay = isAllDay
                                )
                            },
                            onEditEvent = { event ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditEvent(event)
                            },
                            onEditSlot = { slotId, dateIso ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditSlot(slotId, dateIso)
                            },
                            onAddNewTaskForSlot = { actId, slotId, date ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddTask(actId, slotId, date)
                            },
                            onEditTask = { task ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.ViewTask(task.id, task)
                            },
                            onEditTaskDirect = { task ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditTask(task)
                            },
                            onPostponeTask = { task ->
                                postponeTaskSmart(task)
                            }
                        )
                    }
                    NavigationTab.TASKS -> {
                        TasksScreen(
                            viewModel = tasksViewModel,
                            onAddNewTask = {
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddTask(null, null, LocalDate.now())
                            },
                            onViewTask = { task ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.ViewTask(task.id, task)
                            },
                            onEditTask = { task ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditTask(task)
                            },
                            unreadNotificationsCount = unreadNotificationsCount,
                            onOpenNotificationCenter = { showNotificationCenter = true }
                        )
                    }
                    NavigationTab.SETTINGS -> {
                        SettingsScreen(
                            viewModel = settingsViewModel,
                            onAddNewActivity = {
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.AddActivity
                            },
                            onEditActivity = { actId ->
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.EditActivity(actId)
                            },
                            unreadNotificationsCount = unreadNotificationsCount,
                            updateState = updateState,
                            onOpenNotificationCenter = { showNotificationCenter = true },
                            onOpenUpdateSheet = {
                                showUpdateSheet = true
                                if (updateState is AppUpdateState.Idle ||
                                    updateState is AppUpdateState.UpToDate ||
                                    updateState is AppUpdateState.Error
                                ) {
                                    gitHubUpdateManager.checkForUpdates(manual = true)
                                }
                            }
                        )
                    }
                }
            }
            } // end hazeSource content Box

            val availableUpdate = (updateState as? AppUpdateState.Available)
                ?.takeIf { !it.bannerDismissed && !showUpdateSheet }

            AnimatedVisibility(
                visible = availableUpdate != null,
                enter = fadeIn() + scaleIn(initialScale = 0.96f),
                exit = fadeOut() + scaleOut(targetScale = 0.96f),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(
                        start = 16.dp,
                        end = 16.dp,
                        bottom = if (isFloatingCapsule) 84.dp + navBarBottomInset else 12.dp
                    )
            ) {
                availableUpdate?.let { avail ->
                    val highlight = avail.info.microChangelog.firstOrNull()
                        ?: "Доступна новая версия с улучшениями"
                    AppNoticeBanner(
                        icon = Icons.Rounded.SystemUpdate,
                        title = "Доступно обновление ${avail.info.tagName}",
                        subtitle = highlight,
                        accentColor = IosGreen,
                        actionLabel = "Что нового",
                        onActionClick = { showUpdateSheet = true },
                        onClick = { showUpdateSheet = true },
                        onDismissClick = { gitHubUpdateManager.dismissBanner() }
                    )
                }
            }

            if (isFloatingCapsule) {
                FloatingCapsuleBottomBar(
                    currentTab = currentTab,
                    surfaceStyle = surfaceStyle,
                    showQuickAdd = bottomBarStyle == BottomBarStyle.PILL_FAB,
                    hazeState = hazeState,
                    onSelectTab = { tab ->
                        if (currentTab != tab) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentTab = tab
                        }
                    },
                    onQuickAdd = ::handleQuickAdd,
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // Active Bottom Sheets
        val currentPresetId = scheduleUiState.activePreset.id
        when (val sheet = activeSheet) {
            is ActiveSheet.AddSlot -> {
                SlotEditorSheet(
                    initialSlot = null,
                    defaultDayOfWeek = sheet.defaultDayOfWeek,
                    defaultPeriodOrder = sheet.defaultPeriodOrder,
                    defaultStartTime = sheet.defaultStartTime,
                    defaultEndTime = sheet.defaultEndTime,
                    defaultActivityId = sheet.defaultActivityId,
                    activities = scheduleUiState.allActivities,
                    existingSlots = scheduleUiState.allSlots,
                    isTwoWeekCycleEnabled = scheduleUiState.preferences.isTwoWeekCycleEnabled,
                    presetId = currentPresetId,
                    onDismiss = {
                        returnSheetAfterActivity = null
                        activeSheet = ActiveSheet.None
                    },
                    onSave = { slot ->
                        scope.launch {
                            scheduleRepository.upsertSlot(slot)
                            notifyWidgetUpdate()
                        }
                    },
                    onAddNewActivityRequest = {
                        returnSheetAfterActivity = sheet
                        activeSheet = ActiveSheet.AddActivity
                    },
                    onEditActivityRequest = { actId ->
                        returnSheetAfterActivity = sheet
                        activeSheet = ActiveSheet.EditActivity(actId)
                    }
                )
            }
            is ActiveSheet.EditSlot -> {
                val slot = scheduleUiState.rawAllSlots.firstOrNull { it.id == sheet.slotId }
                if (slot != null) {
                    val slotActivities = scheduleUiState.rawAllActivities.filter { it.presetId == slot.presetId }
                    val slotSlots = scheduleUiState.rawAllSlots.filter { it.presetId == slot.presetId }
                    val slotProfile = scheduleUiState.allPresets.firstOrNull { it.id == slot.presetId }?.appProfile
                        ?: activeAppProfile
                    CompositionLocalProvider(LocalAppProfile provides slotProfile) {
                        SlotEditorSheet(
                            initialSlot = slot,
                            defaultDayOfWeek = slot.dayOfWeek,
                            defaultActivityId = sheet.defaultActivityId,
                            targetDateIso = sheet.dateIso,
                            activities = slotActivities,
                            existingSlots = slotSlots,
                            isTwoWeekCycleEnabled = scheduleUiState.preferences.isTwoWeekCycleEnabled,
                            presetId = slot.presetId,
                            onDismiss = {
                                returnSheetAfterActivity = null
                                activeSheet = ActiveSheet.None
                            },
                            onSave = { updatedSlot ->
                                scope.launch {
                                    scheduleRepository.upsertSlot(updatedSlot)
                                    notifyWidgetUpdate()
                                }
                            },
                            onDelete = { slotId ->
                                scope.launch {
                                    scheduleRepository.deleteSlot(slotId)
                                    notifyWidgetUpdate()
                                }
                            },
                            onAddNewActivityRequest = {
                                returnSheetAfterActivity = sheet
                                activeSheet = ActiveSheet.AddActivity
                            },
                            onEditActivityRequest = { actId ->
                                returnSheetAfterActivity = sheet
                                activeSheet = ActiveSheet.EditActivity(actId)
                            }
                        )
                    }
                }
            }
            is ActiveSheet.AddTask -> {
                TaskEditorSheet(
                    initialTask = null,
                    initialActivityId = sheet.activityId,
                    initialSlotId = sheet.slotId,
                    referenceDate = sheet.date,
                    activities = scheduleUiState.allActivities,
                    allSlots = scheduleUiState.allSlots,
                    vacations = scheduleUiState.allVacations,
                    preferences = scheduleUiState.preferences,
                    calculateNextLessonDateUseCase = calculateNextLessonDateUseCase,
                    detectActiveOrRecentActivityUseCase = detectActiveOrRecentActivityUseCase,
                    presetId = currentPresetId,
                    onDismiss = {
                        returnSheetAfterActivity = null
                        activeSheet = ActiveSheet.None
                    },
                    onAddNewActivityRequest = {
                        returnSheetAfterActivity = sheet
                        activeSheet = ActiveSheet.AddActivity
                    },
                    onSave = { task ->
                        scope.launch {
                            scheduleRepository.upsertTask(task)
                            notifyWidgetUpdate()
                        }
                    }
                )
            }
            is ActiveSheet.ViewTask -> {
                val liveTask = tasksUiState.rawAllTasks.firstOrNull { it.id == sheet.taskId }
                    ?: scheduleUiState.allTasks.firstOrNull { it.id == sheet.taskId }
                    ?: sheet.fallbackTask
                val linkedAct = liveTask.linkedActivityId?.let { actId ->
                    scheduleUiState.rawAllActivities.firstOrNull { it.id == actId }
                }
                TaskDetailSheet(
                    task = liveTask,
                    linkedActivity = linkedAct,
                    onDismiss = {
                        returnSheetAfterActivity = null
                        activeSheet = ActiveSheet.None
                    },
                    onEditClick = {
                        activeSheet = ActiveSheet.EditTask(liveTask)
                    },
                    onToggleCompleted = {
                        scope.launch {
                            scheduleRepository.toggleTaskCompleted(liveTask.id, !liveTask.isCompleted)
                            notifyWidgetUpdate()
                        }
                    },
                    onUpdateTask = { updatedTask ->
                        scope.launch {
                            scheduleRepository.upsertTask(updatedTask)
                            notifyWidgetUpdate()
                        }
                    },
                    onDeleteTask = {
                        scope.launch {
                            scheduleRepository.deleteTask(liveTask.id)
                            notifyWidgetUpdate()
                        }
                        activeSheet = ActiveSheet.None
                    },
                    onPostponeNextLesson = {
                        postponeTaskSmart(liveTask)
                    },
                    onStartFocusTimer = { title ->
                        activeSheet = ActiveSheet.None
                        navFocusTimerTitle = title
                    }
                )
            }
            is ActiveSheet.EditTask -> {
                val taskPresetId = sheet.task.presetId.ifBlank { currentPresetId }
                val taskActivities = scheduleUiState.rawAllActivities.filter { it.presetId == taskPresetId }
                val taskSlots = scheduleUiState.rawAllSlots.filter { it.presetId == taskPresetId }
                TaskEditorSheet(
                    initialTask = sheet.task,
                    initialActivityId = sheet.task.linkedActivityId,
                    initialSlotId = sheet.task.linkedSlotId,
                    referenceDate = sheet.task.parseDueDate() ?: LocalDate.now(),
                    activities = taskActivities.ifEmpty { scheduleUiState.allActivities },
                    allSlots = taskSlots.ifEmpty { scheduleUiState.allSlots },
                    vacations = scheduleUiState.allVacations,
                    preferences = scheduleUiState.preferences,
                    calculateNextLessonDateUseCase = calculateNextLessonDateUseCase,
                    detectActiveOrRecentActivityUseCase = detectActiveOrRecentActivityUseCase,
                    presetId = taskPresetId,
                    onDismiss = {
                        returnSheetAfterActivity = null
                        activeSheet = ActiveSheet.None
                    },
                    onAddNewActivityRequest = {
                        returnSheetAfterActivity = sheet
                        activeSheet = ActiveSheet.AddActivity
                    },
                    onSave = { task ->
                        scope.launch {
                            scheduleRepository.upsertTask(task)
                            notifyWidgetUpdate()
                        }
                    },
                    onDelete = { taskId ->
                        scope.launch {
                            scheduleRepository.deleteTask(taskId)
                            notifyWidgetUpdate()
                        }
                    }
                )
            }
            is ActiveSheet.AddEvent -> {
                EventEditorSheet(
                    initialEvent = null,
                    defaultDateIso = sheet.dateIso,
                    presetId = currentPresetId,
                    defaultStartTime = sheet.defaultStartTime,
                    defaultEndTime = sheet.defaultEndTime,
                    defaultIsAllDay = sheet.defaultIsAllDay,
                    onDismiss = { activeSheet = ActiveSheet.None },
                    onSave = { event ->
                        scope.launch {
                            scheduleRepository.upsertEvent(event)
                            notifyWidgetUpdate()
                        }
                    }
                )
            }
            is ActiveSheet.EditEvent -> {
                EventEditorSheet(
                    initialEvent = sheet.event,
                    defaultDateIso = sheet.event.dateIso,
                    presetId = sheet.event.presetId.ifBlank { currentPresetId },
                    onDismiss = { activeSheet = ActiveSheet.None },
                    onSave = { event ->
                        scope.launch {
                            scheduleRepository.upsertEvent(event)
                            notifyWidgetUpdate()
                        }
                    },
                    onDelete = { eventId ->
                        scope.launch {
                            scheduleRepository.deleteEvent(eventId)
                            notifyWidgetUpdate()
                        }
                    }
                )
            }
            is ActiveSheet.AddActivity -> {
                ActivityEditorSheet(
                    initialActivity = null,
                    presetId = currentPresetId,
                    onDismiss = {
                        val parent = returnSheetAfterActivity
                        returnSheetAfterActivity = null
                        activeSheet = parent ?: ActiveSheet.None
                    },
                    onSave = { act ->
                        scope.launch {
                            scheduleRepository.upsertActivity(act)
                            notifyWidgetUpdate()
                        }
                        val parent = returnSheetAfterActivity
                        returnSheetAfterActivity = null
                        activeSheet = when (parent) {
                            is ActiveSheet.AddSlot -> parent.copy(defaultActivityId = act.id)
                            is ActiveSheet.EditSlot -> parent.copy(defaultActivityId = act.id)
                            is ActiveSheet.AddTask -> parent.copy(activityId = act.id)
                            is ActiveSheet.EditTask -> parent.copy(task = parent.task.copy(linkedActivityId = act.id))
                            else -> ActiveSheet.None
                        }
                    }
                )
            }
            is ActiveSheet.EditActivity -> {
                val act = scheduleUiState.rawAllActivities.firstOrNull { it.id == sheet.activityId }
                if (act != null) {
                    ActivityEditorSheet(
                        initialActivity = act,
                        presetId = act.presetId,
                        onDismiss = {
                            val parent = returnSheetAfterActivity
                            returnSheetAfterActivity = null
                            activeSheet = parent ?: ActiveSheet.None
                        },
                        onSave = { updatedAct ->
                            scope.launch {
                                scheduleRepository.upsertActivity(updatedAct)
                                notifyWidgetUpdate()
                            }
                            val parent = returnSheetAfterActivity
                            returnSheetAfterActivity = null
                            activeSheet = parent ?: ActiveSheet.None
                        },
                        onDelete = { actId ->
                            scope.launch {
                                scheduleRepository.deleteActivity(actId)
                                notifyWidgetUpdate()
                            }
                            val parent = returnSheetAfterActivity
                            returnSheetAfterActivity = null
                            activeSheet = parent ?: ActiveSheet.None
                        }
                    )
                }
            }
            ActiveSheet.None -> {}
        }

        navFocusTimerTitle?.let { timerTitle ->
            FocusTimerDialog(
                initialTitle = timerTitle,
                onDismiss = { navFocusTimerTitle = null },
                onSessionCompleted = { mins ->
                    tasksViewModel.recordFocusSession(mins)
                }
            )
        }

        if (showUpdateSheet) {
            AppUpdateSheet(
                updateState = updateState,
                currentVersion = gitHubUpdateManager.currentVersionName,
                onCheckNow = { gitHubUpdateManager.checkForUpdates(manual = true) },
                onDownloadAndInstall = { info -> gitHubUpdateManager.downloadAndInstall(info) },
                onRetryInstall = { gitHubUpdateManager.retryInstallIfReady() },
                onOpenInstallPermission = { gitHubUpdateManager.openInstallPermissionSettings() },
                onOpenReleasePage = { url -> gitHubUpdateManager.openReleaseInBrowser(url) },
                onSkipVersion = { version ->
                    gitHubUpdateManager.skipVersion(version)
                    showUpdateSheet = false
                },
                onDismiss = { showUpdateSheet = false }
            )
        }

        if (showNotificationCenter) {
            NotificationCenterSheet(
                logs = notificationLogs,
                preferences = scheduleUiState.preferences,
                onMarkRead = { id ->
                    scope.launch { notificationLogRepository.markRead(id) }
                },
                onMarkAllRead = {
                    scope.launch { notificationLogRepository.markAllRead() }
                },
                onDeleteEntry = { id ->
                    scope.launch { notificationLogRepository.deleteById(id) }
                },
                onClearAll = {
                    scope.launch { notificationLogRepository.clearAll() }
                },
                onOpenUpdateSheet = {
                    showNotificationCenter = false
                    showUpdateSheet = true
                    if (updateState is AppUpdateState.Idle) {
                        gitHubUpdateManager.checkForUpdates(manual = true)
                    }
                },
                onToggleLogEnabled = { enabled ->
                    scope.launch { preferencesRepository.updateNotificationLogEnabled(enabled) }
                },
                onToggleLogSystem = { enabled ->
                    scope.launch { preferencesRepository.updateLogSystemNotifications(enabled) }
                },
                onToggleLogUserChanges = { enabled ->
                    scope.launch { preferencesRepository.updateLogUserChanges(enabled) }
                },
                onToggleLogUpdates = { enabled ->
                    scope.launch { preferencesRepository.updateLogUpdateNotifications(enabled) }
                },
                onChangeRetentionDays = { days ->
                    scope.launch { preferencesRepository.updateNotificationLogRetentionDays(days) }
                },
                onDismiss = { showNotificationCenter = false }
            )
        }
    }
    }
}

@Composable
private fun ClassicDockedBottomBar(
    currentTab: NavigationTab,
    surfaceStyle: AppSurfaceStyle,
    hazeState: HazeState,
    onSelectTab: (NavigationTab) -> Unit
) {
    val iosColors = LocalIosColors.current
    val useBlur = surfaceStyle != AppSurfaceStyle.SOLID

    val blurModifier = if (useBlur) {
        val tintColor = when {
            surfaceStyle == AppSurfaceStyle.GLASS && iosColors.isDark -> Color(0xFF14161D).copy(alpha = 0.68f)
            surfaceStyle == AppSurfaceStyle.GLASS -> Color(0xFFFFFFFF).copy(alpha = 0.72f)
            iosColors.isDark -> Color(0xFF15161A).copy(alpha = 0.78f)
            else -> Color(0xFFF7F8FB).copy(alpha = 0.82f)
        }
        Modifier.hazeEffect(
            state = hazeState,
            style = HazeStyle(
                backgroundColor = iosColors.card,
                tint = HazeTint(tintColor),
                blurRadius = if (surfaceStyle == AppSurfaceStyle.GLASS) 24.dp else 18.dp,
                noiseFactor = 0.03f
            )
        )
    } else {
        Modifier.background(iosColors.card.copy(alpha = 0.96f))
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent,
        shadowElevation = if (useBlur) 0.dp else 4.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(blurModifier)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.5.dp)
                    .background(
                        if (useBlur && iosColors.isDark) Color.White.copy(alpha = 0.10f)
                        else iosColors.separator.copy(alpha = 0.5f)
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                NavigationTab.entries.forEach { tab ->
                    val isSelected = tab == currentTab
                    val interactionSource = remember { MutableInteractionSource() }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = null
                            ) { onSelectTab(tab) }
                            .padding(vertical = 3.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(width = 44.dp, height = 24.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) IosBlue.copy(alpha = 0.15f)
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title,
                                tint = if (isSelected) IosBlue else iosColors.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                        Text(
                            text = tab.title,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (isSelected) IosBlue else iosColors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating pill navigation bar hovering directly over edge-to-edge scrolling content,
 * supporting real GPU backdrop blur (via Haze) when Frosted or Glass surface style is enabled,
 * and an optional context-aware circular quick-add button ("Капсула +").
 */
@Composable
private fun FloatingCapsuleBottomBar(
    currentTab: NavigationTab,
    surfaceStyle: AppSurfaceStyle,
    showQuickAdd: Boolean,
    hazeState: HazeState,
    onSelectTab: (NavigationTab) -> Unit,
    onQuickAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val iosColors = LocalIosColors.current
    val isDark = iosColors.isDark
    val tabs = NavigationTab.entries
    val selectedIndex = tabs.indexOf(currentTab).coerceAtLeast(0)
    val capsuleShape = RoundedCornerShape(28.dp)
    val innerPillShape = RoundedCornerShape(23.dp)

    val useBlur = surfaceStyle != AppSurfaceStyle.SOLID
    val capsuleBlurStyle = remember(surfaceStyle, isDark, iosColors.card) {
        val tint = when {
            surfaceStyle == AppSurfaceStyle.GLASS && isDark -> Color(0xFF191C24).copy(alpha = 0.58f)
            surfaceStyle == AppSurfaceStyle.GLASS && !isDark -> Color(0xFFFFFFFF).copy(alpha = 0.64f)
            isDark -> Color(0xFF15161B).copy(alpha = 0.72f)
            else -> Color(0xFFF8F9FC).copy(alpha = 0.78f)
        }
        HazeStyle(
            backgroundColor = if (isDark) Color(0xFF14151A) else Color(0xFFF6F7FA),
            tint = HazeTint(tint),
            blurRadius = if (surfaceStyle == AppSurfaceStyle.GLASS) 26.dp else 20.dp,
            noiseFactor = if (surfaceStyle == AppSurfaceStyle.GLASS) 0.045f else 0.03f
        )
    }

    val capsuleRim = when {
        surfaceStyle == AppSurfaceStyle.GLASS && isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
        )
        surfaceStyle == AppSurfaceStyle.GLASS && !isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.96f), Color.Black.copy(alpha = 0.08f))
        )
        surfaceStyle == AppSurfaceStyle.FROSTED && isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.13f), Color.White.copy(alpha = 0.04f))
        )
        surfaceStyle == AppSurfaceStyle.FROSTED && !isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.90f), Color.Black.copy(alpha = 0.07f))
        )
        isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.04f))
        )
        else -> Brush.verticalGradient(
            listOf(Color.Black.copy(alpha = 0.06f), Color.Black.copy(alpha = 0.08f))
        )
    }

    val activePillFill = when {
        surfaceStyle == AppSurfaceStyle.GLASS && isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.07f))
        )
        surfaceStyle == AppSurfaceStyle.GLASS && !isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.94f), IosBlue.copy(alpha = 0.10f))
        )
        surfaceStyle == AppSurfaceStyle.FROSTED && isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.08f))
        )
        surfaceStyle == AppSurfaceStyle.FROSTED && !isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.88f), Color(0xFFEBF2FF).copy(alpha = 0.85f))
        )
        isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.White.copy(alpha = 0.10f))
        )
        else -> Brush.verticalGradient(
            listOf(IosBlue.copy(alpha = 0.11f), IosBlue.copy(alpha = 0.11f))
        )
    }

    val activePillRim = when {
        surfaceStyle == AppSurfaceStyle.GLASS && isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.04f))
        )
        surfaceStyle == AppSurfaceStyle.GLASS && !isDark -> Brush.verticalGradient(
            listOf(Color.White, IosBlue.copy(alpha = 0.16f))
        )
        isDark -> Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.10f), Color.Transparent)
        )
        else -> Brush.verticalGradient(
            listOf(IosBlue.copy(alpha = 0.14f), IosBlue.copy(alpha = 0.06f))
        )
    }

    val topSheenOverlay = if (surfaceStyle == AppSurfaceStyle.GLASS) {
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(Color.White.copy(alpha = 0.08f), Color.Transparent)
            } else {
                listOf(Color.White.copy(alpha = 0.42f), Color.Transparent)
            }
        )
    } else null

    val solidCapsuleBg = if (isDark) Color(0xFF1A1B20) else Color(0xFFFFFFFF)
    val showFabNow = showQuickAdd && currentTab != NavigationTab.SETTINGS

    Row(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .shadow(
                    elevation = if (isDark) 16.dp else 10.dp,
                    shape = capsuleShape,
                    ambientColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.14f),
                    spotColor = Color.Black.copy(alpha = if (isDark) 0.60f else 0.16f)
                )
                .clip(capsuleShape)
                .then(
                    if (useBlur) Modifier.hazeEffect(state = hazeState, style = capsuleBlurStyle)
                    else Modifier.background(solidCapsuleBg)
                )
                .then(if (topSheenOverlay != null) Modifier.background(topSheenOverlay) else Modifier)
                .border(
                    width = if (surfaceStyle == AppSurfaceStyle.GLASS) 0.85.dp else 0.6.dp,
                    brush = capsuleRim,
                    shape = capsuleShape
                )
                .padding(4.dp)
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val slotWidth = maxWidth / tabs.size
                val pillOffsetX by animateDpAsState(
                    targetValue = slotWidth * selectedIndex,
                    animationSpec = spring(
                        dampingRatio = 0.80f,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "CapsulePillOffset"
                )

                // Sliding selection pill
                Box(
                    modifier = Modifier
                        .offset(x = pillOffsetX)
                        .width(slotWidth)
                        .fillMaxHeight()
                        .clip(innerPillShape)
                        .background(activePillFill)
                        .border(width = 0.6.dp, brush = activePillRim, shape = innerPillShape)
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == currentTab
                        val interactionSource = remember { MutableInteractionSource() }
                        val iconScale by animateFloatAsState(
                            targetValue = if (isSelected) 1.07f else 0.96f,
                            animationSpec = spring(
                                dampingRatio = 0.65f,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "CapsuleIconScale"
                        )
                        val contentColor by animateColorAsState(
                            targetValue = if (isSelected) IosBlue else iosColors.textSecondary,
                            animationSpec = tween(durationMillis = 160),
                            label = "CapsuleContentColor"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) { onSelectTab(tab) },
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = tab.title,
                                tint = contentColor,
                                modifier = Modifier
                                    .size(20.dp)
                                    .graphicsLayer(
                                        scaleX = iconScale,
                                        scaleY = iconScale
                                    )
                            )
                            Spacer(modifier = Modifier.height(1.5.dp))
                            Text(
                                text = tab.title,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showFabNow,
            enter = fadeIn(tween(180)) + scaleIn(initialScale = 0.8f, animationSpec = spring(dampingRatio = 0.72f)),
            exit = fadeOut(tween(140)) + scaleOut(targetScale = 0.8f)
        ) {
            val fabInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .shadow(
                        elevation = if (isDark) 16.dp else 10.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.14f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.60f else 0.16f)
                    )
                    .clip(CircleShape)
                    .then(
                        if (useBlur) Modifier.hazeEffect(state = hazeState, style = capsuleBlurStyle)
                        else Modifier.background(IosBlue)
                    )
                    .then(if (topSheenOverlay != null) Modifier.background(topSheenOverlay) else Modifier)
                    .then(
                        if (useBlur) {
                            Modifier.border(
                                width = if (surfaceStyle == AppSurfaceStyle.GLASS) 0.85.dp else 0.6.dp,
                                brush = capsuleRim,
                                shape = CircleShape
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        interactionSource = fabInteraction,
                        indication = null
                    ) { onQuickAdd() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Добавить",
                    tint = if (useBlur) IosBlue else Color.White,
                    modifier = Modifier.size(25.dp)
                )
            }
        }
    }
}
