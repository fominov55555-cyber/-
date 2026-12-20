package com.example.data

import com.example.data.model.BellSlotEntity
import com.example.data.model.DayLabels
import com.example.data.model.LessonEntity
import com.example.data.model.ResolvedLesson
import com.example.data.model.ScheduleSnapshot
import com.example.data.model.ScheduleStatus
import java.util.Calendar
import java.util.TimeZone

/**
 * Расчёт текущего состояния фиксированного расписания по системному времени.
 */
object ScheduleCalculator {

    fun calculate(
        nowMillis: Long,
        allLessons: List<LessonEntity> = FixedSchedule8V.lessons,
        bellSlots: List<BellSlotEntity> = FixedSchedule8V.bellSlots,
        timeZone: TimeZone = TimeZone.getDefault(),
    ): ScheduleSnapshot {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        val isoDay = calendarDayToIso(cal.get(Calendar.DAY_OF_WEEK))
        val minutesNow = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val secondsIntoDayMillis =
            (cal.get(Calendar.HOUR_OF_DAY) * 3600L +
                cal.get(Calendar.MINUTE) * 60L +
                cal.get(Calendar.SECOND)) * 1000L +
                cal.get(Calendar.MILLISECOND)
        val startOfTodayMillis = nowMillis - secondsIntoDayMillis

        val slotMap = bellSlots.associateBy { it.lessonNumber }
        val todayLessons = resolveLessonsForDay(isoDay, allLessons, slotMap)
        val totalTodayCount = todayLessons.size

        if (todayLessons.isEmpty()) {
            val nextDayInfo = findNextSchoolDay(isoDay, allLessons, slotMap)
            val nextDayLabel = nextDayInfo?.let { dayDisplayLabel(it.daysAhead, it.isoDay) }
            val nextTargetMillis = nextDayInfo?.lessons?.firstOrNull()?.let { first ->
                startOfTodayMillis + nextDayInfo.daysAhead * DAY_MILLIS + first.startMinutes * MINUTE_MILLIS
            }
            return ScheduleSnapshot(
                timestampMillis = nowMillis,
                currentDayOfWeek = isoDay,
                currentMinutes = minutesNow,
                status = ScheduleStatus.EmptyDay(nextDayInfo?.isoDay, nextDayLabel),
                todayLessons = emptyList(),
                upcomingLessons = nextDayInfo?.lessons ?: emptyList(),
                showingNextDay = nextDayInfo != null,
                upcomingHeaderDayLabel = nextDayLabel ?: "Расписание",
                progressFraction = 0f,
                targetEpochMillis = nextTargetMillis,
                remainingMillis = nextTargetMillis?.let { (it - nowMillis).coerceAtLeast(0L) },
                completedCount = 0,
                totalTodayCount = 0,
            )
        }

        val currentLesson = todayLessons.firstOrNull {
            val startMs = startOfTodayMillis + it.startMinutes * MINUTE_MILLIS
            val endMs = startOfTodayMillis + it.endMinutes * MINUTE_MILLIS
            nowMillis in startMs until endMs
        }

        if (currentLesson != null) {
            val startMs = startOfTodayMillis + currentLesson.startMinutes * MINUTE_MILLIS
            val endMs = startOfTodayMillis + currentLesson.endMinutes * MINUTE_MILLIS
            val progress = ((nowMillis - startMs).toFloat() / (endMs - startMs).coerceAtLeast(1L))
                .coerceIn(0f, 1f)
            val upcoming = todayLessons.filter { it.startMinutes >= currentLesson.endMinutes }
            val completed = todayLessons.count { it.endMinutes <= currentLesson.startMinutes }
            return ScheduleSnapshot(
                timestampMillis = nowMillis,
                currentDayOfWeek = isoDay,
                currentMinutes = minutesNow,
                status = ScheduleStatus.InLesson(currentLesson),
                todayLessons = todayLessons,
                upcomingLessons = upcoming,
                showingNextDay = false,
                upcomingHeaderDayLabel = "Далее сегодня",
                progressFraction = progress,
                targetEpochMillis = endMs,
                remainingMillis = (endMs - nowMillis).coerceAtLeast(0L),
                completedCount = completed,
                totalTodayCount = totalTodayCount,
            )
        }

        val nextToday = todayLessons.firstOrNull {
            startOfTodayMillis + it.startMinutes * MINUTE_MILLIS > nowMillis
        }

        if (nextToday != null) {
            val prevToday = todayLessons.lastOrNull {
                startOfTodayMillis + it.endMinutes * MINUTE_MILLIS <= nowMillis
            }
            val nextStartMs = startOfTodayMillis + nextToday.startMinutes * MINUTE_MILLIS
            val status: ScheduleStatus
            val progress: Float
            if (prevToday != null) {
                val breakStartMs = startOfTodayMillis + prevToday.endMinutes * MINUTE_MILLIS
                progress = ((nowMillis - breakStartMs).toFloat() /
                    (nextStartMs - breakStartMs).coerceAtLeast(1L)).coerceIn(0f, 1f)
                status = ScheduleStatus.InBreak(next = nextToday, previous = prevToday)
            } else {
                val leadWindowMs = 60L * MINUTE_MILLIS
                val leadStartMs = nextStartMs - leadWindowMs
                progress = ((nowMillis - leadStartMs).toFloat() / leadWindowMs).coerceIn(0f, 1f)
                status = ScheduleStatus.BeforeFirstLesson(first = nextToday)
            }
            val upcoming = todayLessons.filter { it.startMinutes >= nextToday.startMinutes }
            val completed = todayLessons.count {
                startOfTodayMillis + it.endMinutes * MINUTE_MILLIS <= nowMillis
            }
            return ScheduleSnapshot(
                timestampMillis = nowMillis,
                currentDayOfWeek = isoDay,
                currentMinutes = minutesNow,
                status = status,
                todayLessons = todayLessons,
                upcomingLessons = upcoming,
                showingNextDay = false,
                upcomingHeaderDayLabel = "Сегодня",
                progressFraction = progress,
                targetEpochMillis = nextStartMs,
                remainingMillis = (nextStartMs - nowMillis).coerceAtLeast(0L),
                completedCount = completed,
                totalTodayCount = totalTodayCount,
            )
        }

        val nextDayInfo = findNextSchoolDay(isoDay, allLessons, slotMap)
        val nextDayLabel = nextDayInfo?.let { dayDisplayLabel(it.daysAhead, it.isoDay) }
        val nextTargetMillis = nextDayInfo?.lessons?.firstOrNull()?.let { first ->
            startOfTodayMillis + nextDayInfo.daysAhead * DAY_MILLIS + first.startMinutes * MINUTE_MILLIS
        }
        return ScheduleSnapshot(
            timestampMillis = nowMillis,
            currentDayOfWeek = isoDay,
            currentMinutes = minutesNow,
            status = ScheduleStatus.AfterSchool(nextDayInfo?.isoDay, nextDayLabel),
            todayLessons = todayLessons,
            upcomingLessons = nextDayInfo?.lessons ?: emptyList(),
            showingNextDay = nextDayInfo != null,
            upcomingHeaderDayLabel = nextDayLabel ?: "Завтра",
            progressFraction = 1f,
            targetEpochMillis = nextTargetMillis,
            remainingMillis = nextTargetMillis?.let { (it - nowMillis).coerceAtLeast(0L) },
            completedCount = totalTodayCount,
            totalTodayCount = totalTodayCount,
        )
    }

    fun resolveLessonsForDay(
        dayOfWeek: Int,
        allLessons: List<LessonEntity>,
        slotMap: Map<Int, BellSlotEntity>,
    ): List<ResolvedLesson> {
        return allLessons
            .filter { it.dayOfWeek == dayOfWeek }
            .sortedBy { it.lessonNumber }
            .map { lesson ->
                val slot = slotMap[lesson.lessonNumber]
                val start = slot?.startMinutes ?: (8 * 60 + (lesson.lessonNumber - 1) * 60)
                val end = slot?.endMinutes ?: (start + 40)
                ResolvedLesson(
                    lesson = lesson,
                    startMinutes = start,
                    endMinutes = if (end > start) end else start + 40,
                )
            }
    }

    fun calendarDayToIso(calendarDayOfWeek: Int): Int = when (calendarDayOfWeek) {
        Calendar.MONDAY -> 1
        Calendar.TUESDAY -> 2
        Calendar.WEDNESDAY -> 3
        Calendar.THURSDAY -> 4
        Calendar.FRIDAY -> 5
        Calendar.SATURDAY -> 6
        Calendar.SUNDAY -> 7
        else -> 1
    }

    private data class NextDayResult(
        val daysAhead: Int,
        val isoDay: Int,
        val lessons: List<ResolvedLesson>,
    )

    private fun findNextSchoolDay(
        startIsoDay: Int,
        allLessons: List<LessonEntity>,
        slotMap: Map<Int, BellSlotEntity>,
    ): NextDayResult? {
        for (offset in 1..7) {
            val dayIso = ((startIsoDay - 1 + offset) % 7) + 1
            val dayLessons = resolveLessonsForDay(dayIso, allLessons, slotMap)
            if (dayLessons.isNotEmpty()) {
                return NextDayResult(offset, dayIso, dayLessons)
            }
        }
        return null
    }

    private fun dayDisplayLabel(daysAhead: Int, isoDay: Int): String = when (daysAhead) {
        1 -> "Завтра (${DayLabels.short(isoDay)})"
        else -> DayLabels.full(isoDay)
    }

    private const val MINUTE_MILLIS = 60_000L
    private const val DAY_MILLIS = 86_400_000L
}
