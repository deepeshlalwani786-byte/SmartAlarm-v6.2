package com.smartalarm.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import com.smartalarm.app.data.model.ThemeMode
import com.smartalarm.app.data.model.ThemePalette

val TabularStyle = TextStyle(fontFeatureSettings = "tnum")

private fun lightSchemeFor(palette: ThemePalette): ColorScheme = when (palette) {
    ThemePalette.OCEAN_INDIGO -> lightColorScheme(
        primary = Color(0xFF3F51B5),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E7FF),
        onPrimaryContainer = Color(0xFF1A237E),
        secondary = Color(0xFF4F46E5),
        onSecondary = Color.White,
        background = Color(0xFFF6F8FC),
        onBackground = Color(0xFF111827),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF111827),
        surfaceVariant = Color(0xFFECEFF6),
        onSurfaceVariant = Color(0xFF4B5563),
        outline = Color(0xFFD1D5DB),
        outlineVariant = Color(0xFFE5E7EB)
    )
    ThemePalette.EMERALD_SAGE -> lightColorScheme(
        primary = Color(0xFF0F766E),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFCCFBF1),
        onPrimaryContainer = Color(0xFF115E59),
        secondary = Color(0xFF0D9488),
        onSecondary = Color.White,
        background = Color(0xFFF3F8F7),
        onBackground = Color(0xFF0F172A),
        surface = Color.White,
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE4EFED),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1),
        outlineVariant = Color(0xFFE2E8F0)
    )
    ThemePalette.AMBER_SUNSET -> lightColorScheme(
        primary = Color(0xFFB45309),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFEF3C7),
        onPrimaryContainer = Color(0xFF78350F),
        secondary = Color(0xFFD97706),
        onSecondary = Color.White,
        background = Color(0xFFFCF9F4),
        onBackground = Color(0xFF1C1917),
        surface = Color.White,
        onSurface = Color(0xFF1C1917),
        surfaceVariant = Color(0xFFF3ECE2),
        onSurfaceVariant = Color(0xFF57534E),
        outline = Color(0xFFD6D3D1),
        outlineVariant = Color(0xFFE7E5E4)
    )
    ThemePalette.ROSE_QUARTZ -> lightColorScheme(
        primary = Color(0xFFBE185D),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFCE7F3),
        onPrimaryContainer = Color(0xFF831843),
        secondary = Color(0xFFDB2777),
        onSecondary = Color.White,
        background = Color(0xFFFCF7FA),
        onBackground = Color(0xFF1F2937),
        surface = Color.White,
        onSurface = Color(0xFF1F2937),
        surfaceVariant = Color(0xFFF3E8EE),
        onSurfaceVariant = Color(0xFF52525B),
        outline = Color(0xFFD4D4D8),
        outlineVariant = Color(0xFFE4E4E7)
    )
    ThemePalette.NORDIC_SLATE -> lightColorScheme(
        primary = Color(0xFF334155),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE2E8F0),
        onPrimaryContainer = Color(0xFF0F172A),
        secondary = Color(0xFF475569),
        onSecondary = Color.White,
        background = Color(0xFFF5F7FA),
        onBackground = Color(0xFF0F172A),
        surface = Color.White,
        onSurface = Color(0xFF0F172A),
        surfaceVariant = Color(0xFFE9EDF2),
        onSurfaceVariant = Color(0xFF475569),
        outline = Color(0xFFCBD5E1),
        outlineVariant = Color(0xFFE2E8F0)
    )
}

private fun darkSchemeFor(palette: ThemePalette): ColorScheme = when (palette) {
    ThemePalette.OCEAN_INDIGO -> darkColorScheme(
        primary = Color(0xFF8C9EFF),
        onPrimary = Color(0xFF10194E),
        primaryContainer = Color(0xFF283593),
        onPrimaryContainer = Color(0xFFE0E7FF),
        secondary = Color(0xFFA5B4FC),
        onSecondary = Color(0xFF1E1B4B),
        background = Color(0xFF0E121B),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF161C2B),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF1F273B),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF334155),
        outlineVariant = Color(0xFF232C42)
    )
    ThemePalette.EMERALD_SAGE -> darkColorScheme(
        primary = Color(0xFF5EEAD4),
        onPrimary = Color(0xFF042F2E),
        primaryContainer = Color(0xFF115E59),
        onPrimaryContainer = Color(0xFFCCFBF1),
        secondary = Color(0xFF2DD4BF),
        onSecondary = Color(0xFF042F2E),
        background = Color(0xFF0B1413),
        onBackground = Color(0xFFECFDF5),
        surface = Color(0xFF121F1D),
        onSurface = Color(0xFFECFDF5),
        surfaceVariant = Color(0xFF1B2B28),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF2D433F),
        outlineVariant = Color(0xFF1E302D)
    )
    ThemePalette.AMBER_SUNSET -> darkColorScheme(
        primary = Color(0xFFFBBF24),
        onPrimary = Color(0xFF451A03),
        primaryContainer = Color(0xFF92400E),
        onPrimaryContainer = Color(0xFFFEF3C7),
        secondary = Color(0xFFF59E0B),
        onSecondary = Color(0xFF451A03),
        background = Color(0xFF14110C),
        onBackground = Color(0xFFFAFAF9),
        surface = Color(0xFF1E1A13),
        onSurface = Color(0xFFFAFAF9),
        surfaceVariant = Color(0xFF2A241A),
        onSurfaceVariant = Color(0xFFA8A29E),
        outline = Color(0xFF44403C),
        outlineVariant = Color(0xFF2F2A22)
    )
    ThemePalette.ROSE_QUARTZ -> darkColorScheme(
        primary = Color(0xFFF472B6),
        onPrimary = Color(0xFF500724),
        primaryContainer = Color(0xFF9D174D),
        onPrimaryContainer = Color(0xFFFCE7F3),
        secondary = Color(0xFFEC4899),
        onSecondary = Color(0xFF500724),
        background = Color(0xFF160E13),
        onBackground = Color(0xFFFDF2F8),
        surface = Color(0xFF21161D),
        onSurface = Color(0xFFFDF2F8),
        surfaceVariant = Color(0xFF2E1F28),
        onSurfaceVariant = Color(0xFFA1A1AA),
        outline = Color(0xFF48323F),
        outlineVariant = Color(0xFF33232D)
    )
    ThemePalette.NORDIC_SLATE -> darkColorScheme(
        primary = Color(0xFF94A3B8),
        onPrimary = Color(0xFF0F172A),
        primaryContainer = Color(0xFF334155),
        onPrimaryContainer = Color(0xFFF1F5F9),
        secondary = Color(0xFFCBD5E1),
        onSecondary = Color(0xFF0F172A),
        background = Color(0xFF0C1016),
        onBackground = Color(0xFFF1F5F9),
        surface = Color(0xFF141A23),
        onSurface = Color(0xFFF1F5F9),
        surfaceVariant = Color(0xFF1E2633),
        onSurfaceVariant = Color(0xFF94A3B8),
        outline = Color(0xFF334155),
        outlineVariant = Color(0xFF232C3B)
    )
}

@Composable
fun SmartAlarmTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ThemePalette = ThemePalette.OCEAN_INDIGO,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) darkSchemeFor(palette) else lightSchemeFor(palette),
        content = content
    )
}
