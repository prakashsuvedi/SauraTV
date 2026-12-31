package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.example.data.model.ThemeMode
import com.example.data.model.ThemePalette

val CinematicDarkColorScheme = darkColorScheme(
    primary = SauraCobaltBlue,
    onPrimary = PureWhite,
    primaryContainer = SauraDeepBlue,
    onPrimaryContainer = Color(0xFFD6EEFF),
    secondary = SauraSkyCyan,
    onSecondary = Color(0xFF021324),
    secondaryContainer = SauraRoyalBlue,
    onSecondaryContainer = Color(0xFFD6EEFF),
    tertiary = SauraIceBlue,
    onTertiary = MidnightNavy,
    background = MidnightNavy,
    onBackground = TextPrimaryDark,
    surface = DeepCosmos,
    onSurface = TextPrimaryDark,
    surfaceVariant = NavyCard,
    onSurfaceVariant = TextSecondaryDark,
    surfaceContainer = NavyCard,
    surfaceContainerHigh = ElevatedNavy,
    surfaceContainerLow = DeepCosmos,
    outline = NavyGlassBorder,
    error = LiveCrimson,
    onError = PureWhite
)

val VibrantNeonColorScheme = darkColorScheme(
    primary = HyperMagenta,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFF5A0838),
    onPrimaryContainer = Color(0xFFFFD6EB),
    secondary = ElectricCyan,
    onSecondary = Color(0xFF04131E),
    secondaryContainer = Color(0xFF003B5C),
    onSecondaryContainer = Color(0xFFB8F2FF),
    tertiary = NeonMint,
    onTertiary = Color(0xFF031917),
    background = NeonVoid,
    onBackground = NeonTextPrimary,
    surface = NeonSurface,
    onSurface = NeonTextPrimary,
    surfaceVariant = NeonCard,
    onSurfaceVariant = NeonTextSecondary,
    surfaceContainer = NeonCard,
    surfaceContainerHigh = NeonElevatedCard,
    surfaceContainerLow = NeonSurface,
    outline = NeonGlowBorder,
    error = LiveCrimson,
    onError = PureWhite
)

val CleanMinimalistColorScheme = lightColorScheme(
    primary = MinimalCobalt,
    onPrimary = PureWhite,
    primaryContainer = Color(0xFFE0EDFF),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = Color(0xFF0284C7),
    onSecondary = PureWhite,
    secondaryContainer = Color(0xFFE6EEF9),
    onSecondaryContainer = MinimalInk,
    tertiary = MinimalSlate,
    onTertiary = PureWhite,
    background = MinimalCanvas,
    onBackground = MinimalInk,
    surface = MinimalSurface,
    onSurface = MinimalInk,
    surfaceVariant = MinimalCardVariant,
    onSurfaceVariant = MinimalSlate,
    surfaceContainer = MinimalSurface,
    surfaceContainerHigh = MinimalCardVariant,
    surfaceContainerLow = Color(0xFFF4F7FD),
    outline = MinimalHairlineBorder,
    outlineVariant = Color(0xFFD8E3F4),
    error = LiveCrimson,
    onError = PureWhite
)

fun ThemePalette.previewSwatches(): List<Color> = when (this) {
    ThemePalette.CINEMATIC_DARK -> listOf(MidnightNavy, NavyCard, SauraCobaltBlue, SauraSkyCyan)
    ThemePalette.VIBRANT_NEON -> listOf(NeonVoid, NeonCard, HyperMagenta, NeonMint)
    ThemePalette.CLEAN_MINIMALIST -> listOf(MinimalCanvas, MinimalSurface, MinimalCobalt, MinimalInk)
}

fun colorSchemeFor(
    themePalette: ThemePalette,
    themeMode: ThemeMode = ThemeMode.DARK,
    isSystemDark: Boolean = true
): ColorScheme {
    return when (themePalette) {
        ThemePalette.CINEMATIC_DARK -> CinematicDarkColorScheme
        ThemePalette.VIBRANT_NEON -> VibrantNeonColorScheme
        ThemePalette.CLEAN_MINIMALIST -> {
            if (themeMode == ThemeMode.SYSTEM && isSystemDark) {
                CleanMinimalistColorScheme
            } else {
                CleanMinimalistColorScheme
            }
        }
    }
}

val VyoraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

val PrismShapes = VyoraShapes

private tailrec fun Context.findActivityOrNull(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivityOrNull()
    else -> null
}

@Composable
private fun animateThemeColor(target: Color): Color {
    val animated by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 260),
        label = "vyora_theme_color"
    )
    return animated
}

@Composable
fun VyoraTvTheme(
    themePalette: ThemePalette = ThemePalette.CINEMATIC_DARK,
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val target = colorSchemeFor(
        themePalette = themePalette,
        themeMode = themeMode,
        isSystemDark = isSystemInDarkTheme()
    )

    val animatedScheme = target.copy(
        primary = animateThemeColor(target.primary),
        onPrimary = animateThemeColor(target.onPrimary),
        primaryContainer = animateThemeColor(target.primaryContainer),
        onPrimaryContainer = animateThemeColor(target.onPrimaryContainer),
        secondary = animateThemeColor(target.secondary),
        onSecondary = animateThemeColor(target.onSecondary),
        secondaryContainer = animateThemeColor(target.secondaryContainer),
        onSecondaryContainer = animateThemeColor(target.onSecondaryContainer),
        tertiary = animateThemeColor(target.tertiary),
        onTertiary = animateThemeColor(target.onTertiary),
        background = animateThemeColor(target.background),
        onBackground = animateThemeColor(target.onBackground),
        surface = animateThemeColor(target.surface),
        onSurface = animateThemeColor(target.onSurface),
        surfaceVariant = animateThemeColor(target.surfaceVariant),
        onSurfaceVariant = animateThemeColor(target.onSurfaceVariant),
        surfaceContainer = animateThemeColor(target.surfaceContainer),
        surfaceContainerHigh = animateThemeColor(target.surfaceContainerHigh),
        surfaceContainerLow = animateThemeColor(target.surfaceContainerLow),
        outline = animateThemeColor(target.outline)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivityOrNull()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !themePalette.isDark
            controller.isAppearanceLightNavigationBars = !themePalette.isDark
        }
    }

    MaterialTheme(
        colorScheme = animatedScheme,
        typography = VyoraTypography,
        shapes = VyoraShapes,
        content = content
    )
}

@Composable
fun PrismTvTheme(
    themePalette: ThemePalette = ThemePalette.CINEMATIC_DARK,
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) = VyoraTvTheme(themePalette = themePalette, themeMode = themeMode, content = content)
