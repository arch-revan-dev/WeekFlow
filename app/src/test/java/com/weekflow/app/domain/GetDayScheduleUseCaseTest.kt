package com.weekflow.app.domain

import com.weekflow.app.domain.model.Activity
import com.weekflow.app.domain.model.CalendarEvent
import com.weekflow.app.domain.model.ScheduleTimelineItem
import com.weekflow.app.domain.model.Slot
import com.weekflow.app.domain.model.UserPreferences
import com.weekflow.app.domain.usecase.CalculateWeekCycleUseCase
import com.weekflow.app.domain.usecase.GetDayScheduleUseCase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GetDayScheduleUseCaseTest {

    private val useCase = GetDayScheduleUseCase(CalculateWeekCycleUseCase())
    private val wednesday = LocalDate.of(2026, 11, 18) // DayOfWeek.WEDNESDAY = 3

    @Test
    fun `overlapping long event and shorter lesson do not emit false BreakWindow`() {
        val activity = Activity(id = "act_1", name = "Алгоритмы")
        val longEvent = CalendarEvent(
            id = "evt_1",
            title = "Конференция",
            dateIso = wednesday.toString(),
            startTime = "09:00",
            endTime = "13:00",
            isAllDay = false
        )
        val innerLesson = Slot(
            id = "slot_1",
            activityTypeId = "act_1",
            dayOfWeek = 3,
            startTime = "10:00",
            endTime = "11:00"
        )
        val laterLesson = Slot(
            id = "slot_2",
            activityTypeId = "act_1",
            dayOfWeek = 3,
            startTime = "12:00",
            endTime = "13:00"
        )

        val dayModel = useCase(
            targetDate = wednesday,
            currentTime = null,
            preferences = UserPreferences(showRussianHolidays = false),
            activities = listOf(activity),
            slots = listOf(innerLesson, laterLesson),
            events = listOf(longEvent),
            tasks = emptyList()
        )

        val breaks = dayModel.timelineItems.filterIsInstance<ScheduleTimelineItem.BreakWindow>()
        assertTrue("Expected no BreakWindow during overlapping 09:00-13:00 event", breaks.isEmpty())
    }

    @Test
    fun `gap of at least 25 minutes between sequential lessons emits BreakWindow`() {
        val activity = Activity(id = "act_1", name = "Математика")
        val first = Slot(
            id = "slot_1",
            activityTypeId = "act_1",
            dayOfWeek = 3,
            startTime = "09:00",
            endTime = "10:30"
        )
        val second = Slot(
            id = "slot_2",
            activityTypeId = "act_1",
            dayOfWeek = 3,
            startTime = "11:00",
            endTime = "12:30"
        )

        val dayModel = useCase(
            targetDate = wednesday,
            currentTime = null,
            preferences = UserPreferences(showRussianHolidays = false),
            activities = listOf(activity),
            slots = listOf(first, second),
            events = emptyList(),
            tasks = emptyList()
        )

        val breaks = dayModel.timelineItems.filterIsInstance<ScheduleTimelineItem.BreakWindow>()
        assertEquals(1, breaks.size)
        assertEquals(30L, breaks.first().durationMinutes)
        assertEquals("10:30", breaks.first().startTime)
        assertEquals("11:00", breaks.first().endTime)
    }
}
