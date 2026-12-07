package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.DesignStyle
import com.example.domain.model.PrayerName
import kotlin.math.PI
import kotlin.math.sin

enum class PrayerAtmosphere {
    FAJR_DAWN,
    DHUHR_DAYLIGHT,
    ASR_GOLDEN,
    MAGHRIB_TWILIGHT,
    ISHA_NIGHT;

    companion object {
        fun fromActivePrayer(prayer: PrayerName?): PrayerAtmosphere = when (prayer) {
            PrayerName.FAJR -> FAJR_DAWN
            PrayerName.SUNRISE, PrayerName.DHUHR -> DHUHR_DAYLIGHT
            PrayerName.ASR -> ASR_GOLDEN
            PrayerName.MAGHRIB -> MAGHRIB_TWILIGHT
            PrayerName.ISHA, null -> ISHA_NIGHT
        }
    }
}

enum class SurfaceTone {
    BASE,
    ELEVATED,
    SUBTLE,
    PRIMARY_CONTAINER,
    SECONDARY_CONTAINER,
    TERTIARY_CONTAINER,
    ERROR_CONTAINER
}

/**
 * Full-bleed atmospheric backdrop powering the dual design system:
 * - In Material 3 Expressive: calm, sculpted tonal canvas with whisper-soft top aura.
 * - In Apple Liquid Glass: refined architectural wallpaper mesh (deep nocturnal silk in dark mode;
 *   crisp sunlit sky-quartz in light mode) captured into a real GPU GraphicsLayer so every glass
 *   card and floating pill genuinely blurs and optically refracts real color & light depth behind it.
 */
@Composable
fun AtmosphereBackdrop(
    atmosphere: PrayerAtmosphere = PrayerAtmosphere.ISHA_NIGHT,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val glassConfig = LocalLiquidGlassConfig.current
    val isLiquidGlass = style == DesignStyle.LIQUID_GLASS
    val bgColor = MaterialTheme.colorScheme.background
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary

    val ambientBackdropState = rememberLiquidGlassBackdropState(withPreBlurredLayer = true)
    val dynamicPreBlurRadius = (2f + 26f * glassConfig.safeFrost).dp

    CompositionLocalProvider(
        LocalLiquidGlassAmbientBackdrop provides if (isLiquidGlass) ambientBackdropState else null,
        LocalContentColor provides MaterialTheme.colorScheme.onBackground
    ) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(bgColor)
        ) {
            // Layer 1: Static pre-blurred atmospheric wallpaper canvas (harmonized with Material You & curated palettes)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .captureStaticLiquidGlassBackdrop(
                        state = ambientBackdropState,
                        enabled = isLiquidGlass,
                        contentKey = Triple(atmosphere, isDark, primaryColor.value),
                        preBlurRadius = dynamicPreBlurRadius
                    )
            ) {
                val tertiaryColor = MaterialTheme.colorScheme.tertiary
                val primaryContainerColor = MaterialTheme.colorScheme.primaryContainer
                val secondaryContainerColor = MaterialTheme.colorScheme.secondaryContainer
                if (isLiquidGlass) {
                    val atmosphereAccentTop = when (atmosphere) {
                        PrayerAtmosphere.FAJR_DAWN -> androidx.compose.ui.graphics.lerp(primaryColor, Color(0xFF6EC6FF), 0.35f)
                        PrayerAtmosphere.DHUHR_DAYLIGHT -> androidx.compose.ui.graphics.lerp(primaryColor, Color(0xFF81D4FA), 0.30f)
                        PrayerAtmosphere.ASR_GOLDEN -> androidx.compose.ui.graphics.lerp(primaryColor, SanctuaryLuminousGold, 0.40f)
                        PrayerAtmosphere.MAGHRIB_TWILIGHT -> androidx.compose.ui.graphics.lerp(tertiaryColor, Color(0xFFFF8A65), 0.38f)
                        PrayerAtmosphere.ISHA_NIGHT -> primaryColor
                    }
                    val atmosphereAccentMid = when (atmosphere) {
                        PrayerAtmosphere.FAJR_DAWN -> androidx.compose.ui.graphics.lerp(tertiaryColor, Color(0xFFCE93D8), 0.32f)
                        PrayerAtmosphere.DHUHR_DAYLIGHT -> androidx.compose.ui.graphics.lerp(secondaryColor, Color(0xFFB3E5FC), 0.25f)
                        PrayerAtmosphere.ASR_GOLDEN -> androidx.compose.ui.graphics.lerp(tertiaryColor, Color(0xFFFFB74D), 0.36f)
                        PrayerAtmosphere.MAGHRIB_TWILIGHT -> androidx.compose.ui.graphics.lerp(primaryColor, Color(0xFF9575CD), 0.35f)
                        PrayerAtmosphere.ISHA_NIGHT -> tertiaryColor
                    }
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        if (w < 1f || h < 1f) return@Canvas

                        // Clean tonal canvas base with subtle vertical depth
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    bgColor,
                                    primaryContainerColor.copy(alpha = if (isDark) 0.16f else 0.24f),
                                    bgColor
                                )
                            )
                        )

                        // Soft refractive color orbs attuned to both PrayerAtmosphere & active Material palette
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    atmosphereAccentTop.copy(alpha = if (isDark) 0.28f else 0.22f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.12f, h * 0.12f),
                                radius = w * 0.90f
                            ),
                            radius = w * 0.90f,
                            center = Offset(w * 0.12f, h * 0.12f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    atmosphereAccentMid.copy(alpha = if (isDark) 0.22f else 0.17f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.90f, h * 0.44f),
                                radius = w * 0.85f
                            ),
                            radius = w * 0.85f,
                            center = Offset(w * 0.90f, h * 0.44f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    secondaryContainerColor.copy(alpha = if (isDark) 0.28f else 0.34f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.22f, h * 0.86f),
                                radius = w * 0.88f
                            ),
                            radius = w * 0.88f,
                            center = Offset(w * 0.22f, h * 0.86f)
                        )
                        drawLine(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    (if (isDark) atmosphereAccentTop else Color.White).copy(alpha = if (isDark) 0.16f else 0.55f),
                                    (if (isDark) atmosphereAccentMid else Color.White).copy(alpha = if (isDark) 0.12f else 0.40f),
                                    Color.Transparent
                                )
                            ),
                            start = Offset(0f, h * 0.26f),
                            end = Offset(w, h * 0.20f),
                            strokeWidth = 84f
                        )
                    }
                } else {
                    // M3 Expressive: ultra-clean tonal canvas with whisper-soft Material You top aura
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        if (w < 1f || size.height < 1f) return@Canvas
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    primaryColor.copy(alpha = if (isDark) 0.08f else 0.045f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.82f, size.height * 0.06f),
                                radius = w * 0.72f
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.82f, size.height * 0.06f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    secondaryColor.copy(alpha = if (isDark) 0.05f else 0.035f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.12f, size.height * 0.22f),
                                radius = w * 0.58f
                            ),
                            radius = w * 0.58f,
                            center = Offset(w * 0.12f, size.height * 0.22f)
                        )
                    }
                }
            }

            // Layer 2: Interactive app content
            content()
        }
    }
}

/**
 * Core dual-engine surface container:
 * - M3 Expressive: stepped tonal surface container with zero unnecessary gray strokes & spring press feedback.
 * - Apple Liquid Glass: real GPU Gaussian backdrop blur + AGSL curved-bezel optical refraction +
 *   calibrated smoked-obsidian / crystal-pearl tint + GUARANTEED LocalContentColor contrast for all children.
 */
@Composable
fun AdaptiveDesignSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    tone: SurfaceTone = SurfaceTone.BASE,
    onClick: (() -> Unit)? = null,
    accentBorderColor: Color? = null,
    useLiveContentBackdrop: Boolean = false,
    isFloatingChrome: Boolean = false,
    content: @Composable BoxScope.() -> Unit
) {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme

    val interactionSource = if (onClick != null) remember { MutableInteractionSource() } else null
    val isPressed = if (interactionSource != null) {
        interactionSource.collectIsPressedAsState().value
    } else {
        false
    }
    val pressScale = if (onClick != null) {
        animateFloatAsState(
            targetValue = if (isPressed) 0.980f else 1f,
            animationSpec = ProMuslimMotion.spatialFast(),
            label = "surfacePressScale"
        ).value
    } else {
        1f
    }

    val resolvedContentColor = when (tone) {
        SurfaceTone.BASE, SurfaceTone.ELEVATED, SurfaceTone.SUBTLE -> cs.onSurface
        SurfaceTone.PRIMARY_CONTAINER -> cs.onPrimaryContainer
        SurfaceTone.SECONDARY_CONTAINER -> cs.onSecondaryContainer
        SurfaceTone.TERTIARY_CONTAINER -> cs.onTertiaryContainer
        SurfaceTone.ERROR_CONTAINER -> cs.onErrorContainer
    }

    val renderTrueGlass = style == DesignStyle.LIQUID_GLASS

    if (renderTrueGlass) {
        // Real GPU-blurred & AGSL-refracted Liquid Glass (floating chrome samples live content; cards sample pre-blurred ambient layer at 120fps)
        val isChromeGlass = isFloatingChrome || useLiveContentBackdrop
        val glassTint = when (tone) {
            SurfaceTone.BASE -> if (isChromeGlass) {
                if (isDark) cs.surfaceContainerLow.copy(alpha = 0.46f) else Color.White.copy(alpha = 0.52f)
            } else {
                if (isDark) cs.surfaceContainerLow.copy(alpha = 0.60f) else Color.White.copy(alpha = 0.66f)
            }
            SurfaceTone.ELEVATED -> if (isChromeGlass) {
                if (isDark) cs.surfaceContainer.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.62f)
            } else {
                if (isDark) cs.surfaceContainer.copy(alpha = 0.66f) else Color.White.copy(alpha = 0.74f)
            }
            SurfaceTone.SUBTLE -> if (isDark) cs.surfaceContainerLowest.copy(alpha = 0.42f) else Color.White.copy(alpha = 0.46f)
            SurfaceTone.PRIMARY_CONTAINER -> cs.primaryContainer.copy(alpha = if (isDark) 0.56f else 0.66f)
            SurfaceTone.SECONDARY_CONTAINER -> cs.secondaryContainer.copy(alpha = if (isDark) 0.54f else 0.64f)
            SurfaceTone.TERTIARY_CONTAINER -> cs.tertiaryContainer.copy(alpha = if (isDark) 0.54f else 0.64f)
            SurfaceTone.ERROR_CONTAINER -> cs.errorContainer.copy(alpha = if (isDark) 0.58f else 0.68f)
        }

        val scaleMod = if (onClick != null) Modifier.scale(pressScale) else Modifier
        val clickableMod = if (onClick != null && interactionSource != null) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true),
                onClick = onClick
            )
        } else {
            Modifier
        }

        Box(
            modifier = modifier
                .then(scaleMod)
                .liquidGlassBackdrop(
                    shape = shape,
                    tintColor = glassTint,
                    isDark = isDark,
                    useLiveContentBackdrop = useLiveContentBackdrop,
                    blurRadius = if (useLiveContentBackdrop) 26.dp else 22.dp,
                    refractionStrength = if (useLiveContentBackdrop) 16.dp else 11.dp,
                    chromaticDispersion = if (useLiveContentBackdrop) 2.8.dp else 1.8.dp,
                    bezelWidth = 20.dp,
                    lensZoom = if (useLiveContentBackdrop) 1.04f else 1.02f,
                    accentRimColor = accentBorderColor
                )
                .then(clickableMod)
        ) {
            CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
                content()
            }
        }
    } else {
        // Clean Material 3 Expressive tonal hierarchy (also used for scrollable content cards in Liquid Glass mode
        // per mpvRx design language: crisp legibility + locked 120fps scrolling)
        val containerColor = when (tone) {
            SurfaceTone.BASE -> if (style == DesignStyle.LIQUID_GLASS) {
                cs.surfaceContainerLow.copy(alpha = if (isDark) 0.88f else 0.90f)
            } else {
                cs.surfaceContainerLow
            }
            SurfaceTone.ELEVATED -> if (style == DesignStyle.LIQUID_GLASS) {
                cs.surfaceContainer.copy(alpha = if (isDark) 0.90f else 0.92f)
            } else {
                cs.surfaceContainer
            }
            SurfaceTone.SUBTLE -> cs.surfaceContainerHigh.copy(alpha = 0.65f)
            SurfaceTone.PRIMARY_CONTAINER -> cs.primaryContainer
            SurfaceTone.SECONDARY_CONTAINER -> cs.secondaryContainer
            SurfaceTone.TERTIARY_CONTAINER -> cs.tertiaryContainer
            SurfaceTone.ERROR_CONTAINER -> cs.errorContainer
        }

        val border = accentBorderColor?.let {
            BorderStroke(1.5.dp, it)
        } ?: if (style == DesignStyle.LIQUID_GLASS) {
            BorderStroke(
                width = 0.65.dp,
                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.65f)
            )
        } else {
            null
        }

        if (onClick != null) {
            Surface(
                onClick = onClick,
                modifier = modifier.scale(pressScale),
                shape = shape,
                color = containerColor,
                contentColor = resolvedContentColor,
                border = border,
                interactionSource = interactionSource
            ) {
                Box(content = content)
            }
        } else {
            Surface(
                modifier = modifier,
                shape = shape,
                color = containerColor,
                contentColor = resolvedContentColor,
                border = border
            ) {
                Box(content = content)
            }
        }
    }
}

/**
 * Computes signature M3 Expressive grouped-list corner shapes:
 * - Outer corners are boldly rounded (e.g., 24.dp), inner seams tight (6.dp)
 * - Highlighted/running items spring-morph to full expressive rounded pills (24.dp all around).
 */
@Composable
fun rememberExpressiveGroupedShape(
    index: Int,
    count: Int,
    isHighlighted: Boolean,
    outerRadius: Dp = 24.dp,
    innerRadius: Dp = 6.dp
): RoundedCornerShape {
    val targetTop = if (isHighlighted || index == 0) outerRadius else innerRadius
    val targetBottom = if (isHighlighted || index == count - 1) outerRadius else innerRadius

    val animTop by animateDpAsState(
        targetValue = targetTop,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "exprTopCorner_$index"
    )
    val animBottom by animateDpAsState(
        targetValue = targetBottom,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "exprBottomCorner_$index"
    )
    return RoundedCornerShape(
        topStart = animTop,
        topEnd = animTop,
        bottomStart = animBottom,
        bottomEnd = animBottom
    )
}

/**
 * Dual-engine Segmented Control:
 * - M3 Expressive: official connected [ToggleButton] group with bouncy corner morphing on selection.
 * - Apple Liquid Glass: real GPU-blurred glass capsule with a gliding specular crystal lens.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdaptiveSegmentedControl(
    items: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "seg"
) {
    if (items.isEmpty()) return
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val isLiquidGlass = style == DesignStyle.LIQUID_GLASS
    val trackShape = RoundedCornerShape(50)

    if (!isLiquidGlass) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, label ->
                val selected = index == selectedIndex
                val shapes = when {
                    items.size == 1 -> ToggleButtonDefaults.shapes()
                    index == 0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    index == items.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                ToggleButton(
                    checked = selected,
                    onCheckedChange = { if (it) onSelect(index) },
                    shapes = shapes,
                    colors = ToggleButtonDefaults.tonalToggleButtonColors(
                        containerColor = cs.surfaceContainerHigh,
                        contentColor = cs.onSurfaceVariant,
                        checkedContainerColor = cs.primary,
                        checkedContentColor = cs.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .testTag("${testTagPrefix}_$index")
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        return
    }

    val glassConfig = LocalLiquidGlassConfig.current
    val containerModifier = modifier
        .fillMaxWidth()
        .height(48.dp)
        .liquidGlassBackdrop(
            shape = trackShape,
            tintColor = if (isDark) cs.surfaceContainerLow.copy(alpha = 0.48f) else Color.White.copy(alpha = 0.54f),
            isDark = isDark,
            useLiveContentBackdrop = false,
            blurRadius = 22.dp,
            refractionStrength = 12.dp,
            chromaticDispersion = 2.0.dp,
            bezelWidth = 16.dp,
            lensZoom = 1.02f
        )

    Box(modifier = containerModifier) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val density = LocalDensity.current
            val segmentWidth = maxWidth / items.size
            val segmentWidthPx = with(density) { segmentWidth.toPx() }
            val indicatorOffsetPx by animateFloatAsState(
                targetValue = segmentWidthPx * selectedIndex.coerceIn(0, items.lastIndex),
                animationSpec = spring(
                    dampingRatio = if (isLiquidGlass) {
                        Spring.DampingRatioLowBouncy
                    } else {
                        Spring.DampingRatioMediumBouncy
                    },
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "segmentedLensOffset"
            )

            // Gliding Active Pill / Liquid Glass Specular Lens (pure graphicsLayer translation -> zero relayout)
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorOffsetPx }
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .then(
                        if (isLiquidGlass) {
                            val specScale = if (glassConfig.specularEnabled) 1f else 0.25f
                            Modifier
                                .background(
                                    if (isDark) {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.24f * (0.7f + 0.3f * specScale)),
                                                Color.White.copy(alpha = 0.13f)
                                            )
                                        )
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                Color.White.copy(alpha = 0.98f),
                                                Color.White.copy(alpha = 0.84f)
                                            )
                                        )
                                    }
                                )
                                .border(
                                    width = 0.85.dp,
                                    brush = Brush.linearGradient(
                                        listOf(
                                            Color.White.copy(alpha = (if (isDark) 0.52f else 1f) * specScale),
                                            Color.White.copy(alpha = (if (isDark) 0.12f else 0.45f) * specScale)
                                        )
                                    ),
                                    shape = RoundedCornerShape(50)
                                )
                        } else {
                            Modifier.background(cs.primary)
                        }
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    val textColor by animateColorAsState(
                        targetValue = when {
                            isLiquidGlass && selected -> if (isDark) Color.White else cs.primary
                            isLiquidGlass -> if (isDark) Color(0xFFC8D5DC) else cs.onSurfaceVariant
                            selected -> cs.onPrimary
                            else -> cs.onSurfaceVariant
                        },
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "segTextColor_$index"
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(50))
                            .clickable(
                                role = Role.Tab,
                                onClick = { onSelect(index) }
                            )
                            .testTag("${testTagPrefix}_$index"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = textColor,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Dual-engine Search Bar:
 * - M3 Expressive: borderless full-pill surfaceContainerHigh search capsule.
 * - Apple Liquid Glass: GPU-blurred frosted capsule with Fresnel edge lighting.
 */
@Composable
fun AdaptiveSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    testTagName: String = "search_input"
) {
    val style = LocalDesignStyle.current
    val cs = MaterialTheme.colorScheme

    AdaptiveDesignSurface(
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp),
        shape = RoundedCornerShape(50),
        tone = if (style == DesignStyle.LIQUID_GLASS) SurfaceTone.ELEVATED else SurfaceTone.SUBTLE
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = cs.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = cs.onSurface),
                    cursorBrush = SolidColor(cs.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag(testTagName)
                )
            }
            if (value.isNotEmpty()) {
                IconButton(
                    onClick = { onValueChange("") },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Clear,
                        contentDescription = "Clear",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Dual-engine Hero Progress Indicator:
 * - M3 Expressive: official Material 3 Expressive [LinearWavyProgressIndicator].
 * - Apple Liquid Glass: Smooth translucent glass tube with glowing liquid gradient fill and specular highlight.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdaptiveHeroProgressBar(
    progress: Float,
    activeColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val style = LocalDesignStyle.current
    val clamped = progress.coerceIn(0.02f, 1f)

    if (style == DesignStyle.M3_EXPRESSIVE) {
        LinearWavyProgressIndicator(
            progress = { clamped },
            modifier = modifier
                .fillMaxWidth()
                .height(14.dp),
            color = activeColor,
            trackColor = trackColor,
            wavelength = 24.dp,
            waveSpeed = 14.dp
        )
    } else {
        Canvas(
            modifier = modifier
                .fillMaxWidth()
                .height(8.dp)
        ) {
            if (size.width < 1f || size.height < 1f) return@Canvas
            val h = size.height
            val corner = CornerRadius(h / 2f, h / 2f)
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = corner
            )
            val fillWidth = (size.width * clamped).coerceAtLeast(h)
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        activeColor.copy(alpha = 0.72f),
                        activeColor,
                        Color.White.copy(alpha = 0.92f)
                    ),
                    startX = 0f,
                    endX = fillWidth
                ),
                size = Size(fillWidth, h),
                cornerRadius = corner
            )
            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(2f, 1.2f),
                size = Size((fillWidth - 4f).coerceAtLeast(0f), h * 0.30f),
                cornerRadius = corner
            )
        }
    }
}

/**
 * Interactive miniature preview card for choosing between Material 3 Expressive and Apple Liquid Glass.
 */
@Composable
fun DesignStylePreviewCard(
    styleOption: DesignStyle,
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val isGlassCard = styleOption == DesignStyle.LIQUID_GLASS

    AdaptiveDesignSurface(
        onClick = onClick,
        modifier = modifier.testTag("design_style_card_${styleOption.name.lowercase()}"),
        shape = RoundedCornerShape(22.dp),
        tone = if (selected) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.ELEVATED,
        accentBorderColor = if (selected) cs.primary else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(74.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        if (isGlassCard) {
                            Brush.linearGradient(
                                colors = listOf(
                                    cs.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.85f),
                                    cs.secondaryContainer.copy(alpha = if (isDark) 0.72f else 0.85f),
                                    cs.tertiaryContainer.copy(alpha = if (isDark) 0.75f else 0.88f)
                                )
                            )
                        } else {
                            SolidColor(cs.background)
                        }
                    )
                    .padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .clip(RoundedCornerShape(if (isGlassCard) 11.dp else 13.dp))
                            .background(
                                if (isGlassCard) {
                                    if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.72f)
                                } else {
                                    if (isDark) cs.primaryContainer else cs.primary
                                }
                            )
                            .then(
                                if (isGlassCard) {
                                    Modifier.border(
                                        0.8.dp,
                                        Color.White.copy(alpha = if (isDark) 0.42f else 0.94f),
                                        RoundedCornerShape(11.dp)
                                    )
                                } else Modifier
                            )
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1.2f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(if (isGlassCard) 9.dp else 12.dp))
                                .background(
                                    if (isGlassCard) {
                                        if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.58f)
                                    } else {
                                        cs.surfaceContainerHigh
                                    }
                                )
                                .then(
                                    if (isGlassCard) {
                                        Modifier.border(
                                            0.7.dp,
                                            Color.White.copy(alpha = if (isDark) 0.28f else 0.78f),
                                            RoundedCornerShape(9.dp)
                                        )
                                    } else Modifier
                                )
                        )
                        Box(
                            modifier = Modifier
                                .weight(0.8f)
                                .height(22.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    if (isGlassCard) {
                                        if (isDark) cs.primary.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.88f)
                                    } else {
                                        cs.secondaryContainer
                                    }
                                )
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = if (selected) cs.onPrimaryContainer else cs.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (selected) cs.onPrimaryContainer.copy(alpha = 0.86f) else cs.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (selected) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = cs.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Helper for styling ModalBottomSheet container consistently in both design languages.
 */
@Composable
fun adaptiveSheetContainerColor(): Color {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val frost = LocalLiquidGlassConfig.current.safeFrost
    val cs = MaterialTheme.colorScheme
    return if (style == DesignStyle.LIQUID_GLASS) {
        val alpha = (0.82f + 0.14f * frost).coerceIn(0.80f, 0.96f)
        if (isDark) cs.surfaceContainerLow.copy(alpha = alpha) else cs.surfaceContainerLowest.copy(alpha = alpha)
    } else {
        cs.surfaceContainerLow
    }
}
