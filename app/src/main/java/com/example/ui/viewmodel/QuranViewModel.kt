package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.AppContainer
import com.example.data.audio.AudioPlaybackState
import com.example.data.audio.QuranAudioDownloadManager
import com.example.data.audio.QuranAudioDownloadState
import com.example.data.audio.QuranAudioPlayer
import com.example.data.local.SurahCatalog
import com.example.data.local.UserPreferencesRepository
import com.example.data.repository.ProMuslimRepository
import com.example.domain.localization.AppStrings
import com.example.domain.model.AppLanguage
import com.example.domain.model.AyahItem
import com.example.domain.model.LastReadProgress
import com.example.domain.model.SurahSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface SurahReaderState {
    data object Idle : SurahReaderState
    data class Loading(val surah: SurahSummary) : SurahReaderState
    data class Ready(
        val surah: SurahSummary,
        val ayahs: List<AyahItem>,
        val initialAyahNumber: Int = 1
    ) : SurahReaderState
    data class Error(val surah: SurahSummary, val message: String) : SurahReaderState
}

data class QuranUiState(
    val searchQuery: String = "",
    val selectedTabIndex: Int = 0,
    val filteredSurahs: List<SurahSummary> = emptyList(),
    val bookmarkedAyahs: List<AyahItem> = emptyList(),
    val lastRead: LastReadProgress = LastReadProgress(1, "Al-Fatihah", "الفاتحة", 1),
    val arabicFontSizeSp: Float = 28f,
    val readerState: SurahReaderState = SurahReaderState.Idle,
    val audioState: AudioPlaybackState = AudioPlaybackState(),
    val audioDownloadState: QuranAudioDownloadState = QuranAudioDownloadState()
)

@OptIn(ExperimentalCoroutinesApi::class)
class QuranViewModel(
    private val repository: ProMuslimRepository,
    private val prefs: UserPreferencesRepository,
    private val audioPlayer: QuranAudioPlayer,
    private val audioDownloadManager: QuranAudioDownloadManager? = null
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    private val _selectedTabIndex = MutableStateFlow(0)
    private val _activeSurahNumber = MutableStateFlow<Int?>(null)
    private val _targetAyahNumber = MutableStateFlow(1)
    private val _isFetchingRemote = MutableStateFlow(false)
    private val _hasRemoteError = MutableStateFlow(false)
    private var fetchSurahJob: Job? = null

    private val activeAyahsFlow = _activeSurahNumber.flatMapLatest { surahNum ->
        if (surahNum == null) flowOf(emptyList()) else repository.observeAyahsForSurah(surahNum)
    }

    private val downloadStateFlow = audioDownloadManager?.state ?: flowOf(QuranAudioDownloadState())

    val uiState: StateFlow<QuranUiState> = combine(
        repository.observeAllSurahs(),
        repository.observeBookmarkedAyahs(),
        prefs.settingsFlow,
        combine(audioPlayer.playbackState, downloadStateFlow) { play, dl -> play to dl },
        combine(
            _searchQuery,
            _selectedTabIndex,
            _activeSurahNumber,
            activeAyahsFlow,
            combine(_isFetchingRemote, _hasRemoteError, _targetAyahNumber) { f, e, targetAyah ->
                Triple(f, e, targetAyah)
            }
        ) { q, tab, activeNum, ayahs, (fetching, err, targetAyah) ->
            ReaderOverlay(q, tab, activeNum, ayahs, fetching, err, targetAyah)
        }
    ) { allSurahs, bookmarks, settings, (audio, downloadState), overlay ->
        val query = overlay.query.trim()
        val asciiQuery = AppStrings.toAsciiDigits(query)
        val filtered = if (query.isEmpty()) {
            allSurahs
        } else {
            allSurahs.filter { s ->
                s.englishName.contains(query, ignoreCase = true) ||
                    s.englishTranslation.contains(query, ignoreCase = true) ||
                    s.banglaName.contains(query) ||
                    s.banglaMeaning.contains(query) ||
                    s.arabicName.contains(query) ||
                    s.number.toString() == asciiQuery
            }
        }

        val activeSurah = overlay.activeSurahNumber?.let { num ->
            allSurahs.firstOrNull { it.number == num }
                ?: SurahCatalog.all114Surahs.firstOrNull { it.number == num }?.let {
                    SurahSummary(
                        it.number,
                        it.arabicName,
                        it.englishName,
                        it.englishTranslation,
                        it.banglaName,
                        it.banglaMeaning,
                        it.revelationType,
                        it.ayahCount
                    )
                }
        }

        val errorMsg = if (settings.appLanguage == AppLanguage.BANGLA) {
            "অফলাইন বা সূরার আয়াত ডাউনলোড করা যায়নি। ইন্টারনেট সংযোগ দিয়ে আবার চেষ্টা করুন।"
        } else {
            "Unable to download Surah verses right now. Check your internet connection and retry."
        }

        val readerState = when {
            activeSurah == null -> SurahReaderState.Idle
            overlay.ayahs.isNotEmpty() -> SurahReaderState.Ready(
                surah = activeSurah,
                ayahs = overlay.ayahs,
                initialAyahNumber = overlay.targetAyahNumber
            )
            overlay.fetching -> SurahReaderState.Loading(activeSurah)
            overlay.hasError -> SurahReaderState.Error(activeSurah, errorMsg)
            else -> SurahReaderState.Loading(activeSurah)
        }

        QuranUiState(
            searchQuery = overlay.query,
            selectedTabIndex = overlay.tabIndex,
            filteredSurahs = filtered,
            bookmarkedAyahs = bookmarks,
            lastRead = settings.lastRead,
            arabicFontSizeSp = settings.arabicFontSizeSp,
            readerState = readerState,
            audioState = audio,
            audioDownloadState = downloadState
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = QuranUiState()
    )

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun selectDirectoryTab(index: Int) {
        _selectedTabIndex.value = index
    }

    fun openSurah(surahNumber: Int, initialAyahToRecord: Int = 1) {
        val safeAyah = initialAyahToRecord.coerceAtLeast(1)
        _activeSurahNumber.value = surahNumber
        _targetAyahNumber.value = safeAyah
        _hasRemoteError.value = false

        val meta = SurahCatalog.all114Surahs.firstOrNull { it.number == surahNumber }
        if (meta != null) {
            viewModelScope.launch {
                prefs.saveLastRead(
                    surahNumber = surahNumber,
                    englishName = meta.englishName,
                    arabicName = meta.arabicName,
                    ayahNumber = safeAyah
                )
            }
        }

        loadSurahRemoteIfNeeded(surahNumber, forceRefresh = false)
    }

    fun retryLoadCurrentSurah() {
        val num = _activeSurahNumber.value ?: return
        loadSurahRemoteIfNeeded(num, forceRefresh = true)
    }

    private fun loadSurahRemoteIfNeeded(surahNumber: Int, forceRefresh: Boolean) {
        fetchSurahJob?.cancel()
        fetchSurahJob = viewModelScope.launch {
            _isFetchingRemote.value = true
            _hasRemoteError.value = false
            val result = repository.fetchAndCacheSurahIfNeeded(surahNumber, forceRefresh)
            if (_activeSurahNumber.value == surahNumber) {
                if (result.isFailure) {
                    _hasRemoteError.value = true
                }
                _isFetchingRemote.value = false
            }
        }
    }

    fun closeSurahReader() {
        fetchSurahJob?.cancel()
        fetchSurahJob = null
        _activeSurahNumber.value = null
        _targetAyahNumber.value = 1
        _isFetchingRemote.value = false
        _hasRemoteError.value = false
    }

    fun toggleBookmark(ayah: AyahItem) {
        viewModelScope.launch {
            repository.toggleAyahBookmark(ayah.surahNumber, ayah.ayahNumberInSurah, ayah.isBookmarked)
            prefs.saveLastRead(
                surahNumber = ayah.surahNumber,
                englishName = ayah.surahEnglishName,
                arabicName = ayah.surahArabicName,
                ayahNumber = ayah.ayahNumberInSurah
            )
        }
    }

    fun markLastReadAyah(ayah: AyahItem) {
        viewModelScope.launch {
            prefs.saveLastRead(
                surahNumber = ayah.surahNumber,
                englishName = ayah.surahEnglishName,
                arabicName = ayah.surahArabicName,
                ayahNumber = ayah.ayahNumberInSurah
            )
        }
    }

    fun adjustArabicFontSize(deltaSp: Float) {
        viewModelScope.launch {
            prefs.adjustArabicFontSize(deltaSp)
        }
    }

    fun playSingleAyah(ayah: AyahItem) {
        markLastReadAyah(ayah)
        audioPlayer.playSingleAyah(ayah)
    }

    fun playEntireSurah(ayahs: List<AyahItem>, startIndex: Int = 0) {
        audioPlayer.playSurahFrom(ayahs, startIndex)
    }

    fun togglePauseResumeAudio() {
        audioPlayer.togglePauseResume()
    }

    fun skipNextAyah() {
        audioPlayer.skipNext()
    }

    fun skipPreviousAyah() {
        audioPlayer.skipPrevious()
    }

    fun stopAudio() {
        audioPlayer.stop()
    }

    fun downloadSurahs(surahNumbers: List<Int>) {
        audioDownloadManager?.downloadSurahs(surahNumbers)
    }

    fun downloadSingleSurah(surahNumber: Int) {
        audioDownloadManager?.downloadSingleSurah(surahNumber)
    }

    fun cancelAudioDownloads() {
        audioDownloadManager?.cancelDownloads()
    }

    fun deleteSurahAudio(surahNumber: Int) {
        audioDownloadManager?.deleteSurahAudio(surahNumber)
    }

    fun deleteAllSurahAudio() {
        audioDownloadManager?.deleteAllAudio()
    }

    fun clearAudioDownloadError() {
        audioDownloadManager?.clearError()
    }

    private data class ReaderOverlay(
        val query: String,
        val tabIndex: Int,
        val activeSurahNumber: Int?,
        val ayahs: List<AyahItem>,
        val fetching: Boolean,
        val hasError: Boolean,
        val targetAyahNumber: Int
    )

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return QuranViewModel(
                        repository = container.repository,
                        prefs = container.preferencesRepository,
                        audioPlayer = container.quranAudioPlayer,
                        audioDownloadManager = container.quranAudioDownloadManager
                    ) as T
                }
            }
    }
}
