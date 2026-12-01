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
data class GlassTokens(
    val isDark: Boolean,
    val fillTop: Color,
    val fillBottom: Color,
    val borderTop: Color,
    val borderBottom: Color,
    val accentAqua: Color,
    val accentRose: Color,
    val accentMint: Color,
    val accentAmber: Color,
    val accentViolet: Color
)

val LocalGlassTokens = staticCompositionLocalOf {
    GlassTokens(
        isDark = false,
        fillTop = LightGlassFillTop,
        fillBottom = LightGlassFillBottom,
        borderTop = LightGlassBorderTop,
        borderBottom = LightGlassBorderBottom,
        accentAqua = GlacierAqua,
        accentRose = RoseQuartz,
        accentMint = SageMint,
        accentAmber = WarmAmber,
        accentViolet = SoftViolet
    )
}

private val LightColorScheme = lightColorScheme(
    primary = GlacierAqua,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6F0F7),
    onPrimaryContainer = Color(0xFF0A3947),
    secondary = RoseQuartz,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDE4EB),
    onSecondaryContainer = Color(0xFF5A192D),
    tertiary = SageMint,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD6F3E7),
    onTertiaryContainer = Color(0xFF0E3D2D),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = Color(0xFFE7EEF6),
    onSurfaceVariant = LightOnSurfaceVariant,
    outline = LightOutline,
    error = Color(0xFFC93B54),
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = GlacierAquaLight,
    onPrimary = Color(0xFF072B36),
    primaryContainer = Color(0xFF144757),
    onPrimaryContainer = Color(0xFFC5EEF8),
    secondary = RoseQuartzSoft,
    onSecondary = Color(0xFF4A1324),
    secondaryContainer = Color(0xFF592033),
    onSecondaryContainer = Color(0xFFFFDCE5),
    tertiary = Color(0xFF6DD4AE),
    onTertiary = Color(0xFF063626),
    tertiaryContainer = Color(0xFF144A37),
    onTertiaryContainer = Color(0xFFC2F5E1),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = Color(0xFF1E2B3D),
    onSurfaceVariant = DarkOnSurfaceVariant,
    outline = DarkOutline,
    error = Color(0xFFFF889A),
    onError = Color(0xFF4A0A18)
)

@Composable
fun LuminaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val glassTokens = if (darkTheme) {
        GlassTokens(
            isDark = true,
            fillTop = DarkGlassFillTop,
            fillBottom = DarkGlassFillBottom,
            borderTop = DarkGlassBorderTop,
            borderBottom = DarkGlassBorderBottom,
            accentAqua = GlacierAquaLight,
            accentRose = RoseQuartzSoft,
            accentMint = Color(0xFF6DD4AE),
            accentAmber = Color(0xFFF2B36B),
            accentViolet = Color(0xFFB3A6FF)
        )
    } else {
        GlassTokens(
            isDark = false,
            fillTop = LightGlassFillTop,
            fillBottom = LightGlassFillBottom,
            borderTop = LightGlassBorderTop,
            borderBottom = LightGlassBorderBottom,
            accentAqua = GlacierAqua,
            accentRose = RoseQuartz,
            accentMint = SageMint,
            accentAmber = WarmAmber,
            accentViolet = SoftViolet
        )
    }

    CompositionLocalProvider(LocalGlassTokens provides glassTokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
