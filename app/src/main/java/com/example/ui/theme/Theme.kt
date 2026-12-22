package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class LiquidGlassPalette(
    val isDark: Boolean,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val orbBlue: Color,
    val orbCyan: Color,
    val orbViolet: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassElevatedTop: Color,
    val glassElevatedBottom: Color,
    val glassBorderTop: Color,
    val glassBorderBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val operatorTop: Color,
    val operatorBottom: Color,
    val equalsTop: Color,
    val equalsBottom: Color,
    val emeraldTop: Color,
    val emeraldBottom: Color,
    val pillActiveTop: Color,
    val pillActiveBottom: Color,
    val dividerColor: Color,
    val chartLine: Color
)

val DarkLiquidGlassPalette = LiquidGlassPalette(
    isDark = true,
    bgTop = Color(0xFF040A24),
    bgMid = Color(0xFF0B1F5E),
    bgBottom = Color(0xFF071136),
    orbBlue = Color(0xFF2563EB),
    orbCyan = Color(0xFF06B6D4),
    orbViolet = Color(0xFF7C3AED),
    glassFillTop = Color(0x36FFFFFF),
    glassFillBottom = Color(0x12A5C4FF),
    glassElevatedTop = Color(0x47FFFFFF),
    glassElevatedBottom = Color(0x1D9CC0FF),
    glassBorderTop = Color(0x99FFFFFF),
    glassBorderBottom = Color(0x2E7DD3FC),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFD6E4FF),
    textMuted = Color(0xFF9FB8E8),
    operatorTop = Color(0xE63B82F6),
    operatorBottom = Color(0xE61D4ED8),
    equalsTop = Color(0xF08B5CF6),
    equalsBottom = Color(0xF06D28D9),
    emeraldTop = Color(0xCC10B981),
    emeraldBottom = Color(0xCC0D9488),
    pillActiveTop = Color(0xEB2563EB),
    pillActiveBottom = Color(0xEB1D4ED8),
    dividerColor = Color(0x29FFFFFF),
    chartLine = Color(0xFF22E58B)
)

val LightLiquidGlassPalette = LiquidGlassPalette(
    isDark = false,
    bgTop = IceSkyTop,
    bgMid = IceSkyMid,
    bgBottom = IceSkyBottom,
    orbBlue = Color(0xFF60A5FA),
    orbCyan = Color(0xFF38BDF8),
    orbViolet = Color(0xFFA78BFA),
    glassFillTop = Color(0xB8FFFFFF),
    glassFillBottom = Color(0x66EEF5FF),
    glassElevatedTop = Color(0xD9FFFFFF),
    glassElevatedBottom = Color(0x8FE3EEFF),
    glassBorderTop = Color(0xFFFFFFFF),
    glassBorderBottom = Color(0x7393C5FD),
    textPrimary = LightSapphireText,
    textSecondary = LightSecondaryText,
    textMuted = Color(0xFF546A9E),
    operatorTop = Color(0xF03B82F6),
    operatorBottom = Color(0xF01D4ED8),
    equalsTop = Color(0xF08B5CF6),
    equalsBottom = Color(0xF06D28D9),
    emeraldTop = Color(0xE610B981),
    emeraldBottom = Color(0xE60D9488),
    pillActiveTop = Color(0xF02563EB),
    pillActiveBottom = Color(0xF01D4ED8),
    dividerColor = Color(0x331E3A8A),
    chartLine = Color(0xFF059669)
)

val LocalLiquidGlassPalette = staticCompositionLocalOf { DarkLiquidGlassPalette }
val LocalPerformanceMode = staticCompositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = ElectricAzure,
    onPrimary = Color.White,
    secondary = LuminousCyan,
    onSecondary = Color(0xFF031525),
    tertiary = NeonViolet,
    onTertiary = Color.White,
    background = DeepSpaceNavy,
    onBackground = Color.White,
    surface = Color(0xFF0C1A4B),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF162869),
    onSurfaceVariant = Color(0xFFD6E4FF),
    error = CoralAlert,
    onError = Color.White
)

private val LightColorScheme = lightColorScheme(
    primary = LightBlueAccent,
    onPrimary = Color.White,
    secondary = Color(0xFF0284C7),
    onSecondary = Color.White,
    tertiary = LightVioletAccent,
    onTertiary = Color.White,
    background = IceSkyTop,
    onBackground = LightSapphireText,
    surface = Color(0xFFF0F6FF),
    onSurface = LightSapphireText,
    surfaceVariant = Color(0xFFE0ECFF),
    onSurfaceVariant = LightSecondaryText,
    error = CoralAlert,
    onError = Color.White
)

enum class AppearanceMode {
    DARK, LIGHT, SYSTEM
}

@Composable
fun GlassCalculatorTheme(
    appearanceMode: AppearanceMode = AppearanceMode.DARK,
    performanceMode: Boolean = false,
    customTheme: CustomGlassTheme? = null,
    content: @Composable () -> Unit
) {
    val isDark = when (appearanceMode) {
        AppearanceMode.DARK -> true
        AppearanceMode.LIGHT -> false
        AppearanceMode.SYSTEM -> isSystemInDarkTheme()
    }
    val glassPalette = if (customTheme != null) {
        customTheme.toLiquidGlassPalette()
    } else if (isDark) {
        DarkLiquidGlassPalette
    } else {
        LightLiquidGlassPalette
    }
    val colorScheme = if (customTheme != null) {
        paletteToColorScheme(glassPalette)
    } else if (isDark) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    CompositionLocalProvider(
        LocalLiquidGlassPalette provides glassPalette,
        LocalPerformanceMode provides performanceMode
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = GlassTypography,
            content = content
        )
    }
}
