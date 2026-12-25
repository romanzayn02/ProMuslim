package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.StopCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.audio.QuranAudioDownloadManager
import com.example.data.audio.QuranAudioDownloadState
import com.example.data.local.SurahCatalog
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.ui.theme.AdaptiveLoadingIndicator
import com.example.ui.theme.AdaptiveSearchField
import com.example.ui.theme.AdaptiveSheetCloseButton
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalUseBanglaDigits
import com.example.ui.theme.adaptiveSheetContainerColor
import com.example.ui.theme.tabular

/**
 * Bottom sheet allowing users to permanently download recitation audio (Mishary Alafasy)
 * for all 114 Surahs, quick presets (Salah Surahs / Juz Amma), or any custom selection.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuranAudioDownloadsSheet(
    downloadState: QuranAudioDownloadState,
    onDownloadSurahs: (List<Int>) -> Unit,
    onDownloadSingleSurah: (Int) -> Unit,
    onCancelDownloads: () -> Unit,
    onDeleteSurah: (Int) -> Unit,
    onDeleteAll: () -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val useBnDigits = LocalUseBanglaDigits.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedSurahs by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var confirmDownloadAll by remember { mutableStateOf(false) }

    val filteredSurahs = remember(searchQuery) {
        val q = searchQuery.trim()
        val asciiQ = AppStrings.toAsciiDigits(q)
        if (q.isEmpty()) {
            SurahCatalog.all114Surahs
        } else {
            SurahCatalog.all114Surahs.filter { s ->
                s.englishName.contains(q, ignoreCase = true) ||
                    s.banglaName.contains(q) ||
                    s.englishTranslation.contains(q, ignoreCase = true) ||
                    s.banglaMeaning.contains(q) ||
                    s.number.toString() == asciiQ
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = adaptiveSheetContainerColor(),
        modifier = Modifier.testTag("quran_audio_downloads_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = AppStrings.tr(lang, "অফলাইন কুরআন অডিও ম্যানেজার", "Offline Audio Manager"),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "ডাউনলোড: ${downloadState.downloadedSurahs.size}/১১৪ সূরা • ${
                                    QuranAudioDownloadManager.formatMegabytes(downloadState.totalDownloadedBytes)
                                }",
                                "Downloaded: ${downloadState.downloadedSurahs.size}/114 Surahs • ${
                                    QuranAudioDownloadManager.formatMegabytes(downloadState.totalDownloadedBytes)
                                }"
                            ),
                            useBnDigits
                        ),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (downloadState.downloadedSurahs.isNotEmpty() || downloadState.totalDownloadedBytes > 0L) {
                    TextButton(
                        onClick = onDeleteAll,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text(AppStrings.tr(lang, "সব মুছুন", "Clear All"))
                    }
                }
                AdaptiveSheetCloseButton(onClick = onDismiss)
            }

            // Error banner
            if (!downloadState.errorMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = downloadState.errorMessage,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearError) {
                            Text(AppStrings.tr(lang, "ঠিক আছে", "OK"))
                        }
                    }
                }
            }

            // Live Progress Banner
            val active = downloadState.activeDownload
            if (active != null) {
                val activeSurahMeta = SurahCatalog.all114Surahs.firstOrNull { it.number == active.currentSurahNumber }
                val activeName = if (lang == AppLanguage.BANGLA && activeSurahMeta != null) {
                    activeSurahMeta.banglaName
                } else {
                    activeSurahMeta?.englishName ?: "Surah ${active.currentSurahNumber}"
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = AppStrings.tr(lang, "ডাউনলোড চলছে: $activeName", "Downloading: $activeName"),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = AppStrings.digits(
                                        AppStrings.tr(
                                            lang,
                                            "সূরা ${active.completedSurahs + 1}/${active.totalSurahs} • আয়াত ${active.completedAyahsInSurah}/${active.totalAyahsInSurah}",
                                            "Surah ${active.completedSurahs + 1}/${active.totalSurahs} • Ayah ${active.completedAyahsInSurah}/${active.totalAyahsInSurah}"
                                        ),
                                        useBnDigits
                                    ),
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(
                                onClick = onCancelDownloads,
                                shape = RoundedCornerShape(50),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Outlined.StopCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(AppStrings.tr(lang, "থামান", "Cancel"))
                            }
                        }
                        LinearProgressIndicator(
                            progress = { active.overallFraction },
                            strokeCap = StrokeCap.Round,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                        )
                    }
                }
            }

            // Quick Preset Packs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = { onDownloadSurahs(SurahCatalog.salahSurahNumbers) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("download_pack_salah")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = AppStrings.tr(lang, "নামাজের ১৬ সূরা", "Salah Surahs"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = AppStrings.digits(AppStrings.tr(lang, "~৫ MB", "~5 MB"), useBnDigits),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                FilledTonalButton(
                    onClick = { onDownloadSurahs(SurahCatalog.juzAmmaSurahNumbers) },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("download_pack_juz_amma")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = AppStrings.tr(lang, "পারা ৩০", "Juz Amma"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = AppStrings.digits(AppStrings.tr(lang, "~৪০ MB", "~40 MB"), useBnDigits),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }

                OutlinedButton(
                    onClick = { confirmDownloadAll = !confirmDownloadAll },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("download_pack_all")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = AppStrings.tr(lang, "সব ১১৪ সূরা", "All 114"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1
                        )
                        Text(
                            text = AppStrings.digits(AppStrings.tr(lang, "~৬০০ MB", "~600 MB"), useBnDigits),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            if (confirmDownloadAll) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = AppStrings.tr(
                                lang,
                                "সব ১১৪টি সূরার অডিও (~৬০০ MB) ডাউনলোড হবে — Wi-Fi ব্যবহার করার পরামর্শ দেওয়া হচ্ছে।",
                                "Downloads all 114 Surahs (~600 MB). Wi-Fi is recommended."
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                confirmDownloadAll = false
                                onDownloadSurahs((1..114).toList())
                            },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(AppStrings.tr(lang, "শুরু করুন", "Start"))
                        }
                    }
                }
            }

            // Search
            AdaptiveSearchField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = AppStrings.tr(lang, "সূরা খুঁজে সিলেক্ট করুন...", "Search Surahs to select..."),
                testTagName = "audio_download_search_input"
            )

            // Multi-select Surah List
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 310.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(filteredSurahs, key = { it.number }) { surah ->
                    val isDownloaded = surah.number in downloadState.downloadedSurahs
                    val isQueued = active != null && surah.number in active.queuedSurahNumbers
                    val isChecked = surah.number in selectedSurahs
                    val sizeBytes = downloadState.surahBytesMap[surah.number] ?: 0L

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !isDownloaded) {
                                selectedSurahs = if (isChecked) selectedSurahs - surah.number else selectedSurahs + surah.number
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isDownloaded) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier
                                        .padding(horizontal = 10.dp)
                                        .size(22.dp)
                                )
                            } else {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedSurahs = if (checked) selectedSurahs + surah.number else selectedSurahs - surah.number
                                    }
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${AppStrings.number(surah.number, useBnDigits)}. ${
                                        if (lang == AppLanguage.BANGLA) surah.banglaName else surah.englishName
                                    }",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                val detail = if (isDownloaded && sizeBytes > 0L) {
                                    AppStrings.digits(
                                        "${AppStrings.tr(lang, "অফলাইনে প্রস্তুত", "Offline ready")} • ${QuranAudioDownloadManager.formatMegabytes(sizeBytes)}",
                                        useBnDigits
                                    )
                                } else {
                                    AppStrings.digits(
                                        "${surah.ayahCount} ${AppStrings.tr(lang, "আয়াত", "ayahs")}",
                                        useBnDigits
                                    )
                                }
                                Text(
                                    text = detail,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            when {
                                isQueued -> AdaptiveLoadingIndicator(modifier = Modifier.padding(end = 10.dp).size(18.dp))
                                isDownloaded -> IconButton(onClick = { onDeleteSurah(surah.number) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = AppStrings.tr(lang, "মুছুন", "Delete"),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                                else -> IconButton(onClick = { onDownloadSingleSurah(surah.number) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Download,
                                        contentDescription = AppStrings.tr(lang, "ডাউনলোড", "Download"),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Selected Download Action
            if (selectedSurahs.isNotEmpty()) {
                Button(
                    onClick = {
                        val batch = selectedSurahs.sorted()
                        selectedSurahs = emptySet()
                        onDownloadSurahs(batch)
                    },
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("download_selected_surahs_button")
                ) {
                    Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppStrings.digits(
                            AppStrings.tr(
                                lang,
                                "নির্বাচিত ${selectedSurahs.size}টি সূরা ডাউনলোড করুন",
                                "Download ${selectedSurahs.size} Selected Surahs"
                            ),
                            useBnDigits
                        ),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
