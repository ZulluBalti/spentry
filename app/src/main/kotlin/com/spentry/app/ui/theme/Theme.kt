package com.spentry.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Violet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE9E2FF),
    onPrimaryContainer = Color(0xFF1F1147),
    secondary = Pink,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE0F0),
    onSecondaryContainer = Color(0xFF40142A),
    tertiary = Mint,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCDF5E2),
    onTertiaryContainer = Color(0xFF0E3A26),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1A1626),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1A1626),
    surfaceVariant = Color(0xFFEEE8F7),
    onSurfaceVariant = Color(0xFF49435A),
    outline = Color(0xFFB7AECC),
    outlineVariant = Color(0xFFE0D7EC),
    error = Color(0xFFB3261E),
    onError = Color.White,
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    scrim = Color(0xFF000000),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB9A6FF),
    onPrimary = Color(0xFF24105E),
    primaryContainer = Color(0xFF3C2780),
    onPrimaryContainer = Color(0xFFE9E2FF),
    secondary = Color(0xFFFFA5CC),
    onSecondary = Color(0xFF52102F),
    secondaryContainer = Color(0xFF70264C),
    onSecondaryContainer = Color(0xFFFFE0F0),
    tertiary = Color(0xFF7DEDB7),
    onTertiary = Color(0xFF0E3A26),
    tertiaryContainer = Color(0xFF15583B),
    onTertiaryContainer = Color(0xFFCDF5E2),
    background = Color(0xFF120F1B),
    onBackground = Color(0xFFE9E3F5),
    surface = Color(0xFF1A1626),
    onSurface = Color(0xFFE9E3F5),
    surfaceVariant = Color(0xFF2A2438),
    onSurfaceVariant = Color(0xFFC3BBD5),
    outline = Color(0xFF635A78),
    outlineVariant = Color(0xFF3A3450),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    scrim = Color(0xFF000000),
)

@Composable
fun SpentryTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colors = if (darkTheme) DarkColors else LightColors
    MaterialTheme(
        colorScheme = colors,
        typography = SpentryTypography,
        content = content,
    )
}
