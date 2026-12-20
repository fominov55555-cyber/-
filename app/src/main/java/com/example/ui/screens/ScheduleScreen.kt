package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FixedSchedule8V
import com.example.data.model.BellSlotEntity
import com.example.data.model.DayLabels
import com.example.data.model.LessonEntity
import com.example.data.model.SubgroupFilter
import com.example.data.model.displayRoom
import com.example.data.model.displaySubject
import com.example.data.model.displayTeacher
import com.example.data.model.formatTimeRange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.subjectColorAt

@Composable
fun ScheduleScreen(
    selectedDay: Int,
    todayIsoDay: Int,
    allLessons: List<LessonEntity>,
    bellSlots: List<BellSlotEntity>,
    subgroupFilter: SubgroupFilter,
    onSelectDay: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val slotMap = remember(bellSlots) { bellSlots.associateBy { it.lessonNumber } }
    val dayLessons = remember(allLessons, selectedDay) {
        allLessons
            .filter { it.dayOfWeek == selectedDay }
            .sortedBy { it.lessonNumber }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 8.dp),
            ) {
                Text(
                    text = "Расписание ${FixedSchedule8V.CLASS_TITLE}",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Text(
                    text = "${FixedSchedule8V.SCHOOL_YEAR} • ${DayLabels.full(selectedDay)} • ${lessonCountLabel(dayLessons.size)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            // Выбор учебного дня (Пн–Пт)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (1..5).forEach { day ->
                    val selected = day == selectedDay
                    val isToday = day == todayIsoDay
                    val bg by animateColorAsState(
                        targetValue = when {
                            selected -> MaterialTheme.colorScheme.primary
                            isToday -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surface
                        },
                        label = "day_pill_bg",
                    )
                    val fg = when {
                        selected -> MaterialTheme.colorScheme.onPrimary
                        isToday -> MaterialTheme.colorScheme.onPrimaryContainer
                        else -> MaterialTheme.colorScheme.onSurface
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(bg)
                            .border(
                                width = 1.dp,
                                color = if (selected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant,
                                shape = RoundedCornerShape(16.dp),
                            )
                            .clickable { onSelectDay(day) }
                            .testTag("day_tab_$day"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = DayLabels.short(day),
                            style = MaterialTheme.typography.titleMedium,
                            color = fg,
                        )
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(
                    items = dayLessons,
                    key = { it.id },
                ) { lesson ->
                    val slot = slotMap[lesson.lessonNumber]
                    val start = slot?.startMinutes ?: (8 * 60 + (lesson.lessonNumber - 1) * 60)
                    val end = slot?.endMinutes ?: (start + 40)
                    ReadOnlyLessonCard(
                        lesson = lesson,
                        startMinutes = start,
                        endMinutes = end,
                        subgroupFilter = subgroupFilter,
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyLessonCard(
    lesson: LessonEntity,
    startMinutes: Int,
    endMinutes: Int,
    subgroupFilter: SubgroupFilter,
) {
    val accent = subjectColorAt(lesson.colorIndex)
    val showBothParts = subgroupFilter == SubgroupFilter.ALL && lesson.parts.isNotEmpty()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(20.dp))
            .testTag("lesson_card_${lesson.id}"),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = lesson.lessonNumber.toString(),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = accent,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = formatTimeRange(startMinutes, endMinutes),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = accent,
                )
                Spacer(modifier = Modifier.height(4.dp))

                if (showBothParts) {
                    lesson.parts.forEachIndexed { idx, part ->
                        if (idx > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp),
                                color = MaterialTheme.colorScheme.outlineVariant,
                            )
                        }
                        Text(
                            text = part.subject,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        MetaInfoRows(room = part.room, teacher = part.teacher)
                    }
                } else {
                    Text(
                        text = lesson.displaySubject(subgroupFilter),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    MetaInfoRows(
                        room = lesson.displayRoom(subgroupFilter),
                        teacher = lesson.displayTeacher(subgroupFilter),
                    )
                }
            }
        }
    }
}

@Composable
private fun MetaInfoRows(room: String, teacher: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        if (room.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.MeetingRoom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (room.any { it.isLetter() } && !room.contains("/")) room else "Кабинет $room",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (teacher.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = teacher,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun lessonCountLabel(count: Int): String {
    val mod10 = count % 10
    val mod100 = count % 100
    val word = when {
        mod10 == 1 && mod100 != 11 -> "урок"
        mod10 in 2..4 && mod100 !in 12..14 -> "урока"
        else -> "уроков"
    }
    return "$count $word"
}
