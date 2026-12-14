package com.example.data.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resume
import kotlin.math.abs

/**
 * Offline on-device TextToSpeech announcer for Bangla (bn-BD / bn-IN) and English (en-US / en-GB)
 * prayer waqt alerts and previews.
 *
 * Automatically falls back to Google Speech Services ("com.google.android.tts") if the device's
 * default OEM TTS engine does not support Bangla, and uses AtomicReference + Main-thread dispatch
 * to eliminate TextToSpeech synchronous initialization races.
 */
class PrayerVoiceAnnouncer(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private val stopped = AtomicBoolean(false)
    private var timeoutRunnable: Runnable? = null

    fun speakAnnouncement(
        option: PrayerAlertSoundOption,
        textToSpeak: String,
        audioUsage: Int,
        onUnsupportedFallback: () -> Unit,
        onCompleted: () -> Unit
    ) {
        stop()
        stopped.set(false)

        val finishedOnce = AtomicBoolean(false)
        fun completeCleanly() {
            if (finishedOnce.compareAndSet(false, true)) {
                cleanupTts()
                mainHandler.post { onCompleted() }
            }
        }

        fun failToFallback() {
            if (finishedOnce.compareAndSet(false, true)) {
                cleanupTts()
                mainHandler.post { onUnsupportedFallback() }
            }
        }

        // Safety cap (16s) so even if an OEM TTS engine omits onDone callback, service finishes cleanly
        val safetyTimeout = Runnable { completeCleanly() }
        timeoutRunnable = safetyTimeout
        mainHandler.postDelayed(safetyTimeout, 16_000L)

        initAndSpeak(
            option = option,
            textToSpeak = textToSpeak,
            audioUsage = audioUsage,
            enginePackage = null,
            allowGoogleFallback = true,
            onSuccessDone = ::completeCleanly,
            onFailed = ::failToFallback
        )
    }

    private fun initAndSpeak(
        option: PrayerAlertSoundOption,
        textToSpeak: String,
        audioUsage: Int,
        enginePackage: String?,
        allowGoogleFallback: Boolean,
        onSuccessDone: () -> Unit,
        onFailed: () -> Unit
    ) {
        if (stopped.get()) {
            cleanupTts()
            return
        }

        val engineRef = AtomicReference<TextToSpeech?>(null)
        val listener = TextToSpeech.OnInitListener { status ->
            mainHandler.post {
                if (stopped.get()) {
                    runCatching { engineRef.get()?.shutdown() }
                    cleanupTts()
                    return@post
                }

                val engine = engineRef.get()
                if (status != TextToSpeech.SUCCESS || engine == null) {
                    runCatching { engine?.shutdown() }
                    if (allowGoogleFallback && enginePackage != GOOGLE_TTS_PACKAGE) {
                        initAndSpeak(
                            option = option,
                            textToSpeak = textToSpeak,
                            audioUsage = audioUsage,
                            enginePackage = GOOGLE_TTS_PACKAGE,
                            allowGoogleFallback = false,
                            onSuccessDone = onSuccessDone,
                            onFailed = onFailed
                        )
                    } else {
                        onFailed()
                    }
                    return@post
                }

                val isBangla = option == PrayerAlertSoundOption.BANGLA_VOICE
                val matched = selectBestLocaleAndVoice(engine, isBangla = isBangla)
                if (matched == null) {
                    runCatching { engine.shutdown() }
                    if (allowGoogleFallback && enginePackage != GOOGLE_TTS_PACKAGE) {
                        initAndSpeak(
                            option = option,
                            textToSpeak = textToSpeak,
                            audioUsage = audioUsage,
                            enginePackage = GOOGLE_TTS_PACKAGE,
                            allowGoogleFallback = false,
                            onSuccessDone = onSuccessDone,
                            onFailed = onFailed
                        )
                    } else {
                        onFailed()
                    }
                    return@post
                }

                tts = engine

                val langResult = runCatching { engine.setLanguage(matched.first) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                matched.second?.let { voice ->
                    runCatching { engine.voice = voice }
                }

                if (langResult == TextToSpeech.LANG_NOT_SUPPORTED || langResult == TextToSpeech.LANG_MISSING_DATA) {
                    if (matched.second == null) {
                        if (allowGoogleFallback && enginePackage != GOOGLE_TTS_PACKAGE) {
                            cleanupTts()
                            initAndSpeak(
                                option = option,
                                textToSpeak = textToSpeak,
                                audioUsage = audioUsage,
                                enginePackage = GOOGLE_TTS_PACKAGE,
                                allowGoogleFallback = false,
                                onSuccessDone = onSuccessDone,
                                onFailed = onFailed
                            )
                        } else {
                            onFailed()
                        }
                        return@post
                    }
                }

                engine.setSpeechRate(if (isBangla) 0.92f else 0.94f)
                engine.setPitch(1.0f)
                engine.setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(audioUsage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )

                val utteranceId = "prayer_voice_${UUID.randomUUID()}"
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(id: String?) = Unit

                    override fun onDone(id: String?) {
                        onSuccessDone()
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(id: String?) {
                        onFailed()
                    }

                    override fun onError(id: String?, errorCode: Int) {
                        onFailed()
                    }
                })

                val streamType = when (audioUsage) {
                    AudioAttributes.USAGE_MEDIA -> AudioManager.STREAM_MUSIC
                    AudioAttributes.USAGE_ALARM -> AudioManager.STREAM_ALARM
                    else -> AudioManager.STREAM_NOTIFICATION
                }
                val params = Bundle().apply {
                    putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, streamType)
                }
                val speakResult = engine.speak(textToSpeak, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
                if (speakResult == TextToSpeech.ERROR) {
                    onFailed()
                }
            }
        }

        val created = runCatching {
            if (enginePackage != null) {
                TextToSpeech(appContext, listener, enginePackage)
            } else {
                TextToSpeech(appContext, listener)
            }
        }.getOrNull()

        if (created == null) {
            if (allowGoogleFallback && enginePackage != GOOGLE_TTS_PACKAGE) {
                initAndSpeak(
                    option = option,
                    textToSpeak = textToSpeak,
                    audioUsage = audioUsage,
                    enginePackage = GOOGLE_TTS_PACKAGE,
                    allowGoogleFallback = false,
                    onSuccessDone = onSuccessDone,
                    onFailed = onFailed
                )
            } else {
                onFailed()
            }
            return
        }

        engineRef.set(created)
        tts = created
    }

    fun stop() {
        stopped.set(true)
        cleanupTts()
    }

    private fun cleanupTts() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
        val engine = tts
        tts = null
        if (engine != null) {
            runCatching {
                engine.stop()
                engine.shutdown()
            }
        }
    }

    companion object {
        private const val GOOGLE_TTS_PACKAGE = "com.google.android.tts"

        fun selectSupportedLocale(engine: TextToSpeech, isBangla: Boolean): Locale? =
            selectBestLocaleAndVoice(engine, isBangla)?.first

        fun selectBestLocaleAndVoice(engine: TextToSpeech, isBangla: Boolean): Pair<Locale, Voice?>? {
            val candidates = if (isBangla) {
                listOf(
                    Locale.forLanguageTag("bn-BD"),
                    Locale.forLanguageTag("bn-IN"),
                    Locale.forLanguageTag("bn")
                )
            } else {
                listOf(
                    Locale.US,
                    Locale.UK,
                    Locale.ENGLISH
                )
            }

            // 1. Inspect Voices API (API 21+) for an exact offline (or fallback) matching voice
            val availableVoices = runCatching { engine.voices.orEmpty() }.getOrDefault(emptySet())
            val matchingVoices = availableVoices.filter { voice ->
                val lang = voice.locale.language.lowercase(Locale.US)
                if (isBangla) {
                    lang == "bn" || lang == "ben"
                } else {
                    lang == "en" || lang == "eng"
                }
            }.filter { voice ->
                val features = runCatching { voice.features.orEmpty() }.getOrDefault(emptySet())
                TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in features
            }

            if (matchingVoices.isNotEmpty()) {
                val sorted = matchingVoices.sortedWith(
                    compareBy<Voice>(
                        { it.isNetworkConnectionRequired }, // prefer offline voices first
                        {
                            if (isBangla) {
                                when (it.locale.country.uppercase(Locale.US)) {
                                    "BD" -> 0
                                    "IN" -> 1
                                    else -> 2
                                }
                            } else {
                                when (it.locale.country.uppercase(Locale.US)) {
                                    "US" -> 0
                                    "GB" -> 1
                                    else -> 2
                                }
                            }
                        }
                    )
                )
                for (candidateVoice in sorted) {
                    val langAvail = runCatching { engine.isLanguageAvailable(candidateVoice.locale) }
                        .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                    if (langAvail >= TextToSpeech.LANG_AVAILABLE) {
                        return candidateVoice.locale to candidateVoice
                    }
                }
                val fallbackVoice = sorted.first()
                return fallbackVoice.locale to fallbackVoice
            }

            // 2. Fallback to standard isLanguageAvailable check across candidate locales
            for (loc in candidates) {
                val res = runCatching { engine.isLanguageAvailable(loc) }
                    .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res >= TextToSpeech.LANG_AVAILABLE) {
                    return loc to null
                }
            }
            return null
        }

        suspend fun isVoiceLanguageAvailable(context: Context, isBangla: Boolean): Boolean {
            if (checkEngineSupport(context, isBangla, enginePackage = null)) {
                return true
            }
            return checkEngineSupport(context, isBangla, enginePackage = GOOGLE_TTS_PACKAGE)
        }

        private suspend fun checkEngineSupport(
            context: Context,
            isBangla: Boolean,
            enginePackage: String?
        ): Boolean = withTimeoutOrNull(2_500L) {
            suspendCancellableCoroutine { cont ->
                val engineRef = AtomicReference<TextToSpeech?>(null)
                val resumed = AtomicBoolean(false)
                val listener = TextToSpeech.OnInitListener { status ->
                    val engine = engineRef.get()
                    val available = if (status == TextToSpeech.SUCCESS && engine != null) {
                        selectBestLocaleAndVoice(engine, isBangla = isBangla) != null
                    } else {
                        false
                    }
                    runCatching { engine?.shutdown() }
                    if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(available)
                    }
                }
                val created = runCatching {
                    if (enginePackage != null) {
                        TextToSpeech(context.applicationContext, listener, enginePackage)
                    } else {
                        TextToSpeech(context.applicationContext, listener)
                    }
                }.getOrNull()
                if (created == null) {
                    if (resumed.compareAndSet(false, true) && cont.isActive) {
                        cont.resume(false)
                    }
                } else {
                    engineRef.set(created)
                }
                cont.invokeOnCancellation {
                    runCatching { engineRef.get()?.shutdown() }
                }
            }
        } ?: false

        fun buildSpokenScript(
            option: PrayerAlertSoundOption,
            target: PrayerAlertTarget,
            offsetMins: Int,
            isPreviewSample: Boolean = false
        ): String {
            return if (option == PrayerAlertSoundOption.BANGLA_VOICE) {
                buildBanglaSpokenScript(target, offsetMins, isPreviewSample)
            } else {
                buildEnglishSpokenScript(target, offsetMins, isPreviewSample)
            }
        }

        private fun buildBanglaSpokenScript(
            target: PrayerAlertTarget,
            offsetMins: Int,
            isPreviewSample: Boolean
        ): String {
            if (isPreviewSample) {
                return "আসসালামু আলাইকুম। এখন নামাজের ওয়াক্ত শুরু হয়েছে। হাইয়্যা আলাস সালাহ।"
            }
            val prayerBn = when (target) {
                PrayerAlertTarget.FAJR, PrayerAlertTarget.FAJR_END -> "ফজরের"
                PrayerAlertTarget.SUNRISE_MAKRUH -> "সূর্যোদয়ের মাকরূহ"
                PrayerAlertTarget.ZAWAL_MAKRUH -> "যাওয়াল মাকরূহ"
                PrayerAlertTarget.DHUHR -> "যোহরের"
                PrayerAlertTarget.ASR, PrayerAlertTarget.ASR_MAKRUH -> "আসরের"
                PrayerAlertTarget.MAGHRIB -> "মাগরিবের"
                PrayerAlertTarget.ISHA, PrayerAlertTarget.ISHA_MAKRUH -> "ইশার"
                PrayerAlertTarget.SAHRI -> "সাহরীর"
                PrayerAlertTarget.SUNRISE -> "ইশরাকের"
            }

            return when {
                target == PrayerAlertTarget.FAJR && offsetMins == FAJR_OFFSET_15M_BEFORE_END ->
                    "দৃষ্টি আকর্ষণ করছি। ফজরের ওয়াক্ত শেষ হতে আর পনেরো মিনিট বাকি। অনুগ্রহ করে দ্রুত ফজরের নামাজ আদায় করুন।"
                target == PrayerAlertTarget.FAJR_END -> {
                    val mins = abs(offsetMins).coerceAtLeast(1)
                    "দৃষ্টি আকর্ষণ করছি। ফজরের ওয়াক্ত শেষ হতে আর $mins মিনিট বাকি। অনুগ্রহ করে দ্রুত ফজরের নামাজ আদায় করুন।"
                }
                target == PrayerAlertTarget.SUNRISE_MAKRUH && offsetMins < 0 ->
                    "সতর্কতা। সূর্যোদয়ের নিষিদ্ধ মাকরূহ সময় শুরু হতে আর ${abs(offsetMins)} মিনিট বাকি। ফজরের নামাজ বাকি থাকলে দ্রুত আদায় করুন।"
                target == PrayerAlertTarget.SUNRISE_MAKRUH ->
                    "সতর্কতা। সূর্যোদয়ের নিষিদ্ধ মাকরূহ সময় শুরু হয়েছে। সূর্য পূর্ণভাবে ওঠা পর্যন্ত সকল নামাজ পড়া নিষিদ্ধ।"
                target == PrayerAlertTarget.ZAWAL_MAKRUH && offsetMins < 0 ->
                    "সতর্কতা। দ্বিপ্রহর যাওয়ালের নিষিদ্ধ মাকরূহ সময় শুরু হতে আর ${abs(offsetMins)} মিনিট বাকি।"
                target == PrayerAlertTarget.ZAWAL_MAKRUH ->
                    "সতর্কতা। দ্বিপ্রহর যাওয়ালের নিষিদ্ধ মাকরূহ সময় শুরু হয়েছে। যোহরের ওয়াক্ত শুরু হওয়া পর্যন্ত নামাজ পড়া থেকে বিরত থাকুন।"
                target == PrayerAlertTarget.ASR_MAKRUH && offsetMins < 0 ->
                    "সতর্কতা। আসরের মাকরূহ সময় শুরু হতে আর ${abs(offsetMins)} মিনিট বাকি। অনুগ্রহ করে এখনই আসরের নামাজ আদায় করুন।"
                target == PrayerAlertTarget.ASR_MAKRUH ->
                    "সতর্কতা। আসরের মাকরূহ সময় শুরু হয়েছে। আজকের আসরের ফরজ নামাজ বাকি থাকলে দ্রুত আদায় করে নিন।"
                target == PrayerAlertTarget.ISHA_MAKRUH && offsetMins < 0 ->
                    "সতর্কতা। ইশার উত্তম সময় শেষ হয়ে মাকরূহ সময় শুরু হতে আর ${abs(offsetMins)} মিনিট বাকি। অনুগ্রহ করে এখনই ইশার নামাজ আদায় করুন।"
                target == PrayerAlertTarget.ISHA_MAKRUH ->
                    "সতর্কতা। শরয়ী মধ্যরাত তথা ইশার মাকরূহ সময় শুরু হয়েছে। ইশার নামাজ বাকি থাকলে দ্রুত আদায় করুন।"
                target == PrayerAlertTarget.SAHRI && offsetMins < 0 ->
                    "সাহরীর শেষ সময়ের আর ${abs(offsetMins)} মিনিট বাকি।"
                offsetMins < 0 ->
                    "$prayerBn নামাজের ওয়াক্ত শুরু হতে আর ${abs(offsetMins)} মিনিট বাকি।"
                target == PrayerAlertTarget.SUNRISE && offsetMins > 0 ->
                    "সূর্যোদয়ের নিষিদ্ধ সময় শেষ হয়েছে। এখন ইশরাক নামাজের উত্তম সময় শুরু হয়েছে।"
                target == PrayerAlertTarget.SUNRISE ->
                    "এখন সূর্যোদয় হচ্ছে। আগামী পনেরো মিনিট যেকোনো নামাজ পড়া নিষিদ্ধ।"
                target == PrayerAlertTarget.MAGHRIB && offsetMins == 0 ->
                    "এখন মাগরিবের নামাজের ওয়াক্ত এবং ইফতারের সময় হয়েছে। হাইয়্যা আলাস সালাহ।"
                else ->
                    "এখন $prayerBn নামাজের ওয়াক্ত শুরু হয়েছে। হাইয়্যা আলাস সালাহ।"
            }
        }

        private fun buildEnglishSpokenScript(
            target: PrayerAlertTarget,
            offsetMins: Int,
            isPreviewSample: Boolean
        ): String {
            if (isPreviewSample) {
                return "Assalamu Alaikum. Prayer time has entered. Come to prayer, come to success."
            }
            val prayerEn = when (target) {
                PrayerAlertTarget.FAJR, PrayerAlertTarget.FAJR_END -> "Fajr"
                PrayerAlertTarget.SUNRISE_MAKRUH -> "Sunrise Makruh"
                PrayerAlertTarget.ZAWAL_MAKRUH -> "Zawal Makruh"
                PrayerAlertTarget.DHUHR -> "Dhuhr"
                PrayerAlertTarget.ASR, PrayerAlertTarget.ASR_MAKRUH -> "Asr"
                PrayerAlertTarget.MAGHRIB -> "Maghrib"
                PrayerAlertTarget.ISHA, PrayerAlertTarget.ISHA_MAKRUH -> "Isha"
                PrayerAlertTarget.SAHRI -> "Sahri"
                PrayerAlertTarget.SUNRISE -> "Ishraq"
            }

            return when {
                target == PrayerAlertTarget.FAJR && offsetMins == FAJR_OFFSET_15M_BEFORE_END ->
                    "Attention please. Fifteen minutes remaining before Fajr prayer time ends. Please offer your Fajr prayer now."
                target == PrayerAlertTarget.FAJR_END -> {
                    val mins = abs(offsetMins).coerceAtLeast(1)
                    "Attention please. $mins minutes remaining before Fajr prayer time ends. Please offer your Fajr prayer now."
                }
                target == PrayerAlertTarget.SUNRISE_MAKRUH && offsetMins < 0 ->
                    "Reminder. Sunrise forbidden Makruh time begins in ${abs(offsetMins)} minutes. Please offer Fajr now if you have not yet prayed."
                target == PrayerAlertTarget.SUNRISE_MAKRUH ->
                    "Attention please. Sunrise forbidden Makruh time has begun. Prayer is prohibited until the sun rises clear of the horizon."
                target == PrayerAlertTarget.ZAWAL_MAKRUH && offsetMins < 0 ->
                    "Reminder. Midday Zawal forbidden Makruh time begins in ${abs(offsetMins)} minutes."
                target == PrayerAlertTarget.ZAWAL_MAKRUH ->
                    "Attention please. Midday Zawal forbidden Makruh time has begun. Please pause prayer until Dhuhr begins."
                target == PrayerAlertTarget.ASR_MAKRUH && offsetMins < 0 ->
                    "Reminder. Asr Makruh time begins in ${abs(offsetMins)} minutes. Please offer your Asr prayer now."
                target == PrayerAlertTarget.ASR_MAKRUH ->
                    "Attention please. Asr Makruh time has begun before sunset. Please offer today's Asr prayer immediately if you have not yet prayed."
                target == PrayerAlertTarget.ISHA_MAKRUH && offsetMins < 0 ->
                    "Reminder. Isha Makruh time at Islamic midnight begins in ${abs(offsetMins)} minutes. Please offer your Isha prayer now."
                target == PrayerAlertTarget.ISHA_MAKRUH ->
                    "Attention please. Islamic midnight and Isha Makruh time has started. Please offer your Isha prayer promptly."
                target == PrayerAlertTarget.SAHRI && offsetMins < 0 ->
                    "${abs(offsetMins)} minutes remaining until Sahri time ends."
                offsetMins < 0 ->
                    "$prayerEn prayer time begins in ${abs(offsetMins)} minutes."
                target == PrayerAlertTarget.SUNRISE && offsetMins > 0 ->
                    "Sunrise prohibited time is over. Ishraq prayer window has now started."
                target == PrayerAlertTarget.SUNRISE ->
                    "Sunrise has begun. Prayer is prohibited for the next fifteen minutes."
                target == PrayerAlertTarget.MAGHRIB && offsetMins == 0 ->
                    "Maghrib prayer and Iftar time has now entered. Come to prayer, come to success."
                else ->
                    "It is now time for $prayerEn prayer. Come to prayer, come to success."
            }
        }
    }
}
