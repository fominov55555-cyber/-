package com.example.data

import android.content.Context
import com.example.data.local.WidgetPrefsStore
import com.example.data.model.BellSlotEntity
import com.example.data.model.LessonEntity
import com.example.data.model.WidgetPreferences
import com.example.widget.WidgetUpdateHelper
import kotlinx.coroutines.flow.StateFlow

class ScheduleRepository(private val context: Context) {
    val prefsStore = WidgetPrefsStore(context)

    val allLessons: List<LessonEntity> = FixedSchedule8V.lessons
    val bellSlots: List<BellSlotEntity> = FixedSchedule8V.bellSlots
    val widgetPrefs: StateFlow<WidgetPreferences> = prefsStore.state

    fun updateWidgetPrefs(transform: (WidgetPreferences) -> WidgetPreferences) {
        prefsStore.update(transform)
        WidgetUpdateHelper.refreshAllWidgets(context)
    }
}
