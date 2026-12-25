package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.audio.AudioPlaybackState
import com.example.data.audio.QuranAudioDownloadState
import com.example.domain.localization.AppStrings
import com.example.domain.model.AyahItem
import com.example.domain.model.DesignStyle
import com.example.domain.model.SurahSummary
import com.example.ui.components.BismillahBannerCard
import com.example.ui.components.EightPointedStarBadge
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveFloatingTopBarSurface
import com.example.ui.theme.AdaptiveLoadingIndicator
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalLiquidGlassContentBackdrop
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.ProMuslimMotion
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.captureLiquidGlassBackdrop
import com.example.ui.theme.rememberLiquidGlassBackdropState
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.SurahReaderState

@Composable
fun SurahReaderScreen(
    readerState: SurahReaderState,
    audioState: AudioPlaybackState,
    arabicFontSizeSp: Float,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onAdjustFontSize: (Float) -> Unit,
    onToggleBookmark: (AyahItem) -> Unit,
    onPlaySingleAyah: (AyahItem) -> Unit,
    onPlayEntireSurah: (List<AyahItem>) -> Unit,
    onTogglePauseResumeAudio: () -> Unit,
    onSkipPreviousAyah: () -> Unit = {},
    onSkipNextAyah: () -> Unit = {},
    onStopAudio: () -> Unit,
    audioDownloadState: QuranAudioDownloadState = QuranAudioDownloadState(),
    onDownloadSurahAudio: (Int) -> Unit = {},
    onDeleteSurahAudio: (Int) -> Unit = {},
    onCancelAudioDownload: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val designStyle = LocalDesignStyle.current
    val isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS
    val context = LocalContext.current
    val density = LocalDensity.current

    val surah: SurahSummary? = when (readerState) {
        SurahReaderState.Idle -> null
        is SurahReaderState.Loading -> readerState.surah
        is SurahReaderState.Ready -> readerState.surah
        is SurahReaderState.Error -> readerState.surah
    }

    var isTopBarVisible by rememberSaveable { mutableStateOf(true) }
    val hideThresholdPx = with(density) { 28.dp.toPx() }
    val showThresholdPx = with(density) { 16.dp.toPx() }
    val readerScrollConnection = remember(hideThresholdPx, showThresholdPx) {
        var accumulatedDy = 0f
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val dy = available.y
                if (dy < -1f) {
                    accumulatedDy = if (accumulatedDy > 0f) dy else accumulatedDy + dy
                    if (accumulatedDy <= -hideThresholdPx && isTopBarVisible) {
                        isTopBarVisible = false
                        accumulatedDy = 0f
                    }
                } else if (dy > 1f) {
                    accumulatedDy = if (accumulatedDy < 0f) dy else accumulatedDy + dy
                    if (accumulatedDy >= showThresholdPx && !isTopBarVisible) {
                        isTopBarVisible = true
                        accumulatedDy = 0f
                    }
                }
                return Offset.Zero
            }
        }
    }

    val hasAudioBanner = audioState.activeSurahNumber != null || audioState.errorMessage != null
    val readerBackdropState = rememberLiquidGlassBackdropState()

    CompositionLocalProvider(LocalLiquidGlassContentBackdrop provides readerBackdropState) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            contentAlignment = Alignment.TopCenter
        ) {
            // Scrollable reading canvas (captured for live Liquid Glass refraction behind floating bars)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp)
                    .nestedScroll(readerScrollConnection)
                    .captureLiquidGlassBackdrop(
                        state = readerBackdropState,
                        enabled = isLiquidGlass && (isTopBarVisible || hasAudioBanner)
                    )
            ) {
                CompositionLocalProvider(LocalLiquidGlassContentBackdrop provides null) {
                when (readerState) {
                    SurahReaderState.Idle, is SurahReaderState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AdaptiveLoadingIndicator(contained = true)
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "উসমানী আরবি লিপি এবং বাংলা ও ইংরেজি অনুবাদ লোড হচ্ছে…",
                                        "Loading Uthmani script & Bangla/English translations…"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is SurahReaderState.Error -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = readerState.message,
                                    style = MaterialTheme.typography.bodyLarge,
                                    textAlign = TextAlign.Center
                                )
                                Button(
                                    onClick = onRetry,
                                    modifier = Modifier.testTag("retry_surah_load_button")
                                ) {
                                    Text(AppStrings.tr(lang, "আবার চেষ্টা করুন", "Retry"))
                                }
                            }
                        }
                    }

                    is SurahReaderState.Ready -> {
                        val ayahs = readerState.ayahs
                        val isThisSurahPlaying = audioState.activeSurahNumber == readerState.surah.number
                        val listState = rememberLazyListState()
                        val headerOffset = if (readerState.surah.number != 1 && readerState.surah.number != 9) 2 else 1

                        // Always reveal top bar when user reaches the very top of the Surah
                        LaunchedEffect(listState.firstVisibleItemIndex) {
                            if (listState.firstVisibleItemIndex == 0 && !isTopBarVisible) {
                                isTopBarVisible = true
                            }
                        }

                        // Jump to initial bookmarked/resumed Ayah on open
                        LaunchedEffect(readerState.surah.number, readerState.initialAyahNumber, ayahs.size) {
                            if (readerState.initialAyahNumber > 1 && ayahs.isNotEmpty()) {
                                val targetIdx = ayahs.indexOfFirst {
                                    it.ayahNumberInSurah == readerState.initialAyahNumber
                                }
                                if (targetIdx >= 0) {
                                    listState.scrollToItem(headerOffset + targetIdx)
                                }
                            }
                        }

                        // Smooth auto-follow when Media3 ExoPlayer transitions seamlessly to the next Ayah
                        LaunchedEffect(audioState.activeSurahNumber, audioState.activeAyahNumber) {
                            if (audioState.activeSurahNumber == readerState.surah.number && audioState.isPlaying) {
                                val activeAyah = audioState.activeAyahNumber ?: return@LaunchedEffect
                                val targetIdx = ayahs.indexOfFirst { it.ayahNumberInSurah == activeAyah }
                                if (targetIdx >= 0) {
                                    val listIndex = headerOffset + targetIdx
                                    val visibleIndices = listState.layoutInfo.visibleItemsInfo.map { it.index }
                                    if (listIndex !in visibleIndices) {
                                        listState.animateScrollToItem(listIndex)
                                    }
                                }
                            }
                        }

                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("surah_ayahs_list"),
                            contentPadding = PaddingValues(
                                start = 16.dp,
                                end = 16.dp,
                                top = 84.dp,
                                bottom = if (hasAudioBanner) 104.dp else 28.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            item {
                                SurahHeaderSummaryCard(
                                    surah = readerState.surah,
                                    isPlaying = isThisSurahPlaying && (audioState.isPlaying || audioState.isBuffering),
                                    onPlayOrStopSurah = {
                                        when {
                                            isThisSurahPlaying && (audioState.isPlaying || audioState.isBuffering) -> onStopAudio()
                                            isThisSurahPlaying -> onTogglePauseResumeAudio()
                                            else -> onPlayEntireSurah(ayahs)
                                        }
                                    }
                                )
                            }

                            if (readerState.surah.number != 1 && readerState.surah.number != 9) {
                                item {
                                    BismillahBannerCard()
                                }
                            }

                            itemsIndexed(
                                items = ayahs,
                                key = { _, item -> item.ayahNumberInSurah }
                            ) { _, ayah ->
                                val isRecitingThisAyah =
                                    audioState.activeSurahNumber == ayah.surahNumber &&
                                        audioState.activeAyahNumber == ayah.ayahNumberInSurah

                                AyahReaderCard(
                                    ayah = ayah,
                                    arabicFontSizeSp = arabicFontSizeSp,
                                    isReciting = isRecitingThisAyah,
                                    isPlayingAudio = isRecitingThisAyah && audioState.isPlaying,
                                    onPlayOrToggleAyah = {
                                        if (isRecitingThisAyah) {
                                            onTogglePauseResumeAudio()
                                        } else {
                                            onPlaySingleAyah(ayah)
                                        }
                                    },
                                    onToggleBookmark = { onToggleBookmark(ayah) },
                                    onShareAyah = {
                                        val shareText = buildString {
                                            append(ayah.arabicText)
                                            append("\n\n")
                                            append(ayah.displayTranslation(lang))
                                            append("\n— ")
                                            append(readerState.surah.displayName(lang))
                                            append(" (")
                                            append(ayah.surahNumber)
                                            append(":")
                                            append(ayah.ayahNumberInSurah)
                                            append(")")
                                        }
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, null))
                                    }
                                )
                            }
                        }
                    }
                }
                }
            }

            // Floating Auto-Hiding Top Reader Bar (Real Liquid Glass when enabled, sculpted M3E tonal bar otherwise)
            AnimatedVisibility(
                visible = isTopBarVisible,
                enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { -it } + fadeIn(tween(180)),
                exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { -it } + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                AdaptiveFloatingTopBarSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("surah_reader_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = AppStrings.tr(lang, "ফিরে যান", "Back")
                                )
                            }
                            if (surah != null) {
                                Column {
                                    Text(
                                        text = "${AppStrings.number(surah.number, useBnDigits)}. ${surah.displayName(lang)}",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${surah.displayMeaning(lang)} • ${AppStrings.number(surah.ayahCount, useBnDigits)} ${
                                            AppStrings.tr(lang, "আয়াত", "Ayahs")
                                        }",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (surah != null) {
                                val isSurahDownloaded = surah.number in audioDownloadState.downloadedSurahs
                                val isSurahDownloading = audioDownloadState.activeDownload?.queuedSurahNumbers?.contains(surah.number) == true
                                IconButton(
                                    onClick = {
                                        when {
                                            isSurahDownloading -> onCancelAudioDownload()
                                            isSurahDownloaded -> onDeleteSurahAudio(surah.number)
                                            else -> onDownloadSurahAudio(surah.number)
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("surah_reader_audio_download_button")
                                ) {
                                    when {
                                        isSurahDownloading -> AdaptiveLoadingIndicator(modifier = Modifier.size(18.dp))
                                        isSurahDownloaded -> Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = AppStrings.tr(lang, "অডিও ডাউনলোড করা আছে (মুছতে ট্যাপ করুন)", "Audio downloaded (tap to remove)"),
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Outlined.Download,
                                            contentDescription = AppStrings.tr(lang, "সূরার অডিও ডাউনলোড করুন", "Download Surah audio"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { onAdjustFontSize(-2f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("decrease_arabic_font")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TextDecrease,
                                    contentDescription = AppStrings.tr(lang, "ফন্ট ছোট করুন", "Decrease Font")
                                )
                            }
                            IconButton(
                                onClick = { onAdjustFontSize(2f) },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("increase_arabic_font")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TextIncrease,
                                    contentDescription = AppStrings.tr(lang, "ফন্ট বড় করুন", "Increase Font")
                                )
                            }
                        }
                    }
                }
            }

            // Floating Bottom Audio Recitation Capsule (Real Liquid Glass / M3E floating dock)
            AnimatedVisibility(
                visible = hasAudioBanner,
                enter = slideInVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeIn(tween(180)),
                exit = slideOutVertically(ProMuslimMotion.intOffsetExpressive) { it } + fadeOut(tween(140)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                ActiveAudioRecitationBar(
                    audioState = audioState,
                    onTogglePauseResume = onTogglePauseResumeAudio,
                    onSkipPrevious = onSkipPreviousAyah,
                    onSkipNext = onSkipNextAyah,
                    onStop = onStopAudio
                )
            }
        }
    }
}

@Composable
private fun SurahHeaderSummaryCard(
    surah: SurahSummary,
    isPlaying: Boolean,
    onPlayOrStopSurah: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val cs = MaterialTheme.colorScheme
    val isLiquidGlass = LocalDesignStyle.current == DesignStyle.LIQUID_GLASS
    val shape = RoundedCornerShape(26.dp)
    val deepStart = lerp(cs.primary, Color(0xFF061A16), 0.42f)
    val deepEnd = lerp(cs.secondary, Color(0xFF051319), 0.68f)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = if (isLiquidGlass) {
                        listOf(deepStart.copy(alpha = 0.86f), deepEnd.copy(alpha = 0.84f))
                    } else {
                        listOf(cs.primary, deepEnd)
                    },
                    start = Offset(0f, 0f),
                    end = Offset(900f, 400f)
                )
            )
            .then(
                if (isLiquidGlass) {
                    Modifier.border(
                        width = 1.15.dp,
                        brush = Brush.linearGradient(
                            listOf(Color.White.copy(alpha = 0.48f), SanctuaryLuminousGold.copy(alpha = 0.25f))
                        ),
                        shape = shape
                    )
                } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = surah.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 34.sp,
                    color = SanctuaryLuminousGold
                )
                Text(
                    text = "${surah.displayName(lang)} • ${surah.displayMeaning(lang)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(12.dp))
                FilledTonalButton(
                    onClick = onPlayOrStopSurah,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("play_surah_button")
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isPlaying) {
                            AppStrings.tr(lang, "তিলাওয়াত বন্ধ করুন", "Stop Recitation")
                        } else {
                            AppStrings.tr(lang, "সূরা তিলাওয়াত শুনুন", "Listen to Surah")
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveAudioRecitationBar(
    audioState: AudioPlaybackState,
    onTogglePauseResume: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onStop: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    AdaptiveFloatingTopBarSurface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                val ayahNum = AppStrings.number(audioState.activeAyahNumber ?: 1, useBnDigits)
                val label = audioState.errorMessage ?: AppStrings.tr(
                    lang,
                    "${audioState.activeSurahName} • আয়াত $ayahNum",
                    "${audioState.activeSurahName} • Ayah $ayahNum"
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold).tabular(),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (audioState.errorMessage == null) {
                    Text(
                        text = AppStrings.tr(lang, "মিশারি রশিদ আল-আফাসি", "Mishary Rashid Alafasy"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (audioState.totalAyahsInQueue > 1 && audioState.errorMessage == null) {
                    IconButton(
                        onClick = onSkipPrevious,
                        enabled = audioState.canSkipPrevious,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipPrevious,
                            contentDescription = AppStrings.tr(lang, "পূর্ববর্তী আয়াত", "Previous Ayah")
                        )
                    }
                }
                if (audioState.isBuffering) {
                    AdaptiveLoadingIndicator(
                        modifier = Modifier
                            .padding(horizontal = 8.dp)
                            .size(22.dp)
                    )
                } else if (audioState.errorMessage == null) {
                    IconButton(
                        onClick = onTogglePauseResume,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = if (audioState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = AppStrings.tr(lang, "প্লে/পজ", "Play/Pause"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (audioState.totalAyahsInQueue > 1 && audioState.errorMessage == null) {
                    IconButton(
                        onClick = onSkipNext,
                        enabled = audioState.canSkipNext,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SkipNext,
                            contentDescription = AppStrings.tr(lang, "পরবর্তী আয়াত", "Next Ayah")
                        )
                    }
                }
                IconButton(
                    onClick = onStop,
                    modifier = Modifier.size(38.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Stop,
                        contentDescription = AppStrings.tr(lang, "বন্ধ করুন", "Stop")
                    )
                }
            }
        }
    }
}

@Composable
private fun AyahReaderCard(
    ayah: AyahItem,
    arabicFontSizeSp: Float,
    isReciting: Boolean,
    isPlayingAudio: Boolean,
    onPlayOrToggleAyah: () -> Unit,
    onToggleBookmark: () -> Unit,
    onShareAyah: () -> Unit
) {
    val lang = LocalAppLanguage.current

    AdaptiveDesignSurface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ayah_card_${ayah.ayahNumberInSurah}"),
        shape = RoundedCornerShape(24.dp),
        tone = if (isReciting) SurfaceTone.PRIMARY_CONTAINER else SurfaceTone.BASE,
        accentBorderColor = if (isReciting) MaterialTheme.colorScheme.primary else null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                EightPointedStarBadge(number = ayah.ayahNumberInSurah, size = 38.dp)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onPlayOrToggleAyah,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("play_ayah_${ayah.ayahNumberInSurah}")
                    ) {
                        Icon(
                            imageVector = if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = AppStrings.tr(lang, "আয়াত তিলাওয়াত শুনুন", "Play Ayah"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("bookmark_ayah_${ayah.ayahNumberInSurah}")
                    ) {
                        Icon(
                            imageVector = if (ayah.isBookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = AppStrings.tr(lang, "বুকমার্ক করুন", "Bookmark Ayah"),
                            tint = if (ayah.isBookmarked) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                    IconButton(
                        onClick = onShareAyah,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = AppStrings.tr(lang, "শেয়ার করুন", "Share Ayah"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = ayah.arabicText,
                fontFamily = AmiriFontFamily,
                fontSize = arabicFontSizeSp.sp,
                lineHeight = (arabicFontSizeSp * 1.72f).sp,
                textAlign = TextAlign.End,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.fillMaxWidth()
            )

            Text(
                text = ayah.displayTranslation(lang),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
