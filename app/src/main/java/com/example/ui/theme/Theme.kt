package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class OsPalette(
    val isDark: Boolean,
    val accent: Color,
    val accentSoft: Color,
    val windowBg: Color,
    val windowHeader: Color,
    val windowSidebar: Color,
    val surfaceElevated: Color,
    val surfaceSubtle: Color,
    val border: Color,
    val borderStrong: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val taskbarBg: Color,
    val taskbarHighlight: Color,
    val danger: Color = FluentRose,
    val success: Color = FluentEmerald,
    val warning: Color = FluentAmber,
)

val LocalOsPalette = staticCompositionLocalOf {
    buildOsPalette(isDark = true, accent = FluentBlue)
}

fun buildOsPalette(isDark: Boolean, accent: Color): OsPalette {
    return if (isDark) {
        OsPalette(
            isDark = true,
            accent = accent,
            accentSoft = accent.copy(alpha = 0.22f),
            windowBg = Color(0xEE181A20),
            windowHeader = Color(0xF520232B),
            windowSidebar = Color(0xE014161B),
            surfaceElevated = Color(0xFF252933),
            surfaceSubtle = Color(0xFF1E2129),
            border = Color(0x28FFFFFF),
            borderStrong = Color(0x3DFFFFFF),
            textPrimary = Color(0xFFF5F7FA),
            textSecondary = Color(0xFFD1D5DB),
            textMuted = Color(0xFF8E95A2),
            taskbarBg = Color(0xB8181A20),
            taskbarHighlight = Color(0x2BFFFFFF),
        )
    } else {
        OsPalette(
            isDark = false,
            accent = accent,
            accentSoft = accent.copy(alpha = 0.16f),
            windowBg = Color(0xF4F7F8FA),
            windowHeader = Color(0xFAFBFBFD),
            windowSidebar = Color(0xE8ECEEF2),
            surfaceElevated = Color(0xFFFFFFFF),
            surfaceSubtle = Color(0xFFE9ECF1),
            border = Color(0x1F000000),
            borderStrong = Color(0x33000000),
            textPrimary = Color(0xFF111317),
            textSecondary = Color(0xFF3A3F47),
            textMuted = Color(0xFF6B7280),
            taskbarBg = Color(0xC2F5F7FA),
            taskbarHighlight = Color(0x18000000),
        )
    }
}

fun accentColorForId(accentId: String): Color = when (accentId) {
    "emerald" -> FluentEmerald
    "violet" -> FluentViolet
    "amber" -> FluentAmber
    "rose" -> FluentRose
    "indigo" -> FluentIndigo
    else -> FluentBlue
}

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun DevRoomTheme(
    darkTheme: Boolean = true,
    accentColor: Color = FluentBlue,
    content: @Composable () -> Unit,
) {
    val osPalette = buildOsPalette(isDark = darkTheme, accent = accentColor)
    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = accentColor,
            onPrimary = Color(0xFF06131F),
            secondary = FluentCyan,
            tertiary = FluentIndigo,
            background = DarkDesktopBase,
            surface = DarkSurfaceGlass,
            surfaceVariant = DarkSurfaceSubtle,
            onBackground = DarkInk,
            onSurface = DarkInk,
            onSurfaceVariant = DarkMutedInk,
            outline = DarkBorder,
        )
    } else {
        lightColorScheme(
            primary = accentColor,
            onPrimary = Color.White,
            secondary = FluentBlueDeep,
            tertiary = FluentIndigo,
            background = LightDesktopBase,
            surface = LightSurfaceGlass,
            surfaceVariant = LightSurfaceSubtle,
            onBackground = LightInk,
            onSurface = LightInk,
            onSurfaceVariant = LightMutedInk,
            outline = LightBorder,
        )
    }

    CompositionLocalProvider(LocalOsPalette provides osPalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = AppShapes,
            content = content,
        )
    }
}
