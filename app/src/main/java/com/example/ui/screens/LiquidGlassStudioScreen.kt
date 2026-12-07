package com.example.ui.screens

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.domain.localization.AppStrings
import com.example.domain.model.DesignStyle
import com.example.domain.model.LiquidGlassConfig
import com.example.ui.theme.AdaptiveGroupedCard
import com.example.ui.theme.AdaptiveInfoBadgePill
import com.example.ui.theme.AdaptiveSlider
import com.example.ui.theme.AdaptiveSwitch
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassAmbientBackdrop
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalLiquidGlassContentBackdrop
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SectionAccentHeader
import com.example.ui.theme.captureStaticLiquidGlassBackdrop
import com.example.ui.theme.liquidGlassBackdrop
import com.example.ui.theme.rememberLiquidGlassBackdropState
import com.example.ui.theme.softGlassFloatingShadow
import com.example.ui.theme.tabular
import kotlin.math.roundToInt

/**
 * Dedicated mpvRx-inspired Liquid Glass Studio sub-screen:
 * - Live interactive preview floating over a palette-tinted checkerboard canvas so real GPU blur,
 *   AGSL refraction, chromatic dispersion, and specular highlights update instantaneously.
 * - Experimental badge & GPU capability notice.
 * - Connected M3 Expressive grouped settings rows with `| General`, `| Glass material`, and `| Optics`.
 */
@Composable
fun LiquidGlassStudioScreen(
    designStyle: DesignStyle,
    glassConfig: LiquidGlassConfig,
    onSetDesignStyle: (DesignStyle) -> Unit,
    onSetFrost: (Float) -> Unit,
    onSetOptics: (Float) -> Unit,
    onSetSpecularEnabled: (Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val isGlassEnabled = designStyle == DesignStyle.LIQUID_GLASS

    var previewPlaying by remember { mutableStateOf(false) }
    var previewRepeat by remember { mutableStateOf(true) }
    var previewToggle by remember { mutableStateOf(true) }

    val frostPct = (glassConfig.safeFrost * 100f).roundToInt()
    val opticsPct = (glassConfig.safeOptics * 100f).roundToInt()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(cs.background)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            // Clean mpvRx-style Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("liquid_glass_studio_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = AppStrings.tr(lang, "ফিরে যান", "Back"),
                        tint = cs.onBackground
                    )
                }
                Text(
                    text = AppStrings.tr(lang, "লিকুইড গ্লাস স্টুডিও", "Liquid glass"),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Medium),
                    color = cs.primary
                )
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("liquid_glass_studio_list"),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. Live Interactive Refractive Preview Canvas
                item {
                    LiveLiquidGlassPreviewStage(
                        isGlassEnabled = isGlassEnabled,
                        glassConfig = glassConfig,
                        isDark = isDark,
                        previewPlaying = previewPlaying,
                        previewRepeat = previewRepeat,
                        previewToggle = previewToggle,
                        onTogglePlay = { previewPlaying = !previewPlaying },
                        onToggleRepeat = { previewRepeat = !previewRepeat },
                        onTogglePreviewSwitch = { previewToggle = it }
                    )
                }

                // 2. Experimental Badge + GPU Capability Note
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AdaptiveInfoBadgePill(
                            text = AppStrings.tr(lang, "এক্সপেরিমেন্টাল", "Experimental"),
                            containerColor = cs.secondaryContainer,
                            contentColor = cs.onSecondaryContainer
                        )
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "রিয়েল GPU ব্লার ও অপটিক্যাল রিফ্র্যাকশন — ফ্ল্যাগশিপ ডিভাইসে ১২০fps, লো-এন্ড ডিভাইসে M3 Expressive ভালো চলবে।",
                                "Liquid glass uses real GPU blur & refraction. Smooth at 120fps on capable GPUs; low-end devices may prefer M3 Expressive."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3. | General Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        SectionAccentHeader(
                            title = AppStrings.tr(lang, "সাধারণ", "General"),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                        AdaptiveGroupedCard(
                            index = 0,
                            count = 2,
                            isHighlighted = isGlassEnabled,
                            tone = if (isGlassEnabled) SurfaceTonePreviewActive() else com.example.ui.theme.SurfaceTone.BASE,
                            onClick = {
                                onSetDesignStyle(
                                    if (isGlassEnabled) DesignStyle.M3_EXPRESSIVE else DesignStyle.LIQUID_GLASS
                                )
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = AppStrings.tr(lang, "লিকুইড গ্লাস", "Liquid glass"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = cs.onSurface
                                    )
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "ফ্লোটিং নেভিগেশন, মিনি-প্লেয়ার, টপ বার, শীট ও কন্ট্রোলে রিফ্র্যাক্টিভ ফ্রস্টেড গ্লাস ব্যবহার করুন",
                                            "Use translucent, refractive glass for floating navigation, mini-player, top bars, sheets, and controls"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                                AdaptiveSwitch(
                                    checked = isGlassEnabled,
                                    onCheckedChange = { enabled ->
                                        onSetDesignStyle(
                                            if (enabled) DesignStyle.LIQUID_GLASS else DesignStyle.M3_EXPRESSIVE
                                        )
                                    },
                                    modifier = Modifier.testTag("studio_liquid_glass_toggle")
                                )
                            }
                        }

                        AdaptiveGroupedCard(
                            index = 1,
                            count = 2,
                            onClick = {
                                if (isGlassEnabled) {
                                    onSetSpecularEnabled(!glassConfig.specularEnabled)
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = AppStrings.tr(lang, "স্পেকুলার রিম ও ক্যাচলাইট", "Specular lighting & catchlights"),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                        color = cs.onSurface.copy(alpha = if (isGlassEnabled) 1f else 0.55f)
                                    )
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "গ্লাসের কিনারায় ডিরেকশনাল ফ্রেনেল লাইট রিফ্লেকশন এবং শিন যুক্ত করুন",
                                            "Add directional Fresnel rim highlights and top curvature sheen on glass capsules"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = cs.onSurfaceVariant.copy(alpha = if (isGlassEnabled) 1f else 0.55f)
                                    )
                                }
                                AdaptiveSwitch(
                                    checked = glassConfig.specularEnabled,
                                    onCheckedChange = onSetSpecularEnabled,
                                    enabled = isGlassEnabled,
                                    modifier = Modifier.testTag("studio_specular_toggle")
                                )
                            }
                        }
                    }
                }

                // 4. | Glass material Section (Frost slider)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionAccentHeader(
                            title = AppStrings.tr(lang, "গ্লাস ম্যাটেরিয়াল", "Glass material")
                        )
                        AdaptiveGroupedCard(
                            index = 0,
                            count = 1
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = AppStrings.tr(lang, "ফ্রস্ট (ব্লার তীব্রতা)", "Frost"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = cs.onSurface.copy(alpha = if (isGlassEnabled) 1f else 0.50f)
                                )
                                Text(
                                    text = "${AppStrings.number(frostPct, useBnDigits)}%",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = cs.onSurfaceVariant.copy(alpha = if (isGlassEnabled) 1f else 0.50f)
                                )
                                AdaptiveSlider(
                                    value = glassConfig.safeFrost,
                                    onValueChange = onSetFrost,
                                    valueRange = 0f..1f,
                                    steps = 19,
                                    enabled = isGlassEnabled,
                                    modifier = Modifier.testTag("studio_frost_slider")
                                )
                                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "GPU ব্লার Android 12+ প্রয়োজন; এই ডিভাইসে স্বচ্ছতা সমন্বয় হবে।",
                                            "GPU backdrop blur requires Android 12+; adjusts glass translucency on this device."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. | Optics Section (Refraction & Chromatic Dispersion slider)
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionAccentHeader(
                            title = AppStrings.tr(lang, "অপটিক্স ও রিফ্র্যাকশন", "Optics")
                        )
                        AdaptiveGroupedCard(
                            index = 0,
                            count = 1
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = AppStrings.tr(lang, "লেন্স রিফ্র্যাকশন ও প্রিজম ডিসপারশন", "Lens refraction & dispersion"),
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                                    color = cs.onSurface.copy(alpha = if (isGlassEnabled) 1f else 0.50f)
                                )
                                val opticsSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                                Text(
                                    text = "${AppStrings.number(opticsPct, useBnDigits)}%",
                                    style = MaterialTheme.typography.bodyMedium.tabular(),
                                    color = cs.onSurfaceVariant.copy(alpha = if (isGlassEnabled && opticsSupported) 1f else 0.50f)
                                )
                                AdaptiveSlider(
                                    value = glassConfig.safeOptics,
                                    onValueChange = onSetOptics,
                                    valueRange = 0f..1f,
                                    steps = 19,
                                    enabled = isGlassEnabled && opticsSupported,
                                    modifier = Modifier.testTag("studio_optics_slider")
                                )
                                if (!opticsSupported) {
                                    Text(
                                        text = AppStrings.tr(
                                            lang,
                                            "অপটিক্যাল রিফ্র্যাকশন ও প্রিজম ডিসপারশন Android 13+ (API 33+) ডিভাইসে কাজ করে।",
                                            "Optical refraction & dispersion requires Android 13+ (API 33+)."
                                        ),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = cs.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurfaceTonePreviewActive(): com.example.ui.theme.SurfaceTone {
    return com.example.ui.theme.SurfaceTone.ELEVATED
}

@Composable
private fun LiveLiquidGlassPreviewStage(
    isGlassEnabled: Boolean,
    glassConfig: LiquidGlassConfig,
    isDark: Boolean,
    previewPlaying: Boolean,
    previewRepeat: Boolean,
    previewToggle: Boolean,
    onTogglePlay: () -> Unit,
    onToggleRepeat: () -> Unit,
    onTogglePreviewSwitch: (Boolean) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val lang = LocalAppLanguage.current
    val localPreviewBackdrop = rememberLiquidGlassBackdropState(withPreBlurredLayer = false)
    val stageShape = RoundedCornerShape(28.dp)
    val cardShape = RoundedCornerShape(24.dp)

    var cardDragOffset by remember { mutableStateOf(Offset.Zero) }
    val animatedDragOffset by animateOffsetAsState(
        targetValue = cardDragOffset,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "studioPreviewCardDrag"
    )
    val posHolder = remember { object { var baseCardPosInRoot = Offset.Zero } }

    val tileA = if (isDark) cs.surfaceContainerHigh else cs.primaryContainer.copy(alpha = 0.70f)
    val tileB = if (isDark) cs.primaryContainer.copy(alpha = 0.55f) else cs.secondaryContainer.copy(alpha = 0.78f)
    val tileC = if (isDark) cs.tertiaryContainer.copy(alpha = 0.60f) else cs.surfaceContainerHighest

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(176.dp)
                .clip(stageShape)
                .testTag("studio_live_preview_stage"),
            contentAlignment = Alignment.Center
        ) {
            // Static opaque checkered palette-tinted tile canvas captured once (no redundant per-frame re-capture on scroll)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .captureStaticLiquidGlassBackdrop(
                        state = localPreviewBackdrop,
                        enabled = isGlassEnabled,
                        contentKey = Pair(isDark, cs.primary.value),
                        preBlurRadius = 1.dp
                    )
            ) {
                if (size.width < 1f || size.height < 1f) return@Canvas
                // Opaque base prevents root Wallpaper/Atmosphere from bleeding into preview tiles
                drawRect(color = cs.background)
                val cols = 9
                val tileSize = (size.width / cols).coerceAtLeast(1f)
                val rows = ((size.height / tileSize).toInt() + 2).coerceIn(1, 64)
                for (r in 0 until rows) {
                    for (c in 0 until cols) {
                        val color = when ((r + c) % 3) {
                            0 -> tileA
                            1 -> tileB
                            else -> tileC
                        }
                        drawRect(
                            color = color,
                            topLeft = Offset(c * tileSize, r * tileSize),
                            size = Size(tileSize + 1f, tileSize + 1f)
                        )
                    }
                }
                // Subtle accent orb behind glass so refraction bending is unmistakably visible
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cs.primary.copy(alpha = if (isDark) 0.45f else 0.30f), Color.Transparent),
                        center = Offset(size.width * 0.26f, size.height * 0.52f),
                        radius = size.width * 0.36f
                    ),
                    radius = size.width * 0.36f,
                    center = Offset(size.width * 0.26f, size.height * 0.52f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(cs.tertiary.copy(alpha = if (isDark) 0.38f else 0.26f), Color.Transparent),
                        center = Offset(size.width * 0.78f, size.height * 0.44f),
                        radius = size.width * 0.34f
                    ),
                    radius = size.width * 0.34f,
                    center = Offset(size.width * 0.78f, size.height * 0.44f)
                )
            }

            // Floating Preview Card (drag over checkerboard to see live optical refraction)
            CompositionLocalProvider(
                LocalLiquidGlassAmbientBackdrop provides null,
                LocalLiquidGlassContentBackdrop provides localPreviewBackdrop,
                LocalLiquidGlassConfig provides glassConfig
            ) {
                val baseBoxMod = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 22.dp)
                    .onPlaced { coords ->
                        if (coords.isAttached) {
                            posHolder.baseCardPosInRoot = coords.positionInRoot()
                        }
                    }
                    .offset {
                        IntOffset(
                            animatedDragOffset.x.roundToInt(),
                            animatedDragOffset.y.roundToInt()
                        )
                    }
                    .pointerInput(Unit) {
                        detectDragGestures(
                            onDragEnd = { cardDragOffset = Offset.Zero },
                            onDragCancel = { cardDragOffset = Offset.Zero },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                cardDragOffset = Offset(
                                    x = (cardDragOffset.x + dragAmount.x).coerceIn(-64f, 64f),
                                    y = (cardDragOffset.y + dragAmount.y).coerceIn(-48f, 48f)
                                )
                            }
                        )
                    }

                val cardModifier = if (isGlassEnabled) {
                    baseBoxMod
                        .softGlassFloatingShadow(
                            shape = cardShape,
                            isDark = isDark,
                            blurRadius = 16.dp,
                            yOffset = 5.dp,
                            alpha = if (isDark) 0.34f else 0.14f
                        )
                        .liquidGlassBackdrop(
                            shape = cardShape,
                            tintColor = if (isDark) cs.surfaceContainer.copy(alpha = 0.52f) else Color.White.copy(alpha = 0.52f),
                            isDark = isDark,
                            useLiveContentBackdrop = true,
                            blurRadius = 24.dp,
                            refractionStrength = 18.dp,
                            chromaticDispersion = 3.2.dp,
                            bezelWidth = 22.dp,
                            lensZoom = 1.04f,
                            overridePositionInRootProvider = {
                                posHolder.baseCardPosInRoot + animatedDragOffset
                            }
                        )
                } else {
                    baseBoxMod
                        .clip(cardShape)
                        .background(cs.surfaceContainerLow)
                }

                Column(
                    modifier = cardModifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Pro Muslim",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = cs.onSurface
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        // Interactive Play/Pause Glass Orb / M3E Icon
                        if (isGlassEnabled) {
                            val orbSpecularAlpha = if (glassConfig.specularEnabled) {
                                if (isDark) 0.46f else 0.94f
                            } else {
                                if (isDark) 0.12f else 0.28f
                            }
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isDark) {
                                            Color.White.copy(alpha = 0.08f + 0.10f * glassConfig.safeFrost)
                                        } else {
                                            Color.White.copy(alpha = 0.44f + 0.32f * glassConfig.safeFrost)
                                        }
                                    )
                                    .border(
                                        width = 0.9.dp,
                                        color = Color.White.copy(alpha = orbSpecularAlpha),
                                        shape = CircleShape
                                    )
                                    .clickable(onClick = onTogglePlay),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (previewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Preview Play",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        } else {
                            IconButton(
                                onClick = onTogglePlay,
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (previewPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = "Preview Play",
                                    tint = cs.onSurface,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = onToggleRepeat,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Repeat,
                                    contentDescription = "Preview Loop",
                                    tint = if (previewRepeat) cs.primary else cs.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            AdaptiveSwitch(
                                checked = previewToggle,
                                onCheckedChange = onTogglePreviewSwitch,
                                forceLiquidGlass = true
                            )
                        }
                    }
                }
            }
        }
        if (isGlassEnabled) {
            Text(
                text = AppStrings.tr(
                    lang,
                    "টিপস: রিফ্র্যাকশন পরীক্ষা করতে উপরের গ্লাস কার্ডটি চেপে এদিক-সেদিক সরান",
                    "Drag the glass card over the tiles to inspect live optical refraction"
                ),
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
