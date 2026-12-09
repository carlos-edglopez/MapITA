package com.roblex.mapita.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = MapitaBurgundyLight,
    onPrimary = MapitaBurgundyDark,
    primaryContainer = MapitaBurgundy,
    onPrimaryContainer = Color.White,
    secondary = MapitaGoldLight,
    onSecondary = MapitaGoldDark,
    secondaryContainer = MapitaGoldDark,
    onSecondaryContainer = MapitaGoldLight,
    tertiary = MapitaGoldLight,
    onTertiary = MapitaGoldDark,
    background = Color(0xFF151114),
    onBackground = Color(0xFFF1E9EC),
    surface = MapitaDarkSurface,
    onSurface = Color(0xFFF1E9EC),
    surfaceVariant = Color(0xFF3A3034),
    onSurfaceVariant = Color(0xFFDDD0D5),
    outline = Color(0xFFAC969F),
)

private val LightColorScheme = lightColorScheme(
    primary = MapitaBurgundy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFBDDE4),
    onPrimaryContainer = MapitaBurgundyDark,
    secondary = MapitaGoldDark,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFE6A8),
    onSecondaryContainer = Color(0xFF493000),
    tertiary = MapitaGoldDark,
    onTertiary = Color.White,
    background = MapitaCream,
    onBackground = Color(0xFF241B1E),
    surface = Color.White,
    onSurface = Color(0xFF241B1E),
    surfaceVariant = Color(0xFFF2E7E9),
    onSurfaceVariant = Color(0xFF524448),
    outline = Color(0xFF817277),
)

@Composable
fun MapITATheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Parámetro conservado para llamadas existentes; la identidad visual es fija.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = content,
    )
}
