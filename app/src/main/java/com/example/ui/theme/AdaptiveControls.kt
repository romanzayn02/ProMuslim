package com.example.ui.theme

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.toPath
import com.example.domain.model.DesignStyle
import kotlin.math.roundToInt

/**
 * Signature mpvRx / M3 Expressive vertical accent-bar section header:
 * `| Section Title` with optional trailing pill/action.
 */
@Composable
fun SectionAccentHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .width(3.5.dp)
                    .height(18.dp)
                    .clip(CircleShape)
                    .background(cs.primary)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = cs.onBackground
            )
        }
        trailing?.invoke()
    }
}

/**
 * Connected M3 Expressive grouped settings/list item container:
 * - Outer corners: 24.dp, inner seams: 6.dp (morphing smoothly to 24.dp when highlighted).
 * - Uses crisp tonal surfaces with zero heavy outlines for effortless readability in both modes.
 */
@Composable
fun AdaptiveGroupedCard(
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    isHighlighted: Boolean = false,
    tone: SurfaceTone = if (isHighlighted) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.BASE,
    onClick: (() -> Unit)? = null,
    accentBorderColor: Color? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = rememberExpressiveGroupedShape(
        index = index,
        count = count,
        isHighlighted = isHighlighted,
        outerRadius = 24.dp,
        innerRadius = 6.dp
    )
    AdaptiveDesignSurface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        tone = tone,
        onClick = onClick,
        accentBorderColor = accentBorderColor,
        useLiveContentBackdrop = false,
        isFloatingChrome = false,
        content = content
    )
}

/**
 * Floating top bar surface that renders true GPU-blurred + AGSL-refracted Liquid Glass
 * in Liquid Glass mode, and a sculpted tonal M3E bar in M3 Expressive mode.
 */
@Composable
fun AdaptiveFloatingTopBarSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    content: @Composable BoxScope.() -> Unit
) {
    AdaptiveDesignSurface(
        modifier = modifier,
        shape = shape,
        tone = SurfaceTone.ELEVATED,
        useLiveContentBackdrop = true,
        isFloatingChrome = true,
        content = content
    )
}

/**
 * Dual-Engine Adaptive Switch (modeled directly on mpvRx Liquid Glass ON vs OFF):
 * - M3 Expressive mode: Authentic M3E pill switch with explicit × (off) and ✓ (on) thumb glyphs,
 *   crisp outline when off, vibrant primary track when on, and spring thumb bounce.
 * - Liquid Glass mode: Translucent refractive glass pill track with glowing crystal thumb capsule
 *   and Fresnel edge rim highlight.
 */
@Composable
fun AdaptiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    forceLiquidGlass: Boolean? = null
) {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val glassConfig = LocalLiquidGlassConfig.current
    val cs = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val isGlass = forceLiquidGlass ?: (style == DesignStyle.LIQUID_GLASS)
    val glassSpecularScale = if (glassConfig.specularEnabled) 1f else 0.20f

    val interactionSource = remember { MutableInteractionSource() }
    val toggleModifier = modifier
        .alpha(if (enabled) 1f else 0.48f)
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = Role.Switch,
            onClick = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onCheckedChange(!checked)
            }
        )

    if (isGlass) {
        val trackWidth = 56.dp
        val trackHeight = 32.dp
        val thumbW = 28.dp
        val thumbH = 24.dp
        val thumbOffset by animateDpAsState(
            targetValue = if (checked) (trackWidth - thumbW - 4.dp) else 4.dp,
            animationSpec = ProMuslimMotion.dpExpressive,
            label = "glassSwitchThumbX"
        )
        val trackColor by animateColorAsState(
            targetValue = when {
                checked -> cs.primary.copy(alpha = if (isDark) 0.72f else 0.84f)
                isDark -> Color.White.copy(alpha = 0.10f + 0.08f * glassConfig.safeFrost)
                else -> cs.surfaceContainerHighest.copy(alpha = 0.56f + 0.24f * glassConfig.safeFrost)
            },
            animationSpec = ProMuslimMotion.effectsSmooth(),
            label = "glassSwitchTrack"
        )
        val thumbColor by animateColorAsState(
            targetValue = when {
                checked && isDark -> cs.primaryContainer.copy(alpha = 0.92f)
                checked -> Color.White.copy(alpha = 0.92f)
                isDark -> Color.White.copy(alpha = 0.85f)
                else -> Color.White.copy(alpha = 0.96f)
            },
            animationSpec = ProMuslimMotion.effectsSmooth(),
            label = "glassSwitchThumb"
        )

        Box(
            modifier = toggleModifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(CircleShape)
                .background(trackColor)
                .border(
                    width = 0.9.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            Color.White.copy(alpha = (if (isDark) 0.36f else 0.86f) * glassSpecularScale),
                            Color.White.copy(alpha = (if (isDark) 0.10f else 0.28f) * glassSpecularScale)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(thumbW)
                    .height(thumbH)
                    .shadow(
                        elevation = 4.dp,
                        shape = CircleShape,
                        ambientColor = Color.Black.copy(alpha = 0.22f),
                        spotColor = Color.Black.copy(alpha = 0.24f)
                    )
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                thumbColor,
                                thumbColor.copy(alpha = 0.82f)
                            )
                        )
                    )
                    .border(
                        width = 0.8.dp,
                        color = Color.White.copy(alpha = (if (isDark) 0.55f else 0.95f) * glassSpecularScale),
                        shape = CircleShape
                    )
            )
        }
    } else {
        // Authentic Material 3 Expressive Switch (× when off, ✓ when on)
        val trackWidth = 52.dp
        val trackHeight = 32.dp
        val thumbSize by animateDpAsState(
            targetValue = if (checked) 24.dp else 22.dp,
            animationSpec = ProMuslimMotion.dpExpressive,
            label = "m3eSwitchThumbSize"
        )
        val thumbOffset by animateDpAsState(
            targetValue = if (checked) (trackWidth - thumbSize - 4.dp) else 5.dp,
            animationSpec = ProMuslimMotion.dpExpressive,
            label = "m3eSwitchThumbX"
        )
        val trackColor by animateColorAsState(
            targetValue = if (checked) cs.primary else cs.surfaceContainerHighest,
            animationSpec = ProMuslimMotion.effectsSmooth(),
            label = "m3eSwitchTrack"
        )
        val borderColor by animateColorAsState(
            targetValue = if (checked) cs.primary else cs.outline,
            animationSpec = ProMuslimMotion.effectsSmooth(),
            label = "m3eSwitchBorder"
        )
        val thumbColor by animateColorAsState(
            targetValue = if (checked) cs.onPrimary else cs.outline,
            animationSpec = ProMuslimMotion.effectsSmooth(),
            label = "m3eSwitchThumb"
        )
        val iconColor by animateColorAsState(
            targetValue = if (checked) cs.primary else cs.surfaceContainerLowest,
            animationSpec = ProMuslimMotion.effectsSmooth(),
            label = "m3eSwitchIcon"
        )

        Box(
            modifier = toggleModifier
                .width(trackWidth)
                .height(trackHeight)
                .clip(CircleShape)
                .background(trackColor)
                .border(width = 1.6.dp, color = borderColor, shape = CircleShape),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .size(thumbSize)
                    .clip(CircleShape)
                    .background(thumbColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}

/**
 * Dual-Engine Adaptive Slider (modeled directly on mpvRx Liquid Glass ON vs OFF):
 * - M3 Expressive mode: Thick segmented dot-track slider (`14.dp` capsule bars) split by a crisp
 *   vertical pill handle thumb (`4.dp x 32.dp`) with subtle tick dots.
 * - Liquid Glass mode: Sleek track with luminous active bar, subtle stop dots, and a wide frosted
 *   glass pill thumb (`36.dp x 22.dp`) with Fresnel specular rim.
 */
@Composable
fun AdaptiveSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    steps: Int = 0,
    enabled: Boolean = true,
    forceLiquidGlass: Boolean? = null
) {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val glassConfig = LocalLiquidGlassConfig.current
    val cs = MaterialTheme.colorScheme
    val isGlass = forceLiquidGlass ?: (style == DesignStyle.LIQUID_GLASS)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val rawFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = rawFraction,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = 900f
        ),
        label = "adaptiveSliderFraction"
    )

    val latestOnChange by rememberUpdatedState(onValueChange)
    var trackWidthPx by remember { mutableFloatStateOf(1f) }

    fun updateFromX(xPx: Float) {
        val raw = (xPx / trackWidthPx).coerceIn(0f, 1f)
        val snapped = if (steps > 0) {
            val segments = steps + 1
            (raw * segments).roundToInt().toFloat() / segments.toFloat()
        } else {
            raw
        }
        latestOnChange(valueRange.start + snapped * span)
    }

    val gestureModifier = if (enabled) {
        Modifier
            .pointerInput(valueRange, steps) {
                detectTapGestures { offset ->
                    updateFromX(offset.x)
                }
            }
            .pointerInput(valueRange, steps) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            }
    } else {
        Modifier
    }

    val activeTrackColor = if (enabled) cs.primary else cs.onSurface.copy(alpha = 0.34f)
    val inactiveTrackColor = if (enabled) {
        cs.primaryContainer.copy(alpha = if (isDark) 0.45f else 0.72f)
    } else {
        cs.onSurface.copy(alpha = 0.14f)
    }
    val dotActiveColor = if (enabled) cs.onPrimary.copy(alpha = 0.55f) else cs.surface.copy(alpha = 0.4f)
    val dotInactiveColor = if (enabled) cs.primary.copy(alpha = 0.38f) else cs.onSurface.copy(alpha = 0.25f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(40.dp)
            .alpha(if (enabled) 1f else 0.55f)
            .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
            .then(gestureModifier),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(36.dp)) {
            val w = size.width
            val h = size.height
            if (w < 4f || h < 4f) return@Canvas
            val midY = h / 2f
            val dotCount = if (steps in 1..20) steps + 2 else 11

            if (isGlass) {
                // Liquid Glass Slider: sleek 6dp glowing bar + dots + frosted crystal pill thumb
                val trackH = 6.dp.toPx()
                val thumbW = 34.dp.toPx().coerceAtMost(w)
                val thumbH = 22.dp.toPx()
                val thumbCenterX = (thumbW / 2f) + animatedFraction * (w - thumbW).coerceAtLeast(0f)

                // Inactive bar
                drawRoundRect(
                    color = inactiveTrackColor,
                    topLeft = Offset(0f, midY - trackH / 2f),
                    size = Size(w, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // Active bar
                drawRoundRect(
                    color = activeTrackColor,
                    topLeft = Offset(0f, midY - trackH / 2f),
                    size = Size(thumbCenterX.coerceIn(trackH, w), trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
                // Subtle tick dots along track
                val dotRadius = 1.6.dp.toPx()
                for (i in 1 until dotCount - 1) {
                    val x = (w / (dotCount - 1)) * i
                    if (kotlin.math.abs(x - thumbCenterX) > thumbW * 0.55f) {
                        drawCircle(
                            color = if (x < thumbCenterX) dotActiveColor else dotInactiveColor,
                            radius = dotRadius,
                            center = Offset(x, midY)
                        )
                    }
                }
                // Translucent Frosted Crystal Pill Thumb
                val thumbTopLeft = Offset(thumbCenterX - thumbW / 2f, midY - thumbH / 2f)
                val thumbCorner = CornerRadius(thumbH / 2f, thumbH / 2f)
                drawRoundRect(
                    color = if (isDark) cs.primaryContainer.copy(alpha = 0.88f) else cs.primaryContainer.copy(alpha = 0.94f),
                    topLeft = thumbTopLeft,
                    size = Size(thumbW, thumbH),
                    cornerRadius = thumbCorner
                )
                if (glassConfig.specularEnabled) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = if (isDark) 0.36f else 0.76f),
                                Color.Transparent
                            ),
                            startY = thumbTopLeft.y,
                            endY = thumbTopLeft.y + thumbH * 0.6f
                        ),
                        topLeft = thumbTopLeft,
                        size = Size(thumbW, thumbH),
                        cornerRadius = thumbCorner
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = if (isDark) 0.48f else 0.88f),
                        topLeft = thumbTopLeft,
                        size = Size(thumbW, thumbH),
                        cornerRadius = thumbCorner,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.85.dp.toPx())
                    )
                }
            } else {
                // M3 Expressive Segmented Dot-Track Slider with crisp vertical handle bar
                val trackH = 14.dp.toPx()
                val handleW = 4.dp.toPx()
                val handleH = 30.dp.toPx()
                val gapPx = 7.dp.toPx()
                val travelW = (w - handleW - 8.dp.toPx()).coerceAtLeast(0f)
                val handleX = (handleW / 2f + 4.dp.toPx()) + animatedFraction * travelW

                val activeRight = (handleX - gapPx).coerceAtLeast(0f)
                val inactiveLeft = (handleX + gapPx).coerceAtMost(w)

                if (activeRight > 4f) {
                    drawRoundRect(
                        color = activeTrackColor,
                        topLeft = Offset(0f, midY - trackH / 2f),
                        size = Size(activeRight, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }
                if (w - inactiveLeft > 4f) {
                    drawRoundRect(
                        color = inactiveTrackColor,
                        topLeft = Offset(inactiveLeft, midY - trackH / 2f),
                        size = Size(w - inactiveLeft, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }

                // Segmented dot indicators inside tracks
                val dotRadius = 2.dp.toPx()
                for (i in 0 until dotCount) {
                    val x = 10.dp.toPx() + ((w - 20.dp.toPx()) / (dotCount - 1)) * i
                    if (x < activeRight - 4.dp.toPx()) {
                        drawCircle(color = dotActiveColor, radius = dotRadius, center = Offset(x, midY))
                    } else if (x > inactiveLeft + 4.dp.toPx()) {
                        drawCircle(color = dotInactiveColor, radius = dotRadius, center = Offset(x, midY))
                    }
                }

                // Vertical M3E thumb separator handle
                drawLine(
                    color = activeTrackColor,
                    start = Offset(handleX, midY - handleH / 2f),
                    end = Offset(handleX, midY + handleH / 2f),
                    strokeWidth = handleW,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

@Composable
fun AdaptiveSheetCloseButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = cs.surfaceContainerHigh,
        modifier = modifier.size(34.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Close",
                tint = cs.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Unified top drag-handle & optional close button wrapper for ModalBottomSheets across the app.
 */
@Composable
fun AdaptiveSheetDragHandle(onClose: (() -> Unit)? = null) {
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val barColor = if (style == DesignStyle.LIQUID_GLASS) {
        if (isDark) Color.White.copy(alpha = 0.34f) else cs.onSurfaceVariant.copy(alpha = 0.28f)
    } else {
        cs.onSurfaceVariant.copy(alpha = 0.36f)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp,
                end = 12.dp,
                top = if (onClose != null) 8.dp else 10.dp,
                bottom = if (onClose != null) 4.dp else 6.dp
            )
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .width(40.dp)
                .height(4.5.dp)
                .clip(CircleShape)
                .background(barColor)
        )
        if (onClose != null) {
            Surface(
                onClick = onClose,
                shape = CircleShape,
                color = cs.surfaceContainerHigh,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = cs.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Compact badge pill (e.g., "Experimental", "Gapless", "Dynamic") matching the mpvRx screenshot aesthetic.
 */
@Composable
fun AdaptiveInfoBadgePill(
    text: String,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    contentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = containerColor
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = contentColor,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/**
 * Scales a [Morph] between two normalized [androidx.graphics.shapes.RoundedPolygon] shapes
 * to fit the target Compose container bounds cleanly.
 */
class MorphShape(
    private val morph: Morph,
    private val percentage: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val androidPath = morph.toPath(percentage.coerceIn(0f, 1f), AndroidPath())
        val bounds = RectF()
        androidPath.computeBounds(bounds, true)
        val matrix = Matrix()
        val targetRect = RectF(0f, 0f, size.width, size.height)
        if (bounds.left >= -0.05f && bounds.top >= -0.05f && bounds.right <= 1.05f && bounds.bottom <= 1.05f) {
            matrix.setRectToRect(RectF(0f, 0f, 1f, 1f), targetRect, Matrix.ScaleToFit.CENTER)
        } else if (!bounds.isEmpty) {
            matrix.setRectToRect(bounds, targetRect, Matrix.ScaleToFit.CENTER)
        }
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

/**
 * Dual-engine indeterminate loading indicator:
 * - M3 Expressive: native shape-morphing [LoadingIndicator] / [ContainedLoadingIndicator].
 * - Liquid Glass: clean thin [CircularProgressIndicator].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdaptiveLoadingIndicator(
    modifier: Modifier = Modifier,
    contained: Boolean = false,
    color: Color = MaterialTheme.colorScheme.primary
) {
    val style = LocalDesignStyle.current
    if (style == DesignStyle.M3_EXPRESSIVE) {
        if (contained) {
            ContainedLoadingIndicator(
                modifier = modifier,
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                indicatorColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            LoadingIndicator(
                modifier = modifier,
                color = color
            )
        }
    } else {
        CircularProgressIndicator(
            modifier = modifier,
            color = color,
            strokeWidth = 2.2.dp
        )
    }
}

/**
 * Dual-engine linear progress bar:
 * - M3 Expressive: official [LinearWavyProgressIndicator].
 * - Liquid Glass: sleek capsule [LinearProgressIndicator].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AdaptiveLinearProgressBar(
    progress: Float,
    color: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val style = LocalDesignStyle.current
    val clamped = progress.coerceIn(0f, 1f)
    if (style == DesignStyle.M3_EXPRESSIVE) {
        LinearWavyProgressIndicator(
            progress = { clamped },
            modifier = modifier
                .fillMaxWidth()
                .height(10.dp),
            color = color,
            trackColor = trackColor,
            wavelength = 20.dp,
            waveSpeed = 10.dp
        )
    } else {
        LinearProgressIndicator(
            progress = { clamped },
            modifier = modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(50)),
            color = color,
            trackColor = trackColor
        )
    }
}
