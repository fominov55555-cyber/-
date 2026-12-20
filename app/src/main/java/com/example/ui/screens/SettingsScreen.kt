package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FixedSchedule8V
import com.example.data.model.BellSlotEntity
import com.example.data.model.SubgroupFilter
import com.example.data.model.WidgetPreferences
import com.example.data.model.WidgetThemeStyle
import com.example.data.model.formatTimeRange
import com.example.ui.components.ThemeDotChip
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.widget.WidgetUpdateHelper

@Composable
fun SettingsScreen(
    prefs: WidgetPreferences,
    bellSlots: List<BellSlotEntity>,
    onPinWidget: (compact: Boolean) -> Unit,
    onThemeChange: (WidgetThemeStyle) -> Unit,
    onShowRoomChange: (Boolean) -> Unit,
    onShowTeacherChange: (Boolean) -> Unit,
    onShowCountdownChange: (Boolean) -> Unit,
    onUpcomingLimitChange: (Int) -> Unit,
    onSubgroupFilterChange: (SubgroupFilter) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                Column {
                    Text(
                        text = "Виджет и звонки",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Класс ${FixedSchedule8V.CLASS_TITLE} • ${FixedSchedule8V.SCHOOL_YEAR}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            item {
                SectionCard(
                    title = "Добавить виджет на главный экран",
                    icon = Icons.Rounded.PushPin,
                ) {
                    Text(
                        text = "Виджет показывает живые часы, таймер до звонка и следующие уроки. Работает без интернета.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = { onPinWidget(false) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_pin_full"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Полный 4×2")
                        }
                        FilledTonalButton(
                            onClick = { onPinWidget(true) },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_pin_compact"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Мини 2×2")
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Совет: также можно удерживать пустое место на рабочем столе → «Виджеты» → «Звонок».",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                    )
                }
            }

            item {
                SectionCard(
                    title = "Оформление виджета",
                    icon = Icons.Rounded.Tune,
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WidgetThemeStyle.entries) { style ->
                            ThemeDotChip(
                                style = style,
                                selected = prefs.themeStyle == style,
                                onClick = { onThemeChange(style) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = "Подгруппа (английский и информатика)",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val items = listOf(
                            SubgroupFilter.ALL to "Обе",
                            SubgroupFilter.HALF_1 to "Пол. 1",
                            SubgroupFilter.HALF_2 to "Пол. 2",
                        )
                        items.forEachIndexed { idx, (filter, label) ->
                            SegmentedButton(
                                selected = prefs.subgroupFilter == filter,
                                onClick = { onSubgroupFilterChange(filter) },
                                shape = SegmentedButtonDefaults.itemShape(idx, items.size),
                                modifier = Modifier.testTag("subgroup_${filter.name.lowercase()}"),
                            ) {
                                Text(label, fontSize = 12.sp)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    PreferenceToggleRow(
                        title = "Таймер до звонка",
                        subtitle = "Обратный отсчёт секунд и минут",
                        checked = prefs.showCountdown,
                        onCheckedChange = onShowCountdownChange,
                    )
                    PreferenceToggleRow(
                        title = "Номер кабинета",
                        subtitle = "Отображать рядом с предметом",
                        checked = prefs.showRoom,
                        onCheckedChange = onShowRoomChange,
                    )
                    PreferenceToggleRow(
                        title = "Имя преподавателя",
                        subtitle = "В строке текущего урока",
                        checked = prefs.showTeacher,
                        onCheckedChange = onShowTeacherChange,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Количество следующих уроков в 4×2",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(1, 2, 3).forEachIndexed { idx, limit ->
                            SegmentedButton(
                                selected = prefs.upcomingLimit == limit,
                                onClick = { onUpcomingLimitChange(limit) },
                                shape = SegmentedButtonDefaults.itemShape(idx, 3),
                            ) {
                                Text("$limit")
                            }
                        }
                    }
                }
            }

            // Расписание звонков (только просмотр)
            item {
                SectionCard(
                    title = "Расписание звонков",
                    icon = Icons.Rounded.NotificationsActive,
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        bellSlots.forEach { slot ->
                            val duration = (slot.endMinutes - slot.startMinutes).coerceAtLeast(1)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "${slot.lessonNumber}",
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = formatTimeRange(slot.startMinutes, slot.endMinutes),
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "$duration мин",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // Стабильная работа виджета на Android и Infinix XOS
            item {
                val deviceLabel = WidgetUpdateHelper.deviceOptimizationLabel()
                val isTranssion = WidgetUpdateHelper.isInfinixOrTranssion()
                SectionCard(
                    title = "Оптимизация • $deviceLabel",
                    icon = Icons.Rounded.BatteryChargingFull,
                ) {
                    Text(
                        text = if (isTranssion) {
                            "На Infinix (XOS) система Phone Master может приостанавливать виджеты. Разрешите фоновую работу и отключите экономию батареи для «Звонка», чтобы таймер и уроки всегда обновлялись вовремя."
                        } else {
                            "Чтобы виджет стабильно обновлялся на Android (в том числе Infinix / XOS, Xiaomi, Samsung), разрешите фоновую работу без ограничений батареи."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        FilledTonalButton(
                            onClick = onOpenBatterySettings,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_battery_settings_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Text("Батарея")
                        }
                        FilledTonalButton(
                            onClick = onOpenAppSettings,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("open_app_settings_btn"),
                            shape = RoundedCornerShape(14.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("О приложении")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionCard(
    title: String,
    icon: ImageVector,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(24.dp))
                .padding(18.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun PreferenceToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}
