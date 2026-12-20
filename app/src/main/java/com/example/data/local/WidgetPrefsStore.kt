package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.SubgroupFilter
import com.example.data.model.WidgetPreferences
import com.example.data.model.WidgetThemeStyle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class WidgetPrefsStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(read())
    val state: StateFlow<WidgetPreferences> = _state.asStateFlow()

    fun read(): WidgetPreferences = WidgetPreferences(
        themeStyle = WidgetThemeStyle.fromId(prefs.getInt(KEY_THEME, WidgetThemeStyle.DARK_OBSIDIAN.id)),
        showRoom = prefs.getBoolean(KEY_SHOW_ROOM, true),
        showTeacher = prefs.getBoolean(KEY_SHOW_TEACHER, false),
        showCountdown = prefs.getBoolean(KEY_SHOW_COUNTDOWN, true),
        upcomingLimit = prefs.getInt(KEY_UPCOMING_LIMIT, 3).coerceIn(1, 3),
        subgroupFilter = SubgroupFilter.fromId(prefs.getInt(KEY_SUBGROUP_FILTER, SubgroupFilter.ALL.id)),
    )

    fun update(transform: (WidgetPreferences) -> WidgetPreferences) {
        val next = transform(read())
        prefs.edit()
            .putInt(KEY_THEME, next.themeStyle.id)
            .putBoolean(KEY_SHOW_ROOM, next.showRoom)
            .putBoolean(KEY_SHOW_TEACHER, next.showTeacher)
            .putBoolean(KEY_SHOW_COUNTDOWN, next.showCountdown)
            .putInt(KEY_UPCOMING_LIMIT, next.upcomingLimit)
            .putInt(KEY_SUBGROUP_FILTER, next.subgroupFilter.id)
            .apply()
        _state.value = next
    }

    companion object {
        private const val PREFS_NAME = "zvonok_widget_prefs"
        private const val KEY_THEME = "widget_theme"
        private const val KEY_SHOW_ROOM = "show_room"
        private const val KEY_SHOW_TEACHER = "show_teacher"
        private const val KEY_SHOW_COUNTDOWN = "show_countdown"
        private const val KEY_UPCOMING_LIMIT = "upcoming_limit"
        private const val KEY_SUBGROUP_FILTER = "subgroup_filter"
    }
}
