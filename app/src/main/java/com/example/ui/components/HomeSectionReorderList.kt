package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.localization.AppStrings
import com.example.domain.model.HomeFeedSection
import com.example.ui.theme.AdaptiveSwitch
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.viewmodel.HomeCustomizerUiCallbacks

/**
 * Interactive press-and-hold (or drag-handle) vertical reorder list for Home feed sections,
 * including Qibla Compass right under 5 Daily Prayers by default.
 *
 * Designed to sit cleanly inside a LazyColumn without nested scrollable containers.
 */
@Composable
fun ReorderableHomeFeedSectionsList(
    settings: UserSettingsSnapshot,
    callbacks: HomeCustomizerUiCallbacks,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "home_section"
) {
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current
    val itemGapPx = with(density) { 8.dp.toPx() }
    val homeUi = settings.homeUi

    var localOrder by remember { mutableStateOf(homeUi.sectionOrder) }
    var draggingSection by remember { mutableStateOf<HomeFeedSection?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableStateMapOf<HomeFeedSection, Int>() }

    // Keep localOrder synced with persisted state whenever the user isn't actively dragging
    LaunchedEffect(homeUi.sectionOrder) {
        if (draggingSection == null) {
            localOrder = homeUi.sectionOrder
        }
    }

    val currentCallbacks by rememberUpdatedState(callbacks)

    fun startDrag(section: HomeFeedSection) {
        draggingSection = section
        dragOffsetY = 0f
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    fun stepDrag(deltaY: Float) {
        val active = draggingSection ?: return
        dragOffsetY += deltaY

        val currentIdx = localOrder.indexOf(active)
        if (currentIdx == -1) return

        // Move down while offset exceeds half of the next item's height + gap
        if (dragOffsetY > 0f && currentIdx < localOrder.lastIndex) {
            val nextItem = localOrder[currentIdx + 1]
            val nextStepPx = (itemHeights[nextItem] ?: 160).coerceAtLeast(80) + itemGapPx
            if (dragOffsetY > nextStepPx * 0.52f) {
                val updated = localOrder.toMutableList()
                updated[currentIdx] = nextItem
                updated[currentIdx + 1] = active
                localOrder = updated
                dragOffsetY -= nextStepPx
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        } else if (dragOffsetY < 0f && currentIdx > 0) {
            val prevItem = localOrder[currentIdx - 1]
            val prevStepPx = (itemHeights[prevItem] ?: 160).coerceAtLeast(80) + itemGapPx
            if (dragOffsetY < -prevStepPx * 0.52f) {
                val updated = localOrder.toMutableList()
                updated[currentIdx] = prevItem
                updated[currentIdx - 1] = active
                localOrder = updated
                dragOffsetY += prevStepPx
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }

    fun finishDrag() {
        val committedOrder = localOrder
        draggingSection = null
        dragOffsetY = 0f
        currentCallbacks.onReorderSections(committedOrder)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = AppStrings.tr(
                lang,
                "যেকোনো কার্ড চেপে ধরে (অথবা ☰ আইকন টেনে) উপরে-নিচে সাজান",
                "Press & hold any row (or drag the ☰ handle) to reorder up or down"
            ),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 2.dp)
        )

        localOrder.forEachIndexed { idx, section ->
            key(section.id) {
                val isDragging = draggingSection == section
                val isVisible = isHomeSectionVisible(section, settings)

                val elevation by animateDpAsState(
                    targetValue = if (isDragging) 10.dp else 0.dp,
                    label = "drag_elevation"
                )
                val scale by animateFloatAsState(
                    targetValue = if (isDragging) 1.025f else 1f,
                    label = "drag_scale"
                )
                val containerColor by animateColorAsState(
                    targetValue = if (isDragging) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
                    },
                    label = "drag_bg"
                )
                val borderColor by animateColorAsState(
                    targetValue = if (isDragging) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    },
                    label = "drag_border"
                )

                val moveUpLabel = AppStrings.tr(lang, "উপরে নিন", "Move Up")
                val moveDownLabel = AppStrings.tr(lang, "নিচে নিন", "Move Down")

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = containerColor,
                    tonalElevation = if (isDragging) 6.dp else 1.dp,
                    shadowElevation = elevation,
                    border = BorderStroke(if (isDragging) 1.4.dp else 0.7.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragging) 20f else 0f)
                        .graphicsLayer {
                            translationY = if (isDragging) dragOffsetY else 0f
                            scaleX = scale
                            scaleY = scale
                        }
                        .onSizeChanged { sz ->
                            if (sz.height > 0) itemHeights[section] = sz.height
                        }
                        .pointerInput(section) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { startDrag(section) },
                                onDragEnd = { finishDrag() },
                                onDragCancel = { finishDrag() },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    stepDrag(dragAmount.y)
                                }
                            )
                        }
                        .semantics {
                            val actions = mutableListOf<CustomAccessibilityAction>()
                            if (idx > 0) {
                                actions.add(CustomAccessibilityAction(moveUpLabel) {
                                    currentCallbacks.onMoveSection(section, -1)
                                    true
                                })
                            }
                            if (idx < localOrder.lastIndex) {
                                actions.add(CustomAccessibilityAction(moveDownLabel) {
                                    currentCallbacks.onMoveSection(section, 1)
                                    true
                                })
                            }
                            customActions = actions
                        }
                        .testTag("${testTagPrefix}_row_${section.id.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Direct drag handle (48dp touch target, responds immediately to vertical drag)
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .pointerInput(section) {
                                    detectVerticalDragGestures(
                                        onDragStart = { startDrag(section) },
                                        onDragEnd = { finishDrag() },
                                        onDragCancel = { finishDrag() },
                                        onVerticalDrag = { change, dragAmount ->
                                            change.consume()
                                            stepDrag(dragAmount)
                                        }
                                    )
                                }
                                .testTag("${testTagPrefix}_drag_${section.id.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DragHandle,
                                contentDescription = AppStrings.tr(
                                    lang,
                                    "${section.title(lang)} সরাতে টেনে ধরুন",
                                    "Drag handle to reorder ${section.title(lang)}"
                                ),
                                tint = if (isDragging) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = section.title(lang),
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (isVisible) {
                                    MaterialTheme.colorScheme.onSurface
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = section.subtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        AdaptiveSwitch(
                            checked = isVisible,
                            onCheckedChange = { checked ->
                                setHomeSectionVisible(section, checked, callbacks)
                            },
                            modifier = Modifier.testTag("toggle_section_${section.id.lowercase()}")
                        )
                    }
                }
            }
        }
    }
}

fun isHomeSectionVisible(section: HomeFeedSection, settings: UserSettingsSnapshot): Boolean {
    val homeUi = settings.homeUi
    return when (section) {
        HomeFeedSection.RAMADAN_CARD -> homeUi.showRamadanCard
        HomeFeedSection.PRAYER_TIMES -> homeUi.showPrayerTimesSection
        HomeFeedSection.QIBLA_COMPASS -> homeUi.showQiblaCard
        HomeFeedSection.AMAL_TRACKER -> homeUi.showAmalTrackerCard
        HomeFeedSection.NAFL_WAQTS -> settings.showNaflOnHome
        HomeFeedSection.CONTINUE_QURAN -> homeUi.showContinueQuranCard
        HomeFeedSection.DAILY_REFLECTION -> homeUi.showDailyReflectionCard
    }
}

fun setHomeSectionVisible(
    section: HomeFeedSection,
    checked: Boolean,
    callbacks: HomeCustomizerUiCallbacks
) {
    when (section) {
        HomeFeedSection.RAMADAN_CARD ->
            callbacks.onUpdateHomeUi { it.copy(showRamadanCard = checked) }
        HomeFeedSection.PRAYER_TIMES ->
            callbacks.onUpdateHomeUi { it.copy(showPrayerTimesSection = checked) }
        HomeFeedSection.QIBLA_COMPASS ->
            callbacks.onUpdateHomeUi { it.copy(showQiblaCard = checked) }
        HomeFeedSection.AMAL_TRACKER ->
            callbacks.onUpdateHomeUi { it.copy(showAmalTrackerCard = checked) }
        HomeFeedSection.NAFL_WAQTS ->
            callbacks.onSetShowNaflOnHome(checked)
        HomeFeedSection.CONTINUE_QURAN ->
            callbacks.onUpdateHomeUi { it.copy(showContinueQuranCard = checked) }
        HomeFeedSection.DAILY_REFLECTION ->
            callbacks.onUpdateHomeUi { it.copy(showDailyReflectionCard = checked) }
    }
}
