package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.MeetingRoom
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FixedSchedule8V
import com.example.data.model.DayLabels
import com.example.data.model.ResolvedLesson
import com.example.data.model.ScheduleSnapshot
import com.example.data.model.ScheduleStatus
import com.example.data.model.SubgroupFilter
import com.example.data.model.WidgetPreferences
import com.example.data.model.WidgetThemeStyle
import com.example.data.model.displayRoom
import com.example.data.model.displaySubject
import com.example.data.model.displayTeacher
import com.example.data.model.formatDurationShort
import com.example.data.model.formatMinutes
import com.example.data.model.formatTimeRange
import com.example.ui.components.ThemeDotChip
import com.example.ui.components.WidgetPreviewStage
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.subjectColorAt
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun TodayScreen(
    snapshot: ScheduleSnapshot,
    prefs: WidgetPreferences,
    previewCompact: Boolean,
    onPreviewCompactChange: (Boolean) -> Unit,
    onThemeChange: (WidgetThemeStyle) -> Unit,
    onPinWidget: (compact: Boolean) -> Unit,
    onRefreshWidgets: () -> Unit,
    onOpenSchedule: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dayBucket = snapshot.timestampMillis / 86_400_000L
    val dateTitle = remember(dayBucket, snapshot.currentDayOfWeek) {
        val formatter = SimpleDateFormat("d MMMM, EEEE", Locale.forLanguageTag("ru-RU"))
        formatter.format(Date(snapshot.timestampMillis)).replaceFirstChar { it.uppercase() }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Класс ${FixedSchedule8V.CLASS_TITLE}",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "$dateTitle • ${FixedSchedule8V.SCHOOL_YEAR}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatMinutes(snapshot.currentMinutes),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Превью виджета",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                        }
                        SingleChoiceSegmentedButtonRow(
                            modifier = Modifier.width(156.dp),
                        ) {
                            SegmentedButton(
                                selected = !previewCompact,
                                onClick = { onPreviewCompactChange(false) },
                                shape = SegmentedButtonDefaults.itemShape(0, 2),
                                modifier = Modifier.testTag("preview_size_full"),
                            ) {
                                Text("4×2", fontSize = 12.sp)
                            }
                            SegmentedButton(
                                selected = previewCompact,
                                onClick = { onPreviewCompactChange(true) },
                                shape = SegmentedButtonDefaults.itemShape(1, 2),
                                modifier = Modifier.testTag("preview_size_compact"),
                            ) {
                                Text("2×2", fontSize = 12.sp)
                            }
                        }
                    }

                    WidgetPreviewStage(
                        snapshot = snapshot,
                        prefs = prefs,
                        compact = previewCompact,
                        onRefreshClick = onRefreshWidgets,
                        onWidgetClick = onOpenSchedule,
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(WidgetThemeStyle.entries) { _, style ->
                            ThemeDotChip(
                                style = style,
                                selected = prefs.themeStyle == style,
                                onClick = { onThemeChange(style) },
                                modifier = Modifier.testTag("theme_chip_${style.name.lowercase()}"),
                            )
                        }
                    }

                    Button(
                        onClick = { onPinWidget(previewCompact) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pin_widget_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (previewCompact) "Добавить 2×2 на экран" else "Добавить 4×2 на экран",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            item {
                LiveStatusCard(
                    snapshot = snapshot,
                    subgroupFilter = prefs.subgroupFilter,
                )
            }

            item {
                val showNextDayList = snapshot.showingNextDay && snapshot.upcomingLessons.isNotEmpty()
                Text(
                    text = if (showNextDayList) {
                        "Далее: ${snapshot.upcomingHeaderDayLabel}"
                    } else {
                        "Уроки сегодня (${DayLabels.short(snapshot.currentDayOfWeek)})"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }

            val listLessons = if (snapshot.todayLessons.isNotEmpty()) {
                snapshot.todayLessons
            } else {
                snapshot.upcomingLessons
            }

            if (snapshot.showingNextDay && snapshot.todayLessons.isNotEmpty()) {
                item {
                    NextDayPreviewStrip(
                        headerLabel = snapshot.upcomingHeaderDayLabel,
                        lessons = snapshot.upcomingLessons.take(4),
                        subgroupFilter = prefs.subgroupFilter,
                    )
                }
                item {
                    Text(
                        text = "Сегодня (завершено)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }

            itemsIndexed(
                items = listLessons,
                key = { _, item -> "${item.lesson.id}_${item.lesson.lessonNumber}" },
            ) { idx, item ->
                val isCurrent = (snapshot.status as? ScheduleStatus.InLesson)?.current?.lesson?.id == item.lesson.id
                val isPast = snapshot.todayLessons.isNotEmpty() && item.endMinutes <= snapshot.currentMinutes
                val isNext = (snapshot.status as? ScheduleStatus.InBreak)?.next?.lesson?.id == item.lesson.id ||
                    (snapshot.status as? ScheduleStatus.BeforeFirstLesson)?.first?.lesson?.id == item.lesson.id

                ReadOnlyTimelineLessonRow(
                    item = item,
                    subgroupFilter = prefs.subgroupFilter,
                    isCurrent = isCurrent,
                    isNext = isNext,
                    isPast = isPast,
                )

                val nextItem = listLessons.getOrNull(idx + 1)
                if (nextItem != null && nextItem.startMinutes > item.endMinutes) {
                    val breakMinutes = nextItem.startMinutes - item.endMinutes
                    val inThisBreak = (snapshot.status as? ScheduleStatus.InBreak)?.let {
                        it.previous?.lesson?.id == item.lesson.id && it.next.lesson.id == nextItem.lesson.id
                    } == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 66.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Coffee,
                            contentDescription = null,
                            tint = if (inThisBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (inThisBreak) "Сейчас перемена • $breakMinutes мин" else "Перемена $breakMinutes мин",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (inThisBreak) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStatusCard(
    snapshot: ScheduleSnapshot,
    subgroupFilter: SubgroupFilter,
) {
    val (label, title, subtitle, ringColor) = when (val st = snapshot.status) {
        is ScheduleStatus.InLesson -> StatusQuad(
            "СЕЙЧАС ИДЁТ УРОК",
            st.current.lesson.displaySubject(subgroupFilter),
            "До звонка осталось ${snapshot.remainingMillis?.let(::formatDurationShort) ?: "—"}",
            subjectColorAt(st.current.lesson.colorIndex),
        )
        is ScheduleStatus.InBreak -> StatusQuad(
            "ПЕРЕМЕНА",
            "Далее: ${st.next.lesson.displaySubject(subgroupFilter)}",
            "Начало через ${snapshot.remainingMillis?.let(::formatDurationShort) ?: "—"}",
            MaterialTheme.colorScheme.secondary,
        )
        is ScheduleStatus.BeforeFirstLesson -> StatusQuad(
            "ДО НАЧАЛА УРОКОВ",
            st.first.lesson.displaySubject(subgroupFilter),
            "Начало в ${formatMinutes(st.first.startMinutes)} • осталось ${snapshot.remainingMillis?.let(::formatDurationShort) ?: "—"}",
            MaterialTheme.colorScheme.primary,
        )
        is ScheduleStatus.AfterSchool -> StatusQuad(
            "УЧЕБНЫЙ ДЕНЬ ЗАВЕРШЁН",
            if (st.nextDayLabel != null) "Далее: ${st.nextDayLabel}" else "Все уроки пройдены",
            "Завершено уроков сегодня: ${snapshot.totalTodayCount}",
            MaterialTheme.colorScheme.tertiary,
        )
        is ScheduleStatus.EmptyDay -> StatusQuad(
            "СЕГОДНЯ ВЫХОДНОЙ",
            if (st.nextDayLabel != null) "Ближайший день: ${st.nextDayLabel}" else "Уроков нет",
            "Нажмите «Расписание» для просмотра всей недели",
            MaterialTheme.colorScheme.primary,
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier.size(64.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { snapshot.progressFraction.coerceIn(0.03f, 1f) },
                    modifier = Modifier.fillMaxSize(),
                    color = ringColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeWidth = 6.dp,
                    strokeCap = StrokeCap.Round,
                )
                Text(
                    text = "${(snapshot.progressFraction * 100).toInt()}%",
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = ringColor,
                    letterSpacing = 0.5.sp,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun NextDayPreviewStrip(
    headerLabel: String,
    lessons: List<ResolvedLesson>,
    subgroupFilter: SubgroupFilter,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(22.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = headerLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            lessons.forEach { item ->
                val room = item.lesson.displayRoom(subgroupFilter)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(subjectColorAt(item.lesson.colorIndex)),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = formatTimeRange(item.startMinutes, item.endMinutes),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(86.dp),
                    )
                    Text(
                        text = item.lesson.displaySubject(subgroupFilter),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (room.isNotBlank()) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (room.any { it.isLetter() } && !room.contains("/")) room else "каб. $room",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReadOnlyTimelineLessonRow(
    item: ResolvedLesson,
    subgroupFilter: SubgroupFilter,
    isCurrent: Boolean,
    isNext: Boolean,
    isPast: Boolean,
) {
    val accent = subjectColorAt(item.lesson.colorIndex)
    val bgColor = if (isCurrent) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
    val borderColor = when {
        isCurrent -> accent
        isNext -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    val room = item.lesson.displayRoom(subgroupFilter)
    val teacher = item.lesson.displayTeacher(subgroupFilter)
    val showBothParts = subgroupFilter == SubgroupFilter.ALL && item.lesson.parts.isNotEmpty()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bgColor)
            .border(if (isCurrent) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.width(52.dp),
            horizontalAlignment = Alignment.Start,
        ) {
            Text(
                text = formatMinutes(item.startMinutes),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                color = if (isPast && !isCurrent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = formatMinutes(item.endMinutes),
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box(
            modifier = Modifier
                .width(4.dp)
                .height(if (showBothParts) 62.dp else 44.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (isPast && !isCurrent) accent.copy(alpha = 0.35f) else accent),
        )
        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            if (showBothParts) {
                item.lesson.parts.forEachIndexed { idx, part ->
                    if (idx > 0) Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = part.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPast && !isCurrent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "каб. ${part.room}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = part.teacher,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = item.lesson.displaySubject(subgroupFilter),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (isPast && !isCurrent) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (isCurrent) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(accent)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "СЕЙЧАС",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                        }
                    } else if (isNext) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = "ДАЛЕЕ",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "${item.lesson.lessonNumber} урок",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (room.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.MeetingRoom,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = room,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                if (teacher.isNotBlank()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = teacher,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (isPast && !isCurrent) {
            Spacer(modifier = Modifier.width(6.dp))
            Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = "Завершён",
                tint = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private data class StatusQuad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
