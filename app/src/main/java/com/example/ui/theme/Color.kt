package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Brand & surface tokens — Modern Academic / Swiss Precision Timetable
val CobaltPrimary = Color(0xFF2440E8)
val CobaltLight = Color(0xFF7D95FF)
val CobaltContainerLight = Color(0xFFE7ECFF)
val CobaltContainerDark = Color(0xFF1D295E)

val CoralAccent = Color(0xFFFF7A3D)
val CoralContainerLight = Color(0xFFFFEDE5)
val CoralContainerDark = Color(0xFF472312)

val EmeraldLive = Color(0xFF00A676)
val EmeraldLiveBright = Color(0xFF10D49B)
val EmeraldContainerLight = Color(0xFFE0F7F0)
val EmeraldContainerDark = Color(0xFF0E382D)

// Light neutrals
val PorcelainBackground = Color(0xFFF4F6FB)
val PorcelainSurface = Color(0xFFFFFFFF)
val PorcelainSurfaceVariant = Color(0xFFEAEEF6)
val InkOnLight = Color(0xFF0F172A)
val SlateOnLight = Color(0xFF53607A)
val HairlineLight = Color(0xFFE1E6F0)

// Dark neutrals
val ObsidianBackground = Color(0xFF0B0F19)
val ObsidianSurface = Color(0xFF141A29)
val ObsidianSurfaceVariant = Color(0xFF1E263B)
val InkOnDark = Color(0xFFF1F5F9)
val SlateOnDark = Color(0xFF94A3B8)
val HairlineDark = Color(0xFF263047)

// Subject Color Palette (8 distinct balanced accents)
val SubjectPaletteColors = listOf(
    Color(0xFF2D4EFF), // 0: Алгебра / Cobalt
    Color(0xFF00A676), // 1: Информатика / Emerald
    Color(0xFFF59E0B), // 2: История / Amber
    Color(0xFFF43F5E), // 3: Русский и литература / Coral
    Color(0xFF8B5CF6), // 4: Классный час / Violet
    Color(0xFF0891B2), // 5: Физика и география / Cyan
    Color(0xFF0284C7), // 6: Иностранный / Sky
    Color(0xFFC026D3), // 7: Химия / Plum
)

val SubjectPaletteNames = listOf(
    "Кобальт",
    "Изумруд",
    "Янтарь",
    "Коралл",
    "Фиолет",
    "Бирюза",
    "Небо",
    "Слива",
)

fun subjectColorAt(index: Int): Color {
    val safe = ((index % SubjectPaletteColors.size) + SubjectPaletteColors.size) % SubjectPaletteColors.size
    return SubjectPaletteColors[safe]
}
