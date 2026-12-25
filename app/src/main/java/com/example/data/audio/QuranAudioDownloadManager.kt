package com.example.data.audio

import android.content.Context
import com.example.data.local.SurahCatalog
import com.example.data.repository.ProMuslimRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class ActiveAudioDownloadProgress(
    val currentSurahNumber: Int,
    val completedSurahs: Int,
    val totalSurahs: Int,
    val completedAyahsInSurah: Int,
    val totalAyahsInSurah: Int,
    val queuedSurahNumbers: Set<Int>
) {
    val overallFraction: Float
        get() {
            if (totalSurahs <= 0) return 0f
            val inSurah = if (totalAyahsInSurah > 0) {
                completedAyahsInSurah.toFloat() / totalAyahsInSurah.toFloat()
            } else 0f
            return ((completedSurahs + inSurah) / totalSurahs.toFloat()).coerceIn(0f, 1f)
        }
}

data class QuranAudioDownloadState(
    val downloadedSurahs: Set<Int> = emptySet(),
    val surahBytesMap: Map<Int, Long> = emptyMap(),
    val totalDownloadedBytes: Long = 0L,
    val activeDownload: ActiveAudioDownloadProgress? = null,
    val errorMessage: String? = null
) {
    val isDownloading: Boolean get() = activeDownload != null
}

/**
 * Manages permanent offline MP3 downloads of Qur'an recitation audio (Mishary Alafasy)
 * inside `filesDir/quran_audio/surah_{number}/{globalAyahNumber}.mp3`.
 *
 * Downloads atomically via `.tmp` files so partial/corrupt clips are never played.
 */
class QuranAudioDownloadManager(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val _state = MutableStateFlow(QuranAudioDownloadState())
    val state: StateFlow<QuranAudioDownloadState> = _state.asStateFlow()

    private val pendingQueue = ArrayDeque<Int>()
    private val queueLock = Any()
    private var downloadJob: Job? = null

    fun refreshLocalInventory() {
        scope.launch {
            val root = audioRootDir(appContext)
            if (!root.exists()) {
                _state.value = _state.value.copy(
                    downloadedSurahs = emptySet(),
                    surahBytesMap = emptyMap(),
                    totalDownloadedBytes = 0L
                )
                return@launch
            }
            val completeSet = mutableSetOf<Int>()
            val bytesMap = mutableMapOf<Int, Long>()
            var totalBytes = 0L

            for (surah in SurahCatalog.all114Surahs) {
                val range = SurahCatalog.globalAyahRangeForSurah(surah.number)
                if (range.isEmpty()) continue
                val dir = surahDir(appContext, surah.number)
                if (!dir.exists()) continue

                var surahBytes = 0L
                var allPresent = true
                for (globalAyah in range) {
                    val file = File(dir, "$globalAyah.mp3")
                    if (file.exists() && file.length() > MIN_VALID_MP3_BYTES) {
                        surahBytes += file.length()
                    } else {
                        allPresent = false
                    }
                }
                if (surahBytes > 0L) {
                    bytesMap[surah.number] = surahBytes
                    totalBytes += surahBytes
                }
                if (allPresent) {
                    completeSet.add(surah.number)
                }
            }

            _state.value = _state.value.copy(
                downloadedSurahs = completeSet,
                surahBytesMap = bytesMap,
                totalDownloadedBytes = totalBytes
            )
        }
    }

    fun downloadSingleSurah(surahNumber: Int) {
        downloadSurahs(listOf(surahNumber))
    }

    fun downloadSurahs(surahNumbers: List<Int>) {
        val currentComplete = _state.value.downloadedSurahs
        val toAdd = surahNumbers
            .distinct()
            .filter { it in 1..114 && it !in currentComplete }
        if (toAdd.isEmpty()) return

        synchronized(queueLock) {
            for (s in toAdd) {
                if (s !in pendingQueue) pendingQueue.addLast(s)
            }
            val active = _state.value.activeDownload
            if (downloadJob?.isActive == true && active != null) {
                val mergedQueued = active.queuedSurahNumbers + toAdd
                _state.value = _state.value.copy(
                    errorMessage = null,
                    activeDownload = active.copy(
                        totalSurahs = active.completedSurahs + mergedQueued.size,
                        queuedSurahNumbers = mergedQueued
                    )
                )
                return
            }

            val initialQueued = pendingQueue.toSet()
            _state.value = _state.value.copy(
                errorMessage = null,
                activeDownload = ActiveAudioDownloadProgress(
                    currentSurahNumber = pendingQueue.first(),
                    completedSurahs = 0,
                    totalSurahs = initialQueued.size,
                    completedAyahsInSurah = 0,
                    totalAyahsInSurah = SurahCatalog.globalAyahRangeForSurah(pendingQueue.first()).count(),
                    queuedSurahNumbers = initialQueued
                )
            )
            downloadJob = scope.launch { runDownloadQueue() }
        }
    }

    fun cancelDownloads() {
        synchronized(queueLock) {
            pendingQueue.clear()
            downloadJob?.cancel()
            downloadJob = null
        }
        _state.value = _state.value.copy(activeDownload = null)
        refreshLocalInventory()
    }

    fun deleteSurahAudio(surahNumber: Int) {
        if (surahNumber !in 1..114) return
        synchronized(queueLock) {
            pendingQueue.remove(surahNumber)
        }
        scope.launch {
            runCatching {
                val dir = surahDir(appContext, surahNumber)
                if (dir.exists()) dir.deleteRecursively()
            }
            val current = _state.value
            val removedBytes = current.surahBytesMap[surahNumber] ?: 0L
            _state.value = current.copy(
                downloadedSurahs = current.downloadedSurahs - surahNumber,
                surahBytesMap = current.surahBytesMap - surahNumber,
                totalDownloadedBytes = (current.totalDownloadedBytes - removedBytes).coerceAtLeast(0L)
            )
        }
    }

    fun deleteAllAudio() {
        cancelDownloads()
        scope.launch {
            runCatching {
                val root = audioRootDir(appContext)
                if (root.exists()) root.deleteRecursively()
            }
            _state.value = _state.value.copy(
                downloadedSurahs = emptySet(),
                surahBytesMap = emptyMap(),
                totalDownloadedBytes = 0L,
                errorMessage = null
            )
        }
    }

    fun clearError() {
        _state.value = _state.value.copy(errorMessage = null)
    }

    private suspend fun runDownloadQueue() {
        var completedSurahs = 0
        try {
            while (scope.isActive) {
                val surahNum: Int
                val queuedSnapshot: Set<Int>
                synchronized(queueLock) {
                    if (pendingQueue.isEmpty()) {
                        _state.value = _state.value.copy(activeDownload = null)
                        return
                    }
                    surahNum = pendingQueue.first()
                    queuedSnapshot = pendingQueue.toSet()
                }

                val range = SurahCatalog.globalAyahRangeForSurah(surahNum)
                if (range.isEmpty()) {
                    synchronized(queueLock) { pendingQueue.remove(surahNum) }
                    continue
                }

                val dir = surahDir(appContext, surahNum).apply {
                    if (!exists()) mkdirs()
                }
                val totalAyahs = range.count()
                var completedAyahs = 0
                var surahBytes = 0L

                val totalBatchSurahs = completedSurahs + queuedSnapshot.size
                _state.value = _state.value.copy(
                    activeDownload = ActiveAudioDownloadProgress(
                        currentSurahNumber = surahNum,
                        completedSurahs = completedSurahs,
                        totalSurahs = totalBatchSurahs,
                        completedAyahsInSurah = 0,
                        totalAyahsInSurah = totalAyahs,
                        queuedSurahNumbers = queuedSnapshot
                    )
                )

                for (globalAyah in range) {
                    if (!scope.isActive) throw CancellationException()
                    val destFile = File(dir, "$globalAyah.mp3")
                    if (destFile.exists() && destFile.length() > MIN_VALID_MP3_BYTES) {
                        surahBytes += destFile.length()
                        completedAyahs++
                        publishAyahProgress(surahNum, completedSurahs, completedAyahs, totalAyahs)
                        continue
                    }

                    val url = ProMuslimRepository.sanitizeQuranAudioUrl(null, globalAyah)
                    val tmpFile = File(dir, "$globalAyah.mp3.tmp")
                    try {
                        downloadSingleAyahAtomic(url, tmpFile, destFile)
                        surahBytes += destFile.length()
                        completedAyahs++
                        publishAyahProgress(surahNum, completedSurahs, completedAyahs, totalAyahs)
                    } catch (ce: CancellationException) {
                        runCatching { if (tmpFile.exists()) tmpFile.delete() }
                        throw ce
                    } catch (_: Exception) {
                        runCatching { if (tmpFile.exists()) tmpFile.delete() }
                        synchronized(queueLock) { pendingQueue.clear() }
                        _state.value = _state.value.copy(
                            activeDownload = null,
                            errorMessage = "Download paused — check your internet connection and retry."
                        )
                        refreshLocalInventory()
                        return
                    }
                }

                // Mark Surah complete
                completedSurahs++
                synchronized(queueLock) {
                    pendingQueue.remove(surahNum)
                }
                val cur = _state.value
                val prevBytes = cur.surahBytesMap[surahNum] ?: 0L
                val nextMap = cur.surahBytesMap + (surahNum to surahBytes)
                _state.value = cur.copy(
                    downloadedSurahs = cur.downloadedSurahs + surahNum,
                    surahBytesMap = nextMap,
                    totalDownloadedBytes = (cur.totalDownloadedBytes - prevBytes + surahBytes).coerceAtLeast(0L)
                )
            }
        } catch (_: CancellationException) {
            _state.value = _state.value.copy(activeDownload = null)
        } finally {
            synchronized(queueLock) {
                if (pendingQueue.isEmpty()) {
                    downloadJob = null
                }
            }
        }
    }

    private fun publishAyahProgress(
        surahNum: Int,
        completedSurahs: Int,
        completedAyahs: Int,
        totalAyahs: Int
    ) {
        val queuedSnapshot = synchronized(queueLock) { pendingQueue.toSet() }
        _state.value = _state.value.copy(
            activeDownload = ActiveAudioDownloadProgress(
                currentSurahNumber = surahNum,
                completedSurahs = completedSurahs,
                totalSurahs = (completedSurahs + queuedSnapshot.size).coerceAtLeast(1),
                completedAyahsInSurah = completedAyahs,
                totalAyahsInSurah = totalAyahs,
                queuedSurahNumbers = queuedSnapshot
            )
        )
    }

    private fun downloadSingleAyahAtomic(url: String, tmpFile: File, destFile: File) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "ProMuslim/2.0 (Android; OfflineAudio)")
            .build()
        httpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                error("HTTP ${response.code}")
            }
            val body = response.body ?: error("Empty body")
            body.byteStream().use { input ->
                FileOutputStream(tmpFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var read = input.read(buffer)
                    while (read >= 0) {
                        output.write(buffer, 0, read)
                        read = input.read(buffer)
                    }
                    output.flush()
                }
            }
        }
        if (tmpFile.length() <= MIN_VALID_MP3_BYTES) {
            tmpFile.delete()
            error("Truncated MP3 file")
        }
        if (destFile.exists()) destFile.delete()
        if (!tmpFile.renameTo(destFile)) {
            tmpFile.copyTo(destFile, overwrite = true)
            tmpFile.delete()
        }
    }

    companion object {
        private const val AUDIO_ROOT_DIR = "quran_audio"
        private const val MIN_VALID_MP3_BYTES = 512L

        fun audioRootDir(context: Context): File =
            File(context.applicationContext.filesDir, AUDIO_ROOT_DIR)

        fun surahDir(context: Context, surahNumber: Int): File =
            File(audioRootDir(context), "surah_$surahNumber")

        fun getLocalAyahFileIfAvailable(
            context: Context,
            surahNumber: Int,
            globalAyahNumber: Int
        ): File? {
            if (surahNumber !in 1..114 || globalAyahNumber !in 1..6236) return null
            val f = File(surahDir(context, surahNumber), "$globalAyahNumber.mp3")
            return if (f.exists() && f.length() > MIN_VALID_MP3_BYTES) f else null
        }

        fun formatMegabytes(bytes: Long): String {
            if (bytes <= 0L) return "0 MB"
            val mb = bytes / (1024.0 * 1024.0)
            return if (mb < 0.1) "<0.1 MB" else String.format(java.util.Locale.US, "%.1f MB", mb)
        }
    }
}
