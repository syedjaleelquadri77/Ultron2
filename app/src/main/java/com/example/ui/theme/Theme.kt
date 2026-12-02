package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class UltronAccentPalette(
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbCyan: Color,
    val glassSurface: Color,
    val glassBorder: Color,
    val userBubbleStart: Color,
    val userBubbleEnd: Color,
    val aiBubbleSurface: Color
)

val LocalUltronAccents = staticCompositionLocalOf {
    UltronAccentPalette(
        orbPrimary = UltronViolet,
        orbSecondary = UltronBlue,
        orbCyan = UltronCyan,
        glassSurface = ObsidianGlass,
        glassBorder = GlassBorderLight,
        userBubbleStart = Color(0xFF4C35B8),
        userBubbleEnd = Color(0xFF2563EB),
        aiBubbleSurface = Color(0xD9101528)
    )
}

private val ObsidianColorScheme = darkColorScheme(
    primary = UltronViolet,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF2B1D5E),
    onPrimaryContainer = UltronVioletBright,
    secondary = UltronBlue,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF152954),
    onSecondaryContainer = Color(0xFF93C5FD),
    tertiary = UltronCyan,
    onTertiary = ObsidianVoid,
    tertiaryContainer = Color(0xFF0E3242),
    onTertiaryContainer = UltronCyanGlow,
    background = ObsidianVoid,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    outline = GlassBorderLight,
    outlineVariant = Color(0x26A8B3CF),
    error = ErrorCoral,
    onError = Color.White
)

private val NebulaColorScheme = darkColorScheme(
    primary = NebulaPrimary,
    onPrimary = NebulaBackground,
    primaryContainer = Color(0xFF3A1A66),
    onPrimaryContainer = Color(0xFFE9D5FF),
    secondary = UltronMagenta,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF42154C),
    onSecondaryContainer = Color(0xFFF5D0FE),
    tertiary = UltronCyan,
    onTertiary = NebulaBackground,
    background = NebulaBackground,
    onBackground = TextPrimary,
    surface = NebulaSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF1C1338),
    onSurfaceVariant = TextSecondary,
    outline = Color(0x4DC084FC),
    outlineVariant = Color(0x26C084FC),
    error = ErrorCoral,
    onError = Color.White
)

private val MidnightColorScheme = darkColorScheme(
    primary = MidnightPrimary,
    onPrimary = MidnightBackground,
    primaryContainer = Color(0xFF0C3654),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = MidnightSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1D2459),
    onSecondaryContainer = Color(0xFFC7D2FE),
    tertiary = UltronCyan,
    onTertiary = MidnightBackground,
    background = MidnightBackground,
    onBackground = TextPrimary,
    surface = MidnightSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF11223D),
    onSurfaceVariant = TextSecondary,
    outline = Color(0x4D38BDF8),
    outlineVariant = Color(0x2638BDF8),
    error = ErrorCoral,
    onError = Color.White
)

@Composable
fun UltronTheme(
    themeMode: String = "obsidian",
    content: @Composable () -> Unit
) {
    val (colorScheme, accents) = when (themeMode) {
        "nebula" -> NebulaColorScheme to UltronAccentPalette(
            orbPrimary = NebulaPrimary,
            orbSecondary = UltronMagenta,
            orbCyan = UltronCyan,
            glassSurface = Color(0xCC181033),
            glassBorder = Color(0x55C084FC),
            userBubbleStart = Color(0xFF7E22CE),
            userBubbleEnd = Color(0xFF3B82F6),
            aiBubbleSurface = Color(0xD9140E29)
        )
        "midnight" -> MidnightColorScheme to UltronAccentPalette(
            orbPrimary = MidnightPrimary,
            orbSecondary = MidnightSecondary,
            orbCyan = UltronCyanGlow,
            glassSurface = Color(0xCC0D1B30),
            glassBorder = Color(0x5538BDF8),
            userBubbleStart = Color(0xFF1D4ED8),
            userBubbleEnd = Color(0xFF0891B2),
            aiBubbleSurface = Color(0xD90A1628)
        )
        else -> ObsidianColorScheme to UltronAccentPalette(
            orbPrimary = UltronViolet,
            orbSecondary = UltronBlue,
            orbCyan = UltronCyan,
            glassSurface = ObsidianGlass,
            glassBorder = GlassBorderLight,
            userBubbleStart = Color(0xFF5B35D5),
            userBubbleEnd = Color(0xFF2563EB),
            aiBubbleSurface = Color(0xD9101528)
        )
    }

    CompositionLocalProvider(LocalUltronAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = UltronTypography,
            content = content
        )
    }
}
