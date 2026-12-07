package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val CaribbeanLightColorScheme = lightColorScheme(
    primary = DominicanBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E4FF),
    onPrimaryContainer = DominicanBlue,
    secondary = DominicanRed,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFDAD9),
    onSecondaryContainer = Color(0xFF410006),
    tertiary = CaribbeanGold,
    onTertiary = Color(0xFF281800),
    tertiaryContainer = Color(0xFFFFE082),
    onTertiaryContainer = Color(0xFF2D1B00),
    background = IvoryBackground,
    onBackground = InkDark,
    surface = IvorySurface,
    onSurface = InkDark,
    surfaceVariant = IvorySurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = Color(0xFFCBBBA4),
)

private val CaribbeanDarkColorScheme = darkColorScheme(
    primary = Color(0xFF8BB8FF),
    onPrimary = DominicanBlue,
    primaryContainer = Color(0xFF104282),
    onPrimaryContainer = Color(0xFFD6E4FF),
    secondary = Color(0xFFFF8A80),
    onSecondary = Color(0xFF5F000C),
    secondaryContainer = DominicanRed,
    onSecondaryContainer = Color.White,
    tertiary = CaribbeanGold,
    onTertiary = Color(0xFF2D1B00),
    tertiaryContainer = Color(0xFF664400),
    onTertiaryContainer = Color(0xFFFFE082),
    background = NightBackground,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceVariant,
    onSurfaceVariant = NightInkMuted,
    outline = Color(0xFF3E4C63),
)

val DominoShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun DominoRdTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    textScaleFactor: Float = 1.0f,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) CaribbeanDarkColorScheme else CaribbeanLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = buildAppTypography(textScaleFactor),
        shapes = DominoShapes,
        content = content,
    )
}
