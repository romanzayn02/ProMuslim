package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Sensors
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.DesignStyle
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveSlider
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SanctuaryDeepEmerald
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.QiblaUiState
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaCompassScreen(
    state: QiblaUiState,
    onManualHeadingChange: (Float) -> Unit,
    onBack: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val haptics = LocalHapticFeedback.current

    if (onBack != null) {
        BackHandler(onBack = onBack)
    }

    LaunchedEffect(state.isAlignedWithQibla) {
        if (state.isAlignedWithQibla) {
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    val safeHeading = state.currentHeadingDegrees.takeIf { it.isFinite() } ?: 0f
    val dialTargetHolder = remember { floatArrayOf(-safeHeading) }
    val rawDialTarget = -safeHeading
    val dialDelta = ((rawDialTarget - dialTargetHolder[0] + 540f) % 360f + 360f) % 360f - 180f
    if (dialDelta.isFinite()) {
        dialTargetHolder[0] += dialDelta
    }

    val animatedDialRotation by animateFloatAsState(
        targetValue = dialTargetHolder[0],
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "compassDialRotation"
    )

    val safePointer = state.relativeQiblaPointerDegrees.takeIf { it.isFinite() } ?: 0f
    val pointerTargetHolder = remember { floatArrayOf(safePointer) }
    val rawPointerTarget = safePointer
    val pointerDelta = ((rawPointerTarget - pointerTargetHolder[0] + 540f) % 360f + 360f) % 360f - 180f
    if (pointerDelta.isFinite()) {
        pointerTargetHolder[0] += pointerDelta
    }

    val animatedPointerRotation by animateFloatAsState(
        targetValue = pointerTargetHolder[0],
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "qiblaPointerRotation"
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 700.dp)
                .testTag("qibla_compass_screen"),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (onBack != null) 40.dp else 128.dp
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (onBack != null) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AdaptiveDesignSurface(
                            onClick = onBack,
                            shape = CircleShape,
                            tone = SurfaceTone.ELEVATED,
                            modifier = Modifier
                                .size(48.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("qibla_back_button")
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = AppStrings.tr(lang, "পেছনে যান", "Go back"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                        Text(
                            text = AppStrings.tr(lang, "কিবলা কম্পাস", "Qibla Compass"),
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }
            }

            item {
                QiblaHeroBannerCard(state = state)
            }

            item {
                AlignmentStatusBadge(state = state)
            }

            item {
                ArchitecturalCompassCanvas(
                    dialRotationDeg = animatedDialRotation,
                    qiblaPointerRotationDeg = animatedPointerRotation,
                    isAligned = state.isAlignedWithQibla,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .widthIn(max = 330.dp)
                        .aspectRatio(1f)
                        .testTag("qibla_compass_canvas")
                )
            }

            item {
                TelemetryStatsRow(state = state)
            }

            item {
                SensorCalibrationCard(
                    hasHardwareCompass = state.hasHardwareCompass,
                    manualHeading = state.manualHeadingDegrees,
                    onManualHeadingChange = onManualHeadingChange
                )
            }
        }
    }
}

@Composable
private fun QiblaHeroBannerCard(state: QiblaUiState) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val isLiquidGlass = LocalDesignStyle.current == DesignStyle.LIQUID_GLASS
    val rawDist = NumberFormat.getIntegerInstance(Locale.US).format(state.distanceToKaabaKm)
    val distanceFormatted = AppStrings.digits(rawDist, useBnDigits)
    val bannerShape = RoundedCornerShape(28.dp)

    val isDark = com.example.ui.theme.LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val glassSpecularEnabled = LocalLiquidGlassConfig.current.specularEnabled
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (!isDark && !isLiquidGlass) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = bannerShape,
                        ambientColor = cs.primary.copy(alpha = 0.22f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(bannerShape)
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_qibla_sanctuary),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.horizontalGradient(
                        colors = if (isLiquidGlass) {
                            listOf(
                                androidx.compose.ui.graphics.lerp(cs.primary, Color(0xFF061A1B), 0.48f).copy(alpha = 0.84f),
                                androidx.compose.ui.graphics.lerp(cs.secondary, Color(0xFF081820), 0.54f).copy(alpha = 0.68f),
                                androidx.compose.ui.graphics.lerp(cs.primary, Color(0xFF030D10), 0.78f).copy(alpha = 0.82f)
                            )
                        } else {
                            listOf(
                                cs.primary.copy(alpha = 0.94f),
                                androidx.compose.ui.graphics.lerp(cs.primary, cs.secondary, 0.45f).copy(alpha = 0.78f),
                                androidx.compose.ui.graphics.lerp(cs.primary, Color(0xFF041012), 0.75f).copy(alpha = 0.90f)
                            )
                        }
                    )
                )
        )
        if (isLiquidGlass) {
            val specScale = if (glassSpecularEnabled) 1f else 0.25f
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 1.2.dp,
                        brush = Brush.linearGradient(
                            listOf(
                                Color.White.copy(alpha = 0.50f * specScale),
                                Color.White.copy(alpha = 0.12f * specScale),
                                cs.tertiary.copy(alpha = 0.30f * specScale)
                            )
                        ),
                        shape = bannerShape
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = AppStrings.tr(lang, "কিবলা কম্পাস", "Qibla Compass"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = Color.White
            )
            Text(
                text = AppStrings.tr(
                    lang,
                    "পবিত্র কাবা শরীফ • মক্কা আল-মুকাররমাহ অভিমুখে",
                    "Sacred Kaaba • Masjid al-Haram, Makkah"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = SanctuaryLuminousGold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = SanctuaryLuminousGold,
                    modifier = Modifier.size(16.dp)
                )
                val unitWord = AppStrings.tr(lang, "কি.মি.", "km")
                Text(
                    text = "${state.location.displayLabel(lang)} • $distanceFormatted $unitWord",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun AlignmentStatusBadge(state: QiblaUiState) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val isLiquidGlass = LocalDesignStyle.current == DesignStyle.LIQUID_GLASS

    val badgeBg by animateColorAsState(
        targetValue = if (state.isAlignedWithQibla) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        label = "alignmentBadgeColor"
    )
    val contentColor = if (state.isAlignedWithQibla) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }

    if (isLiquidGlass && !state.isAlignedWithQibla) {
        AdaptiveDesignSurface(
            shape = RoundedCornerShape(50),
            tone = SurfaceTone.SECONDARY_CONTAINER,
            modifier = Modifier.testTag("qibla_alignment_status")
        ) {
            AlignmentBadgeInner(state = state, contentColor = contentColor, lang = lang, useBnDigits = useBnDigits)
        }
    } else {
        Surface(
            shape = RoundedCornerShape(50),
            color = badgeBg,
            modifier = Modifier.testTag("qibla_alignment_status")
        ) {
            AlignmentBadgeInner(state = state, contentColor = contentColor, lang = lang, useBnDigits = useBnDigits)
        }
    }
}

@Composable
private fun AlignmentBadgeInner(
    state: QiblaUiState,
    contentColor: Color,
    lang: AppLanguage,
    useBnDigits: Boolean
) {
    Row(
        modifier = Modifier.padding(horizontal = 20.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (state.isAlignedWithQibla) Icons.Filled.CheckCircle else Icons.Outlined.Explore,
            contentDescription = null,
            tint = contentColor,
            modifier = Modifier.size(20.dp)
        )
        val degStr = AppStrings.number(abs(state.shortestTurnDegrees), useBnDigits)
        val directionWord = if (state.shortestTurnDegrees >= 0) {
            AppStrings.tr(lang, "ডানে", "right")
        } else {
            AppStrings.tr(lang, "বামে", "left")
        }
        Text(
            text = if (state.isAlignedWithQibla) {
                AppStrings.tr(lang, "সঠিকভাবে কিবলামুখী হয়েছেন", "Aligned with Qibla")
            } else {
                AppStrings.tr(lang, "$degStr° $directionWord ঘুরুন", "Turn $degStr° $directionWord")
            },
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold).tabular(),
            color = contentColor
        )
    }
}

@Composable
private fun ArchitecturalCompassCanvas(
    dialRotationDeg: Float,
    qiblaPointerRotationDeg: Float,
    isAligned: Boolean,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val isLiquidGlass = style == DesignStyle.LIQUID_GLASS
    val glassSpecularEnabled = LocalLiquidGlassConfig.current.specularEnabled
    val primaryColor = MaterialTheme.colorScheme.primary
    val surfaceColor = if (isLiquidGlass) {
        if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.68f)
        } else {
            Color.White.copy(alpha = 0.72f)
        }
    } else {
        MaterialTheme.colorScheme.surfaceContainerLow
    }
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val outlineColor = MaterialTheme.colorScheme.outlineVariant
    val goldColor = SanctuaryLuminousGold
    val textMeasurer = rememberTextMeasurer()

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val outerRadius = size.minDimension / 2f * 0.94f
            val innerRingRadius = outerRadius * 0.78f

            if (isAligned) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(primaryColor.copy(alpha = 0.30f), Color.Transparent),
                        center = center,
                        radius = outerRadius * 1.08f
                    ),
                    radius = outerRadius * 1.08f,
                    center = center
                )
            }

            // Dial Plate
            drawCircle(
                color = surfaceColor,
                radius = outerRadius,
                center = center
            )

            // Liquid Glass sapphire-crystal sheen & Fresnel rim
            if (isLiquidGlass && glassSpecularEnabled) {
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = if (isDark) 0.16f else 0.58f),
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.08f)
                        ),
                        start = Offset(center.x - outerRadius, center.y - outerRadius),
                        end = Offset(center.x + outerRadius, center.y + outerRadius)
                    ),
                    radius = outerRadius,
                    center = center
                )
                drawCircle(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            if (isAligned) primaryColor else Color.White.copy(alpha = if (isDark) 0.52f else 0.96f),
                            Color.White.copy(alpha = 0.12f),
                            if (isAligned) primaryColor.copy(alpha = 0.5f) else goldColor.copy(alpha = 0.45f)
                        ),
                        start = Offset(center.x - outerRadius, center.y - outerRadius),
                        end = Offset(center.x + outerRadius, center.y + outerRadius)
                    ),
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = 2.6.dp.toPx())
                )
                // Sapphire glass upper-left specular reflection arc
                drawArc(
                    color = Color.White.copy(alpha = if (isDark) 0.14f else 0.42f),
                    startAngle = 205f,
                    sweepAngle = 72f,
                    useCenter = false,
                    topLeft = Offset(center.x - outerRadius * 0.90f, center.y - outerRadius * 0.90f),
                    size = Size(outerRadius * 1.80f, outerRadius * 1.80f),
                    style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
                )
            } else {
                // M3 Expressive sculpted tonal bezel
                drawCircle(
                    color = if (isAligned) primaryColor else goldColor.copy(alpha = 0.72f),
                    radius = outerRadius,
                    center = center,
                    style = Stroke(width = 3.2.dp.toPx())
                )
            }

            drawCircle(
                color = outlineColor.copy(alpha = if (isLiquidGlass) 0.45f else 0.7f),
                radius = innerRingRadius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )

            // Fixed top heading index mark
            drawLine(
                color = primaryColor,
                start = Offset(center.x, center.y - outerRadius - 6.dp.toPx()),
                end = Offset(center.x, center.y - outerRadius + 10.dp.toPx()),
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            rotate(degrees = dialRotationDeg, pivot = center) {
                for (deg in 0 until 360 step 5) {
                    val rad = Math.toRadians((deg - 90).toDouble())
                    val isCardinal = deg % 90 == 0
                    val isMajor = deg % 30 == 0
                    val tickStart = when {
                        isCardinal -> outerRadius * 0.83f
                        isMajor -> outerRadius * 0.86f
                        else -> outerRadius * 0.90f
                    }
                    val tickEnd = outerRadius * 0.95f

                    drawLine(
                        color = when {
                            deg == 0 -> primaryColor
                            isMajor -> onSurfaceColor.copy(alpha = 0.75f)
                            else -> outlineColor.copy(alpha = 0.65f)
                        },
                        start = Offset(
                            x = center.x + (tickStart * cos(rad)).toFloat(),
                            y = center.y + (tickStart * sin(rad)).toFloat()
                        ),
                        end = Offset(
                            x = center.x + (tickEnd * cos(rad)).toFloat(),
                            y = center.y + (tickEnd * sin(rad)).toFloat()
                        ),
                        strokeWidth = if (isCardinal) 2.6.dp.toPx() else 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                val cardinals = if (lang == AppLanguage.BANGLA) {
                    listOf(0 to "উ", 90 to "পূ", 180 to "দ", 270 to "প")
                } else {
                    listOf(0 to "N", 90 to "E", 180 to "S", 270 to "W")
                }
                cardinals.forEach { (angle, letter) ->
                    val rad = Math.toRadians((angle - 90).toDouble())
                    val textRadius = innerRingRadius * 0.84f
                    val tx = center.x + (textRadius * cos(rad)).toFloat()
                    val ty = center.y + (textRadius * sin(rad)).toFloat()
                    val measured = textMeasurer.measure(
                        text = letter,
                        style = TextStyle(
                            color = if (angle == 0) primaryColor else onSurfaceColor,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    drawText(
                        textLayoutResult = measured,
                        topLeft = Offset(
                            tx - measured.size.width / 2f,
                            ty - measured.size.height / 2f
                        )
                    )
                }
            }

            rotate(degrees = qiblaPointerRotationDeg, pivot = center) {
                val tipY = center.y - innerRingRadius * 0.86f
                val tailY = center.y + innerRingRadius * 0.42f
                val halfWidth = 10.dp.toPx()

                val needlePath = Path().apply {
                    moveTo(center.x, tipY)
                    lineTo(center.x + halfWidth, center.y)
                    lineTo(center.x, tailY)
                    lineTo(center.x - halfWidth, center.y)
                    close()
                }
                drawPath(
                    path = needlePath,
                    color = if (isAligned) primaryColor else goldColor
                )

                val cubeSize = 18.dp.toPx()
                val cubeTopLeft = Offset(center.x - cubeSize / 2f, tipY - cubeSize * 0.6f)
                drawRect(
                    color = Color(0xFF141817),
                    topLeft = cubeTopLeft,
                    size = Size(cubeSize, cubeSize)
                )
                drawLine(
                    color = goldColor,
                    start = Offset(cubeTopLeft.x, cubeTopLeft.y + cubeSize * 0.32f),
                    end = Offset(cubeTopLeft.x + cubeSize, cubeTopLeft.y + cubeSize * 0.32f),
                    strokeWidth = 2.5.dp.toPx()
                )
            }

            drawCircle(color = primaryColor, radius = 12.dp.toPx(), center = center)
            drawCircle(color = goldColor, radius = 5.dp.toPx(), center = center)
        }
    }
}

@Composable
private fun TelemetryStatsRow(state: QiblaUiState) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    val qiblaDegRounded = if (state.qiblaBearingDegrees.isFinite()) state.qiblaBearingDegrees.roundToInt() else 0
    val headingDegRounded = if (state.currentHeadingDegrees.isFinite()) state.currentHeadingDegrees.roundToInt() else 0

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TelemetryMiniCard(
            label = AppStrings.tr(lang, "কিবলার দিক (Qibla)", "Qibla Bearing"),
            value = "${AppStrings.number(qiblaDegRounded, useBnDigits)}°",
            modifier = Modifier.weight(1f)
        )
        TelemetryMiniCard(
            label = AppStrings.tr(lang, "ফোনের দিক (Heading)", "Device Heading"),
            value = "${AppStrings.number(headingDegRounded, useBnDigits)}°",
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun TelemetryMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    AdaptiveDesignSurface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        tone = SurfaceTone.BASE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold).tabular(),
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun SensorCalibrationCard(
    hasHardwareCompass: Boolean,
    manualHeading: Float,
    onManualHeadingChange: (Float) -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    AdaptiveDesignSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        tone = SurfaceTone.SUBTLE
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Sensors,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (hasHardwareCompass) {
                        AppStrings.tr(
                            lang,
                            "লাইভ ম্যাগনেটোমিটার সক্রিয় • প্রয়োজনে ৮ (Figure-8) আকারে ফোন ঘুরিয়ে ক্যালিব্রেট করুন",
                            "Live Magnetometer Active • Calibrate in figure-8 if needed"
                        )
                    } else {
                        AppStrings.tr(
                            lang,
                            "কম্পাস সেন্সর পাওয়া যায়নি • নিচের স্লাইডার দিয়ে উত্তর দিক মিলিয়ে নিন",
                            "Compass sensor unavailable • Adjust North reference below"
                        )
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (!hasHardwareCompass) {
                Text(
                    text = "${AppStrings.tr(lang, "ম্যানুয়াল উত্তর দিক", "Manual North Heading")}: ${
                        AppStrings.number(manualHeading.roundToInt(), useBnDigits)
                    }°",
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurface
                )
                AdaptiveSlider(
                    value = manualHeading,
                    onValueChange = onManualHeadingChange,
                    valueRange = 0f..359f,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_heading_slider")
                )
            }
        }
    }
}
