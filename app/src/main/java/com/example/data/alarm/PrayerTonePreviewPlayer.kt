package com.example.data.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Lightweight in-process MediaPlayer + TextToSpeech controller strictly for in-app tone & voice
 * previewing inside PrayerAlarmsBottomSheet. Never touches PrayerAlertPlaybackService.
 */
object PrayerTonePreviewPlayer {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var voiceAnnouncer: PrayerVoiceAnnouncer? = null
    private var loadJob: Job? = null

    private val _isPreviewPlaying = MutableStateFlow(false)
    val isPreviewPlaying: StateFlow<Boolean> = _isPreviewPlaying.asStateFlow()

    private val _voicePreviewFallbackWarning = MutableStateFlow(false)
    val voicePreviewFallbackWarning: StateFlow<Boolean> = _voicePreviewFallbackWarning.asStateFlow()

    fun preview(
        context: Context,
        option: PrayerAlertSoundOption,
        customAudioPath: String,
        sampleTarget: PrayerAlertTarget = PrayerAlertTarget.FAJR,
        sampleOffsetMins: Int = 0,
        useAlarmAudioStream: Boolean = false
    ) {
        stop()
        _voicePreviewFallbackWarning.value = false
        if (option == PrayerAlertSoundOption.SILENT_BANNER) {
            return
        }
        val appContext = context.applicationContext
        val audioUsage = if (useAlarmAudioStream) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_MEDIA

        if (option.isVoiceAlert) {
            loadJob = scope.launch {
                val introFile = withContext(Dispatchers.IO) {
                    runCatching { PrayerSoundSynthesizer.ensureVoiceIntroChimeFile(appContext) }.getOrNull()
                }
                _isPreviewPlaying.value = true

                val speakNow = {
                    if (_isPreviewPlaying.value) {
                        val announcer = PrayerVoiceAnnouncer(appContext)
                        voiceAnnouncer = announcer
                        val script = PrayerVoiceAnnouncer.buildSpokenScript(
                            option = option,
                            target = sampleTarget,
                            offsetMins = sampleOffsetMins,
                            isPreviewSample = false
                        )
                        announcer.speakAnnouncement(
                            option = option,
                            textToSpeak = script,
                            audioUsage = audioUsage,
                            onUnsupportedFallback = {
                                _voicePreviewFallbackWarning.value = true
                                scope.launch {
                                    val fallback = withContext(Dispatchers.IO) {
                                        PrayerSoundSynthesizer.ensureBuiltInToneFile(
                                            appContext,
                                            PrayerAlertSoundOption.SPIRITUAL_CHIME
                                        )
                                    }
                                    if (fallback != null && _isPreviewPlaying.value) {
                                        playSingleFileInternal(fallback, audioUsage) {
                                            _isPreviewPlaying.value = false
                                        }
                                    } else {
                                        _isPreviewPlaying.value = false
                                    }
                                }
                            },
                            onCompleted = {
                                voiceAnnouncer = null
                                _isPreviewPlaying.value = false
                            }
                        )
                    }
                }

                if (introFile != null && introFile.exists()) {
                    playSingleFileInternal(introFile, audioUsage) {
                        speakNow()
                    }
                } else {
                    speakNow()
                }
            }
            return
        }

        loadJob = scope.launch {
            val audioFile = withContext(Dispatchers.IO) {
                resolvePreviewFile(appContext, option, customAudioPath)
            }
            if (audioFile == null || !audioFile.exists()) {
                _isPreviewPlaying.value = false
                return@launch
            }
            _isPreviewPlaying.value = true
            playSingleFileInternal(audioFile, audioUsage) {
                _isPreviewPlaying.value = false
            }
        }
    }

    private fun playSingleFileInternal(file: File, audioUsage: Int, onDone: () -> Unit) {
        runCatching {
            val contentType = if (audioUsage == AudioAttributes.USAGE_ALARM) {
                AudioAttributes.CONTENT_TYPE_SONIFICATION
            } else {
                AudioAttributes.CONTENT_TYPE_MUSIC
            }
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(audioUsage)
                        .setContentType(contentType)
                        .build()
                )
                setDataSource(file.absolutePath)
                isLooping = false
                setOnCompletionListener {
                    releaseMediaPlayer()
                    onDone()
                }
                setOnErrorListener { _, _, _ ->
                    releaseMediaPlayer()
                    onDone()
                    true
                }
                prepare()
                start()
            }
            mediaPlayer = mp
        }.onFailure {
            releaseMediaPlayer()
            onDone()
        }
    }

    fun stop() {
        loadJob?.cancel()
        loadJob = null
        voiceAnnouncer?.stop()
        voiceAnnouncer = null
        releaseMediaPlayer()
        _isPreviewPlaying.value = false
    }

    private fun releaseMediaPlayer() {
        runCatching {
            mediaPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.reset()
                mp.release()
            }
        }
        mediaPlayer = null
    }

    private fun resolvePreviewFile(
        context: Context,
        option: PrayerAlertSoundOption,
        customPath: String
    ): File? {
        return when (option) {
            PrayerAlertSoundOption.SILENT_BANNER -> null
            PrayerAlertSoundOption.CUSTOM_FILE -> {
                PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, customPath)
                    ?: PrayerSoundSynthesizer.ensureBuiltInToneFile(
                        context,
                        PrayerAlertSoundOption.SPIRITUAL_CHIME
                    )
            }
            else -> PrayerSoundSynthesizer.ensureBuiltInToneFile(context, option)
        }
    }
}
