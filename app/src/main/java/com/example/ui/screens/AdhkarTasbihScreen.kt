package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TouchApp
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph
import com.example.data.audio.TasbihFeedbackEngine
import com.example.domain.localization.AppStrings
import com.example.domain.model.AsmaUlHusnaItem
import com.example.domain.model.DesignStyle
import com.example.domain.model.DhikrPreset
import com.example.domain.model.DuaCategory
import com.example.domain.model.DuaItem
import com.example.domain.model.TasbihHapticStyle
import com.example.domain.model.TasbihTapSound
import com.example.ui.components.EightPointedStarBadge
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveSearchField
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicFontSizeSp
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.MorphShape
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.AdhkarUiState

@Composable
fun AdhkarTasbihScreen(
    state: AdhkarUiState,
    onSelectSection: (Int) -> Unit,
    onTapTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSelectPreset: (DhikrPreset) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onSelectHapticStyle: (TasbihHapticStyle) -> Unit = {},
    onSelectTapSound: (TasbihTapSound) -> Unit = {},
    onSelectDuaCategory: (DuaCategory) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onDuaSearchChange: (String) -> Unit,
    onToggleFavoriteDua: (String) -> Unit,
    onIncrementDuaCounter: (DuaItem) -> Unit,
    onNamesSearchChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = AppStrings.tr(lang, "যিকির, দোয়া ও তাসবিহ", "Adhkar, Duas & Tasbih"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(modifier = Modifier.height(14.dp))

            val safeIndex = state.selectedSectionIndex.coerceIn(0, 2)
            AdaptiveSegmentedControl(
                items = listOf(
                    AppStrings.tr(lang, "তাসবিহ", "Tasbih"),
                    AppStrings.tr(lang, "দোয়া", "Duas"),
                    AppStrings.tr(lang, "৯৯ নাম", "99 Names")
                ),
                selectedIndex = safeIndex,
                onSelect = onSelectSection,
                testTagPrefix = "adhkar_tab"
            )

            Spacer(modifier = Modifier.height(14.dp))

            when (safeIndex) {
                0 -> DigitalTasbihSection(
                    state = state,
                    onTapTasbih = onTapTasbih,
                    onResetTasbih = onResetTasbih,
                    onSelectPreset = onSelectPreset,
                    onSelectTarget = onSelectTarget,
                    onSelectHapticStyle = onSelectHapticStyle,
                    onSelectTapSound = onSelectTapSound
                )

                1 -> HisnulMuslimDuasSection(
                    state = state,
                    onSelectCategory = onSelectDuaCategory,
                    onToggleFavoritesOnly = onToggleFavoritesOnly,
                    onSearchChange = onDuaSearchChange,
                    onToggleFavorite = onToggleFavoriteDua,
                    onIncrementDuaCounter = onIncrementDuaCounter
                )

                else -> AsmaUlHusnaSection(
                    state = state,
                    onSearchChange = onNamesSearchChange
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DigitalTasbihSection(
    state: AdhkarUiState,
    onTapTasbih: () -> Unit,
    onResetTasbih: () -> Unit,
    onSelectPreset: (DhikrPreset) -> Unit,
    onSelectTarget: (Int) -> Unit,
    onSelectHapticStyle: (TasbihHapticStyle) -> Unit,
    onSelectTapSound: (TasbihTapSound) -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val isLiquidGlass = style == DesignStyle.LIQUID_GLASS
    val feedbackEngine = remember(context) { TasbihFeedbackEngine(context) }
    DisposableEffect(feedbackEngine) {
        onDispose { feedbackEngine.release() }
    }
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val ringScale by animateFloatAsState(
        targetValue = if (isPressed) 0.94f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tasbihScale"
    )

    val rawProgress = if (state.tasbihTarget > 0) {
        (state.tasbihCurrentCount.toFloat() / state.tasbihTarget.toFloat()).coerceIn(0f, 1f)
    } else {
        (state.tasbihCurrentCount % 33) / 33f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "tasbihProgressArc"
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 128.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(state.allPresets, key = { it.id }) { preset ->
                    FilterChip(
                        selected = preset.id == state.activePreset.id,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.displayName(lang)) },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("dhikr_preset_${preset.id}")
                    )
                }
            }
        }

        item {
            AdaptiveDesignSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                tone = SurfaceTone.PRIMARY_CONTAINER
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = state.activePreset.arabic,
                        fontFamily = AmiriFontFamily,
                        fontSize = 34.sp,
                        lineHeight = 52.sp,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = state.activePreset.displayName(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = state.activePreset.displayMeaning(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        item {
            val primaryColor = MaterialTheme.colorScheme.primary
            val trackColor = if (isLiquidGlass) {
                if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerHighest
            }
            val orbFill = if (isLiquidGlass) {
                if (isDark) {
                    MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.68f)
                } else {
                    Color.White.copy(alpha = 0.72f)
                }
            } else {
                MaterialTheme.colorScheme.primaryContainer
            }
            val glassSpecularEnabled = LocalLiquidGlassConfig.current.specularEnabled

            Box(
                modifier = Modifier
                    .size(252.dp)
                    .scale(ringScale)
                    .clip(CircleShape)
                    .clickable(
                        interactionSource = interactionSource,
                        indication = ripple(bounded = true),
                        role = Role.Button,
                        onClick = {
                            val willCompleteCycle = state.tasbihTarget > 0 &&
                                state.tasbihCurrentCount + 1 == state.tasbihTarget
                            feedbackEngine.playTapFeedback(
                                hapticStyle = state.tasbihHapticStyle,
                                tapSound = state.tasbihTapSound,
                                isCycleComplete = willCompleteCycle
                            )
                            onTapTasbih()
                        }
                    )
                    .testTag("tasbih_tap_circle"),
                contentAlignment = Alignment.Center
            ) {
                if (!isLiquidGlass) {
                    val tasbihMorph = remember {
                        Morph(MaterialShapes.Cookie12Sided, MaterialShapes.SoftBurst)
                    }
                    val morphProgress by animateFloatAsState(
                        targetValue = if (isPressed) 1f else 0f,
                        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
                        label = "tasbihMorphProgress"
                    )
                    val morphShape = MorphShape(tasbihMorph, morphProgress)
                    val strokePx = with(density) { 10.dp.toPx() }

                    CircularWavyProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = primaryColor,
                        trackColor = trackColor,
                        stroke = Stroke(width = strokePx, cap = StrokeCap.Round),
                        trackStroke = Stroke(width = strokePx, cap = StrokeCap.Round),
                        wavelength = 28.dp,
                        waveSpeed = 12.dp
                    )

                    Box(
                        modifier = Modifier
                            .size(204.dp)
                            .clip(morphShape)
                            .background(orbFill)
                            .border(
                                width = 1.25.dp,
                                color = SanctuaryLuminousGold.copy(alpha = 0.45f),
                                shape = morphShape
                            )
                    )
                } else {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 14.dp.toPx()
                        val radius = (size.minDimension - strokePx) / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        drawCircle(color = orbFill, radius = radius, center = center)

                        // Refractive liquid crystal orb sheen + Fresnel highlight
                        if (glassSpecularEnabled) {
                            drawCircle(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = if (isDark) 0.18f else 0.62f),
                                        Color.Transparent,
                                        primaryColor.copy(alpha = 0.10f)
                                    ),
                                    start = Offset(center.x - radius, center.y - radius),
                                    end = Offset(center.x + radius, center.y + radius)
                                ),
                                radius = radius,
                                center = center
                            )
                            drawArc(
                                color = Color.White.copy(alpha = if (isDark) 0.18f else 0.55f),
                                startAngle = 205f,
                                sweepAngle = 70f,
                                useCenter = false,
                                topLeft = Offset(center.x - radius * 0.80f, center.y - radius * 0.80f),
                                size = Size(radius * 1.60f, radius * 1.60f),
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            )
                        }

                        drawCircle(
                            color = trackColor,
                            radius = radius,
                            center = center,
                            style = Stroke(width = strokePx)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(primaryColor, SanctuaryLuminousGold, primaryColor)
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            topLeft = Offset(center.x - radius, center.y - radius),
                            size = Size(radius * 2f, radius * 2f),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        drawCircle(
                            color = SanctuaryLuminousGold.copy(alpha = 0.45f),
                            radius = radius - strokePx * 0.9f,
                            center = center,
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = AppStrings.number(state.tasbihCurrentCount, useBnDigits),
                        style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.ExtraBold).tabular(),
                        color = if (isLiquidGlass) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.testTag("tasbih_count_value")
                    )
                    val targetStr = if (state.tasbihTarget == 0) {
                        "∞"
                    } else {
                        AppStrings.number(state.tasbihTarget, useBnDigits)
                    }
                    Text(
                        text = "${AppStrings.tr(lang, "লক্ষ্য", "Target")}: $targetStr",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = if (isLiquidGlass) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Icon(
                        imageVector = Icons.Outlined.TouchApp,
                        contentDescription = null,
                        tint = if (isLiquidGlass) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.72f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = AppStrings.tr(lang, "গণনা করতে বৃত্তের ভেতর ট্যাপ করুন", "Tap inside the ring to count"),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            val targets = listOf(
                33 to AppStrings.digits("33", useBnDigits),
                99 to AppStrings.digits("99", useBnDigits),
                100 to AppStrings.digits("100", useBnDigits),
                0 to "∞"
            )
            if (!isLiquidGlass) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    targets.forEachIndexed { idx, (targetVal, label) ->
                        val shapes = when (idx) {
                            0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                            targets.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                            else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                        }
                        ToggleButton(
                            checked = state.tasbihTarget == targetVal,
                            onCheckedChange = { if (it) onSelectTarget(targetVal) },
                            shapes = shapes,
                            colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                            modifier = Modifier.testTag("tasbih_target_chip_$targetVal")
                        ) {
                            Text(label, style = MaterialTheme.typography.labelLarge.tabular())
                        }
                    }
                }
            } else {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    targets.forEach { (targetVal, label) ->
                        FilterChip(
                            selected = state.tasbihTarget == targetVal,
                            onClick = { onSelectTarget(targetVal) },
                            label = { Text(label, style = MaterialTheme.typography.labelLarge.tabular()) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("tasbih_target_chip_$targetVal")
                        )
                    }
                }
            }
        }

        item {
            AdaptiveDesignSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Vibration,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = AppStrings.tr(lang, "হ্যাপটিক ফিডব্যাক", "Haptic Feedback"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!isLiquidGlass) {
                            val hapticsList = TasbihHapticStyle.entries
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                hapticsList.forEachIndexed { idx, option ->
                                    val shapes = when (idx) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        hapticsList.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = state.tasbihHapticStyle == option,
                                        onCheckedChange = {
                                            if (it) {
                                                feedbackEngine.previewHaptic(option)
                                                onSelectHapticStyle(option)
                                            }
                                        },
                                        shapes = shapes,
                                        colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                                        modifier = Modifier.testTag("tasbih_haptic_${option.code}")
                                    ) {
                                        Text(
                                            text = option.label(lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(TasbihHapticStyle.entries, key = { it.code }) { option ->
                                    FilterChip(
                                        selected = state.tasbihHapticStyle == option,
                                        onClick = {
                                            feedbackEngine.previewHaptic(option)
                                            onSelectHapticStyle(option)
                                        },
                                        label = {
                                            Text(
                                                text = option.label(lang),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("tasbih_haptic_${option.code}")
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (state.tasbihTapSound == TasbihTapSound.OFF) {
                                    Icons.AutoMirrored.Outlined.VolumeOff
                                } else {
                                    Icons.AutoMirrored.Outlined.VolumeUp
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = AppStrings.tr(lang, "ট্যাপ সাউন্ড", "Tap Sound"),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!isLiquidGlass) {
                            val soundsList = TasbihTapSound.entries
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                soundsList.forEachIndexed { idx, option ->
                                    val shapes = when (idx) {
                                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                        soundsList.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                    }
                                    ToggleButton(
                                        checked = state.tasbihTapSound == option,
                                        onCheckedChange = {
                                            if (it) {
                                                feedbackEngine.previewSound(option)
                                                onSelectTapSound(option)
                                            }
                                        },
                                        shapes = shapes,
                                        colors = ToggleButtonDefaults.tonalToggleButtonColors(),
                                        modifier = Modifier.testTag("tasbih_sound_${option.code}")
                                    ) {
                                        Text(
                                            text = option.label(lang),
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(TasbihTapSound.entries, key = { it.code }) { option ->
                                    FilterChip(
                                        selected = state.tasbihTapSound == option,
                                        onClick = {
                                            feedbackEngine.previewSound(option)
                                            onSelectTapSound(option)
                                        },
                                        label = {
                                            Text(
                                                text = option.label(lang),
                                                style = MaterialTheme.typography.labelMedium
                                            )
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.testTag("tasbih_sound_${option.code}")
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AdaptiveDesignSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                tone = SurfaceTone.BASE
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "${AppStrings.tr(lang, "চলমান সেশন", "Session")}: ${
                                AppStrings.number(state.tasbihSessionTotal, useBnDigits)
                            }",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold).tabular()
                        )
                        Text(
                            text = "${AppStrings.tr(lang, "সর্বমোট যিকির", "Lifetime")}: ${
                                AppStrings.number(state.tasbihLifetimeTotal, useBnDigits)
                            }",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = onResetTasbih,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("tasbih_reset_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(text = AppStrings.tr(lang, "রিসেট", "Reset"))
                    }
                }
            }
        }
    }
}

@Composable
private fun HisnulMuslimDuasSection(
    state: AdhkarUiState,
    onSelectCategory: (DuaCategory) -> Unit,
    onToggleFavoritesOnly: () -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onIncrementDuaCounter: (DuaItem) -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    var showPronunciation by rememberSaveable { mutableStateOf(true) }

    Column(modifier = Modifier.fillMaxSize()) {
        AdaptiveSearchField(
            value = state.duaSearchQuery,
            onValueChange = onSearchChange,
            placeholder = AppStrings.tr(
                lang,
                "দোয়া ও যিকির খুঁজুন (বাংলা বা ইংরেজি)...",
                "Search authentic duas & adhkar..."
            ),
            testTagName = "dua_search_input"
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                FilterChip(
                    selected = state.showFavoritesOnly,
                    onClick = onToggleFavoritesOnly,
                    shape = RoundedCornerShape(50),
                    label = { Text(AppStrings.tr(lang, "পছন্দকৃত", "Saved")) },
                    leadingIcon = {
                        Icon(
                            imageVector = if (state.showFavoritesOnly) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                )
            }
            item {
                FilterChip(
                    selected = showPronunciation,
                    onClick = { showPronunciation = !showPronunciation },
                    shape = RoundedCornerShape(50),
                    label = { Text(AppStrings.tr(lang, "উচ্চারণ", "Pronunciation")) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.RecordVoiceOver,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("dua_pronunciation_toggle_chip")
                )
            }
            items(DuaCategory.entries) { cat ->
                FilterChip(
                    selected = state.selectedDuaCategory == cat,
                    onClick = { onSelectCategory(cat) },
                    shape = RoundedCornerShape(50),
                    label = { Text(cat.label(lang)) }
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("hisnul_muslim_list"),
            contentPadding = PaddingValues(bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.filteredDuas, key = { it.id }) { dua ->
                val count = state.duaTapCounts[dua.id] ?: 0
                val isFav = dua.id in state.favoriteDuaIds
                DuaReaderCard(
                    dua = dua,
                    currentCount = count,
                    isFavorite = isFav,
                    showPronunciation = showPronunciation,
                    onToggleFavorite = { onToggleFavorite(dua.id) },
                    onTapCount = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onIncrementDuaCounter(dua)
                    },
                    onShare = {
                        val shareBody = "${dua.title(lang)}\n\n${dua.arabic}\n\n${dua.pronunciation(lang)}\n\n${dua.translation(lang)}\n(${dua.reference(lang)})"
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareBody)
                        }
                        context.startActivity(Intent.createChooser(intent, null))
                    }
                )
            }
        }
    }
}

@Composable
private fun DuaReaderCard(
    dua: DuaItem,
    currentCount: Int,
    isFavorite: Boolean,
    showPronunciation: Boolean = true,
    onToggleFavorite: () -> Unit,
    onTapCount: () -> Unit,
    onShare: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val isDone = currentCount >= dua.targetCount

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("dua_card_${dua.id}"),
        shape = RoundedCornerShape(24.dp),
        tone = if (isDone) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.BASE,
        accentBorderColor = if (isDone) MaterialTheme.colorScheme.primary else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    val stepText = dua.stepBadge(lang)
                    if (stepText.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = stepText,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = dua.category.label(lang),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row {
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = dua.title(lang),
                            tint = if (isFavorite) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = onShare,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = AppStrings.tr(lang, "শেয়ার করুন", "Share"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = dua.title(lang),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface
            )

            val arabicFontSp = LocalArabicFontSizeSp.current.coerceIn(20f, 38f)
            Text(
                text = dua.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = arabicFontSp.sp,
                lineHeight = (arabicFontSp * 1.65f).sp,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            if (showPronunciation) {
                Text(
                    text = dua.pronunciation(lang),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Text(
                text = dua.translation(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.digits(dua.reference(lang), useBnDigits),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )

                FilledTonalButton(
                    onClick = onTapCount,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("dua_count_button_${dua.id}")
                ) {
                    Text(
                        text = if (isDone) {
                            "${AppStrings.tr(lang, "সম্পন্ন", "Completed")} ✓"
                        } else {
                            "${AppStrings.tr(lang, "পাঠ", "Recite")} ${
                                AppStrings.number(currentCount, useBnDigits)
                            }/${AppStrings.number(dua.targetCount, useBnDigits)}"
                        },
                        style = MaterialTheme.typography.labelLarge.tabular()
                    )
                }
            }
        }
    }
}

@Composable
private fun AsmaUlHusnaSection(
    state: AdhkarUiState,
    onSearchChange: (String) -> Unit
) {
    val lang = LocalAppLanguage.current

    Column(modifier = Modifier.fillMaxSize()) {
        AdaptiveSearchField(
            value = state.namesSearchQuery,
            onValueChange = onSearchChange,
            placeholder = AppStrings.tr(
                lang,
                "আল্লাহর ৯৯টি গুণবাচক নাম খুঁজুন...",
                "Search 99 Names of Allah..."
            ),
            testTagName = "asma_search_input"
        )

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("asma_ul_husna_list"),
            contentPadding = PaddingValues(bottom = 128.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.filteredNames, key = { it.number }) { item ->
                AsmaNameCard(item = item)
            }
        }
    }
}

@Composable
private fun AsmaNameCard(item: AsmaUlHusnaItem) {
    val lang = LocalAppLanguage.current

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("asma_card_${item.number}"),
        shape = RoundedCornerShape(22.dp),
        tone = SurfaceTone.BASE
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                EightPointedStarBadge(number = item.number)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "${item.displayName(lang)} • ${item.displayMeaning(lang)}",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = item.displayReflection(lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = item.arabic,
                fontFamily = AmiriFontFamily,
                fontSize = 28.sp,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 10.dp)
            )
        }
    }
}
