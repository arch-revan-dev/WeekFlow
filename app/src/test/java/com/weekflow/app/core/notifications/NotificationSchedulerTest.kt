package com.weekflow.app.core.notifications

import com.weekflow.app.domain.model.RegularReminder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

class NotificationSchedulerTest {

    @Test
    fun `computeLessonReminderTrigger crosses midnight to previous day without wrapping forward`() {
        val targetDate = LocalDate.of(2026, 11, 18)
        val startTime = LocalTime.of(0, 10)

        val trigger = NotificationScheduler.computeLessonReminderTrigger(
            targetDate = targetDate,
            startTime = startTime,
            minutesBefore = 15
        )

        assertEquals(LocalDateTime.of(2026, 11, 17, 23, 55), trigger)
    }

    @Test
    fun `computeLessonReminderTrigger keeps same day for regular daytime slots`() {
        val targetDate = LocalDate.of(2026, 11, 18)
        val startTime = LocalTime.of(8, 30)

        val trigger = NotificationScheduler.computeLessonReminderTrigger(
            targetDate = targetDate,
            startTime = startTime,
            minutesBefore = 15
        )

        assertEquals(LocalDateTime.of(2026, 11, 18, 8, 15), trigger)
    }

    @Test
    fun `computeNextTrigger schedules next interval step inside active window`() {
        val reminder = RegularReminder(
            id = "rem-1",
            title = "Вода",
            isEnabled = true,
            isIntervalMode = true,
            intervalMinutes = 60,
            startTime = "09:00",
            endTime = "21:00",
            daysOfWeek = listOf(1, 2, 3, 4, 5, 6, 7)
        )
        val now = LocalDateTime.of(2026, 11, 18, 10, 20)

        val next = NotificationScheduler.computeNextTrigger(reminder, now)
        assertNotNull(next)
        assertEquals(LocalDateTime.of(2026, 11, 18, 11, 0), next)
    }
}
