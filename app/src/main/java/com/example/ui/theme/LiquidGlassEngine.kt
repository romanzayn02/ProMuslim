package com.example.ui.theme

import android.graphics.BlurMaskFilter
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.CompositingStrategy
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val TAG_LIQUID_GLASS = "LiquidGlassEngine"
private const val MAX_LAYER_DIMENSION_PX = 4096
private const val MAX_BLUR_RADIUS_PX = 72f

/**
 * Process-wide circuit breaker: if an OEM's AGSL compiler rejects the custom shader,
 * we immediately fall back to API 31 GPU Gaussian blur + vibrancy without crashing.
 */
@Volatile
private var isAgslRefractionDisabled: Boolean = false

/**
 * Real-time GPU backdrop capture holder for Apple Liquid Glass rendering.
 * All mutable fields are plain non-snapshot properties so draw-phase updates NEVER
 * trigger secondary Compose invalidation loops or frame-pacing jitters.
 */
@Stable
class LiquidGlassBackdropState(
    val layer: GraphicsLayer,
    val blurredLayer: GraphicsLayer? = null
) {
    var hostOffsetInRoot: Offset = Offset.Zero
    var hasRecorded: Boolean = false
    var isRecordingNow: Boolean = false

    // Static cache metadata (used by captureStaticLiquidGlassBackdrop)
    var cachedStaticKey: Any? = null
    var cachedStaticSize: IntSize = IntSize.Zero
    var preBlurredRadiusPx: Float = 0f
    var hasPreBlurred: Boolean = false

    fun resetRecordedState() {
        hasRecorded = false
        hasPreBlurred = false
        cachedStaticKey = null
        cachedStaticSize = IntSize.Zero
    }
}

/**
 * Ambient atmospheric backdrop layer (behind scrolling feeds) so cards inside LazyColumns
 * sample a pre-blurred full-screen GPU texture + run single-pass AGSL curved-bezel optical
 * refraction at locked 120fps without redundant per-card Gaussian blur passes.
 */
val LocalLiquidGlassAmbientBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

/**
 * Live scrolling content backdrop layer (entire active screen) so floating chrome
 * (Liquid Glass Floating Tab Bar, Draggable Magnifying Lens, Floating Qur'an Mini-Player)
 * blurs and refracts actual scrolling cards, text, and artwork underneath in real time.
 */
val LocalLiquidGlassContentBackdrop = compositionLocalOf<LiquidGlassBackdropState?> { null }

@Composable
fun rememberLiquidGlassBackdropState(withPreBlurredLayer: Boolean = false): LiquidGlassBackdropState {
    val layer = rememberGraphicsLayer()
    val blurredLayer = if (withPreBlurredLayer) rememberGraphicsLayer() else null
    return remember(layer, blurredLayer) {
        LiquidGlassBackdropState(layer = layer, blurredLayer = blurredLayer)
    }
}

/**
 * Captures a static atmospheric backdrop ONLY when [contentKey] or viewport size changes,
 * and pre-blurs it once into an offscreen GPU layer on API 31+ so scrolling cards can run
 * full AGSL optical refraction + chromatic dispersion at 120fps with zero scroll stutter.
 */
fun Modifier.captureStaticLiquidGlassBackdrop(
    state: LiquidGlassBackdropState,
    enabled: Boolean,
    contentKey: Any,
    preBlurRadius: Dp = 22.dp
): Modifier = composed {
    if (!enabled) {
        SideEffect {
            if (state.hasRecorded || state.hasPreBlurred) {
                state.resetRecordedState()
            }
        }
        return@composed this
    }

    val density = LocalDensity.current
    val blurPx = with(density) { preBlurRadius.toPx() }.coerceIn(1f, MAX_BLUR_RADIUS_PX)

    this
        .onPlaced { coords ->
            if (coords.isAttached) {
                state.hostOffsetInRoot = coords.positionInRoot()
            }
        }
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                state.hostOffsetInRoot = coords.positionInRoot()
            }
        }
        .drawWithContent {
            val intW = size.width.roundToInt()
            val intH = size.height.roundToInt()
            if (intW !in 1..MAX_LAYER_DIMENSION_PX ||
                intH !in 1..MAX_LAYER_DIMENSION_PX ||
                state.layer.isReleased ||
                state.isRecordingNow
            ) {
                drawContent()
                return@drawWithContent
            }

            val currentSize = IntSize(intW, intH)
            val needsRecord = !state.hasRecorded ||
                state.cachedStaticKey != contentKey ||
                state.cachedStaticSize != currentSize ||
                abs(state.preBlurredRadiusPx - blurPx) > 0.5f

            if (needsRecord) {
                state.isRecordingNow = true
                try {
                    state.layer.record(size = currentSize) {
                        this@drawWithContent.drawContent()
                    }
                    state.hasRecorded = true
                    state.cachedStaticKey = contentKey
                    state.cachedStaticSize = currentSize
                    state.preBlurredRadiusPx = blurPx

                    val preBlurTarget = state.blurredLayer
                    if (preBlurTarget != null &&
                        !preBlurTarget.isReleased &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                    ) {
                        try {
                            preBlurTarget.compositingStrategy = CompositingStrategy.Offscreen
                            preBlurTarget.renderEffect = buildBlurOnlyRenderEffect(blurPx).asComposeRenderEffect()
                            preBlurTarget.record(size = currentSize) {
                                if (!state.layer.isReleased) {
                                    drawLayer(state.layer)
                                }
                            }
                            state.hasPreBlurred = true
                        } catch (t: Throwable) {
                            Log.w(TAG_LIQUID_GLASS, "Pre-blur layer failed; falling back to per-surface blur", t)
                            state.hasPreBlurred = false
                        }
                    } else {
                        state.hasPreBlurred = false
                    }
                } catch (t: Throwable) {
                    Log.w(TAG_LIQUID_GLASS, "Static backdrop capture failed; drawing directly", t)
                    state.resetRecordedState()
                    drawContent()
                    return@drawWithContent
                } finally {
                    state.isRecordingNow = false
                }
            }

            if (state.hasRecorded && !state.layer.isReleased) {
                try {
                    drawLayer(state.layer)
                } catch (t: Throwable) {
                    Log.w(TAG_LIQUID_GLASS, "Static backdrop drawLayer failed; drawing directly", t)
                    state.resetRecordedState()
                    drawContent()
                }
            } else {
                drawContent()
            }
        }
}

/**
 * Records this composable's live rendered GPU tree into [state] whenever [enabled] is true.
 * When [captureFrozen] is true (e.g., mid-fling across HorizontalPager pages), skips redundant
 * full-screen offscreen recording so 120Hz paging stays lock-solid without GPU stalls.
 */
fun Modifier.captureLiquidGlassBackdrop(
    state: LiquidGlassBackdropState,
    enabled: Boolean,
    captureFrozen: Boolean = false
): Modifier = composed {
    if (!enabled) {
        SideEffect {
            if (state.hasRecorded) {
                state.hasRecorded = false
            }
        }
        return@composed this
    }

    this
        .onPlaced { coords ->
            if (coords.isAttached) {
                state.hostOffsetInRoot = coords.positionInRoot()
            }
        }
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                state.hostOffsetInRoot = coords.positionInRoot()
            }
        }
        .drawWithContent {
            val intW = size.width.roundToInt()
            val intH = size.height.roundToInt()
            val canRecord = intW in 1..MAX_LAYER_DIMENSION_PX &&
                intH in 1..MAX_LAYER_DIMENSION_PX &&
                !state.layer.isReleased &&
                !state.isRecordingNow &&
                (!captureFrozen || !state.hasRecorded)

            if (canRecord) {
                state.isRecordingNow = true
                var recordedOk = false
                try {
                    state.layer.record(size = IntSize(intW, intH)) {
                        this@drawWithContent.drawContent()
                    }
                    state.hasRecorded = true
                    recordedOk = true
                } catch (t: Throwable) {
                    Log.w(TAG_LIQUID_GLASS, "Live backdrop capture failed; drawing directly", t)
                    state.hasRecorded = false
                } finally {
                    state.isRecordingNow = false
                }

                if (recordedOk && !state.layer.isReleased) {
                    try {
                        drawLayer(state.layer)
                    } catch (t: Throwable) {
                        Log.w(TAG_LIQUID_GLASS, "Live backdrop drawLayer failed; drawing directly", t)
                        state.hasRecorded = false
                        drawContent()
                    }
                } else {
                    drawContent()
                }
            } else {
                drawContent()
            }
        }
}

/**
 * Soft exterior-only floating glass shadow (strictly clipped OUTSIDE the glass capsule via
 * ClipOp.Difference) so floating Liquid Glass pills have buoyant depth without ANY muddy
 * dark box or interior shadow bleed.
 */
fun Modifier.softGlassFloatingShadow(
    shape: Shape,
    isDark: Boolean,
    blurRadius: Dp = 16.dp,
    yOffset: Dp = 5.dp,
    alpha: Float = if (isDark) 0.34f else 0.12f
): Modifier = composed {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return@composed this
    val cache = remember { SoftShadowCache() }
    val density = LocalDensity.current
    val blurPx = with(density) { blurRadius.toPx() }.coerceIn(1f, 64f)
    val yOffsetPx = with(density) { yOffset.toPx() }
    val argb = Color.Black.copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()

    this.drawBehind {
        if (!size.width.isFinite() || !size.height.isFinite() || size.width < 1f || size.height < 1f) {
            return@drawBehind
        }
        if (!blurPx.isFinite() || !yOffsetPx.isFinite()) return@drawBehind
        try {
            if (cache.lastSize != size || cache.lastShape != shape || cache.lastLayoutDirection != layoutDirection) {
                cache.lastSize = size
                cache.lastShape = shape
                cache.lastLayoutDirection = layoutDirection
                val outline = shape.createOutline(size, layoutDirection, this)
                cache.composePath.reset()
                when (outline) {
                    is Outline.Rectangle -> cache.composePath.addRect(outline.rect)
                    is Outline.Rounded -> cache.composePath.addRoundRect(outline.roundRect)
                    is Outline.Generic -> cache.composePath.addPath(outline.path)
                }
                cache.androidPath = cache.composePath.asAndroidPath()
            }
            if (abs(cache.lastBlurPx - blurPx) > 0.25f || cache.lastArgb != argb) {
                cache.lastBlurPx = blurPx
                cache.lastArgb = argb
                cache.paint.color = argb
                cache.paint.maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
            }

            clipPath(cache.composePath, clipOp = ClipOp.Difference) {
                translate(left = 0f, top = yOffsetPx) {
                    drawIntoCanvas { canvas ->
                        canvas.nativeCanvas.drawPath(cache.androidPath, cache.paint)
                    }
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG_LIQUID_GLASS, "Soft glass shadow skipped safely", t)
        }
    }
}

private class SoftShadowCache {
    var lastSize: Size = Size.Unspecified
    var lastShape: Shape? = null
    var lastLayoutDirection: LayoutDirection? = null
    val composePath: Path = Path()
    var androidPath: AndroidPath = composePath.asAndroidPath()
    var lastBlurPx: Float = -1f
    var lastArgb: Int = 0
    val paint: AndroidPaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
        style = AndroidPaint.Style.FILL
    }
}

/**
 * Apple iOS 26 Liquid Glass Optical Refraction & Specular Bezel AGSL Shader (Android 13+ / API 33+).
 * Uses strict uniform float/float2/float3 arithmetic (zero half/float overload ambiguity across
 * Android 13–16 SkSL/AGSL compilers) and guarded pow()/clamp() bounds for Adreno & Mali GPUs.
 */
private const val LIQUID_GLASS_REFRACTION_AGSL = """
uniform shader content;
uniform float2 uOrigin;
uniform float2 uSize;
uniform float2 uBufferSize;
uniform float uCornerRadius;
uniform float uBezelWidth;
uniform float uRefractionStrength;
uniform float uChromaticStrength;
uniform float uZoom;
uniform float uSaturation;
uniform float uIsDark;
uniform float uSpecularEnabled;
uniform float4 uTintColor;

float sdRoundedBox(float2 p, float2 b, float r) {
    float2 q = abs(p) - b + float2(r);
    return min(max(q.x, q.y), 0.0) + length(max(q, 0.0)) - r;
}

float2 calcNormal(float2 p, float2 halfSize, float r) {
    float eps = 1.5;
    float dx = sdRoundedBox(p + float2(eps, 0.0), halfSize, r) - sdRoundedBox(p - float2(eps, 0.0), halfSize, r);
    float dy = sdRoundedBox(p + float2(0.0, eps), halfSize, r) - sdRoundedBox(p - float2(0.0, eps), halfSize, r);
    float len = length(float2(dx, dy));
    return len > 0.0001 ? float2(dx, dy) / len : float2(0.0, -1.0);
}

float3 applyVibrancy(float3 rgb, float sat) {
    float luma = dot(rgb, float3(0.2126, 0.7152, 0.0722));
    return clamp(mix(float3(luma), rgb, sat), 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float2 localCoord = fragCoord - uOrigin;
    float2 halfSize = max(uSize * 0.5, float2(1.0));
    float maxRadius = max(min(halfSize.x, halfSize.y), 1.0);
    float r = clamp(uCornerRadius, 1.0, maxRadius);
    float2 p = localCoord - halfSize;

    float d = sdRoundedBox(p, halfSize, r);
    float distFromEdge = max(-d, 0.0);

    // Smooth curved glass meniscus profile near perimeter (1.0 at rim -> 0.0 flat interior)
    float bezelT = 1.0 - smoothstep(0.0, max(uBezelWidth, 1.0), distFromEdge);
    float lensCurve = bezelT * bezelT * (3.0 - 2.0 * bezelT);

    float2 normal = calcNormal(p, halfSize, r);

    // Optical center magnification + curved bezel refraction sampling real overscan pixels
    float2 zoomedLocal = halfSize + p / max(uZoom, 1.0);
    float2 baseSample = uOrigin + zoomedLocal - normal * (lensCurve * uRefractionStrength);

    // Subtle RGB chromatic prism dispersion along the curved bezel edge
    float2 chromaOffset = normal * (lensCurve * uChromaticStrength);
    float2 minUV = float2(1.5);
    float2 maxUV = max(uBufferSize - float2(1.5), float2(2.0));
    float2 uvR = clamp(baseSample + chromaOffset, minUV, maxUV);
    float2 uvG = clamp(baseSample, minUV, maxUV);
    float2 uvB = clamp(baseSample - chromaOffset, minUV, maxUV);

    float rCh = float(content.eval(uvR).r);
    float gCh = float(content.eval(uvG).g);
    float bCh = float(content.eval(uvB).b);
    float3 refracted = applyVibrancy(float3(rCh, gCh, bCh), uSaturation);

    // Calibrated smoked-obsidian (dark) or crystal-pearl (light) glass tint
    float3 tinted = mix(refracted, uTintColor.rgb, clamp(uTintColor.a, 0.0, 1.0));

    // Directional Fresnel specular highlight, inner glass meniscus depth, and curvature sheen
    float specEnable = clamp(uSpecularEnabled, 0.0, 1.0);
    float rimMask = 1.0 - smoothstep(0.0, 2.0, distFromEdge);
    float innerRimGlow = (1.0 - smoothstep(0.0, max(uBezelWidth * 0.55, 2.0), distFromEdge)) * 0.24;
    float topLeftLight = clamp(dot(normal, normalize(float2(-0.52, -0.85))) * 0.5 + 0.5, 0.0001, 1.0);
    float bottomBounce = clamp(dot(normal, normalize(float2(0.32, 0.95))) * 0.5 + 0.5, 0.0001, 1.0);

    float specStrength = uIsDark > 0.5
        ? (rimMask * (0.07 + 0.34 * pow(topLeftLight, 2.1) + 0.09 * pow(bottomBounce, 2.5)) + innerRimGlow * 0.14 * topLeftLight)
        : (rimMask * (0.18 + 0.46 * pow(topLeftLight, 1.8) + 0.12 * pow(bottomBounce, 2.2)) + innerRimGlow * 0.18 * topLeftLight);

    // Subtle internal top curvature sheen
    float topSheen = 1.0 - smoothstep(-halfSize.y, -halfSize.y + max(uSize.y * 0.42, 1.0), p.y);
    float sheenAmount = uIsDark > 0.5 ? (topSheen * 0.055) : (topSheen * 0.15);

    // Soft glass bevel thickness shading along bottom-right edge (stays even if specular is off)
    float bevelShadow = rimMask * (1.0 - topLeftLight) * (uIsDark > 0.5 ? 0.06 : 0.04);

    // Micro frosted noise prevents 8-bit OLED gradient banding
    float grain = fract(sin(dot(localCoord, float2(12.9898, 78.233))) * 43758.5453) - 0.5;
    float grainScale = uIsDark > 0.5 ? 0.012 : 0.008;

    float3 finalRgb = clamp(
        tinted + float3((specStrength + sheenAmount) * specEnable - bevelShadow + grain * grainScale),
        0.0,
        1.0
    );
    return half4(finalRgb, 1.0);
}
"""

@RequiresApi(Build.VERSION_CODES.S)
private fun buildBlurOnlyRenderEffect(blurRadiusPx: Float): AndroidRenderEffect {
    val r = blurRadiusPx.coerceIn(1f, MAX_BLUR_RADIUS_PX)
    return AndroidRenderEffect.createBlurEffect(r, r, Shader.TileMode.CLAMP)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun buildLiquidGlassApi33RenderEffect(
    shader: RuntimeShader,
    includeBlurPass: Boolean,
    blurRadiusPx: Float,
    originPx: Float,
    widthPx: Float,
    heightPx: Float,
    bufferWidthPx: Float,
    bufferHeightPx: Float,
    cornerRadiusPx: Float,
    bezelWidthPx: Float,
    refractionPx: Float,
    chromaticPx: Float,
    zoom: Float,
    saturation: Float,
    isDark: Boolean,
    specularEnabled: Boolean,
    tintColor: Color
): AndroidRenderEffect {
    val safeW = widthPx.coerceAtLeast(2f)
    val safeH = heightPx.coerceAtLeast(2f)
    val safeBufW = bufferWidthPx.coerceAtLeast(4f)
    val safeBufH = bufferHeightPx.coerceAtLeast(4f)
    val safeOrigin = originPx.coerceAtLeast(0f)
    val safeCorner = cornerRadiusPx.coerceIn(1f, (minOf(safeW, safeH) * 0.5f).coerceAtLeast(1f))

    shader.setFloatUniform("uOrigin", safeOrigin, safeOrigin)
    shader.setFloatUniform("uSize", safeW, safeH)
    shader.setFloatUniform("uBufferSize", safeBufW, safeBufH)
    shader.setFloatUniform("uCornerRadius", safeCorner)
    shader.setFloatUniform("uBezelWidth", bezelWidthPx.coerceAtLeast(4f))
    shader.setFloatUniform("uRefractionStrength", refractionPx.coerceIn(0f, 96f))
    shader.setFloatUniform("uChromaticStrength", chromaticPx.coerceIn(0f, 24f))
    shader.setFloatUniform("uZoom", zoom.coerceIn(1f, 1.5f))
    shader.setFloatUniform("uSaturation", saturation.coerceIn(0.5f, 2.0f))
    shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
    shader.setFloatUniform("uSpecularEnabled", if (specularEnabled) 1f else 0f)
    shader.setFloatUniform(
        "uTintColor",
        tintColor.red.coerceIn(0f, 1f),
        tintColor.green.coerceIn(0f, 1f),
        tintColor.blue.coerceIn(0f, 1f),
        tintColor.alpha.coerceIn(0f, 1f)
    )
    val refractionEffect = AndroidRenderEffect.createRuntimeShaderEffect(shader, "content")
    return if (includeBlurPass) {
        val blurEffect = buildBlurOnlyRenderEffect(blurRadiusPx)
        AndroidRenderEffect.createChainEffect(refractionEffect, blurEffect)
    } else {
        refractionEffect
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun buildLiquidGlassApi31RenderEffect(
    includeBlurPass: Boolean,
    blurRadiusPx: Float,
    saturation: Float
): AndroidRenderEffect {
    val matrix = ColorMatrix().apply { setSaturation(saturation.coerceIn(0.5f, 2.0f)) }
    val vibrancyEffect = AndroidRenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix))
    return if (includeBlurPass) {
        val blurEffect = buildBlurOnlyRenderEffect(blurRadiusPx)
        AndroidRenderEffect.createChainEffect(vibrancyEffect, blurEffect)
    } else {
        vibrancyEffect
    }
}

/**
 * Full hardware-accelerated Apple Liquid Glass surface modifier (Zero-Jitter, Zero-Edge-Shadow,
 * Crash-Proof):
 * - Overscan-padded GPU sampling prevents edge-clamping dark vignettes on rounded corners
 * - Reuses a single compiled AGSL RuntimeShader per modifier (zero SkSL re-compilation stutter)
 * - Uses pre-blurred static ambient wallpaper for 120fps scrolling cards, and live composited
 *   wallpaper + scrolling content blur for floating chrome (Tab Bar, Magnifying Lens, Mini-Player)
 * - Guards all GraphicsLayer lifecycle checks (isReleased), LayoutCoordinates.isAttached, and
 *   AGSL/RenderEffect exceptions with clean visual fallback so switching modes never crashes.
 */
fun Modifier.liquidGlassBackdrop(
    shape: Shape,
    tintColor: Color,
    isDark: Boolean,
    useLiveContentBackdrop: Boolean = false,
    blurRadius: Dp = 24.dp,
    refractionStrength: Dp = 14.dp,
    chromaticDispersion: Dp = 2.6.dp,
    bezelWidth: Dp = 22.dp,
    lensZoom: Float = 1.03f,
    accentRimColor: Color? = null,
    overridePositionInRootProvider: (() -> Offset)? = null,
    respectGlobalGlassConfig: Boolean = true
): Modifier = composed {
    val ambientState = LocalLiquidGlassAmbientBackdrop.current
    val contentState = LocalLiquidGlassContentBackdrop.current
    val glassConfig = LocalLiquidGlassConfig.current
    val backdropState = if (useLiveContentBackdrop) {
        contentState ?: ambientState
    } else {
        ambientState
    }

    val density = LocalDensity.current
    val sliceLayer = rememberGraphicsLayer()
    val drawCache = remember { LiquidGlassDrawCache() }

    val frostFactor = if (respectGlobalGlassConfig) (0.08f + 1.12f * glassConfig.safeFrost) else 1f
    val opticsFactor = if (respectGlobalGlassConfig) (glassConfig.safeOptics * 1.45f) else 1f
    val specularOn = if (respectGlobalGlassConfig) glassConfig.specularEnabled else true

    val effectiveBlur = (blurRadius.value * frostFactor).coerceIn(1.5f, 32f).dp
    val effectiveRefraction = (refractionStrength.value * opticsFactor).coerceIn(0f, 30f).dp
    val effectiveChroma = (chromaticDispersion.value * opticsFactor).coerceIn(0f, 5.5f).dp
    val effectiveZoom = 1f + ((lensZoom - 1f) * opticsFactor.coerceIn(0f, 1.45f))

    // Frost also gently modulates glass milkiness/smoke opacity
    val tintAlphaScale = if (respectGlobalGlassConfig) (0.28f + 0.90f * glassConfig.safeFrost) else 1f
    val calibratedTint = tintColor.copy(alpha = (tintColor.alpha * tintAlphaScale).coerceIn(0.08f, 0.88f))

    val blurPx = with(density) { effectiveBlur.toPx() }.coerceIn(1f, MAX_BLUR_RADIUS_PX)
    val refractionPx = with(density) { effectiveRefraction.toPx() }.coerceIn(0f, 96f)
    val chromaPx = with(density) { effectiveChroma.toPx() }.coerceIn(0f, 24f)
    val bezelPx = with(density) { bezelWidth.toPx() }.coerceAtLeast(4f)
    val saturation = if (isDark) 1.24f else 1.20f

    val fallbackBg = if (isDark) {
        calibratedTint.copy(alpha = (calibratedTint.alpha + 0.24f).coerceAtMost(0.92f))
    } else {
        calibratedTint.copy(alpha = (calibratedTint.alpha + 0.18f).coerceAtMost(0.92f))
    }

    val fresnelRimBrush = remember(isDark, accentRimColor, specularOn) {
        val rimScale = if (specularOn) 1f else 0.14f
        val topLeft = accentRimColor?.copy(alpha = (if (isDark) 0.72f else 0.64f) * rimScale)
            ?: if (isDark) Color.White.copy(alpha = 0.28f * rimScale) else Color.White.copy(alpha = 0.94f * rimScale)
        val mid = if (isDark) Color.White.copy(alpha = 0.08f * rimScale) else Color.White.copy(alpha = 0.40f * rimScale)
        val bottomRight = accentRimColor?.copy(alpha = 0.24f * rimScale)
            ?: if (isDark) Color.White.copy(alpha = 0.12f * rimScale) else Color(0xFF0E2430).copy(alpha = 0.10f * rimScale)
        Brush.linearGradient(
            colors = listOf(topLeft, mid, bottomRight),
            start = Offset(0f, 0f),
            end = Offset(720f, 720f)
        )
    }

    val topSheenBrush = remember(isDark, specularOn) {
        val s = if (specularOn) 1f else 0f
        Brush.verticalGradient(
            colors = if (isDark) {
                listOf(Color.White.copy(alpha = 0.09f * s), Color.Transparent)
            } else {
                listOf(Color.White.copy(alpha = 0.38f * s), Color.Transparent)
            }
        )
    }

    val positionTrackModifier = if (overridePositionInRootProvider == null) {
        Modifier
            .onPlaced { coords ->
                if (coords.isAttached) {
                    val pos = coords.positionInRoot()
                    if (pos.x.isFinite() && pos.y.isFinite()) {
                        drawCache.placedOffsetInRoot = pos
                    }
                }
            }
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    val pos = coords.positionInRoot()
                    if (pos.x.isFinite() && pos.y.isFinite()) {
                        drawCache.placedOffsetInRoot = pos
                    }
                }
            }
    } else {
        Modifier
    }

    this
        .clip(shape)
        .then(positionTrackModifier)
        .drawBehind {
            val w = size.width
            val h = size.height
            if (!w.isFinite() || !h.isFinite() || w < 1f || h < 1f) return@drawBehind

            // Cache clip path & approximate corner radius (zero per-frame Path allocation)
            if (drawCache.lastSize != size || drawCache.lastShape != shape || drawCache.lastLayoutDirection != layoutDirection) {
                drawCache.lastSize = size
                drawCache.lastShape = shape
                drawCache.lastLayoutDirection = layoutDirection
                val outline = shape.createOutline(size, layoutDirection, this)
                drawCache.clipPath.reset()
                when (outline) {
                    is Outline.Rectangle -> drawCache.clipPath.addRect(outline.rect)
                    is Outline.Rounded -> drawCache.clipPath.addRoundRect(outline.roundRect)
                    is Outline.Generic -> drawCache.clipPath.addPath(outline.path)
                }
                drawCache.approxCornerPx = when (outline) {
                    is Outline.Rounded -> outline.roundRect.topLeftCornerRadius.x
                    is Outline.Rectangle -> 0f
                    is Outline.Generic -> minOf(w, h) * 0.5f
                }.let { raw ->
                    if (shape == CircleShape) minOf(w, h) * 0.5f else raw
                }
            }

            val activeBackdrop = backdropState?.takeIf {
                it.hasRecorded &&
                    !it.isRecordingNow &&
                    !it.layer.isReleased &&
                    !sliceLayer.isReleased &&
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            }

            var renderedGpuGlass = false
            if (activeBackdrop != null) {
                try {
                    val myPos = overridePositionInRootProvider?.invoke() ?: drawCache.placedOffsetInRoot
                    val relX = myPos.x - activeBackdrop.hostOffsetInRoot.x
                    val relY = myPos.y - activeBackdrop.hostOffsetInRoot.y
                    val intW = w.roundToInt().coerceAtLeast(1)
                    val intH = h.roundToInt().coerceAtLeast(1)

                    val preBlurredLayer = activeBackdrop.blurredLayer
                    val usePreBlurred = !useLiveContentBackdrop &&
                        activeBackdrop.hasPreBlurred &&
                        preBlurredLayer != null &&
                        !preBlurredLayer.isReleased

                    // Overscan padding ensures GPU blur & curved-bezel refraction sample real adjacent pixels
                    val padPx = if (usePreBlurred) {
                        ceil(refractionPx + chromaPx + 4f).toInt().coerceIn(8, 36)
                    } else {
                        ceil(blurPx + refractionPx + chromaPx).toInt().coerceIn(16, 68)
                    }
                    val paddedW = intW + padPx * 2
                    val paddedH = intH + padPx * 2

                    if (relX.isFinite() && relY.isFinite() &&
                        paddedW in 2..MAX_LAYER_DIMENSION_PX &&
                        paddedH in 2..MAX_LAYER_DIMENSION_PX
                    ) {
                        val useAgsl = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !isAgslRefractionDisabled
                        val key = LiquidEffectCacheKey(
                            widthBucket = intW / 2,
                            heightBucket = intH / 2,
                            padPx = padPx,
                            cornerBucket = (drawCache.approxCornerPx / 2f).roundToInt(),
                            bezelBucket = bezelPx.roundToInt(),
                            blurBucket = if (usePreBlurred) 0 else blurPx.roundToInt(),
                            refractionBucket = (refractionPx * 2f).roundToInt(),
                            chromaBucket = (chromaPx * 4f).roundToInt(),
                            zoomBucket = (effectiveZoom * 200f).roundToInt(),
                            isDark = isDark,
                            specularEnabled = specularOn,
                            tintArgb = calibratedTint.toArgb(),
                            usedAgsl = useAgsl
                        )
                        if (drawCache.cachedKey != key || drawCache.cachedEffect == null) {
                            drawCache.cachedKey = key
                            var effect: RenderEffect? = null
                            var agslApplied = false
                            if (useAgsl && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val shader = drawCache.getOrCreateRuntimeShaderSafely()
                                if (shader != null) {
                                    effect = buildLiquidGlassApi33RenderEffect(
                                        shader = shader,
                                        includeBlurPass = !usePreBlurred,
                                        blurRadiusPx = blurPx,
                                        originPx = padPx.toFloat(),
                                        widthPx = w,
                                        heightPx = h,
                                        bufferWidthPx = paddedW.toFloat(),
                                        bufferHeightPx = paddedH.toFloat(),
                                        cornerRadiusPx = drawCache.approxCornerPx,
                                        bezelWidthPx = bezelPx,
                                        refractionPx = refractionPx,
                                        chromaticPx = chromaPx,
                                        zoom = effectiveZoom,
                                        saturation = saturation,
                                        isDark = isDark,
                                        specularEnabled = specularOn,
                                        tintColor = calibratedTint
                                    ).asComposeRenderEffect()
                                    agslApplied = true
                                }
                            }
                            if (effect == null) {
                                effect = buildLiquidGlassApi31RenderEffect(
                                    includeBlurPass = !usePreBlurred,
                                    blurRadiusPx = blurPx,
                                    saturation = saturation
                                ).asComposeRenderEffect()
                            }
                            drawCache.cachedEffect = effect
                            drawCache.cachedUsedAgsl = agslApplied
                        }

                        sliceLayer.renderEffect = drawCache.cachedEffect
                        sliceLayer.record(size = IntSize(paddedW, paddedH)) {
                            // Neutral fallback base (only ever exposed if overscan extends outside root bounds)
                            drawRect(color = if (isDark) Color(0xFF070C11) else Color(0xFFE8F0F5))

                            if (usePreBlurred && preBlurredLayer != null) {
                                translate(left = padPx - relX, top = padPx - relY) {
                                    drawLayer(preBlurredLayer)
                                }
                            } else {
                                // Composite ambient wallpaper behind live content so transparent list gaps never go black
                                if (useLiveContentBackdrop &&
                                    ambientState != null &&
                                    ambientState !== activeBackdrop &&
                                    ambientState.hasRecorded &&
                                    !ambientState.isRecordingNow &&
                                    !ambientState.layer.isReleased
                                ) {
                                    val ambRelX = myPos.x - ambientState.hostOffsetInRoot.x
                                    val ambRelY = myPos.y - ambientState.hostOffsetInRoot.y
                                    if (ambRelX.isFinite() && ambRelY.isFinite()) {
                                        translate(left = padPx - ambRelX, top = padPx - ambRelY) {
                                            drawLayer(ambientState.layer)
                                        }
                                    }
                                }
                                if (!activeBackdrop.layer.isReleased) {
                                    translate(left = padPx - relX, top = padPx - relY) {
                                        drawLayer(activeBackdrop.layer)
                                    }
                                }
                            }
                        }

                        clipPath(drawCache.clipPath) {
                            translate(left = -padPx.toFloat(), top = -padPx.toFloat()) {
                                drawLayer(sliceLayer)
                            }
                            if (!drawCache.cachedUsedAgsl) {
                                drawRect(color = calibratedTint)
                                drawRect(brush = topSheenBrush)
                            }
                        }
                        renderedGpuGlass = true
                    }
                } catch (t: Throwable) {
                    Log.w(TAG_LIQUID_GLASS, "Liquid glass GPU pass failed; using frosted fallback", t)
                    drawCache.cachedEffect = null
                    drawCache.cachedKey = null
                }
            }

            if (!renderedGpuGlass) {
                // Clean frosted fallback for API 24-30, initial pre-record frame, or driver fallback
                clipPath(drawCache.clipPath) {
                    drawRect(color = fallbackBg)
                    drawRect(brush = topSheenBrush)
                }
            }
        }
        .border(
            width = if (accentRimColor != null) 1.1.dp else 0.65.dp,
            brush = fresnelRimBrush,
            shape = shape
        )
}

private class LiquidGlassDrawCache {
    var placedOffsetInRoot: Offset = Offset.Zero
    var lastSize: Size = Size.Unspecified
    var lastShape: Shape? = null
    var lastLayoutDirection: LayoutDirection? = null
    val clipPath: Path = Path()
    var approxCornerPx: Float = 0f

    var cachedKey: LiquidEffectCacheKey? = null
    var cachedEffect: RenderEffect? = null
    var cachedUsedAgsl: Boolean = false

    private var compiledShader: Any? = null

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    fun getOrCreateRuntimeShaderSafely(): RuntimeShader? {
        if (isAgslRefractionDisabled) return null
        val existing = compiledShader as? RuntimeShader
        if (existing != null) return existing
        return try {
            val created = RuntimeShader(LIQUID_GLASS_REFRACTION_AGSL)
            compiledShader = created
            created
        } catch (t: Throwable) {
            Log.e(TAG_LIQUID_GLASS, "AGSL RuntimeShader compilation failed; disabling AGSL refraction", t)
            isAgslRefractionDisabled = true
            null
        }
    }
}

private data class LiquidEffectCacheKey(
    val widthBucket: Int,
    val heightBucket: Int,
    val padPx: Int,
    val cornerBucket: Int,
    val bezelBucket: Int,
    val blurBucket: Int,
    val refractionBucket: Int,
    val chromaBucket: Int,
    val zoomBucket: Int,
    val isDark: Boolean,
    val specularEnabled: Boolean,
    val tintArgb: Int,
    val usedAgsl: Boolean
)
