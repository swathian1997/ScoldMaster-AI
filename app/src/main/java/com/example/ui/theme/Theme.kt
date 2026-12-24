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
data class ComicColors(
    val inkBorder: Color,
    val shadowColor: Color,
    val bubbleUser: Color,
    val bubbleAi: Color,
    val halftoneDot: Color,
    val badgeYellow: Color,
    val badgeCobalt: Color,
    val badgeRed: Color
)

private val LightComicColors = ComicColors(
    inkBorder = Color(0xFF7FAFAE),
    shadowColor = Color.Transparent,
    bubbleUser = PaletteButter,
    bubbleAi = LightWhite,
    halftoneDot = Color(0x186AB0AF),
    badgeYellow = PaletteButter,
    badgeCobalt = PaletteTeal,
    badgeRed = PaletteCoral
)

private val DarkComicColors = ComicColors(
    inkBorder = PaletteTeal,
    shadowColor = Color(0xFF0C1212),
    bubbleUser = Color(0xFF474122),
    bubbleAi = ComicNightSurface,
    halftoneDot = Color(0x206AB0AF),
    badgeYellow = PaletteButter,
    badgeCobalt = PaletteTeal,
    badgeRed = PaletteCoral
)

val LocalComicColors = staticCompositionLocalOf { LightComicColors }

private val LightColorScheme = lightColorScheme(
    primary = PaletteTeal,
    onPrimary = DeepTealInk,
    primaryContainer = PaletteCoral,
    onPrimaryContainer = DeepTealInk,
    secondary = PaletteCoral,
    onSecondary = DeepTealInk,
    secondaryContainer = PaletteButter,
    onSecondaryContainer = DeepTealInk,
    tertiary = TealInkAccent,
    onTertiary = LightWhite,
    tertiaryContainer = PaletteButter,
    onTertiaryContainer = DeepTealInk,
    background = LightCanvas,
    onBackground = DeepTealInk,
    surface = LightWhite,
    onSurface = DeepTealInk,
    surfaceVariant = LightPaper,
    onSurfaceVariant = MutedTealInk,
    outline = Color(0xFF7FAFAE),
    error = ComicErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = PaletteTeal,
    onPrimary = DeepTealInk,
    primaryContainer = Color(0xFF284D4C),
    onPrimaryContainer = ComicNightCream,
    secondary = PaletteCoral,
    onSecondary = DeepTealInk,
    secondaryContainer = Color(0xFF4D2E28),
    onSecondaryContainer = ComicNightCream,
    tertiary = PaletteButter,
    onTertiary = DeepTealInk,
    tertiaryContainer = Color(0xFF453F1D),
    onTertiaryContainer = ComicNightCream,
    background = ComicNightBg,
    onBackground = ComicNightCream,
    surface = ComicNightSurface,
    onSurface = ComicNightCream,
    surfaceVariant = ComicNightPaper,
    onSurfaceVariant = ComicNightMuted,
    outline = PaletteTeal,
    error = Color(0xFFFF6B6B),
    onError = DeepTealInk
)

val ComicShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp)
)

@Composable
fun ScoldMasterTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val comicColors = if (darkTheme) DarkComicColors else LightComicColors

    CompositionLocalProvider(LocalComicColors provides comicColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = ComicShapes,
            content = content
        )
    }
}
