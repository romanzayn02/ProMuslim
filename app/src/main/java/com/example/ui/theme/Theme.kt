package com.example.ui.theme

import android.os.Build
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.model.AppColorPalette
import com.example.domain.model.AppLanguage
import com.example.domain.model.DesignStyle
import com.example.domain.model.LiquidGlassConfig

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.BANGLA }
val LocalUseBanglaDigits = staticCompositionLocalOf { true }
val LocalDesignStyle = compositionLocalOf { DesignStyle.M3_EXPRESSIVE }
val LocalIsDarkTheme = compositionLocalOf { false }
val LocalLiquidGlassConfig = compositionLocalOf { LiquidGlassConfig() }
val LocalColorPalette = compositionLocalOf { AppColorPalette.DYNAMIC_MATERIAL_YOU }
val LocalArabicFontSizeSp = compositionLocalOf { 28f }

/**
 * Centralized Material 3 Expressive motion physics tokens used uniformly across every
 * screen, sheet, control, and floating dock morph for consistent organic 120fps feel.
 */
object ProMuslimMotion {
    fun <T> spatialFast(): SpringSpec<T> = spring(
        dampingRatio = 0.78f,
        stiffness = 700f
    )

    fun <T> spatialExpressive(): SpringSpec<T> = spring(
        dampingRatio = 0.72f,
        stiffness = 380f
    )

    fun <T> effectsSmooth(): SpringSpec<T> = spring(
        dampingRatio = 1.0f,
        stiffness = 500f
    )

    val dpExpressive: SpringSpec<Dp> = spring(
        dampingRatio = 0.76f,
        stiffness = 420f
    )

    val intOffsetExpressive: SpringSpec<IntOffset> = spring(
        dampingRatio = 0.82f,
        stiffness = 420f
    )
}

private val EmeraldDarkColorScheme = darkColorScheme(
    primary = M3EDarkPrimary,
    onPrimary = M3EDarkOnPrimary,
    primaryContainer = M3EDarkPrimaryContainer,
    onPrimaryContainer = M3EDarkOnPrimaryContainer,
    secondary = M3EDarkSecondary,
    onSecondary = M3EDarkOnSecondary,
    secondaryContainer = M3EDarkSecondaryContainer,
    onSecondaryContainer = M3EDarkOnSecondaryContainer,
    tertiary = M3EDarkTertiary,
    onTertiary = M3EDarkOnTertiary,
    tertiaryContainer = M3EDarkTertiaryContainer,
    onTertiaryContainer = M3EDarkOnTertiaryContainer,
    background = M3EDarkBackground,
    onBackground = M3EDarkOnBackground,
    surface = M3EDarkSurface,
    onSurface = M3EDarkOnSurface,
    surfaceVariant = M3EDarkSurfaceVariant,
    onSurfaceVariant = M3EDarkOnSurfaceVariant,
    outline = M3EDarkOutline,
    outlineVariant = M3EDarkOutlineVariant,
    surfaceContainerLowest = M3EDarkSurfaceContainerLowest,
    surfaceContainerLow = M3EDarkSurfaceContainerLow,
    surfaceContainer = M3EDarkSurfaceContainer,
    surfaceContainerHigh = M3EDarkSurfaceContainerHigh,
    surfaceContainerHighest = M3EDarkSurfaceContainerHighest
)

private val EmeraldLightColorScheme = lightColorScheme(
    primary = M3ELightPrimary,
    onPrimary = M3ELightOnPrimary,
    primaryContainer = M3ELightPrimaryContainer,
    onPrimaryContainer = M3ELightOnPrimaryContainer,
    secondary = M3ELightSecondary,
    onSecondary = M3ELightOnSecondary,
    secondaryContainer = M3ELightSecondaryContainer,
    onSecondaryContainer = M3ELightOnSecondaryContainer,
    tertiary = M3ELightTertiary,
    onTertiary = M3ELightOnTertiary,
    tertiaryContainer = M3ELightTertiaryContainer,
    onTertiaryContainer = M3ELightOnTertiaryContainer,
    background = M3ELightBackground,
    onBackground = M3ELightOnBackground,
    surface = M3ELightSurface,
    onSurface = M3ELightOnSurface,
    surfaceVariant = M3ELightSurfaceVariant,
    onSurfaceVariant = M3ELightOnSurfaceVariant,
    outline = M3ELightOutline,
    outlineVariant = M3ELightOutlineVariant,
    surfaceContainerLowest = M3ELightSurfaceContainerLowest,
    surfaceContainerLow = M3ELightSurfaceContainerLow,
    surfaceContainer = M3ELightSurfaceContainer,
    surfaceContainerHigh = M3ELightSurfaceContainerHigh,
    surfaceContainerHighest = M3ELightSurfaceContainerHighest
)

val M3ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

val LiquidGlassShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(38.dp)
)

@Composable
fun resolvePaletteColorScheme(
    palette: AppColorPalette,
    darkTheme: Boolean
): ColorScheme {
    val context = LocalContext.current
    return when (palette) {
        AppColorPalette.DYNAMIC_MATERIAL_YOU -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            } else {
                if (darkTheme) EmeraldDarkColorScheme else EmeraldLightColorScheme
            }
        }
        AppColorPalette.SANCTUARY_EMERALD -> if (darkTheme) EmeraldDarkColorScheme else EmeraldLightColorScheme
        AppColorPalette.MEDINA_SAPPHIRE -> if (darkTheme) SapphireDarkColorScheme else SapphireLightColorScheme
        AppColorPalette.AMBER_PARCHMENT -> if (darkTheme) AmberDarkColorScheme else AmberLightColorScheme
        AppColorPalette.MIDNIGHT_PLUM -> if (darkTheme) PlumDarkColorScheme else PlumLightColorScheme
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ProMuslimTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    designStyle: DesignStyle = DesignStyle.M3_EXPRESSIVE,
    colorPalette: AppColorPalette = AppColorPalette.DYNAMIC_MATERIAL_YOU,
    liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig(),
    appLanguage: AppLanguage = AppLanguage.BANGLA,
    useBanglaDigits: Boolean = appLanguage == AppLanguage.BANGLA,
    arabicFontSizeSp: Float = 28f,
    content: @Composable () -> Unit
) {
    val colorScheme = resolvePaletteColorScheme(palette = colorPalette, darkTheme = darkTheme)
    val shapes = when (designStyle) {
        DesignStyle.M3_EXPRESSIVE -> M3ExpressiveShapes
        DesignStyle.LIQUID_GLASS -> LiquidGlassShapes
    }
    val appTypography = remember(appLanguage, designStyle) {
        buildAppTypography(
            useBanglaFont = appLanguage == AppLanguage.BANGLA,
            isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS
        )
    }

    CompositionLocalProvider(
        LocalAppLanguage provides appLanguage,
        LocalUseBanglaDigits provides useBanglaDigits,
        LocalDesignStyle provides designStyle,
        LocalIsDarkTheme provides darkTheme,
        LocalLiquidGlassConfig provides liquidGlassConfig,
        LocalColorPalette provides colorPalette,
        LocalArabicFontSizeSp provides arabicFontSizeSp
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = if (designStyle == DesignStyle.M3_EXPRESSIVE) {
                MotionScheme.expressive()
            } else {
                MotionScheme.standard()
            },
            typography = appTypography,
            shapes = shapes
        ) {
            CompositionLocalProvider(LocalContentColor provides colorScheme.onBackground) {
                content()
            }
        }
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    ProMuslimTheme(
        darkTheme = darkTheme,
        colorPalette = if (dynamicColor) AppColorPalette.DYNAMIC_MATERIAL_YOU else AppColorPalette.SANCTUARY_EMERALD,
        content = content
    )
}
