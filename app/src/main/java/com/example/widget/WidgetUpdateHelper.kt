package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.FixedSchedule8V
import com.example.data.ScheduleCalculator
import com.example.data.local.WidgetPrefsStore
import com.example.data.model.DayLabels
import com.example.data.model.ResolvedLesson
import com.example.data.model.ScheduleSnapshot
import com.example.data.model.ScheduleStatus
import com.example.data.model.WidgetPreferences
import com.example.data.model.WidgetThemeStyle
import com.example.data.model.displayRoom
import com.example.data.model.displaySubject
import com.example.data.model.displayTeacher
import com.example.data.model.formatTimeRange
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object WidgetUpdateHelper {
    const val ACTION_REFRESH_WIDGETS = "com.example.action.REFRESH_WIDGETS"
    private const val REQUEST_CODE_OPEN_APP = 100
    private const val REQUEST_CODE_REFRESH = 101
    private const val REQUEST_CODE_ALARM = 102

    private val subjectDotHexColors = listOf(
        0xFF2D4EFF.toInt(), // Cobalt
        0xFF00A676.toInt(), // Emerald
        0xFFF59E0B.toInt(), // Amber
        0xFFF43F5E.toInt(), // Coral
        0xFF8B5CF6.toInt(), // Violet
        0xFF06B6D4.toInt(), // Cyan
        0xFF38BDF8.toInt(), // Sky
        0xFFD946EF.toInt(), // Plum
    )

    fun subjectColor(index: Int): Int =
        subjectDotHexColors[((index % subjectDotHexColors.size) + subjectDotHexColors.size) % subjectDotHexColors.size]

    fun isInfinixOrTranssion(): Boolean {
        val mfr = Build.MANUFACTURER.orEmpty().lowercase()
        val brand = Build.BRAND.orEmpty().lowercase()
        return mfr.contains("infinix") || mfr.contains("transsion") || mfr.contains("tecno") ||
            brand.contains("infinix") || brand.contains("tecno") || brand.contains("itel")
    }

    fun deviceOptimizationLabel(): String = when {
        isInfinixOrTranssion() -> "Infinix / XOS"
        Build.MANUFACTURER.orEmpty().lowercase().contains("xiaomi") -> "Xiaomi / HyperOS"
        Build.MANUFACTURER.orEmpty().lowercase().contains("samsung") -> "Samsung / One UI"
        else -> "Android (${Build.MANUFACTURER.replaceFirstChar { it.uppercase() }})"
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            openAppDetailsSettings(context)
        }
    }

    fun openAppDetailsSettings(context: Context): Boolean {
        return try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun refreshAllWidgets(context: Context) {
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            renderAllWidgetsSuspend(appContext)
        }
    }

    suspend fun renderAllWidgetsSuspend(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val fullIds = manager.getAppWidgetIds(ComponentName(appContext, LessonWidgetProvider::class.java))
        val compactIds = manager.getAppWidgetIds(ComponentName(appContext, CompactLessonWidgetProvider::class.java))
        if (fullIds.isEmpty() && compactIds.isEmpty()) {
            cancelTransitionAlarm(appContext)
            return
        }

        val prefs = WidgetPrefsStore(appContext).read()
        val now = System.currentTimeMillis()
        val snapshot = ScheduleCalculator.calculate(
            nowMillis = now,
            allLessons = FixedSchedule8V.lessons,
            bellSlots = FixedSchedule8V.bellSlots,
        )

        fullIds.forEach { widgetId ->
            val options = manager.getAppWidgetOptions(widgetId)
            manager.updateAppWidget(widgetId, buildFullRemoteViews(appContext, snapshot, prefs, options))
        }
        compactIds.forEach { widgetId ->
            val options = manager.getAppWidgetOptions(widgetId)
            manager.updateAppWidget(widgetId, buildCompactRemoteViews(appContext, snapshot, prefs, options))
        }

        scheduleNextTransitionAlarm(appContext, snapshot.targetEpochMillis, now)
    }

    suspend fun renderSingleWidget(context: Context, appWidgetId: Int, compact: Boolean, options: Bundle?) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val prefs = WidgetPrefsStore(appContext).read()
        val now = System.currentTimeMillis()
        val snapshot = ScheduleCalculator.calculate(
            nowMillis = now,
            allLessons = FixedSchedule8V.lessons,
            bellSlots = FixedSchedule8V.bellSlots,
        )
        val resolvedOptions = options ?: manager.getAppWidgetOptions(appWidgetId)
        val views = if (compact) {
            buildCompactRemoteViews(appContext, snapshot, prefs, resolvedOptions)
        } else {
            buildFullRemoteViews(appContext, snapshot, prefs, resolvedOptions)
        }
        manager.updateAppWidget(appWidgetId, views)
    }

    private fun buildFullRemoteViews(
        context: Context,
        snapshot: ScheduleSnapshot,
        prefs: WidgetPreferences,
        options: Bundle?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_lesson_full)
        val palette = resolvePalette(context, prefs.themeStyle)

        // Адаптация числа строк под фактическую высоту виджета (важно для Infinix XOS и разных сеток лаунчера)
        val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val maxRowsForHeight = when {
            minHeightDp in 1..104 -> 1
            minHeightDp in 105..138 -> 2
            else -> 3
        }
        val showCompactDivider = minHeightDp == 0 || minHeightDp >= 96

        views.setInt(R.id.widget_root, "setBackgroundResource", palette.bgRes)
        views.setTextColor(R.id.widget_clock, palette.primaryText)
        views.setTextColor(R.id.widget_day_label, palette.secondaryText)
        views.setTextColor(R.id.widget_current_title, palette.primaryText)
        views.setTextColor(R.id.widget_current_meta, palette.secondaryText)
        views.setTextColor(R.id.widget_countdown, palette.accentText)
        views.setTextColor(R.id.widget_next_header, palette.secondaryText)
        views.setTextColor(R.id.widget_empty_text, palette.secondaryText)
        views.setInt(R.id.widget_refresh_btn, "setColorFilter", palette.secondaryText)
        views.setInt(R.id.widget_divider, "setBackgroundColor", palette.dividerColor)
        views.setViewVisibility(R.id.widget_divider, if (showCompactDivider) View.VISIBLE else View.GONE)

        val daySubtitle = "${FixedSchedule8V.CLASS_TITLE} • ${DayLabels.short(snapshot.currentDayOfWeek)}" +
            if (snapshot.totalTodayCount > 0) " • ${snapshot.completedCount}/${snapshot.totalTodayCount}" else ""
        views.setTextViewText(R.id.widget_day_label, daySubtitle)

        val (statusText, statusBg, statusColor) = when (snapshot.status) {
            is ScheduleStatus.InLesson -> Triple(
                context.getString(R.string.widget_status_in_lesson),
                R.drawable.widget_pill_live,
                ContextCompat.getColor(context, R.color.widget_live_text),
            )
            is ScheduleStatus.InBreak -> Triple(
                context.getString(R.string.widget_status_break),
                R.drawable.widget_pill_break,
                ContextCompat.getColor(context, R.color.widget_break_text),
            )
            is ScheduleStatus.BeforeFirstLesson -> Triple(
                context.getString(R.string.widget_status_before),
                R.drawable.widget_pill_neutral,
                ContextCompat.getColor(context, R.color.widget_accent_text),
            )
            is ScheduleStatus.AfterSchool -> Triple(
                context.getString(R.string.widget_status_after),
                R.drawable.widget_pill_neutral,
                palette.secondaryText,
            )
            is ScheduleStatus.EmptyDay -> Triple(
                context.getString(R.string.widget_status_empty),
                R.drawable.widget_pill_neutral,
                palette.secondaryText,
            )
        }
        views.setTextViewText(R.id.widget_status_pill, statusText)
        views.setInt(R.id.widget_status_pill, "setBackgroundResource", statusBg)
        views.setTextColor(R.id.widget_status_pill, statusColor)

        val primaryLesson: ResolvedLesson? = when (val st = snapshot.status) {
            is ScheduleStatus.InLesson -> st.current
            is ScheduleStatus.InBreak -> st.next
            is ScheduleStatus.BeforeFirstLesson -> st.first
            is ScheduleStatus.AfterSchool -> snapshot.upcomingLessons.firstOrNull()
            is ScheduleStatus.EmptyDay -> snapshot.upcomingLessons.firstOrNull()
        }

        if (primaryLesson != null) {
            val prefix = when (snapshot.status) {
                is ScheduleStatus.InLesson -> ""
                is ScheduleStatus.InBreak -> "Далее: "
                is ScheduleStatus.BeforeFirstLesson -> "${primaryLesson.lesson.lessonNumber}-й урок: "
                is ScheduleStatus.AfterSchool, is ScheduleStatus.EmptyDay -> "${snapshot.upcomingHeaderDayLabel}: "
            }
            views.setTextViewText(
                R.id.widget_current_title,
                "$prefix${primaryLesson.lesson.displaySubject(prefs.subgroupFilter)}",
            )
            views.setTextViewText(
                R.id.widget_current_meta,
                buildLessonMeta(primaryLesson, prefs),
            )
            views.setViewVisibility(R.id.widget_current_accent_bar, View.VISIBLE)
            views.setInt(
                R.id.widget_current_accent_bar,
                "setColorFilter",
                subjectColor(primaryLesson.lesson.colorIndex),
            )
        } else {
            views.setTextViewText(R.id.widget_current_title, "Выходной")
            views.setTextViewText(R.id.widget_current_meta, "Уроков нет")
            views.setViewVisibility(R.id.widget_current_accent_bar, View.GONE)
        }

        val showProgress = snapshot.status is ScheduleStatus.InLesson ||
            snapshot.status is ScheduleStatus.InBreak
        views.setViewVisibility(
            R.id.widget_progress,
            if (showProgress) View.VISIBLE else View.GONE,
        )
        if (showProgress) {
            views.setProgressBar(
                R.id.widget_progress,
                100,
                (snapshot.progressFraction * 100f).toInt().coerceIn(0, 100),
                false,
            )
        }

        val remaining = snapshot.remainingMillis
        val showTimer = prefs.showCountdown &&
            remaining != null &&
            remaining > 0L &&
            remaining < 12L * 3600_000L &&
            (snapshot.status is ScheduleStatus.InLesson ||
                snapshot.status is ScheduleStatus.InBreak ||
                snapshot.status is ScheduleStatus.BeforeFirstLesson)

        if (showTimer && remaining != null) {
            val base = SystemClock.elapsedRealtime() + remaining
            views.setChronometer(R.id.widget_countdown, base, "%s", true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                views.setChronometerCountDown(R.id.widget_countdown, true)
            }
            views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.widget_countdown, View.GONE)
        }

        val allowedRows = minOf(prefs.upcomingLimit.coerceIn(1, 3), maxRowsForHeight)
        val listToShow = when (snapshot.status) {
            is ScheduleStatus.InLesson -> snapshot.upcomingLessons
            is ScheduleStatus.InBreak, is ScheduleStatus.BeforeFirstLesson ->
                snapshot.upcomingLessons.drop(1)
            is ScheduleStatus.AfterSchool, is ScheduleStatus.EmptyDay ->
                snapshot.upcomingLessons.drop(1)
        }.take(allowedRows)

        val headerText = if (snapshot.showingNextDay) {
            "${context.getString(R.string.widget_next_label)} • ${snapshot.upcomingHeaderDayLabel.uppercase()}"
        } else {
            context.getString(R.string.widget_next_label)
        }
        views.setTextViewText(R.id.widget_next_header, headerText)

        val rowIds = listOf(
            RowIds(R.id.widget_row_1, R.id.widget_row_1_dot, R.id.widget_row_1_time, R.id.widget_row_1_subject, R.id.widget_row_1_room),
            RowIds(R.id.widget_row_2, R.id.widget_row_2_dot, R.id.widget_row_2_time, R.id.widget_row_2_subject, R.id.widget_row_2_room),
            RowIds(R.id.widget_row_3, R.id.widget_row_3_dot, R.id.widget_row_3_time, R.id.widget_row_3_subject, R.id.widget_row_3_room),
        )

        if (listToShow.isEmpty()) {
            rowIds.forEach { views.setViewVisibility(it.container, View.GONE) }
            views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
            val emptyMessage = when {
                snapshot.status is ScheduleStatus.InLesson -> "Это последний урок сегодня"
                snapshot.status is ScheduleStatus.InBreak -> "Следующий урок — последний сегодня"
                snapshot.status is ScheduleStatus.BeforeFirstLesson -> "Сегодня всего один урок"
                else -> "Нажмите, чтобы открыть расписание"
            }
            views.setTextViewText(R.id.widget_empty_text, emptyMessage)
        } else {
            views.setViewVisibility(R.id.widget_empty_text, View.GONE)
            rowIds.forEachIndexed { idx, row ->
                val item = listToShow.getOrNull(idx)
                if (item == null) {
                    views.setViewVisibility(row.container, View.GONE)
                } else {
                    views.setViewVisibility(row.container, View.VISIBLE)
                    views.setInt(row.dot, "setColorFilter", subjectColor(item.lesson.colorIndex))
                    views.setTextViewText(row.time, formatTimeRange(item.startMinutes, item.endMinutes))
                    views.setTextColor(row.time, palette.secondaryText)
                    views.setTextViewText(row.subject, item.lesson.displaySubject(prefs.subgroupFilter))
                    views.setTextColor(row.subject, palette.primaryText)
                    val room = item.lesson.displayRoom(prefs.subgroupFilter)
                    val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0) ?: 0
                    val hideRoomOnTinyWidth = minWidthDp in 1..235
                    val roomText = if (prefs.showRoom && !hideRoomOnTinyWidth && room.isNotBlank()) {
                        formatRoomCompact(room)
                    } else {
                        ""
                    }
                    views.setTextViewText(row.room, roomText)
                    views.setTextColor(row.room, palette.secondaryText)
                    views.setViewVisibility(row.room, if (roomText.isNotEmpty()) View.VISIBLE else View.GONE)
                }
            }
        }

        views.setOnClickPendingIntent(R.id.widget_root, openAppPendingIntent(context))
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPendingIntent(context))

        return views
    }

    private fun buildCompactRemoteViews(
        context: Context,
        snapshot: ScheduleSnapshot,
        prefs: WidgetPreferences,
        options: Bundle?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_lesson_compact)
        val palette = resolvePalette(context, prefs.themeStyle)

        val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0) ?: 0
        val compactTight = minHeightDp in 1..108

        views.setInt(R.id.compact_root, "setBackgroundResource", palette.bgRes)
        views.setTextColor(R.id.compact_clock, palette.primaryText)
        views.setTextColor(R.id.compact_subject, palette.primaryText)
        views.setTextColor(R.id.compact_time_room, palette.secondaryText)
        views.setTextColor(R.id.compact_countdown, palette.accentText)

        val (statusText, statusColor) = when (snapshot.status) {
            is ScheduleStatus.InLesson -> "ИДЁТ" to ContextCompat.getColor(context, R.color.widget_live_text)
            is ScheduleStatus.InBreak -> "ПЕРЕМЕНА" to ContextCompat.getColor(context, R.color.widget_break_text)
            is ScheduleStatus.BeforeFirstLesson -> "СКОРО" to ContextCompat.getColor(context, R.color.widget_accent_text)
            is ScheduleStatus.AfterSchool -> DayLabels.short(snapshot.status.nextDayOfWeek ?: snapshot.currentDayOfWeek) to palette.secondaryText
            is ScheduleStatus.EmptyDay -> DayLabels.short(snapshot.status.nextDayOfWeek ?: snapshot.currentDayOfWeek) to palette.secondaryText
        }
        views.setTextViewText(R.id.compact_status, statusText)
        views.setTextColor(R.id.compact_status, statusColor)

        val lesson = when (val st = snapshot.status) {
            is ScheduleStatus.InLesson -> st.current
            is ScheduleStatus.InBreak -> st.next
            is ScheduleStatus.BeforeFirstLesson -> st.first
            is ScheduleStatus.AfterSchool -> snapshot.upcomingLessons.firstOrNull()
            is ScheduleStatus.EmptyDay -> snapshot.upcomingLessons.firstOrNull()
        }

        if (lesson != null) {
            views.setTextViewText(R.id.compact_subject, lesson.lesson.displaySubject(prefs.subgroupFilter))
            views.setTextViewText(R.id.compact_time_room, buildLessonMeta(lesson, prefs.copy(showTeacher = false)))
            views.setInt(R.id.compact_accent, "setColorFilter", subjectColor(lesson.lesson.colorIndex))
            views.setViewVisibility(R.id.compact_accent, View.VISIBLE)
        } else {
            views.setTextViewText(R.id.compact_subject, "Нет уроков")
            views.setTextViewText(R.id.compact_time_room, "Открыть")
            views.setViewVisibility(R.id.compact_accent, View.GONE)
        }
        views.setViewVisibility(R.id.compact_time_room, if (compactTight) View.GONE else View.VISIBLE)

        val remaining = snapshot.remainingMillis
        val showTimer = prefs.showCountdown &&
            remaining != null &&
            remaining > 0L &&
            remaining < 12L * 3600_000L &&
            (snapshot.status is ScheduleStatus.InLesson ||
                snapshot.status is ScheduleStatus.InBreak ||
                snapshot.status is ScheduleStatus.BeforeFirstLesson)

        if (showTimer && remaining != null) {
            val base = SystemClock.elapsedRealtime() + remaining
            views.setChronometer(R.id.compact_countdown, base, "%s", true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                views.setChronometerCountDown(R.id.compact_countdown, true)
            }
            views.setViewVisibility(R.id.compact_countdown, View.VISIBLE)
        } else {
            views.setViewVisibility(R.id.compact_countdown, View.GONE)
        }

        views.setOnClickPendingIntent(R.id.compact_root, openAppPendingIntent(context))
        return views
    }

    private fun buildLessonMeta(item: ResolvedLesson, prefs: WidgetPreferences): String {
        val parts = mutableListOf(formatTimeRange(item.startMinutes, item.endMinutes))
        val room = item.lesson.displayRoom(prefs.subgroupFilter)
        if (prefs.showRoom && room.isNotBlank()) {
            parts.add(formatRoomCompact(room))
        }
        val teacher = item.lesson.displayTeacher(prefs.subgroupFilter)
        if (prefs.showTeacher && teacher.isNotBlank()) {
            parts.add(teacher)
        }
        return parts.joinToString(" • ")
    }

    private fun formatRoomCompact(room: String): String =
        if (room.any { it.isLetter() } && !room.contains("/")) room else "каб. $room"

    private fun openAppPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            context,
            REQUEST_CODE_OPEN_APP,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun refreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetAlarmReceiver::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_REFRESH,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun scheduleNextTransitionAlarm(context: Context, targetEpochMillis: Long?, nowMillis: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WidgetAlarmReceiver::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.cancel(pi)

        val fallbackTrigger = nowMillis + 15 * 60_000L
        val triggerAt = if (targetEpochMillis != null && targetEpochMillis > nowMillis + 5_000L) {
            minOf(targetEpochMillis + 2_000L, nowMillis + 60 * 60_000L)
        } else {
            fallbackTrigger
        }
        alarmManager.setWindow(AlarmManager.RTC, triggerAt, 15_000L, pi)
    }

    private fun cancelTransitionAlarm(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, WidgetAlarmReceiver::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        ) ?: return
        alarmManager.cancel(pi)
    }

    fun requestPinWidget(context: Context, compact: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(
            context,
            if (compact) CompactLessonWidgetProvider::class.java else LessonWidgetProvider::class.java,
        )
        return appWidgetManager.requestPinAppWidget(provider, null, null)
    }

    private data class WidgetPalette(
        val bgRes: Int,
        val primaryText: Int,
        val secondaryText: Int,
        val accentText: Int,
        val dividerColor: Int,
    )

    private data class RowIds(
        val container: Int,
        val dot: Int,
        val time: Int,
        val subject: Int,
        val room: Int,
    )

    private fun resolvePalette(context: Context, style: WidgetThemeStyle): WidgetPalette = when (style) {
        WidgetThemeStyle.DARK_OBSIDIAN -> WidgetPalette(
            bgRes = R.drawable.widget_bg_dark,
            primaryText = ContextCompat.getColor(context, R.color.widget_dark_primary),
            secondaryText = ContextCompat.getColor(context, R.color.widget_dark_secondary),
            accentText = ContextCompat.getColor(context, R.color.widget_dark_accent),
            dividerColor = ContextCompat.getColor(context, R.color.widget_dark_divider),
        )
        WidgetThemeStyle.LIGHT_PORCELAIN -> WidgetPalette(
            bgRes = R.drawable.widget_bg_light,
            primaryText = ContextCompat.getColor(context, R.color.widget_light_primary),
            secondaryText = ContextCompat.getColor(context, R.color.widget_light_secondary),
            accentText = ContextCompat.getColor(context, R.color.widget_light_accent),
            dividerColor = ContextCompat.getColor(context, R.color.widget_light_divider),
        )
        WidgetThemeStyle.INDIGO_NIGHT -> WidgetPalette(
            bgRes = R.drawable.widget_bg_indigo,
            primaryText = ContextCompat.getColor(context, R.color.widget_indigo_primary),
            secondaryText = ContextCompat.getColor(context, R.color.widget_indigo_secondary),
            accentText = ContextCompat.getColor(context, R.color.widget_indigo_accent),
            dividerColor = ContextCompat.getColor(context, R.color.widget_indigo_divider),
        )
        WidgetThemeStyle.EMERALD_GLASS -> WidgetPalette(
            bgRes = R.drawable.widget_bg_emerald,
            primaryText = ContextCompat.getColor(context, R.color.widget_emerald_primary),
            secondaryText = ContextCompat.getColor(context, R.color.widget_emerald_secondary),
            accentText = ContextCompat.getColor(context, R.color.widget_emerald_accent),
            dividerColor = ContextCompat.getColor(context, R.color.widget_emerald_divider),
        )
    }
}
