package com.example

import com.example.data.FixedSchedule8V
import com.example.data.ScheduleCalculator
import com.example.data.model.ScheduleStatus
import com.example.data.model.SubgroupFilter
import com.example.data.model.displayRoom
import com.example.data.model.displaySubject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class ScheduleCalculatorTest {

    private val utc = TimeZone.getTimeZone("UTC")

    private fun timeOn(year: Int, monthZeroBased: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance(utc).apply {
            set(year, monthZeroBased, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun mondayStartsAtLessonTwoWithChemistry() {
        // 2026-12-21 is Monday
        val now = timeOn(2026, Calendar.DECEMBER, 21, 9, 10)
        val snapshot = ScheduleCalculator.calculate(nowMillis = now, timeZone = utc)
        assertTrue(snapshot.status is ScheduleStatus.InLesson)
        val current = (snapshot.status as ScheduleStatus.InLesson).current
        assertEquals("Химия", current.lesson.subject)
        assertEquals("321", current.lesson.room)
        assertEquals(6, snapshot.upcomingLessons.size)
        assertEquals("ОБЗР", snapshot.upcomingLessons.first().lesson.subject)
        assertEquals(30 * 60_000L, snapshot.remainingMillis)
    }

    @Test
    fun tuesdaySixthLessonFiltersSubgroups() {
        // 2026-12-22 is Tuesday
        val now = timeOn(2026, Calendar.DECEMBER, 22, 13, 15)
        val snapshot = ScheduleCalculator.calculate(nowMillis = now, timeZone = utc)
        assertTrue(snapshot.status is ScheduleStatus.InLesson)
        val lesson = (snapshot.status as ScheduleStatus.InLesson).current.lesson
        assertEquals("Английский язык — Половина 1", lesson.displaySubject(SubgroupFilter.HALF_1))
        assertEquals("312", lesson.displayRoom(SubgroupFilter.HALF_1))
        assertEquals("Информатика и ИКТ — Половина 2", lesson.displaySubject(SubgroupFilter.HALF_2))
        assertEquals("112", lesson.displayRoom(SubgroupFilter.HALF_2))
    }

    @Test
    fun fridayCountsAllEightLessonsAndRollsOverToMonday() {
        // 2026-12-25 is Friday
        val now = timeOn(2026, Calendar.DECEMBER, 25, 16, 0)
        val snapshot = ScheduleCalculator.calculate(nowMillis = now, timeZone = utc)
        assertTrue(snapshot.status is ScheduleStatus.AfterSchool)
        assertEquals(8, snapshot.totalTodayCount)
        assertTrue(snapshot.showingNextDay)
        assertEquals("Понедельник", snapshot.upcomingHeaderDayLabel)
        assertEquals("Химия", snapshot.upcomingLessons.first().lesson.subject)
        assertEquals(36, FixedSchedule8V.lessons.size)
    }
}
