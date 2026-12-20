package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FixedSchedule8V
import com.example.data.model.DayLabels
import com.example.data.model.ResolvedLesson
import com.example.data.model.ScheduleSnapshot
import com.example.data.model.ScheduleStatus
import com.example.data.model.WidgetPreferences
import com.example.data.model.WidgetThemeStyle
import com.example.data.model.displayRoom
import com.example.data.model.displaySubject
import com.example.data.model.displayTeacher
import com.example.data.model.formatCountdownClock
import com.example.data.model.formatMinutes
import com.example.data.model.formatTimeRange
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.ManropeFontFamily
import com.example.ui.theme.subjectColorAt

@Composable
fun WidgetPreviewStage(
    snapshot: ScheduleSnapshot,
    prefs: WidgetPreferences,
    compact: Boolean,
    onRefreshClick: () -> Unit,
    onWidgetClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp)),
    ) {
        Image(
            painter = painterResource(id = R.drawable.bg_widget_wallpaper),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.08f),
                            Color.Black.copy(alpha = 0.28f),
                        ),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (compact) {
                CompactWidgetPreviewCard(
                    snapshot = snapshot,
                    prefs = prefs,
                    onClick = onWidgetClick,
                    modifier = Modifier.width(196.dp),
                )
            } else {
                FullWidgetPreviewCard(
                    snapshot = snapshot,
                    prefs = prefs,
                    onRefreshClick = onRefreshClick,
                    onClick = onWidgetClick,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun FullWidgetPreviewCard(
    snapshot: ScheduleSnapshot,
    prefs: WidgetPreferences,
    onRefreshClick: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = widgetPreviewPalette(prefs.themeStyle)
    val animatedProgress by animateFloatAsState(
        targetValue = snapshot.progressFraction,
        animationSpec = spring(stiffness = 220f),
        label = "widget_progress",
    )

    val (statusText, statusBg, statusFg) = statusBadgeStyle(snapshot.status, palette.secondaryText)
    val primaryLesson: ResolvedLesson? = when (val st = snapshot.status) {
        is ScheduleStatus.InLesson -> st.current
        is ScheduleStatus.InBreak -> st.next
        is ScheduleStatus.BeforeFirstLesson -> st.first
        is ScheduleStatus.AfterSchool -> snapshot.upcomingLessons.firstOrNull()
        is ScheduleStatus.EmptyDay -> snapshot.upcomingLessons.firstOrNull()
    }

    val listToShow = when (snapshot.status) {
        is ScheduleStatus.InLesson -> snapshot.upcomingLessons
        is ScheduleStatus.InBreak, is ScheduleStatus.BeforeFirstLesson -> snapshot.upcomingLessons.drop(1)
        is ScheduleStatus.AfterSchool, is ScheduleStatus.EmptyDay -> snapshot.upcomingLessons.drop(1)
    }.take(prefs.upcomingLimit.coerceIn(1, 3))

    val showTimer = prefs.showCountdown &&
        snapshot.remainingMillis != null &&
        snapshot.remainingMillis > 0L &&
        snapshot.remainingMillis < 12L * 3600_000L &&
        (snapshot.status is ScheduleStatus.InLesson ||
            snapshot.status is ScheduleStatus.InBreak ||
            snapshot.status is ScheduleStatus.BeforeFirstLesson)

    val showProgress = snapshot.status is ScheduleStatus.InLesson || snapshot.status is ScheduleStatus.InBreak

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(palette.backgroundBrush)
            .border(1.dp, palette.borderColor, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(start = 16.dp, top = 12.dp, end = 8.dp, bottom = 14.dp)
            .testTag("widget_preview_full"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatMinutes(snapshot.currentMinutes),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 21.sp,
                color = palette.primaryText,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "${FixedSchedule8V.CLASS_TITLE} • ${DayLabels.short(snapshot.currentDayOfWeek)}" +
                    if (snapshot.totalTodayCount > 0) " • ${snapshot.completedCount}/${snapshot.totalTodayCount}" else "",
                fontFamily = ManropeFontFamily,
                fontSize = 11.sp,
                color = palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(statusBg)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = statusText,
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp,
                    color = statusFg,
                    maxLines = 1,
                )
            }
            IconButton(
                onClick = onRefreshClick,
                modifier = Modifier.testTag("widget_preview_refresh"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Обновить превью виджета",
                    tint = palette.secondaryText,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (primaryLesson != null) {
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(36.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(subjectColorAt(primaryLesson.lesson.colorIndex)),
                )
                Spacer(modifier = Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                val prefix = when (snapshot.status) {
                    is ScheduleStatus.InLesson -> ""
                    is ScheduleStatus.InBreak -> "Далее: "
                    is ScheduleStatus.BeforeFirstLesson -> "${primaryLesson?.lesson?.lessonNumber ?: 1}-й урок: "
                    is ScheduleStatus.AfterSchool, is ScheduleStatus.EmptyDay -> "${snapshot.upcomingHeaderDayLabel}: "
                }
                Text(
                    text = if (primaryLesson != null) {
                        "$prefix${primaryLesson.lesson.displaySubject(prefs.subgroupFilter)}"
                    } else {
                        "Выходной"
                    },
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(1.dp))
                Text(
                    text = primaryLesson?.let { buildMetaLine(it, prefs) } ?: "Уроков нет",
                    fontFamily = ManropeFontFamily,
                    fontSize = 11.sp,
                    color = palette.secondaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showTimer && snapshot.remainingMillis != null) {
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = formatCountdownClock(snapshot.remainingMillis),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.accentText,
                )
            }
        }

        if (showProgress) {
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 8.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = palette.accentText,
                trackColor = palette.dividerColor,
                strokeCap = StrokeCap.Round,
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 8.dp)
                .height(1.dp)
                .background(palette.dividerColor),
        )
        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = if (snapshot.showingNextDay) {
                "ДАЛЕЕ • ${snapshot.upcomingHeaderDayLabel.uppercase()}"
            } else {
                "ДАЛЕЕ"
            },
            fontFamily = ManropeFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 9.sp,
            letterSpacing = 0.6.sp,
            color = palette.secondaryText,
        )
        Spacer(modifier = Modifier.height(4.dp))

        if (listToShow.isEmpty()) {
            Text(
                text = when (snapshot.status) {
                    is ScheduleStatus.InLesson -> "Это последний урок сегодня"
                    is ScheduleStatus.InBreak -> "Следующий урок — последний сегодня"
                    else -> "Нажмите, чтобы открыть полное расписание"
                },
                fontFamily = ManropeFontFamily,
                fontSize = 11.sp,
                color = palette.secondaryText,
            )
        } else {
            Column(
                modifier = Modifier.padding(end = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                listToShow.forEach { item ->
                    val room = item.lesson.displayRoom(prefs.subgroupFilter)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(subjectColorAt(item.lesson.colorIndex)),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = formatTimeRange(item.startMinutes, item.endMinutes),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            color = palette.secondaryText,
                            modifier = Modifier.width(72.dp),
                        )
                        Text(
                            text = item.lesson.displaySubject(prefs.subgroupFilter),
                            fontFamily = ManropeFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        if (prefs.showRoom && room.isNotBlank()) {
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = formatRoomBadge(room),
                                fontFamily = ManropeFontFamily,
                                fontSize = 10.sp,
                                color = palette.secondaryText,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactWidgetPreviewCard(
    snapshot: ScheduleSnapshot,
    prefs: WidgetPreferences,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = widgetPreviewPalette(prefs.themeStyle)
    val lesson: ResolvedLesson? = when (val st = snapshot.status) {
        is ScheduleStatus.InLesson -> st.current
        is ScheduleStatus.InBreak -> st.next
        is ScheduleStatus.BeforeFirstLesson -> st.first
        is ScheduleStatus.AfterSchool -> snapshot.upcomingLessons.firstOrNull()
        is ScheduleStatus.EmptyDay -> snapshot.upcomingLessons.firstOrNull()
    }
    val (statusShort, _, statusFg) = statusBadgeStyle(snapshot.status, palette.secondaryText)
    val showTimer = prefs.showCountdown &&
        snapshot.remainingMillis != null &&
        snapshot.remainingMillis > 0L &&
        snapshot.remainingMillis < 12L * 3600_000L &&
        (snapshot.status is ScheduleStatus.InLesson ||
            snapshot.status is ScheduleStatus.InBreak ||
            snapshot.status is ScheduleStatus.BeforeFirstLesson)

    Column(
        modifier = modifier
            .height(172.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(palette.backgroundBrush)
            .border(1.dp, palette.borderColor, RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .padding(16.dp)
            .testTag("widget_preview_compact"),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = formatMinutes(snapshot.currentMinutes),
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = palette.primaryText,
            )
            Text(
                text = statusShort.split(" ").first(),
                fontFamily = ManropeFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 9.sp,
                color = statusFg,
            )
        }

        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (lesson != null) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(24.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(subjectColorAt(lesson.lesson.colorIndex)),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = lesson?.lesson?.displaySubject(prefs.subgroupFilter) ?: "Нет уроков",
                    fontFamily = ManropeFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = palette.primaryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = lesson?.let { buildMetaLine(it, prefs.copy(showTeacher = false)) } ?: "Открыть",
                fontFamily = ManropeFontFamily,
                fontSize = 11.sp,
                color = palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (showTimer && snapshot.remainingMillis != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = formatCountdownClock(snapshot.remainingMillis),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = palette.accentText,
                )
            }
        }
    }
}

private fun buildMetaLine(item: ResolvedLesson, prefs: WidgetPreferences): String {
    val parts = mutableListOf(formatTimeRange(item.startMinutes, item.endMinutes))
    val room = item.lesson.displayRoom(prefs.subgroupFilter)
    if (prefs.showRoom && room.isNotBlank()) parts.add(formatRoomBadge(room))
    val teacher = item.lesson.displayTeacher(prefs.subgroupFilter)
    if (prefs.showTeacher && teacher.isNotBlank()) parts.add(teacher)
    return parts.joinToString(" • ")
}

private fun formatRoomBadge(room: String): String =
    if (room.any { it.isLetter() } && !room.contains("/")) room else "каб. $room"

private data class PreviewPalette(
    val backgroundBrush: Brush,
    val borderColor: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val accentText: Color,
    val dividerColor: Color,
)

private fun widgetPreviewPalette(style: WidgetThemeStyle): PreviewPalette = when (style) {
    WidgetThemeStyle.DARK_OBSIDIAN -> PreviewPalette(
        backgroundBrush = Brush.linearGradient(listOf(Color(0xEB111622), Color(0xEB0D111B))),
        borderColor = Color(0x33FFFFFF),
        primaryText = Color(0xFFF8FAFC),
        secondaryText = Color(0xFFA6B1C7),
        accentText = Color(0xFF7E97FF),
        dividerColor = Color(0x22FFFFFF),
    )
    WidgetThemeStyle.LIGHT_PORCELAIN -> PreviewPalette(
        backgroundBrush = Brush.linearGradient(listOf(Color(0xF5FFFFFF), Color(0xF2F3F6FD))),
        borderColor = Color(0x20101828),
        primaryText = Color(0xFF101828),
        secondaryText = Color(0xFF56627A),
        accentText = Color(0xFF2D4EFF),
        dividerColor = Color(0x18101828),
    )
    WidgetThemeStyle.INDIGO_NIGHT -> PreviewPalette(
        backgroundBrush = Brush.linearGradient(listOf(Color(0xF023307A), Color(0xF0141A47))),
        borderColor = Color(0x40A5B4FC),
        primaryText = Color.White,
        secondaryText = Color(0xFFBDC7F7),
        accentText = Color(0xFFFFBE7A),
        dividerColor = Color(0x28FFFFFF),
    )
    WidgetThemeStyle.EMERALD_GLASS -> PreviewPalette(
        backgroundBrush = Brush.linearGradient(listOf(Color(0xF0134E4A), Color(0xF00B2A27))),
        borderColor = Color(0x385EEAD4),
        primaryText = Color(0xFFF0FDFA),
        secondaryText = Color(0xFF9CD6CD),
        accentText = Color(0xFFFDE047),
        dividerColor = Color(0x28FFFFFF),
    )
}

private fun statusBadgeStyle(status: ScheduleStatus, neutralFg: Color): Triple<String, Color, Color> = when (status) {
    is ScheduleStatus.InLesson -> Triple("ИДЁТ УРОК", Color(0x2E00B887), Color(0xFF10D49B))
    is ScheduleStatus.InBreak -> Triple("ПЕРЕМЕНА", Color(0x30FF7A3D), Color(0xFFFF9762))
    is ScheduleStatus.BeforeFirstLesson -> Triple("СКОРО НАЧАЛО", Color(0x267E97FF), Color(0xFF8AA2FF))
    is ScheduleStatus.AfterSchool -> Triple("ОКОНЧЕНЫ", Color(0x248899BB), neutralFg)
    is ScheduleStatus.EmptyDay -> Triple("ВЫХОДНОЙ", Color(0x248899BB), neutralFg)
}

@Composable
fun ThemeDotChip(
    style: WidgetThemeStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swatch = when (style) {
        WidgetThemeStyle.DARK_OBSIDIAN -> Color(0xFF141A29)
        WidgetThemeStyle.LIGHT_PORCELAIN -> Color(0xFFF8FAFC)
        WidgetThemeStyle.INDIGO_NIGHT -> Color(0xFF23307A)
        WidgetThemeStyle.EMERALD_GLASS -> Color(0xFF134E4A)
    }
    val borderColor by animateColorAsState(
        targetValue = if (selected) Color(0xFF2D4EFF) else Color(0x268899BB),
        label = "chip_border",
    )
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .border(if (selected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
            .background(if (selected) Color(0x142D4EFF) else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .size(14.dp)
                .clip(CircleShape)
                .background(swatch)
                .border(1.dp, Color(0x338899BB), CircleShape),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = style.label,
            fontFamily = ManropeFontFamily,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            fontSize = 12.sp,
            maxLines = 1,
        )
    }
}
