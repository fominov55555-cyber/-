package com.example.data.model

/**
 * Учебный урок. Для деления на подгруппы в [subgroup] указывается 1 или 2,
 * а 0 означает общий урок для всего класса.
 */
data class LessonPart(
    val subgroup: Int, // 1 = Половина 1, 2 = Половина 2
    val subject: String,
    val shortSubject: String,
    val teacher: String,
    val room: String,
)

data class LessonEntity(
    val id: Int,
    val dayOfWeek: Int, // 1 = Пн .. 7 = Вс
    val lessonNumber: Int,
    val subject: String,
    val room: String = "",
    val teacher: String = "",
    val colorIndex: Int = 0,
    val parts: List<LessonPart> = emptyList(),
)

data class BellSlotEntity(
    val lessonNumber: Int,
    val startMinutes: Int,
    val endMinutes: Int,
)

enum class SubgroupFilter(val id: Int, val label: String) {
    ALL(0, "Обе половины"),
    HALF_1(1, "Половина 1"),
    HALF_2(2, "Половина 2");

    companion object {
        fun fromId(id: Int): SubgroupFilter =
            entries.firstOrNull { it.id == id } ?: ALL
    }
}

enum class WidgetThemeStyle(val id: Int, val label: String) {
    DARK_OBSIDIAN(0, "Тёмный"),
    LIGHT_PORCELAIN(1, "Светлый"),
    INDIGO_NIGHT(2, "Индиго"),
    EMERALD_GLASS(3, "Изумруд");

    companion object {
        fun fromId(id: Int): WidgetThemeStyle =
            entries.firstOrNull { it.id == id } ?: DARK_OBSIDIAN
    }
}

data class WidgetPreferences(
    val themeStyle: WidgetThemeStyle = WidgetThemeStyle.DARK_OBSIDIAN,
    val showRoom: Boolean = true,
    val showTeacher: Boolean = false,
    val showCountdown: Boolean = true,
    val upcomingLimit: Int = 3,
    val subgroupFilter: SubgroupFilter = SubgroupFilter.ALL,
)

data class ResolvedLesson(
    val lesson: LessonEntity,
    val startMinutes: Int,
    val endMinutes: Int,
) {
    val durationMinutes: Int get() = (endMinutes - startMinutes).coerceAtLeast(1)
}

fun LessonEntity.displaySubject(filter: SubgroupFilter): String {
    if (parts.isEmpty()) return subject
    return when (filter) {
        SubgroupFilter.HALF_1 -> parts.firstOrNull { it.subgroup == 1 }?.subject ?: subject
        SubgroupFilter.HALF_2 -> parts.firstOrNull { it.subgroup == 2 }?.subject ?: subject
        SubgroupFilter.ALL -> subject
    }
}

fun LessonEntity.displayRoom(filter: SubgroupFilter): String {
    if (parts.isEmpty()) return room
    return when (filter) {
        SubgroupFilter.HALF_1 -> parts.firstOrNull { it.subgroup == 1 }?.room ?: room
        SubgroupFilter.HALF_2 -> parts.firstOrNull { it.subgroup == 2 }?.room ?: room
        SubgroupFilter.ALL -> room
    }
}

fun LessonEntity.displayTeacher(filter: SubgroupFilter): String {
    if (parts.isEmpty()) return teacher
    return when (filter) {
        SubgroupFilter.HALF_1 -> parts.firstOrNull { it.subgroup == 1 }?.teacher ?: teacher
        SubgroupFilter.HALF_2 -> parts.firstOrNull { it.subgroup == 2 }?.teacher ?: teacher
        SubgroupFilter.ALL -> teacher
    }
}

sealed interface ScheduleStatus {
    data class InLesson(val current: ResolvedLesson) : ScheduleStatus
    data class InBreak(val next: ResolvedLesson, val previous: ResolvedLesson?) : ScheduleStatus
    data class BeforeFirstLesson(val first: ResolvedLesson) : ScheduleStatus
    data class AfterSchool(val nextDayOfWeek: Int?, val nextDayLabel: String?) : ScheduleStatus
    data class EmptyDay(val nextDayOfWeek: Int?, val nextDayLabel: String?) : ScheduleStatus
}

data class ScheduleSnapshot(
    val timestampMillis: Long,
    val currentDayOfWeek: Int,
    val currentMinutes: Int,
    val status: ScheduleStatus,
    val todayLessons: List<ResolvedLesson>,
    val upcomingLessons: List<ResolvedLesson>,
    val showingNextDay: Boolean,
    val upcomingHeaderDayLabel: String,
    val progressFraction: Float,
    val targetEpochMillis: Long?,
    val remainingMillis: Long?,
    val completedCount: Int,
    val totalTodayCount: Int,
)

object DayLabels {
    val shortNames = listOf("Пн", "Вт", "Ср", "Чт", "Пт", "Сб", "Вс")
    val fullNames = listOf(
        "Понедельник",
        "Вторник",
        "Среда",
        "Четверг",
        "Пятница",
        "Суббота",
        "Воскресенье",
    )

    fun short(dayOfWeek: Int): String = shortNames.getOrElse(dayOfWeek - 1) { "Пн" }
    fun full(dayOfWeek: Int): String = fullNames.getOrElse(dayOfWeek - 1) { "Понедельник" }
}

fun formatMinutes(minutes: Int): String {
    val clamped = ((minutes % 1440) + 1440) % 1440
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m)
}

fun formatTimeRange(startMinutes: Int, endMinutes: Int): String =
    "${formatMinutes(startMinutes)}–${formatMinutes(endMinutes)}"

fun formatDurationShort(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return when {
        hours > 0L -> "%d ч %02d мин".format(hours, minutes)
        minutes > 0L -> "%d мин %02d с".format(minutes, seconds)
        else -> "%d с".format(seconds)
    }
}

fun formatCountdownClock(millis: Long): String {
    val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return if (hours > 0L) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
