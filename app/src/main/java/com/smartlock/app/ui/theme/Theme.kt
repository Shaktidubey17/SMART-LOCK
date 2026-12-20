package com.smartlock.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Typography
import com.smartlock.app.data.ThemeMode

// Palette from the SMART LOCK specification.
val SlBackground = Color(0xFF080B14)
val SlSurface = Color(0xFF111827)
val SlNeonBlue = Color(0xFF00B8FF)
val SlBlue = Color(0xFF247BFF)
val SlText = Color(0xFFFFFFFF)
val SlTextSecondary = Color(0xFF9CA3AF)
val SlSuccess = Color(0xFF22C55E)
val SlError = Color(0xFFEF4444)

private val DarkColors = darkColorScheme(
    primary = SlNeonBlue,
    onPrimary = SlBackground,
    secondary = SlBlue,
    onSecondary = SlText,
    background = SlBackground,
    onBackground = SlText,
    surface = SlSurface,
    onSurface = SlText,
    surfaceVariant = SlSurface,
    onSurfaceVariant = SlTextSecondary,
    error = SlError,
    onError = SlText
)

private val LightColors = lightColorScheme(
    primary = SlBlue,
    onPrimary = SlText,
    secondary = SlNeonBlue,
    onSecondary = SlBackground,
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF0B1020),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0B1020),
    surfaceVariant = Color(0xFFE8EDF5),
    onSurfaceVariant = Color(0xFF4B5563),
    error = SlError,
    onError = SlText
)

private val AppTypography = Typography(
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 26.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 20.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 14.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 14.sp)
)

@Composable
fun SmartLockTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val dark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    // Premium black is the default. System dark mode is ignored on purpose: the user chooses in Settings.
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}

@Suppress("unused")
@Composable
fun isDarkSystem(): Boolean = isSystemInDarkTheme()
