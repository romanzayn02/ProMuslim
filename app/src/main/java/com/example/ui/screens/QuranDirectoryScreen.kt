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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.ui.theme.AdaptiveDesignSurface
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
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val designStyle = LocalDesignStyle.current
    val isLiquidGlass = designStyle == DesignStyle.LIQUID_GLASS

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

            Text(
                text = AppStrings.tr(lang, "আল-কুরআনুল কারীম", "The Noble Qur'an"),
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = AppStrings.tr(
                    lang,
                    "উসমানী লিপি • বাংলা ও ইংরেজি অনুবাদ • মিশারি আল-আফাসি তিলাওয়াত",
                    "Uthmani Script • Bangla & English Translation • Mishary Alafasy Audio"
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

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
                    AppStrings.tr(lang, "১১৪ সূরা", "114 Surahs"),
                    "${AppStrings.tr(lang, "বুকমার্ককৃত আয়াত", "Bookmarked")} ($bookmarkCountStr)"
                ),
                selectedIndex = state.selectedTabIndex,
                onSelect = onSelectTab,
                testTagPrefix = "quran_tab"
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (state.selectedTabIndex == 0) {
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
                        SurahListItemCard(
                            surah = surah,
                            onClick = { onOpenSurah(surah.number, 1) }
                        )
                    }
                }
            } else {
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

@Composable
private fun SurahListItemCard(
    surah: SurahSummary,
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
                .padding(horizontal = 14.dp, vertical = 13.dp),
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

            Text(
                text = surah.arabicName,
                fontFamily = AmiriFontFamily,
                fontSize = 24.sp,
                color = MaterialTheme.colorScheme.primary
            )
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
