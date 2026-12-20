package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ZvonokApp
import com.example.data.FixedSchedule8V
import com.example.data.ScheduleCalculator
import com.example.data.model.BellSlotEntity
import com.example.data.model.LessonEntity
import com.example.data.model.ScheduleSnapshot
import com.example.data.model.SubgroupFilter
import com.example.data.model.WidgetPreferences
import com.example.data.model.WidgetThemeStyle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import java.util.Calendar

enum class AppTab(val label: String) {
    TODAY("Сейчас"),
    SCHEDULE("Расписание"),
    WIDGET("Виджет"),
}

data class MainUiState(
    val selectedTab: AppTab = AppTab.TODAY,
    val selectedDayOfWeek: Int = defaultSchoolDay(),
    val previewCompactWidget: Boolean = false,
    val allLessons: List<LessonEntity> = FixedSchedule8V.lessons,
    val bellSlots: List<BellSlotEntity> = FixedSchedule8V.bellSlots,
    val widgetPrefs: WidgetPreferences = WidgetPreferences(),
    val snapshot: ScheduleSnapshot? = null,
    val nowMillis: Long = System.currentTimeMillis(),
)

private fun defaultSchoolDay(): Int {
    val iso = ScheduleCalculator.calendarDayToIso(Calendar.getInstance().get(Calendar.DAY_OF_WEEK))
    return if (iso in 1..5) iso else 1
}

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = (application as ZvonokApp).repository

    private val _selectedTab = MutableStateFlow(AppTab.TODAY)
    private val _selectedDay = MutableStateFlow(defaultSchoolDay())
    private val _previewCompact = MutableStateFlow(false)

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    // Тикер останавливается автоматически, когда приложение уходит в фон (экономия батареи на Android/Infinix)
    private val tickerFlow: Flow<Long> = flow {
        while (true) {
            val now = System.currentTimeMillis()
            emit(now)
            val delayToNextSecond = (1_000L - (now % 1_000L)).coerceIn(250L, 1_000L)
            delay(delayToNextSecond)
        }
    }

    val uiState: StateFlow<MainUiState> = combine(
        _selectedTab,
        _selectedDay,
        _previewCompact,
        tickerFlow,
        repository.widgetPrefs,
    ) { tab, day, compact, now, prefs ->
        val snapshot = ScheduleCalculator.calculate(
            nowMillis = now,
            allLessons = repository.allLessons,
            bellSlots = repository.bellSlots,
        )
        MainUiState(
            selectedTab = tab,
            selectedDayOfWeek = day,
            previewCompactWidget = compact,
            allLessons = repository.allLessons,
            bellSlots = repository.bellSlots,
            widgetPrefs = prefs,
            snapshot = snapshot,
            nowMillis = now,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState(
            snapshot = ScheduleCalculator.calculate(
                nowMillis = System.currentTimeMillis(),
                allLessons = repository.allLessons,
                bellSlots = repository.bellSlots,
            ),
        ),
    )

    fun selectTab(tab: AppTab) {
        _selectedTab.value = tab
    }

    fun selectDay(dayOfWeek: Int) {
        _selectedDay.value = dayOfWeek.coerceIn(1, 5)
    }

    fun setPreviewCompact(compact: Boolean) {
        _previewCompact.value = compact
    }

    fun setWidgetTheme(style: WidgetThemeStyle) {
        repository.updateWidgetPrefs { it.copy(themeStyle = style) }
    }

    fun setShowRoom(show: Boolean) {
        repository.updateWidgetPrefs { it.copy(showRoom = show) }
    }

    fun setShowTeacher(show: Boolean) {
        repository.updateWidgetPrefs { it.copy(showTeacher = show) }
    }

    fun setShowCountdown(show: Boolean) {
        repository.updateWidgetPrefs { it.copy(showCountdown = show) }
    }

    fun setUpcomingLimit(limit: Int) {
        repository.updateWidgetPrefs { it.copy(upcomingLimit = limit.coerceIn(1, 3)) }
    }

    fun setSubgroupFilter(filter: SubgroupFilter) {
        repository.updateWidgetPrefs { it.copy(subgroupFilter = filter) }
    }

    fun emitMessage(msg: String) {
        _messages.tryEmit(msg)
    }
}
