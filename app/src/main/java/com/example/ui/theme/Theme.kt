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
import com.example.core.i18n.AppStrings
import com.example.core.i18n.EnStrings
import com.example.core.i18n.LocalAppStrings

@Immutable
data class LqsExtraColors(
    val glassSurface: Color,
    val glassBorder: Color,
    val neonGlow: Color,
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val violet: Color,
    val violetContainer: Color,
    val isDark: Boolean
)

val LocalLqsColors = staticCompositionLocalOf {
    LqsExtraColors(
        glassSurface = ObsidianCard.copy(alpha = 0.86f),
        glassBorder = ObsidianBorder,
        neonGlow = NeonCyan,
        success = NeonEmerald,
        successContainer = NeonEmeraldContainer,
        warning = NeonAmber,
        warningContainer = NeonAmberContainer,
        danger = NeonRose,
        dangerContainer = NeonRoseContainer,
        violet = NeonViolet,
        violetContainer = NeonVioletContainer,
        isDark = true
    )
}

private val LqsDarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = Color(0xFF001F26),
    primaryContainer = NeonCyanContainer,
    onPrimaryContainer = Color(0xFFA6F4FF),
    secondary = NeonViolet,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = NeonVioletContainer,
    onSecondaryContainer = Color(0xFFDCD0FF),
    tertiary = NeonEmerald,
    onTertiary = Color(0xFF002116),
    tertiaryContainer = NeonEmeraldContainer,
    onTertiaryContainer = Color(0xFF9DF5D6),
    background = ObsidianVoid,
    onBackground = TextPrimaryDark,
    surface = ObsidianSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = ObsidianCardElevated,
    onSurfaceVariant = TextSecondaryDark,
    outline = ObsidianBorder,
    outlineVariant = ObsidianBorder.copy(alpha = 0.55f),
    error = NeonRose,
    onError = Color(0xFFFFFFFF),
    errorContainer = NeonRoseContainer,
    onErrorContainer = Color(0xFFFFD6DD)
)

private val LqsLightColorScheme = lightColorScheme(
    primary = LightPrimary,
    onPrimary = Color.White,
    primaryContainer = LightPrimaryContainer,
    onPrimaryContainer = Color(0xFF002630),
    secondary = NeonViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF2E1065),
    tertiary = Color(0xFF047857),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF064E3B),
    background = LightVoid,
    onBackground = LightTextPrimary,
    surface = LightSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = LightCardElevated,
    onSurfaceVariant = LightTextSecondary,
    outline = LightBorder,
    outlineVariant = LightBorder.copy(alpha = 0.65f),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

val LqsShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun LqsAndroidTweaksTheme(
    darkTheme: Boolean = true,
    strings: AppStrings = EnStrings,
    animationsEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) LqsDarkColorScheme else LqsLightColorScheme
    val extraColors = if (darkTheme) {
        LqsExtraColors(
            glassSurface = ObsidianCard.copy(alpha = 0.84f),
            glassBorder = ObsidianBorder,
            neonGlow = NeonCyan,
            success = NeonEmerald,
            successContainer = NeonEmeraldContainer,
            warning = NeonAmber,
            warningContainer = NeonAmberContainer,
            danger = NeonRose,
            dangerContainer = NeonRoseContainer,
            violet = NeonViolet,
            violetContainer = NeonVioletContainer,
            isDark = true
        )
    } else {
        LqsExtraColors(
            glassSurface = LightCard.copy(alpha = 0.94f),
            glassBorder = LightBorder,
            neonGlow = LightPrimary,
            success = Color(0xFF059669),
            successContainer = Color(0xFFD1FAE5),
            warning = Color(0xFFD97706),
            warningContainer = Color(0xFFFEF3C7),
            danger = Color(0xFFE11D48),
            dangerContainer = Color(0xFFFFE4E6),
            violet = Color(0xFF7C3AED),
            violetContainer = Color(0xFFEDE9FE),
            isDark = false
        )
    }

    CompositionLocalProvider(
        LocalLqsColors provides extraColors,
        LocalAppStrings provides strings,
        LocalAnimationsEnabled provides animationsEnabled
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = LqsTypography,
            shapes = LqsShapes,
            content = content
        )
    }
}

val LocalAnimationsEnabled = staticCompositionLocalOf { true }
