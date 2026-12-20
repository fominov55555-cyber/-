package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.MainViewModel
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.ZvonokTheme
import com.example.widget.WidgetUpdateHelper

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ZvonokTheme {
                ZvonokRootApp(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        WidgetUpdateHelper.refreshAllWidgets(this)
    }

    override fun onStop() {
        super.onStop()
        WidgetUpdateHelper.refreshAllWidgets(this)
    }
}

@Composable
private fun ZvonokRootApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = state.selectedTab != AppTab.TODAY) {
        viewModel.selectTab(AppTab.TODAY)
    }

    val pinWidgetAction: (Boolean) -> Unit = { compact ->
        val requested = WidgetUpdateHelper.requestPinWidget(context, compact)
        if (requested) {
            viewModel.emitMessage("Подтвердите добавление виджета на экран")
        } else {
            viewModel.emitMessage("Удерживайте пустое место на экране → Виджеты → Звонок")
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.selectedTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = state.selectedTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { TabIcon(tab = tab, selected = selected) },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("rail_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    val snapshot = state.snapshot
                    Crossfade(
                        targetState = state.selectedTab,
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            AppTab.TODAY -> if (snapshot != null) {
                                TodayScreen(
                                    snapshot = snapshot,
                                    prefs = state.widgetPrefs,
                                    previewCompact = state.previewCompactWidget,
                                    onPreviewCompactChange = viewModel::setPreviewCompact,
                                    onThemeChange = viewModel::setWidgetTheme,
                                    onPinWidget = pinWidgetAction,
                                    onRefreshWidgets = {
                                        WidgetUpdateHelper.refreshAllWidgets(context)
                                        viewModel.emitMessage("Виджет обновлён")
                                    },
                                    onOpenSchedule = { viewModel.selectTab(AppTab.SCHEDULE) },
                                )
                            }

                            AppTab.SCHEDULE -> ScheduleScreen(
                                selectedDay = state.selectedDayOfWeek,
                                todayIsoDay = snapshot?.currentDayOfWeek ?: 1,
                                allLessons = state.allLessons,
                                bellSlots = state.bellSlots,
                                subgroupFilter = state.widgetPrefs.subgroupFilter,
                                onSelectDay = viewModel::selectDay,
                            )

                            AppTab.WIDGET -> SettingsScreen(
                                prefs = state.widgetPrefs,
                                bellSlots = state.bellSlots,
                                onPinWidget = pinWidgetAction,
                                onThemeChange = viewModel::setWidgetTheme,
                                onShowRoomChange = viewModel::setShowRoom,
                                onShowTeacherChange = viewModel::setShowTeacher,
                                onShowCountdownChange = viewModel::setShowCountdown,
                                onUpcomingLimitChange = viewModel::setUpcomingLimit,
                                onSubgroupFilterChange = viewModel::setSubgroupFilter,
                                onOpenBatterySettings = {
                                    if (!WidgetUpdateHelper.openBatteryOptimizationSettings(context)) {
                                        viewModel.emitMessage("Откройте Настройки → Батарея → Звонок")
                                    }
                                },
                                onOpenAppSettings = {
                                    if (!WidgetUpdateHelper.openAppDetailsSettings(context)) {
                                        viewModel.emitMessage("Откройте Настройки → Приложения → Звонок")
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabIcon(tab: AppTab, selected: Boolean) {
    val icon = when (tab) {
        AppTab.TODAY -> if (selected) Icons.Rounded.Schedule else Icons.Outlined.Schedule
        AppTab.SCHEDULE -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
        AppTab.WIDGET -> if (selected) Icons.Rounded.Widgets else Icons.Outlined.Widgets
    }
    Icon(imageVector = icon, contentDescription = tab.label)
}
