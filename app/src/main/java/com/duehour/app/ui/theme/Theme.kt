package com.duehour.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val displayName: String, val description: String) {
    LIGHT("Light Mode", "Clean light surfaces with vibrant green"),
    DARK("Dark Mode", "Deep obsidian dark with electric green")
}

private val LightModeColorScheme = lightColorScheme(
    primary = EmeraldLight,
    onPrimary = Color.White,
    primaryContainer = EmeraldLightContainer,
    onPrimaryContainer = Color(0xFF0A4D22),
    secondary = AmberAccent,
    onSecondary = LightTextPrimary,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = Color(0xFF785304),
    tertiary = LightTextPrimary,
    onTertiary = Color.White,
    tertiaryContainer = LightSurfaceVariant,
    onTertiaryContainer = LightTextPrimary,
    background = LightBg,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    outline = LightOutline,
    outlineVariant = LightOutline,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainerLight,
    onErrorContainer = DangerRed
)

private val DarkModeColorScheme = darkColorScheme(
    primary = ElectricGreen,
    onPrimary = ElectricGreenDark,
    primaryContainer = ElectricGreenContainerDark,
    onPrimaryContainer = ElectricGreen,
    secondary = AmberAccent,
    onSecondary = ElectricGreenDark,
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = AmberAccent,
    tertiary = DarkTextPrimary,
    onTertiary = DarkBg,
    tertiaryContainer = DarkSurfaceVariant,
    onTertiaryContainer = DarkTextPrimary,
    background = DarkBg,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = DarkOutline,
    outlineVariant = DarkOutline,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerContainerDark,
    onErrorContainer = Color(0xFFFCA5A5)
)

@Composable
fun DueHourTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val colorScheme = when (themeMode) {
        AppThemeMode.LIGHT -> LightModeColorScheme
        AppThemeMode.DARK -> DarkModeColorScheme
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DueHourTypography,
        content = content
    )
}
