package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class GlassThemeMode {
    MIDNIGHT,
    AURORA
}

@Immutable
data class LiquidGlassPalette(
    val backdropBase: Color,
    val backdropMid: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassHighlightBorder: Color,
    val glassMidBorder: Color,
    val glassLowBorder: Color,
    val innerSheen: Color,
    val dockFill: Color,
    val dockIndicator: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val success: Color,
    val warning: Color
)

private val MidnightGlassPalette = LiquidGlassPalette(
    backdropBase = DeepObsidian,
    backdropMid = MidnightNavy,
    orbPrimary = Color(0xFF1D4ED8),
    orbSecondary = Color(0xFF0EA5E9),
    orbTertiary = Color(0xFF7C3AED),
    glassFillTop = Color(0x2EFFFFFF),
    glassFillBottom = Color(0x10B8D4FF),
    glassHighlightBorder = Color(0x88FFFFFF),
    glassMidBorder = Color(0x3890E0EF),
    glassLowBorder = Color(0x18FFFFFF),
    innerSheen = Color(0x24FFFFFF),
    dockFill = Color(0xCC0D152C),
    dockIndicator = Color(0x334CC9F0),
    textPrimary = GlassWhiteHigh,
    textSecondary = GlassWhiteMedium,
    textMuted = GlassWhiteMuted,
    accentPrimary = ElectricCyan,
    accentSecondary = LuminousRose,
    success = EmeraldMint,
    warning = WarmAmberGlow
)

private val AuroraGlassPalette = LiquidGlassPalette(
    backdropBase = AuroraBase,
    backdropMid = AuroraSky,
    orbPrimary = AuroraTeal,
    orbSecondary = AuroraViolet,
    orbTertiary = AuroraPeach,
    glassFillTop = Color(0x36FFFFFF),
    glassFillBottom = Color(0x16CBE8FF),
    glassHighlightBorder = Color(0x99FFFFFF),
    glassMidBorder = Color(0x4564DFDF),
    glassLowBorder = Color(0x20FFFFFF),
    innerSheen = Color(0x30FFFFFF),
    dockFill = Color(0xCC112548),
    dockIndicator = Color(0x3D64DFDF),
    textPrimary = GlassWhiteHigh,
    textSecondary = Color(0xFFD6E5FA),
    textMuted = Color(0xFF9EB4D4),
    accentPrimary = PrismAqua,
    accentSecondary = AuroraPeach,
    success = EmeraldMint,
    warning = WarmAmberGlow
)

val LocalLiquidGlassPalette = staticCompositionLocalOf { MidnightGlassPalette }

private val MidnightColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF041322),
    primaryContainer = Color(0xFF123656),
    onPrimaryContainer = Color(0xFFD6F3FF),
    secondary = SoftLavender,
    onSecondary = Color(0xFF140B2D),
    secondaryContainer = Color(0xFF281F52),
    onSecondaryContainer = Color(0xFFE9DDFF),
    tertiary = LuminousRose,
    onTertiary = Color(0xFF2A0514),
    background = DeepObsidian,
    onBackground = GlassWhiteHigh,
    surface = MidnightNavy,
    onSurface = GlassWhiteHigh,
    surfaceVariant = Color(0xFF16213E),
    onSurfaceVariant = GlassWhiteMedium,
    outline = Color(0x44FFFFFF),
    outlineVariant = Color(0x22FFFFFF),
    error = Color(0xFFFF6B7A),
    onError = Color(0xFF2E030A)
)

private val AuroraColorScheme = darkColorScheme(
    primary = PrismAqua,
    onPrimary = Color(0xFF031F1E),
    primaryContainer = Color(0xFF144B54),
    onPrimaryContainer = Color(0xFFD4FFF9),
    secondary = AuroraViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFF2B2460),
    onSecondaryContainer = Color(0xFFEAE3FF),
    tertiary = AuroraPeach,
    onTertiary = Color(0xFF2D1102),
    background = AuroraBase,
    onBackground = GlassWhiteHigh,
    surface = AuroraSky,
    onSurface = GlassWhiteHigh,
    surfaceVariant = Color(0xFF1E3762),
    onSurfaceVariant = Color(0xFFD6E5FA),
    outline = Color(0x55FFFFFF),
    outlineVariant = Color(0x28FFFFFF),
    error = Color(0xFFFF7A85),
    onError = Color(0xFF2E030A)
)

val MiladiShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

@Composable
fun MiladiTheme(
    glassMode: GlassThemeMode = GlassThemeMode.MIDNIGHT,
    content: @Composable () -> Unit
) {
    val palette = when (glassMode) {
        GlassThemeMode.MIDNIGHT -> MidnightGlassPalette
        GlassThemeMode.AURORA -> AuroraGlassPalette
    }
    val colorScheme = when (glassMode) {
        GlassThemeMode.MIDNIGHT -> MidnightColorScheme
        GlassThemeMode.AURORA -> AuroraColorScheme
    }

    CompositionLocalProvider(LocalLiquidGlassPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MiladiTypography,
            shapes = MiladiShapes,
            content = content
        )
    }
}
