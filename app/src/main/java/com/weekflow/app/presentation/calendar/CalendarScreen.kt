package com.weekflow.app.presentation.calendar

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.weekflow.app.core.designsystem.IosBlue
import com.weekflow.app.core.designsystem.IosRed
import com.weekflow.app.core.designsystem.LocalBottomBarOverlayPadding
import com.weekflow.app.core.designsystem.LocalIosColors
import com.weekflow.app.core.designsystem.components.FocusTimerDialog
import com.weekflow.app.core.designsystem.components.IosSegmentedControl
import com.weekflow.app.core.designsystem.components.LessonSlotCard
import com.weekflow.app.core.designsystem.components.TaskItemRow
import com.weekflow.app.core.designsystem.components.WeekStripHeader
import com.weekflow.app.core.designsystem.components.WorkoutPlayerSheet
import com.weekflow.app.core.localization.LocalAppProfile
import com.weekflow.app.core.util.ColorParser
import com.weekflow.app.core.util.DateTimeUtils
import com.weekflow.app.domain.model.CalendarEvent
import com.weekflow.app.domain.model.EventRepeatType
import com.weekflow.app.domain.model.ScheduleTimelineItem
import com.weekflow.app.domain.model.ScheduleViewMode
import com.weekflow.app.domain.model.Task
import com.weekflow.app.domain.usecase.CalendarDayUiModel
import com.weekflow.app.presentation.calendar.components.EventsTimelineGridView
import com.weekflow.app.presentation.calendar.components.EventsWeekTableView
import com.weekflow.app.presentation.editors.PresetManagerSheet
import com.weekflow.app.presentation.schedule.AllDayEventCard
import com.weekflow.app.presentation.schedule.BreakWindowCard
import com.weekflow.app.presentation.schedule.TimedEventCard
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    viewModel: CalendarViewModel,
    onAddNewEvent: (dateIso: String) -> Unit,
    onEditEvent: (CalendarEvent) -> Unit,
    onEditSlot: (slotId: String, dateIso: String) -> Unit,
    onAddNewTaskForSlot: (activityId: String, slotId: String, referenceDate: LocalDate) -> Unit,
    onEditTask: (Task) -> Unit = {},
    onEditTaskDirect: ((Task) -> Unit)? = null,
    onPostponeTask: ((Task) -> Unit)? = null,
    onAddNewEventWithTime: (dateIso: String, startTime: String?, endTime: String?, isAllDay: Boolean) -> Unit = { dateIso, _, _, _ ->
        onAddNewEvent(dateIso)
    },
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val iosColors = LocalIosColors.current
    val appProfile = uiState.activePreset.appProfile
    val haptic = LocalHapticFeedback.current
    var isMonthExpanded by remember { mutableStateOf(true) }
    var showPresetSheet by remember { mutableStateOf(false) }
    var focusTimerTitle by remember { mutableStateOf<String?>(null) }
    var activeSessionSlotId by remember { mutableStateOf<String?>(null) }

    val presetColor = ColorParser.parseHexColor(uiState.activePreset.colorHex)
    val activityMap = remember(uiState.allActivities) {
        uiState.allActivities.associateBy { it.id }
    }
    val calendarViewMode = uiState.preferences.calendarViewMode
    val showTodayPill = !uiState.isToday || uiState.currentYearMonth != YearMonth.now()

    if (showPresetSheet) {
        PresetManagerSheet(
            presets = uiState.allPresets,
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

    focusTimerTitle?.let { title ->
        FocusTimerDialog(
            initialTitle = title,
            onDismiss = { focusTimerTitle = null },
            onSessionCompleted = { mins -> viewModel.recordFocusSession(mins) }
        )
    }

    CompositionLocalProvider(LocalAppProfile provides appProfile) {
    if (appProfile.supportsWorkouts) {
        activeSessionSlotId?.let { slotId ->
            val details = uiState.selectedDaySchedule?.timelineItems
                ?.filterIsInstance<ScheduleTimelineItem.Lesson>()
                ?.firstOrNull { it.details.slot.id == slotId }?.details
            if (details != null) {
                WorkoutPlayerSheet(
                    sessionTitle = details.activity.name,
                    sessionSubtitle = "${details.slot.startTime} – ${details.slot.endTime}" +
                        (details.slot.customLocation?.takeIf { it.isNotBlank() }?.let { " • $it" } ?: ""),
                    accentColor = ColorParser.parseHexColor(details.activity.colorHex),
                    initialItems = details.slot.sessionItems,
                    onUpdateItems = { updatedItems ->
                        viewModel.updateSlotSessionItems(details.slot, updatedItems)
                    },
                    onSessionCompleted = { mins -> viewModel.recordFocusSession(mins) },
                    onDismiss = { activeSessionSlotId = null }
                )
            } else {
                activeSessionSlotId = null
            }
        }
    } else if (activeSessionSlotId != null) {
        activeSessionSlotId = null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = iosColors.background,
        contentWindowInsets = WindowInsets.statusBars,
        topBar = {
            TopAppBar(
                windowInsets = TopAppBarDefaults.windowInsets,
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = DateTimeUtils.formatMonthYearHeader(uiState.currentYearMonth.atDay(1)),
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = iosColors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Box(
                            modifier = Modifier
                                .widthIn(max = 135.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(presetColor.copy(alpha = 0.14f))
                                .border(
                                    BorderStroke(1.dp, presetColor.copy(alpha = 0.4f)),
                                    RoundedCornerShape(10.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    showPresetSheet = true
                                }
                                .padding(horizontal = 7.dp, vertical = 2.5.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(text = uiState.activePreset.iconEmoji, fontSize = 11.sp)
                                Text(
                                    text = uiState.activePreset.name,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = presetColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Icon(
                                    imageVector = Icons.Rounded.KeyboardArrowDown,
                                    contentDescription = "Выбрать пресет",
                                    tint = presetColor,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                    }
                },
                actions = {
                    val isDayList = calendarViewMode == ScheduleViewMode.DAY_LIST
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isDayList) viewModel.onPreviousMonth() else viewModel.onPreviousWeek()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = if (isDayList) "Предыдущий месяц" else "Предыдущая неделя",
                            tint = IosBlue
                        )
                    }

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (isDayList) viewModel.onNextMonth() else viewModel.onNextWeek()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = if (isDayList) "Следующий месяц" else "Следующая неделя",
                            tint = IosBlue
                        )
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onAddNewEvent(uiState.selectedDate.toString())
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(IosBlue),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Добавить событие",
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = iosColors.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
        ) {
            // Segmented mode switcher: День / Таблица / Сетка
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                IosSegmentedControl(
                    items = listOf("День", "Таблица", "Сетка"),
                    selectedIndex = when (calendarViewMode) {
                        ScheduleViewMode.DAY_LIST -> 0
                        ScheduleViewMode.WEEK_TABLE_GRID -> 1
                        ScheduleViewMode.TIMELINE_GRID -> 2
                    },
                    onItemSelected = { idx ->
                        val mode = when (idx) {
                            1 -> ScheduleViewMode.WEEK_TABLE_GRID
                            2 -> ScheduleViewMode.TIMELINE_GRID
                            else -> ScheduleViewMode.DAY_LIST
                        }
                        viewModel.setCalendarViewMode(mode)
                    }
                )
            }

            if (calendarViewMode != ScheduleViewMode.DAY_LIST) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = DateTimeUtils.formatWeekRange(uiState.weekDays),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = iosColors.textSecondary
                    )
                    if (showTodayPill) {
                        TodayPillButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.goToToday()
                            }
                        )
                    }
                }
            }

            when (calendarViewMode) {
                ScheduleViewMode.WEEK_TABLE_GRID -> {
                    EventsWeekTableView(
                        weekDays = uiState.weekDays,
                        occurrences = uiState.weekEventOccurrences,
                        onEditEvent = onEditEvent,
                        onAddEventWithTime = onAddNewEventWithTime,
                        onMoveEventOccurrence = { occ, newDateIso, newStartTime, newEndTime, newIsAllDay ->
                            viewModel.moveEventOccurrence(occ, newDateIso, newStartTime, newEndTime, newIsAllDay)
                        },
                        onDateClick = { date ->
                            viewModel.onDateSelected(date)
                            viewModel.setCalendarViewMode(ScheduleViewMode.DAY_LIST)
                        },
                        isSaturdayWeekend = uiState.preferences.isSaturdayWeekend
                    )
                }

                ScheduleViewMode.TIMELINE_GRID -> {
                    val weekDayIndicators = remember(uiState.weekDays, uiState.weekEventOccurrences) {
                        val occurrencesByDate = uiState.weekEventOccurrences.groupBy { it.occurrenceDate }
                        uiState.weekDays.associate { day ->
                            day to occurrencesByDate[day].orEmpty().map { it.event.colorHex }.distinct()
                        }
                    }
                    val weekTaskCountsByDate = remember(uiState.weekDays, uiState.weekDayTaskCounts) {
                        uiState.weekDays.mapNotNull { day ->
                            uiState.weekDayTaskCounts[day.toString()]?.let { day to it }
                        }.toMap()
                    }

                    WeekStripHeader(
                        selectedDate = uiState.selectedDate,
                        weekDays = uiState.weekDays,
                        dayIndicators = weekDayIndicators,
                        onDateSelected = { date -> viewModel.onDateSelected(date) },
                        isSaturdayWeekend = uiState.preferences.isSaturdayWeekend,
                        taskCountsByDate = weekTaskCountsByDate,
                        onPreviousWeek = { viewModel.onPreviousWeek() },
                        onNextWeek = { viewModel.onNextWeek() }
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    EventsTimelineGridView(
                        selectedDate = uiState.selectedDate,
                        occurrences = uiState.weekEventOccurrences,
                        onEditEvent = onEditEvent,
                        onAddEventWithTime = onAddNewEventWithTime,
                        onMoveEventOccurrence = { occ, newDateIso, newStartTime, newEndTime, newIsAllDay ->
                            viewModel.moveEventOccurrence(occ, newDateIso, newStartTime, newEndTime, newIsAllDay)
                        }
                    )
                }

                ScheduleViewMode.DAY_LIST -> {
                    CalendarDayListBody(
                        uiState = uiState,
                        activityMap = activityMap,
                        isMonthExpanded = isMonthExpanded,
                        showTodayPill = showTodayPill,
                        onSetMonthExpanded = { isMonthExpanded = it },
                        viewModel = viewModel,
                        onEditEvent = onEditEvent,
                        onEditSlot = onEditSlot,
                        onAddNewTaskForSlot = onAddNewTaskForSlot,
                        onEditTask = onEditTask,
                        onEditTaskDirect = onEditTaskDirect,
                        onPostponeTask = onPostponeTask,
                        onStartFocusTimer = { focusTimerTitle = it },
                        onStartInteractiveSession = if (appProfile.supportsWorkouts) {
                            { activeSessionSlotId = it }
                        } else null
                    )
                }
            }
        }
    }
    }
}

private fun Modifier.calendarExpandSwipe(
    isMonthExpanded: Boolean,
    thresholdPx: Float,
    haptic: HapticFeedback,
    consumeChange: Boolean = false,
    onSetMonthExpanded: (Boolean) -> Unit
): Modifier = pointerInput(isMonthExpanded) {
    var dragDelta = 0f
    detectVerticalDragGestures(
        onDragStart = { dragDelta = 0f },
        onVerticalDrag = { change, dragAmount ->
            if (consumeChange) change.consume()
            dragDelta += dragAmount
            if (dragDelta < -thresholdPx && isMonthExpanded) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSetMonthExpanded(false)
                dragDelta = 0f
            } else if (dragDelta > thresholdPx && !isMonthExpanded) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSetMonthExpanded(true)
                dragDelta = 0f
            }
        }
    )
}

@Composable
private fun CalendarDayListBody(
    uiState: CalendarUiState,
    activityMap: Map<String, com.weekflow.app.domain.model.Activity>,
    isMonthExpanded: Boolean,
    showTodayPill: Boolean,
    onSetMonthExpanded: (Boolean) -> Unit,
    viewModel: CalendarViewModel,
    onEditEvent: (CalendarEvent) -> Unit,
    onEditSlot: (slotId: String, dateIso: String) -> Unit,
    onAddNewTaskForSlot: (activityId: String, slotId: String, referenceDate: LocalDate) -> Unit,
    onEditTask: (Task) -> Unit,
    onEditTaskDirect: ((Task) -> Unit)? = null,
    onPostponeTask: ((Task) -> Unit)? = null,
    onStartFocusTimer: (String) -> Unit,
    onStartInteractiveSession: ((String) -> Unit)?
) {
    val iosColors = LocalIosColors.current
    val appProfile = LocalAppProfile.current
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс").forEachIndexed { index, day ->
            val isWeekend = index == 6 || (index == 5 && uiState.preferences.isSaturdayWeekend)
            Text(
                text = day,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (isWeekend) IosRed.copy(alpha = 0.8f) else iosColors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f)
            )
        }
    }

    val daysToShow = remember(isMonthExpanded, uiState.monthDays, uiState.selectedDate) {
        if (isMonthExpanded) {
            uiState.monthDays
        } else {
            val chunks = uiState.monthDays.chunked(7)
            chunks.firstOrNull { chunk -> chunk.any { it.date == uiState.selectedDate } }
                ?: chunks.firstOrNull() ?: emptyList()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            .calendarExpandSwipe(isMonthExpanded, 32f, haptic, onSetMonthExpanded = onSetMonthExpanded)
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            userScrollEnabled = false,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            items(daysToShow, key = { it.date.toString() }) { dayModel ->
                CalendarDayCell(
                    day = dayModel,
                    isSelected = dayModel.date == uiState.selectedDate,
                    isSaturdayWeekend = uiState.preferences.isSaturdayWeekend,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.onDateSelected(dayModel.date)
                    }
                )
            }
        }
    }

    val chevronRotation by animateFloatAsState(
        targetValue = if (isMonthExpanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "CalendarHandleChevron"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .calendarExpandSwipe(isMonthExpanded, 20f, haptic, consumeChange = true, onSetMonthExpanded = onSetMonthExpanded)
            .clickable {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSetMonthExpanded(!isMonthExpanded)
            }
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(iosColors.card.copy(alpha = 0.7f))
                .padding(horizontal = 12.dp, vertical = 3.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(28.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(iosColors.textSecondary.copy(alpha = 0.45f))
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = iosColors.textSecondary,
                modifier = Modifier.size(14.dp).rotate(chevronRotation)
            )
        }
    }

    val daySchedule = uiState.selectedDaySchedule
    val visibleTimelineItems = remember(daySchedule, uiState.preferences.showBreaks) {
        val items = daySchedule?.timelineItems ?: emptyList()
        if (uiState.preferences.showBreaks) items else items.filter { it !is ScheduleTimelineItem.BreakWindow }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
            .background(iosColors.card)
    ) {
        // Pinned Day Title header with TodayPillButton so "Сегодня" never scrolls out of sight
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .calendarExpandSwipe(isMonthExpanded, 24f, haptic, onSetMonthExpanded = onSetMonthExpanded)
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = DateTimeUtils.getDayOfWeekFull(uiState.selectedDate.dayOfWeek.value),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = iosColors.textPrimary
                )
                Text(
                    text = DateTimeUtils.formatDateWithDay(uiState.selectedDate),
                    fontSize = 13.sp,
                    color = iosColors.textSecondary
                )
            }

            if (showTodayPill) {
                TodayPillButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.goToToday()
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 0.dp,
                bottom = 16.dp + LocalBottomBarOverlayPadding.current
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (daySchedule != null && daySchedule.holidayOrVacationTitle != null) {
                item(key = "holiday_summary") {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(IosRed.copy(alpha = 0.1f))
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Celebration,
                            contentDescription = null,
                            tint = IosRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = daySchedule.holidayOrVacationTitle,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = IosRed
                        )
                    }
                }
            }

            if (daySchedule != null && daySchedule.allDayEvents.isNotEmpty()) {
                items(daySchedule.allDayEvents, key = { "cal_allday_${it.id}" }) { event ->
                    Box(modifier = Modifier.fillMaxWidth()) {
                        AllDayEventCard(event = event, onClick = { onEditEvent(event) })
                        if (event.repeatType != EventRepeatType.NONE) {
                            Icon(
                                imageVector = Icons.Rounded.Repeat,
                                contentDescription = event.repeatType.displayName,
                                tint = ColorParser.parseHexColor(event.colorHex).copy(alpha = 0.8f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(top = 10.dp, end = 10.dp)
                                    .size(13.dp)
                            )
                        }
                    }
                }
            }

            if (visibleTimelineItems.isNotEmpty()) {
                items(
                    items = visibleTimelineItems,
                    key = { item ->
                        when (item) {
                            is ScheduleTimelineItem.Lesson -> "cal_lesson_${item.details.slot.id}"
                            is ScheduleTimelineItem.BreakWindow -> "cal_break_${item.startTime}_${item.endTime}"
                            is ScheduleTimelineItem.TimedEvent -> "cal_event_${item.event.id}"
                        }
                    }
                ) { item ->
                    when (item) {
                        is ScheduleTimelineItem.Lesson -> {
                            LessonSlotCard(
                                details = item.details,
                                cardStyle = uiState.preferences.cardStyle,
                                cardDensity = uiState.preferences.cardDensity,
                                cornerRadiusDp = uiState.preferences.cornerRadiusDp,
                                showProgressBar = uiState.preferences.showProgressBar,
                                isTwoWeekCycleEnabled = uiState.preferences.isTwoWeekCycleEnabled,
                                isToday = uiState.selectedDate == LocalDate.now(),
                                slotGrade = item.details.slot.gradeForDate(uiState.selectedDate),
                                onCardClick = { onEditSlot(item.details.slot.id, uiState.selectedDate.toString()) },
                                onAddTaskClick = {
                                    onAddNewTaskForSlot(item.details.activity.id, item.details.slot.id, uiState.selectedDate)
                                },
                                onTaskToggle = { viewModel.toggleTask(it) },
                                onTaskClick = onEditTask,
                                onStartFocusTimer = { onStartFocusTimer(item.details.activity.name) },
                                onStartInteractiveSession = onStartInteractiveSession?.let { cb ->
                                    { cb(item.details.slot.id) }
                                }
                            )
                        }
                        is ScheduleTimelineItem.BreakWindow -> BreakWindowCard(breakWindow = item)
                        is ScheduleTimelineItem.TimedEvent -> Box(modifier = Modifier.fillMaxWidth()) {
                            TimedEventCard(
                                event = item.event,
                                onClick = { onEditEvent(item.event) }
                            )
                            if (item.event.repeatType != EventRepeatType.NONE) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = item.event.repeatType.displayName,
                                    tint = ColorParser.parseHexColor(item.event.colorHex).copy(alpha = 0.8f),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(top = 12.dp, end = 12.dp)
                                        .size(13.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (daySchedule != null && daySchedule.unassignedTasks.isNotEmpty()) {
                item(key = "cal_unassigned_header") {
                    Text(
                        text = "ЗАДАЧИ НА ДЕНЬ",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = iosColors.textSecondary,
                        modifier = Modifier.padding(top = 6.dp, start = 4.dp)
                    )
                }
                items(daySchedule.unassignedTasks, key = { "cal_unassigned_${it.id}" }) { task ->
                    TaskItemRow(
                        task = task,
                        linkedActivity = task.linkedActivityId?.let { activityMap[it] },
                        onToggleCompleted = { viewModel.toggleTask(task) },
                        onClick = { onEditTask(task) },
                        onEditClick = { (onEditTaskDirect ?: onEditTask).invoke(task) },
                        onFocusTimerClick = { onStartFocusTimer(task.title) },
                        onPostponeTomorrowClick = {
                            if (onPostponeTask != null) onPostponeTask(task)
                            else viewModel.postponeTaskToTomorrow(task)
                        },
                        onDeleteClick = { viewModel.deleteTask(task.id) },
                        onToggleSubtask = { subId -> viewModel.toggleSubtask(task, subId) }
                    )
                }
            }

            if (daySchedule != null &&
                visibleTimelineItems.isEmpty() &&
                daySchedule.allDayEvents.isEmpty() &&
                daySchedule.unassignedTasks.isEmpty()
            ) {
                item(key = "cal_empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "На этот день событий и ${appProfile.pluralGenitive} нет",
                            fontSize = 14.sp,
                            color = iosColors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(IosBlue.copy(alpha = 0.14f))
            .border(BorderStroke(0.8.dp, IosBlue.copy(alpha = 0.35f)), RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = "Сегодня",
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = IosBlue
        )
    }
}

@Composable
fun CalendarDayCell(
    day: CalendarDayUiModel,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSaturdayWeekend: Boolean = false
) {
    val iosColors = LocalIosColors.current
    val isWeekend = day.date.dayOfWeek.value == 7 || (isSaturdayWeekend && day.date.dayOfWeek.value == 6)

    val textColor = when {
        isSelected -> Color.White
        day.isHoliday -> IosRed
        !day.isCurrentMonth -> iosColors.textSecondary.copy(alpha = 0.35f)
        day.isToday -> IosBlue
        isWeekend -> IosRed.copy(alpha = 0.8f)
        else -> iosColors.textPrimary
    }

    Column(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier.size(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) IosBlue else Color.Transparent),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "${day.date.dayOfMonth}",
                    fontSize = 14.sp,
                    fontWeight = if (isSelected || day.isToday) FontWeight.Bold else FontWeight.Normal,
                    color = textColor
                )
            }

            // Pending tasks count badge on day cell
            if (day.pendingTasksCount > 0) {
                val isOverdueDay = day.date.isBefore(LocalDate.now())
                val badgeBg = when {
                    isOverdueDay -> IosRed
                    isSelected -> Color.White
                    else -> IosBlue
                }
                val badgeTextColor = if (isSelected && !isOverdueDay) IosBlue else Color.White

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(badgeBg)
                        .padding(horizontal = 4.dp, vertical = 0.5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (day.pendingTasksCount > 9) "9+" else "${day.pendingTasksCount}",
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeTextColor
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(2.dp))

        // Mini indicator dots
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(4.dp)
        ) {
            day.dotColorsHex.take(3).forEach { hex ->
                val dotColor = ColorParser.parseHexColor(hex)
                Box(
                    modifier = Modifier
                        .size(3.5.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
        }
    }
}
