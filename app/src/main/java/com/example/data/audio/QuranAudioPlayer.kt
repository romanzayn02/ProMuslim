package com.example.data.audio

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.domain.model.AyahItem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class AudioPlaybackState(
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val activeSurahNumber: Int? = null,
    val activeSurahName: String = "",
    val activeSurahArabicName: String = "",
    val activeAyahNumber: Int? = null,
    val totalAyahsInQueue: Int = 0,
    val canSkipPrevious: Boolean = false,
    val canSkipNext: Boolean = false,
    val crossfadeDurationMs: Int = 0,
    val errorMessage: String? = null
) {
    val hasActiveSession: Boolean
        get() = activeSurahNumber != null && activeAyahNumber != null
}

/**
 * Media3 ExoPlayer Qur'an Audio Engine with Gapless Buffering & Optional Equal-Power Crossfade:
 *
 * - Default (crossfadeMs == 0): Uses a single ExoPlayer playlist queued with all Ayah MediaItems,
 *   backed by OkHttp + persistent Media3 SimpleCache (128MB LRU) and aggressive forward buffering.
 *   ExoPlayer natively decodes consecutive tracks sample-accurately with zero inter-verse gap.
 *
 * - Crossfade Mode (crossfadeMs in 150..800): Uses a synchronized dual-deck ExoPlayer setup
 *   (activeDeck + standbyDeck). The standby deck pre-buffers verse N+1 ahead of time, starts
 *   playing at `duration - crossfadeMs`, and blends via an equal-power cosine volume envelope
 *   (`cos(t * pi/2)` fade-out, `sin(t * pi/2)` fade-in) at 60Hz before promoting standby -> active.
 *
 * - Syncs cleanly with [QuranAudioPlaybackService] for lock-screen & notification shade controls.
 */
@OptIn(UnstableApi::class)
class QuranAudioPlayer(
    context: Context? = null
) {
    private val appContext: Context? = context?.applicationContext
    private val mainHandler by lazy { Handler(Looper.getMainLooper()) }
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    private val mediaCache: SimpleCache? by lazy {
        val ctx = appContext ?: return@lazy null
        runCatching {
            val cacheFolder = File(ctx.cacheDir, "quran_media3_cache").apply {
                if (!exists()) mkdirs()
            }
            val evictor = LeastRecentlyUsedCacheEvictor(128L * 1024L * 1024L)
            val dbProvider = StandaloneDatabaseProvider(ctx)
            SimpleCache(cacheFolder, evictor, dbProvider)
        }.getOrNull()
    }

    private val dataSourceFactory: DataSource.Factory by lazy {
        val upstream = OkHttpDataSource.Factory(httpClient)
            .setUserAgent("ProMuslim/2.0 (Android; Media3)")
        val cache = mediaCache
        val networkFactory: DataSource.Factory = if (cache != null) {
            CacheDataSource.Factory()
                .setCache(cache)
                .setUpstreamDataSourceFactory(upstream)
                .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        } else {
            upstream
        }
        val ctx = appContext
        if (ctx != null) {
            DefaultDataSource.Factory(ctx, networkFactory)
        } else {
            networkFactory
        }
    }

    private val generationCounter = AtomicInteger(0)

    private val quranAudioAttributes: AudioAttributes by lazy {
        AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()
    }

    private var activePlayer: ExoPlayer? = null
    private var standbyPlayer: ExoPlayer? = null
    private var standbyListener: Player.Listener? = null
    private var standbyPreparedIndex: Int = -1
    private var standbyReady: Boolean = false
    private var isCrossfading: Boolean = false

    private var crossfadeMonitorJob: Job? = null
    private var activeCrossfadeRampJob: Job? = null

    private var currentQueue: List<AyahItem> = emptyList()
    private var currentIndex: Int = -1
    private var crossfadeDurationMs: Int = 0
    private var isDualDeckModeActive: Boolean = false

    private val _playbackState = MutableStateFlow(AudioPlaybackState())
    val playbackState: StateFlow<AudioPlaybackState> = _playbackState.asStateFlow()

    fun setCrossfadeDurationMs(durationMs: Int) {
        val clamped = durationMs.coerceIn(0, 800)
        runOnMain {
            val previous = crossfadeDurationMs
            crossfadeDurationMs = clamped
            _playbackState.value = _playbackState.value.copy(crossfadeDurationMs = clamped)

            // If a queue is currently active and mode switched between 0ms (gapless) and >0ms (crossfade),
            // cleanly preserve current verse & playback state when next transition happens.
            if (currentQueue.size > 1 && activePlayer != null && ((previous == 0) != (clamped == 0))) {
                val active = activePlayer
                val resumePos = active?.currentPosition?.coerceAtLeast(0L) ?: 0L
                val wasPlaying = active?.playWhenReady == true
                val idx = currentIndex.coerceIn(0, currentQueue.lastIndex)
                val gen = generationCounter.incrementAndGet()
                startQueueInternal(
                    queue = currentQueue,
                    startIndex = idx,
                    startPositionMs = resumePos,
                    playImmediately = wasPlaying,
                    generation = gen
                )
            }
        }
    }

    fun playSingleAyah(ayah: AyahItem) {
        runOnMain {
            val gen = generationCounter.incrementAndGet()
            startQueueInternal(
                queue = listOf(ayah),
                startIndex = 0,
                startPositionMs = 0L,
                playImmediately = true,
                generation = gen
            )
        }
    }

    fun playSurahFrom(ayahs: List<AyahItem>, startIndex: Int = 0) {
        if (ayahs.isEmpty()) return
        runOnMain {
            val gen = generationCounter.incrementAndGet()
            val safeIdx = startIndex.coerceIn(0, ayahs.lastIndex)
            startQueueInternal(
                queue = ayahs,
                startIndex = safeIdx,
                startPositionMs = 0L,
                playImmediately = true,
                generation = gen
            )
        }
    }

    fun togglePauseResume() {
        runOnMain {
            var player = activePlayer ?: return@runOnMain
            runCatching {
                if (isCrossfading || player.isPlaying || player.playWhenReady) {
                    if (isCrossfading && standbyPlayer != null) {
                        promoteStandbyImmediately(currentIndex, generationCounter.get())
                        player = activePlayer ?: player
                    }
                    player.pause()
                    standbyPlayer?.pause()
                    cancelCrossfadeJobs()
                    player.volume = 1f
                    _playbackState.value = _playbackState.value.copy(isPlaying = false, isBuffering = false)
                } else {
                    player.volume = 1f
                    player.play()
                    _playbackState.value = _playbackState.value.copy(isPlaying = true)
                    if (isDualDeckModeActive) {
                        startCrossfadeMonitor(generationCounter.get())
                    }
                }
                syncBackgroundService()
            }
        }
    }

    fun skipNext() {
        runOnMain {
            if (currentQueue.isEmpty() || currentIndex + 1 >= currentQueue.size) return@runOnMain
            if (!isDualDeckModeActive) {
                val player = activePlayer
                if (player != null && player.hasNextMediaItem()) {
                    player.seekToNextMediaItem()
                    player.playWhenReady = true
                    currentIndex = player.currentMediaItemIndex.coerceIn(0, currentQueue.lastIndex)
                    val item = currentQueue[currentIndex]
                    updateStateForItem(
                        item = item,
                        isPlaying = player.playbackState == Player.STATE_READY,
                        isBuffering = player.playbackState == Player.STATE_BUFFERING
                    )
                    syncBackgroundService()
                    prefetchAheadUrls(currentIndex + 1, generationCounter.get())
                    return@runOnMain
                }
            }

            val gen = generationCounter.incrementAndGet()
            val targetIdx = currentIndex + 1
            if (isDualDeckModeActive && standbyPlayer != null && standbyReady && standbyPreparedIndex == targetIdx) {
                promoteStandbyImmediately(targetIdx, gen)
            } else {
                startQueueInternal(
                    queue = currentQueue,
                    startIndex = targetIdx,
                    startPositionMs = 0L,
                    playImmediately = true,
                    generation = gen
                )
            }
        }
    }

    fun skipPrevious() {
        runOnMain {
            if (currentQueue.isEmpty() || currentIndex <= 0) return@runOnMain
            if (!isDualDeckModeActive) {
                val player = activePlayer
                if (player != null && player.hasPreviousMediaItem()) {
                    player.seekToPreviousMediaItem()
                    player.playWhenReady = true
                    currentIndex = player.currentMediaItemIndex.coerceIn(0, currentQueue.lastIndex)
                    val item = currentQueue[currentIndex]
                    updateStateForItem(
                        item = item,
                        isPlaying = player.playbackState == Player.STATE_READY,
                        isBuffering = player.playbackState == Player.STATE_BUFFERING
                    )
                    syncBackgroundService()
                    return@runOnMain
                }
            }

            val gen = generationCounter.incrementAndGet()
            startQueueInternal(
                queue = currentQueue,
                startIndex = currentIndex - 1,
                startPositionMs = 0L,
                playImmediately = true,
                generation = gen
            )
        }
    }

    fun stop() {
        runOnMain {
            generationCounter.incrementAndGet()
            cancelCrossfadeJobs()
            releaseAllPlayers()
            currentQueue = emptyList()
            currentIndex = -1
            isDualDeckModeActive = false
            _playbackState.value = AudioPlaybackState(crossfadeDurationMs = crossfadeDurationMs)
            stopBackgroundService()
        }
    }

    private fun startQueueInternal(
        queue: List<AyahItem>,
        startIndex: Int,
        startPositionMs: Long,
        playImmediately: Boolean,
        generation: Int
    ) {
        val ctx = appContext ?: return
        val item = queue.getOrNull(startIndex) ?: run {
            stop()
            return
        }

        cancelCrossfadeJobs()
        releaseAllPlayers()
        currentQueue = queue
        currentIndex = startIndex
        isDualDeckModeActive = crossfadeDurationMs > 0 && queue.size > 1

        updateStateForItem(item = item, isPlaying = false, isBuffering = true)
        syncBackgroundService()
        prefetchAheadUrls(startIndex + 1, generation)

        runCatching {
            val player = buildConfiguredExoPlayer(ctx, handleAudioFocus = true)
            activePlayer = player

            if (!isDualDeckModeActive) {
                // Single-deck native Media3 gapless playlist mode (zero latency between verses)
                val mediaItems = queue.map { buildMediaItem(it) }
                player.setMediaItems(mediaItems, startIndex, startPositionMs)
                player.addListener(createGaplessListener(player, generation))
                player.volume = 1f
                player.playWhenReady = playImmediately
                player.prepare()
            } else {
                // Dual-deck equal-power crossfade mode
                player.setMediaItem(buildMediaItem(item), startPositionMs)
                player.addListener(createDualDeckActiveListener(player, generation))
                player.volume = 1f
                player.playWhenReady = playImmediately
                player.prepare()
                prepareStandbyForIndex(startIndex + 1, generation)
                startCrossfadeMonitor(generation)
            }
        }.onFailure {
            releaseAllPlayers()
            _playbackState.value = AudioPlaybackState(
                crossfadeDurationMs = crossfadeDurationMs,
                errorMessage = "Audio playback unavailable right now."
            )
            stopBackgroundService()
        }
    }

    private fun createGaplessListener(player: ExoPlayer, generation: Int): Player.Listener {
        return object : Player.Listener {
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                val idx = player.currentMediaItemIndex
                val nextItem = currentQueue.getOrNull(idx) ?: return
                currentIndex = idx
                updateStateForItem(
                    item = nextItem,
                    isPlaying = player.isPlaying || player.playWhenReady,
                    isBuffering = player.playbackState == Player.STATE_BUFFERING
                )
                syncBackgroundService()
                prefetchAheadUrls(idx + 1, generation)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        val item = currentQueue.getOrNull(currentIndex) ?: return
                        updateStateForItem(item = item, isPlaying = false, isBuffering = true)
                        syncBackgroundService()
                    }
                    Player.STATE_READY -> {
                        val item = currentQueue.getOrNull(currentIndex) ?: return
                        updateStateForItem(
                            item = item,
                            isPlaying = player.playWhenReady,
                            isBuffering = false
                        )
                        syncBackgroundService()
                    }
                    Player.STATE_ENDED -> {
                        stop()
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                val item = currentQueue.getOrNull(currentIndex) ?: return
                if (player.playbackState == Player.STATE_READY) {
                    updateStateForItem(item = item, isPlaying = isPlaying, isBuffering = false)
                    syncBackgroundService()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                handlePlaybackError()
            }
        }
    }

    private fun createDualDeckActiveListener(player: ExoPlayer, generation: Int): Player.Listener {
        return object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                when (playbackState) {
                    Player.STATE_BUFFERING -> {
                        val item = currentQueue.getOrNull(currentIndex) ?: return
                        updateStateForItem(item = item, isPlaying = false, isBuffering = true)
                        syncBackgroundService()
                    }
                    Player.STATE_READY -> {
                        val item = currentQueue.getOrNull(currentIndex) ?: return
                        updateStateForItem(
                            item = item,
                            isPlaying = player.playWhenReady,
                            isBuffering = false
                        )
                        syncBackgroundService()
                        prepareStandbyForIndex(currentIndex + 1, generation)
                    }
                    Player.STATE_ENDED -> {
                        if (isCrossfading) return
                        val nextIdx = currentIndex + 1
                        if (nextIdx >= currentQueue.size) {
                            stop()
                        } else if (standbyPlayer != null && standbyReady && standbyPreparedIndex == nextIdx) {
                            promoteStandbyImmediately(nextIdx, generation)
                        } else {
                            startQueueInternal(
                                queue = currentQueue,
                                startIndex = nextIdx,
                                startPositionMs = 0L,
                                playImmediately = true,
                                generation = generation
                            )
                        }
                    }
                    Player.STATE_IDLE -> Unit
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                val item = currentQueue.getOrNull(currentIndex) ?: return
                if (player.playbackState == Player.STATE_READY && !isCrossfading) {
                    updateStateForItem(item = item, isPlaying = isPlaying, isBuffering = false)
                    syncBackgroundService()
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (generationCounter.get() != generation || activePlayer !== player) return
                handlePlaybackError()
            }
        }
    }

    private fun prepareStandbyForIndex(targetIndex: Int, generation: Int) {
        val ctx = appContext ?: return
        if (!isDualDeckModeActive || targetIndex >= currentQueue.size) return
        if (standbyPreparedIndex == targetIndex && standbyPlayer != null) return

        val nextItem = currentQueue[targetIndex]
        releaseStandbyPlayer()
        standbyPreparedIndex = targetIndex
        standbyReady = false

        runCatching {
            // Standby deck skips competing for audio focus until promoted; active deck holds focus.
            val deck = buildConfiguredExoPlayer(ctx, handleAudioFocus = false)
            deck.volume = 0f
            deck.playWhenReady = false
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (generationCounter.get() != generation || standbyPlayer !== deck) return
                    if (playbackState == Player.STATE_READY) {
                        standbyReady = true
                    }
                }

                override fun onPlayerError(error: PlaybackException) {
                    if (isCrossfading && standbyPlayer === deck) {
                        cancelCrossfadeRampOnly()
                        runCatching { activePlayer?.volume = 1f }
                    }
                    if (standbyPlayer === deck) {
                        releaseStandbyPlayer()
                    }
                }
            }
            standbyListener = listener
            deck.addListener(listener)
            deck.setMediaItem(buildMediaItem(nextItem))
            deck.prepare()
            standbyPlayer = deck
        }.onFailure {
            releaseStandbyPlayer()
        }
    }

    private fun startCrossfadeMonitor(generation: Int) {
        crossfadeMonitorJob?.cancel()
        crossfadeMonitorJob = mainScope.launch {
            while (isActive && generationCounter.get() == generation && isDualDeckModeActive) {
                val active = activePlayer
                val standby = standbyPlayer
                val fadeMs = crossfadeDurationMs.toLong()
                val nextIdx = currentIndex + 1

                if (
                    active != null &&
                    standby != null &&
                    !isCrossfading &&
                    fadeMs > 0L &&
                    active.isPlaying &&
                    standbyReady &&
                    standbyPreparedIndex == nextIdx &&
                    nextIdx < currentQueue.size
                ) {
                    val duration = active.duration
                    val pos = active.currentPosition
                    if (duration != C.TIME_UNSET && duration > fadeMs + 250L) {
                        val remaining = duration - pos
                        if (remaining in 1L..fadeMs) {
                            executeEqualPowerCrossfade(
                                outgoing = active,
                                incoming = standby,
                                incomingIndex = nextIdx,
                                fadeDurationMs = remaining.coerceIn(minOf(50L, fadeMs), fadeMs),
                                generation = generation
                            )
                        }
                    }
                }
                delay(40L)
            }
        }
    }

    private fun executeEqualPowerCrossfade(
        outgoing: ExoPlayer,
        incoming: ExoPlayer,
        incomingIndex: Int,
        fadeDurationMs: Long,
        generation: Int
    ) {
        isCrossfading = true
        activeCrossfadeRampJob?.cancel()
        activeCrossfadeRampJob = mainScope.launch {
            incoming.volume = 0f
            incoming.play()

            val nextItem = currentQueue[incomingIndex]
            currentIndex = incomingIndex
            updateStateForItem(item = nextItem, isPlaying = true, isBuffering = false)
            syncBackgroundService()

            val startTime = System.currentTimeMillis()
            while (isActive && generationCounter.get() == generation) {
                if (standbyPlayer !== incoming || activePlayer !== outgoing) {
                    isCrossfading = false
                    return@launch
                }
                val elapsed = (System.currentTimeMillis() - startTime).coerceAtLeast(0L)
                val t = (elapsed.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                val angle = (t * PI * 0.5).toFloat()
                // Equal-power cosine/sine curve prevents perceived loudness dip in the middle of the fade
                val volumeUpdated = runCatching {
                    outgoing.volume = cos(angle).coerceIn(0f, 1f)
                    incoming.volume = sin(angle).coerceIn(0f, 1f)
                }.isSuccess
                if (!volumeUpdated) {
                    isCrossfading = false
                    return@launch
                }
                if (t >= 1f) break
                delay(16L)
            }

            if (generationCounter.get() != generation || standbyPlayer !== incoming || activePlayer !== outgoing) {
                isCrossfading = false
                return@launch
            }

            runCatching {
                incoming.volume = 1f
                standbyListener?.let { incoming.removeListener(it) }
                standbyListener = null
                standbyPlayer = null
                standbyPreparedIndex = -1
                standbyReady = false
                activePlayer = incoming
                releasePlayerSafe(outgoing)
                incoming.setAudioAttributes(quranAudioAttributes, /* handleAudioFocus = */ true)
                incoming.setHandleAudioBecomingNoisy(true)
                incoming.addListener(createDualDeckActiveListener(incoming, generation))
            }
            isCrossfading = false

            prefetchAheadUrls(incomingIndex + 1, generation)
            prepareStandbyForIndex(incomingIndex + 1, generation)
        }
    }

    private fun promoteStandbyImmediately(targetIndex: Int, generation: Int) {
        val incoming = standbyPlayer ?: return
        val outgoing = activePlayer
        cancelCrossfadeRampOnly()
        standbyListener?.let { incoming.removeListener(it) }
        standbyListener = null
        standbyPlayer = null
        standbyPreparedIndex = -1
        standbyReady = false

        activePlayer = incoming
        currentIndex = targetIndex
        incoming.volume = 1f
        releasePlayerSafe(outgoing)
        incoming.setAudioAttributes(quranAudioAttributes, /* handleAudioFocus = */ true)
        incoming.setHandleAudioBecomingNoisy(true)
        incoming.addListener(createDualDeckActiveListener(incoming, generation))
        incoming.play()

        val nextItem = currentQueue[targetIndex]
        updateStateForItem(item = nextItem, isPlaying = true, isBuffering = false)
        syncBackgroundService()
        prefetchAheadUrls(targetIndex + 1, generation)
        prepareStandbyForIndex(targetIndex + 1, generation)
        startCrossfadeMonitor(generation)
    }

    /**
     * Warm the OkHttp/Media3 connection & cache for the upcoming 2 Ayahs in background
     * so rapid skips and crossfade starts have zero network stall.
     */
    private fun prefetchAheadUrls(startIndex: Int, generation: Int) {
        val endIndex = (startIndex + 1).coerceAtMost(currentQueue.lastIndex)
        if (startIndex > endIndex) return
        val cache = mediaCache ?: return
        for (idx in startIndex..endIndex) {
            val item = currentQueue.getOrNull(idx) ?: continue
            val localFile = appContext?.let {
                QuranAudioDownloadManager.getLocalAyahFileIfAvailable(it, item.surahNumber, item.globalAyahNumber)
            }
            if (localFile != null) continue
            val url = item.audioUrl
            if (url.isBlank()) continue
            ioScope.launch {
                if (generationCounter.get() != generation) return@launch
                if (cache.getCachedBytes(url, 0L, 4096L) > 0L) return@launch
                runCatching {
                    val req = Request.Builder().url(url).build()
                    httpClient.newCall(req).execute().use { resp ->
                        if (resp.isSuccessful) {
                            // Touching headers warms TLS/DNS & HTTP/2 socket pool for ExoPlayer's OkHttpDataSource
                            resp.body?.source()?.request(8192L)
                        }
                    }
                }
            }
        }
    }

    private fun buildConfiguredExoPlayer(context: Context, handleAudioFocus: Boolean): ExoPlayer {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ 15_000,
                /* maxBufferMs = */ 45_000,
                /* bufferForPlaybackMs = */ 350,
                /* bufferForPlaybackAfterRebufferMs = */ 900
            )
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        return ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setLoadControl(loadControl)
            .setAudioAttributes(quranAudioAttributes, handleAudioFocus)
            .setHandleAudioBecomingNoisy(handleAudioFocus)
            .build()
    }

    private fun buildMediaItem(item: AyahItem): MediaItem {
        val localFile = appContext?.let {
            QuranAudioDownloadManager.getLocalAyahFileIfAvailable(it, item.surahNumber, item.globalAyahNumber)
        }
        return if (localFile != null) {
            MediaItem.Builder()
                .setMediaId("${item.surahNumber}:${item.ayahNumberInSurah}")
                .setUri(Uri.fromFile(localFile))
                .build()
        } else {
            MediaItem.Builder()
                .setMediaId("${item.surahNumber}:${item.ayahNumberInSurah}")
                .setUri(item.audioUrl)
                .setCustomCacheKey(item.audioUrl)
                .build()
        }
    }

    private fun handlePlaybackError() {
        cancelCrossfadeJobs()
        releaseAllPlayers()
        _playbackState.value = AudioPlaybackState(
            crossfadeDurationMs = crossfadeDurationMs,
            errorMessage = "Unable to stream recitation audio. Check internet connection."
        )
        stopBackgroundService()
    }

    private fun updateStateForItem(
        item: AyahItem,
        isPlaying: Boolean,
        isBuffering: Boolean
    ) {
        _playbackState.value = AudioPlaybackState(
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            activeSurahNumber = item.surahNumber,
            activeSurahName = item.surahEnglishName,
            activeSurahArabicName = item.surahArabicName,
            activeAyahNumber = item.ayahNumberInSurah,
            totalAyahsInQueue = currentQueue.size,
            canSkipPrevious = currentIndex > 0,
            canSkipNext = currentIndex + 1 < currentQueue.size,
            crossfadeDurationMs = crossfadeDurationMs,
            errorMessage = null
        )
    }

    private fun syncBackgroundService() {
        val ctx = appContext ?: return
        val st = _playbackState.value
        if (st.hasActiveSession) {
            QuranAudioPlaybackService.startOrUpdate(ctx)
        }
    }

    private fun stopBackgroundService() {
        val ctx = appContext ?: return
        QuranAudioPlaybackService.stopService(ctx)
    }

    private fun cancelCrossfadeRampOnly() {
        activeCrossfadeRampJob?.cancel()
        activeCrossfadeRampJob = null
        isCrossfading = false
    }

    private fun cancelCrossfadeJobs() {
        crossfadeMonitorJob?.cancel()
        crossfadeMonitorJob = null
        cancelCrossfadeRampOnly()
    }

    private fun releaseStandbyPlayer() {
        val deck = standbyPlayer
        standbyListener?.let { listener -> runCatching { deck?.removeListener(listener) } }
        standbyListener = null
        standbyPlayer = null
        standbyPreparedIndex = -1
        standbyReady = false
        releasePlayerSafe(deck)
    }

    private fun releaseAllPlayers() {
        val active = activePlayer
        activePlayer = null
        releaseStandbyPlayer()
        releasePlayerSafe(active)
    }

    private fun releasePlayerSafe(player: ExoPlayer?) {
        if (player == null) return
        runCatching { player.stop() }
        runCatching { player.release() }
    }

    private fun runOnMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            mainHandler.post(block)
        }
    }
}
