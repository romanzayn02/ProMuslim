package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.SurahCatalog
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.AyahItem
import com.example.domain.model.DesignStyle
import com.example.domain.model.SurahSummary
import com.example.ui.components.EightPointedStarBadge
import com.example.ui.components.QuranAudioDownloadsSheet
import com.example.ui.theme.AdaptiveDesignSurface
import com.example.ui.theme.AdaptiveLoadingIndicator
import com.example.ui.theme.AdaptiveSearchField
import com.example.ui.theme.AdaptiveSegmentedControl
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalArabicFontSizeSp
import com.example.ui.theme.LocalDesignStyle
import com.example.ui.theme.LocalLiquidGlassConfig
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.SanctuaryDeepEmerald
import com.example.ui.theme.SanctuaryLuminousGold
import com.example.ui.theme.SurfaceTone
import com.example.ui.theme.tabular
import com.example.ui.viewmodel.QuranUiState

@Composable
fun QuranDirectoryScreen(
    state: QuranUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectTab: (Int) -> Unit,
    onOpenSurah: (Int, Int) -> Unit,
    onToggleBookmark: (AyahItem) -> Unit,
    onDownloadSurahs: (List<Int>) -> Unit = {},
    onDownloadSingleSurah: (Int) -> Unit = {},
    onCancelAudioDownloads: () -> Unit = {},
    onDeleteSurahAudio: (Int) -> Unit = {},
    onDeleteAllSurahAudio: () -> Unit = {},
    onClearAudioDownloadError: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val designStyle = LocalDesignStyle.current
    val isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS
    var showAudioDownloadsSheet by rememberSaveable { mutableStateOf(false) }

    if (showAudioDownloadsSheet) {
        QuranAudioDownloadsSheet(
            downloadState = state.audioDownloadState,
            onDownloadSurahs = onDownloadSurahs,
            onDownloadSingleSurah = onDownloadSingleSurah,
            onCancelDownloads = onCancelAudioDownloads,
            onDeleteSurah = onDeleteSurahAudio,
            onDeleteAll = onDeleteAllSurahAudio,
            onClearError = onClearAudioDownloadError,
            onDismiss = { showAudioDownloadsSheet = false }
        )
    }

    val lastReadMeta = SurahCatalog.all114Surahs.firstOrNull { it.number == state.lastRead.surahNumber }
    val lastReadSurahDisplay = if (lang == AppLanguage.BANGLA && lastReadMeta != null) {
        lastReadMeta.banglaName
    } else {
        state.lastRead.surahEnglishName
    }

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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.tr(lang, "আল-কুরআনুল কারীম", "The Noble Qur'an"),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = AppStrings.tr(
                            lang,
                            "সম্পূর্ণ ১১৪ সূরা অফলাইন টেক্সট • অন-ডিমান্ড অডিও ডাউনলোড",
                            "Full 114 Surahs Offline Text • On-Demand Audio Downloads"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                val dlCount = state.audioDownloadState.downloadedSurahs.size
                val isDownloading = state.audioDownloadState.isDownloading
                FilledTonalButton(
                    onClick = { showAudioDownloadsSheet = true },
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("quran_open_audio_downloads_button")
                ) {
                    if (isDownloading) {
                        AdaptiveLoadingIndicator(modifier = Modifier.size(15.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CloudDownload,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (dlCount > 0) {
                            AppStrings.digits(
                                AppStrings.tr(lang, "অডিও $dlCount/১১৪", "Audio $dlCount"),
                                useBnDigits
                            )
                        } else {
                            AppStrings.tr(lang, "অডিও", "Audio")
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sculptural / Refractive Last Read Hero Banner
            val bannerShape = RoundedCornerShape(26.dp)
            val isDark = com.example.ui.theme.LocalIsDarkTheme.current
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (!isDark && !isLiquidGlass) {
                            Modifier.shadow(
                                elevation = 4.dp,
                                shape = bannerShape,
                                ambientColor = SanctuaryDeepEmerald.copy(alpha = 0.20f)
                            )
                        } else {
                            Modifier
                        }
                    )
                    .clip(bannerShape)
                    .background(
                        Brush.linearGradient(
                            colors = if (isLiquidGlass) {
                                listOf(
                                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color(0xFF061B1A), 0.42f).copy(alpha = 0.86f),
                                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.secondary, Color(0xFF07161B), 0.56f).copy(alpha = 0.82f),
                                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, Color(0xFF030B0E), 0.80f).copy(alpha = 0.90f)
                                )
                            } else {
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    androidx.compose.ui.graphics.lerp(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary, 0.45f)
                                )
                            },
                            start = Offset(0f, 0f),
                            end = Offset(900f, 400f)
                        )
                    )
                    .then(
                        if (isLiquidGlass) {
                            val specScale = if (LocalLiquidGlassConfig.current.specularEnabled) 1f else 0.25f
                            Modifier.border(
                                width = 1.15.dp,
                                brush = Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.50f * specScale),
                                        Color.White.copy(alpha = 0.12f * specScale),
                                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.32f * specScale)
                                    )
                                ),
                                shape = bannerShape
                            )
                        } else Modifier
                    )
                    .clickable { onOpenSurah(state.lastRead.surahNumber, state.lastRead.ayahNumber) }
                    .testTag("last_read_banner")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.MenuBook,
                                contentDescription = null,
                                tint = SanctuaryLuminousGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = AppStrings.tr(lang, "সর্বশেষ পঠিত", "LAST READ"),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = SanctuaryLuminousGold
                            )
                        }
                        Text(
                            text = lastReadSurahDisplay,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White
                        )
                        Text(
                            text = "${AppStrings.tr(lang, "আয়াত", "Ayah")} ${AppStrings.number(state.lastRead.ayahNumber, useBnDigits)}",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = Color.White.copy(alpha = 0.82f)
                        )
                    }
                    Text(
                        text = state.lastRead.surahArabicName,
                        fontFamily = AmiriFontFamily,
                        fontSize = 32.sp,
                        color = SanctuaryLuminousGold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val bookmarkCountStr = AppStrings.number(state.bookmarkedAyahs.size, useBnDigits)
            AdaptiveSegmentedControl(
                items = listOf(
                    AppStrings.tr(lang, "১১৪ সূরা", "All 114"),
                    AppStrings.tr(lang, "নামাজের সূরা", "Salah Surahs"),
                    "${AppStrings.tr(lang, "বুকমার্ক", "Saved")} ($bookmarkCountStr)"
                ),
                selectedIndex = state.selectedTabIndex.coerceIn(0, 2),
                onSelect = onSelectTab,
                testTagPrefix = "quran_tab"
            )

            Spacer(modifier = Modifier.height(12.dp))

            when (state.selectedTabIndex.coerceIn(0, 2)) {
                0 -> {
                    AdaptiveSearchField(
                        value = state.searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = AppStrings.tr(
                            lang,
                            "সূরার নাম, অর্থ বা নম্বর দিয়ে খুঁজুন (যেমন: ইয়াসিন, ৩৬)...",
                            "Search Surah by name, meaning, or number..."
                        ),
                        testTagName = "surah_search_input"
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("surah_directory_list"),
                        contentPadding = PaddingValues(bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.filteredSurahs, key = { it.number }) { surah ->
                            val isDl = surah.number in state.audioDownloadState.downloadedSurahs
                            val isQueued = state.audioDownloadState.activeDownload?.queuedSurahNumbers?.contains(surah.number) == true
                            SurahListItemCard(
                                surah = surah,
                                isAudioDownloaded = isDl,
                                isAudioDownloading = isQueued,
                                onDownloadAudio = { onDownloadSingleSurah(surah.number) },
                                onClick = { onOpenSurah(surah.number, 1) }
                            )
                        }
                    }
                }

                1 -> {
                    val salahSurahs = SurahCatalog.all114Surahs
                        .filter { it.number in SurahCatalog.salahSurahNumbers }
                        .map {
                            SurahSummary(
                                it.number, it.arabicName, it.englishName, it.englishTranslation,
                                it.banglaName, it.banglaMeaning, it.revelationType, it.ayahCount
                            )
                        }
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("salah_surahs_list"),
                        contentPadding = PaddingValues(bottom = 128.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AdaptiveDesignSurface(
                                    onClick = { onOpenSurah(2, 255) },
                                    shape = RoundedCornerShape(18.dp),
                                    tone = SurfaceTone.PRIMARY_CONTAINER,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = AppStrings.tr(lang, "আয়াতুল কুরসী", "Ayatul Kursi"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = AppStrings.digits(AppStrings.tr(lang, "সূরা বাকারা ২:২৫৫", "Al-Baqarah 2:255"), useBnDigits),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                                AdaptiveDesignSurface(
                                    onClick = { onOpenSurah(2, 285) },
                                    shape = RoundedCornerShape(18.dp),
                                    tone = SurfaceTone.PRIMARY_CONTAINER,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = AppStrings.tr(lang, "বাকারার শেষ ২ আয়াত", "Last 2 of Baqarah"),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                        )
                                        Text(
                                            text = AppStrings.digits(AppStrings.tr(lang, "সূরা বাকারা ২:২৮৫-২৮৬", "Al-Baqarah 2:285-286"), useBnDigits),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }
                        }
                        item {
                            FilledTonalButton(
                                onClick = { showAudioDownloadsSheet = true },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = AppStrings.tr(
                                        lang,
                                        "নামাজের সূরাগুলোর অডিও ডাউনলোড / ম্যানেজ করুন",
                                        "Download / Manage Salah Surah Audio"
                                    ),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        items(salahSurahs, key = { it.number }) { surah ->
                            val isDl = surah.number in state.audioDownloadState.downloadedSurahs
                            val isQueued = state.audioDownloadState.activeDownload?.queuedSurahNumbers?.contains(surah.number) == true
                            SurahListItemCard(
                                surah = surah,
                                isAudioDownloaded = isDl,
                                isAudioDownloading = isQueued,
                                onDownloadAudio = { onDownloadSingleSurah(surah.number) },
                                onClick = { onOpenSurah(surah.number, 1) }
                            )
                        }
                    }
                }

                else -> {
                    if (state.bookmarkedAyahs.isEmpty()) {
                        EmptyBookmarksView()
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("bookmarked_ayahs_list"),
                            contentPadding = PaddingValues(bottom = 128.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(
                                items = state.bookmarkedAyahs,
                                key = { "${it.surahNumber}_${it.ayahNumberInSurah}" }
                            ) { ayah ->
                                BookmarkedAyahCard(
                                    ayah = ayah,
                                    onOpenSurah = { onOpenSurah(ayah.surahNumber, ayah.ayahNumberInSurah) },
                                    onRemoveBookmark = { onToggleBookmark(ayah) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahListItemCard(
    surah: SurahSummary,
    isAudioDownloaded: Boolean = false,
    isAudioDownloading: Boolean = false,
    onDownloadAudio: () -> Unit = {},
    onClick: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current

    AdaptiveDesignSurface(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("surah_card_${surah.number}"),
        shape = RoundedCornerShape(22.dp),
        tone = SurfaceTone.BASE
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 6.dp, top = 11.dp, bottom = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f)
            ) {
                EightPointedStarBadge(number = surah.number)
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = surah.displayName(lang),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val ayahWord = AppStrings.tr(lang, "আয়াত", "Ayahs")
                    Text(
                        text = "${surah.displayMeaning(lang)} • ${surah.displayRevelation(lang)} • ${
                            AppStrings.number(surah.ayahCount, useBnDigits)
                        } $ayahWord",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = surah.arabicName,
                    fontFamily = AmiriFontFamily,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                when {
                    isAudioDownloading -> {
                        AdaptiveLoadingIndicator(
                            modifier = Modifier
                                .padding(horizontal = 12.dp)
                                .size(18.dp)
                        )
                    }
                    isAudioDownloaded -> {
                        Icon(
                            imageVector = Icons.Filled.CheckCircle,
                            contentDescription = AppStrings.tr(lang, "অডিও ডাউনলোড করা আছে", "Audio Downloaded"),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .padding(horizontal = 11.dp)
                                .size(20.dp)
                        )
                    }
                    else -> {
                        IconButton(
                            onClick = onDownloadAudio,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = AppStrings.tr(lang, "অডিও ডাউনলোড করুন", "Download Audio"),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkedAyahCard(
    ayah: AyahItem,
    onOpenSurah: () -> Unit,
    onRemoveBookmark: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val surahMeta = SurahCatalog.all114Surahs.firstOrNull { it.number == ayah.surahNumber }
    val surahName = if (lang == AppLanguage.BANGLA && surahMeta != null) {
        surahMeta.banglaName
    } else {
        ayah.surahEnglishName
    }

    AdaptiveDesignSurface(
        onClick = onOpenSurah,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        tone = SurfaceTone.BASE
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
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = AppStrings.digits(
                            "$surahName ${ayah.surahNumber}:${ayah.ayahNumberInSurah}",
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold).tabular(),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                IconButton(
                    onClick = onRemoveBookmark,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Bookmark,
                        contentDescription = AppStrings.tr(lang, "বুকমার্ক সরান", "Remove Bookmark"),
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            val arabicFontSp = LocalArabicFontSizeSp.current.coerceIn(20f, 40f)
            Text(
                text = ayah.arabicText,
                fontFamily = AmiriFontFamily,
                fontSize = arabicFontSp.sp,
                lineHeight = (arabicFontSp * 1.68f).sp,
                textAlign = TextAlign.End,
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = ayah.displayTranslation(lang),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyBookmarksView() {
    val lang = LocalAppLanguage.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        AdaptiveDesignSurface(
            shape = RoundedCornerShape(28.dp),
            tone = SurfaceTone.BASE,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkBorder,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Text(
                    text = AppStrings.tr(lang, "কোনো বুকমার্ক করা আয়াত নেই", "No Bookmarked Ayahs Yet"),
                    style = MaterialTheme.typography.titleLarge,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = AppStrings.tr(
                        lang,
                        "যেকোনো সূরা খুলে বুকমার্ক আইকনে ট্যাপ করে প্রিয় আয়াত সংরক্ষণ করুন।",
                        "Open any Surah and tap the bookmark icon on verses you wish to revisit."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
