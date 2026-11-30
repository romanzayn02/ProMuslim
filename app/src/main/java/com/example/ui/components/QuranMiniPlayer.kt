package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.AudioPlaybackState
import com.example.data.local.SurahCatalog
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.DesignStyle
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.liquidGlassBackdrop
import com.example.ui.theme.softGlassFloatingShadow
import com.example.ui.theme.tabular

/**
 * Floating Persistent Qur'an Mini-Player (LastWave-inspired morph):
 * - Stacked Mode (`compactMode = false`): Full pill docked cleanly above the floating navigation bar.
 * - Side-by-Side Collapsed Mode (`compactMode = true`): Sleek 58.dp capsule aligned right beside
 *   the bottom-left active-tab circular button while scrolling.
 * - Adapts natively to Material 3 Expressive (sculpted tonal pill) and Liquid Glass (real GPU frosted crystal).
 */
@Composable
fun QuranBackgroundMiniPlayer(
    audioState: AudioPlaybackState,
    onOpenActiveSurah: (surahNumber: Int, ayahNumber: Int) -> Unit,
    onTogglePauseResume: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onStop: () -> Unit,
    compactMode: Boolean = false,
    modifier: Modifier = Modifier
) {
    val surahNum = audioState.activeSurahNumber ?: return
    val ayahNum = audioState.activeAyahNumber ?: 1

    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val style = LocalDesignStyle.current
    val isDark = LocalIsDarkTheme.current
    val cs = MaterialTheme.colorScheme
    val isLiquidGlass = style == DesignStyle.LIQUID_GLASS

    val catalogSurah = SurahCatalog.all114Surahs.firstOrNull { it.number == surahNum }
    val surahDisplayName = when {
        lang == AppLanguage.BANGLA && catalogSurah != null -> catalogSurah.banglaName
        catalogSurah != null -> catalogSurah.englishName
        audioState.activeSurahName.isNotBlank() -> audioState.activeSurahName
        else -> AppStrings.tr(lang, "সূরা $surahNum", "Surah $surahNum")
    }
    val ayahFormatted = AppStrings.number(ayahNum, useBnDigits)
    val subtitleText = when {
        audioState.isBuffering -> AppStrings.tr(lang, "আয়াত $ayahFormatted লোড হচ্ছে…", "Buffering Ayah $ayahFormatted…")
        compactMode -> AppStrings.tr(lang, "আয়াত $ayahFormatted", "Ayah $ayahFormatted")
        audioState.isPlaying -> AppStrings.tr(lang, "আয়াত $ayahFormatted • তিলাওয়াত চলছে", "Ayah $ayahFormatted • Reciting")
        else -> AppStrings.tr(lang, "আয়াত $ayahFormatted • বিরতি", "Ayah $ayahFormatted • Paused")
    }

    val shape = RoundedCornerShape(if (compactMode) 30.dp else 28.dp)

    val containerModifier = if (isLiquidGlass) {
        val glassTint = if (isDark) {
            cs.surfaceContainer.copy(alpha = 0.62f)
        } else {
            Color.White.copy(alpha = 0.60f)
        }
        modifier
            .then(if (compactMode) Modifier.height(58.dp) else Modifier.widthIn(max = 460.dp).fillMaxWidth())
            .softGlassFloatingShadow(
                shape = shape,
                isDark = isDark,
                blurRadius = 16.dp,
                yOffset = 4.dp,
                alpha = if (isDark) 0.34f else 0.12f
            )
            .liquidGlassBackdrop(
                shape = shape,
                tintColor = glassTint,
                isDark = isDark,
                useLiveContentBackdrop = true,
                blurRadius = 26.dp,
                refractionStrength = 16.dp,
                chromaticDispersion = 2.8.dp,
                bezelWidth = 22.dp,
                lensZoom = 1.04f
            )
            .clickable { onOpenActiveSurah(surahNum, ayahNum) }
            .testTag("quran_background_mini_player")
    } else {
        modifier
            .then(if (compactMode) Modifier.height(58.dp) else Modifier.widthIn(max = 460.dp).fillMaxWidth())
            .shadow(
                elevation = 8.dp,
                shape = shape,
                ambientColor = cs.primary.copy(alpha = 0.14f),
                spotColor = cs.primary.copy(alpha = 0.18f)
            )
            .clip(shape)
            .background(if (isDark) cs.surfaceContainerHighest else cs.surfaceContainerLowest)
            .clickable { onOpenActiveSurah(surahNum, ayahNum) }
            .testTag("quran_background_mini_player")
    }

    val titleColor = cs.onSurface
    val subtitleColor = cs.onSurfaceVariant
    val accentColor = if (isDark) SanctuaryLuminousGold else cs.primary

    Box(
        modifier = containerModifier,
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = if (compactMode) 10.dp else 12.dp,
                    end = if (compactMode) 8.dp else 8.dp,
                    top = 6.dp,
                    bottom = 6.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactMode) 8.dp else 9.dp)
        ) {
            // Live Equalizer / Buffering Orb
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = if (isDark) 0.18f else 0.13f),
                modifier = Modifier.size(if (compactMode) 36.dp else 40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (audioState.isBuffering) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = accentColor
                        )
                    } else {
                        MiniEqualizerBars(
                            isPlaying = audioState.isPlaying,
                            barColor = accentColor
                        )
                    }
                }
            }

            // Surah & Ayah Info (tapping opens SurahReader at active Ayah)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = surahDisplayName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compactMode) 13.5.sp else 14.sp
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitleText,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Transport Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compactMode) 2.dp else 0.dp)
            ) {
                if (!compactMode && audioState.totalAyahsInQueue > 1) {
                    IconButton(
                        onClick = onSkipPrevious,
                        enabled = audioState.canSkipPrevious,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("mini_player_prev")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = AppStrings.tr(lang, "পূর্ববর্তী আয়াত", "Previous Ayah"),
                            tint = titleColor.copy(alpha = if (audioState.canSkipPrevious) 0.92f else 0.30f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Surface(
                    onClick = onTogglePauseResume,
                    shape = CircleShape,
                    color = cs.primary,
                    modifier = Modifier
                        .size(if (compactMode) 36.dp else 38.dp)
                        .testTag("mini_player_play_pause")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = AppStrings.tr(lang, "প্লে/পজ", "Play/Pause"),
                            tint = cs.onPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (audioState.totalAyahsInQueue > 1) {
                    IconButton(
                        onClick = onSkipNext,
                        enabled = audioState.canSkipNext,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("mini_player_next")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = AppStrings.tr(lang, "পরবর্তী আয়াত", "Next Ayah"),
                            tint = titleColor.copy(alpha = if (audioState.canSkipNext) 0.92f else 0.30f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (!compactMode) {
                    IconButton(
                        onClick = onStop,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("mini_player_stop")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = AppStrings.tr(lang, "বন্ধ করুন", "Stop"),
                            tint = subtitleColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizerBars(
    isPlaying: Boolean,
    barColor: Color
) {
    if (!isPlaying) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.height(15.dp)
        ) {
            listOf(0.35f, 0.58f, 0.35f).forEach { fraction ->
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .height((15f * fraction).dp)
                        .clip(RoundedCornerShape(50))
                        .background(barColor)
                )
            }
        }
        return
    }

    val transition = rememberInfiniteTransition(label = "miniEqTransition")
    val bar1 by transition.animateFloat(
        initialValue = 0.32f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(420, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq1"
    )
    val bar2 by transition.animateFloat(
        initialValue = 0.95f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(540, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq2"
    )
    val bar3 by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.88f,
        animationSpec = infiniteRepeatable(
            animation = tween(360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(2.5.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(15.dp)
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height((15f * fraction).dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}
