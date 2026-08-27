package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SkipperPrimary,
    onPrimary = Color(0xFF381E72),
    primaryContainer = SkipperPrimaryDark,
    onPrimaryContainer = Color(0xFFEADDFF),
    secondary = SkipperSecondary,
    onSecondary = Color(0xFF332D41),
    secondaryContainer = Color(0xFF4A4458),
    onSecondaryContainer = Color(0xFFE8DEF8),
    tertiary = SkipperTertiary,
    onTertiary = Color(0xFF492532),
    tertiaryContainer = Color(0xFF633B48),
    onTertiaryContainer = Color(0xFFFFD8E4),
    background = SkipperBackground,
    onBackground = SkipperTextPrimary,
    surface = SkipperSurface,
    onSurface = SkipperTextPrimary,
    surfaceVariant = SkipperSurfaceVariant,
    onSurfaceVariant = SkipperTextSecondary,
    outline = SkipperBorder,
    outlineVariant = SkipperBorder,
    error = SkipperDanger,
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Default to sleek dark mode for Skipper
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
