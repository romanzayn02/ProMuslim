package com.example.data.alarm

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.domain.model.PrayerAlertSoundOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Generates distinct, soothing, offline 16-bit PCM WAV Islamic prayer alert tones so users
 * immediately distinguish Pro Muslim prayer alerts from generic chat/SMS notifications,
 * and imports custom user-selected Adhan/audio files via Android's zero-permission document picker.
 */
object PrayerSoundSynthesizer {

    private const val SAMPLE_RATE = 44100
    internal const val MAX_CUSTOM_AUDIO_BYTES = 15L * 1024L * 1024L
    private const val CUSTOM_AUDIO_DIR_NAME = "custom_alert_audio"
    private val ALLOWED_AUDIO_EXTENSIONS = setOf("mp3", "wav", "ogg", "m4a", "aac", "flac", "opus")

    /**
     * Ensures any persisted custom audio path resolves strictly inside internal [CUSTOM_AUDIO_DIR_NAME]
     * to prevent directory traversal or arbitrary local file reads during alert playback.
     */
    fun isConfinedCustomAudioFile(context: Context, rawPath: String): File? {
        if (rawPath.isBlank()) return null
        return runCatching {
            val allowedDir = File(context.filesDir, CUSTOM_AUDIO_DIR_NAME).canonicalFile
            val candidate = File(rawPath).canonicalFile
            val requiredPrefix = allowedDir.path + File.separator
            if (candidate.path.startsWith(requiredPrefix) && candidate.isFile && candidate.length() > 128L) {
                candidate
            } else {
                null
            }
        }.getOrNull()
    }

    private data class NoteSegment(
        val startSec: Double,
        val durationSec: Double,
        val freqHz: Double,
        val amplitude: Double
    )

    fun ensureVoiceIntroChimeFile(context: Context): File {
        val dir = File(context.filesDir, "builtin_prayer_tones").apply { mkdirs() }
        val file = File(dir, "tone_voice_intro_v1.wav")
        if (file.exists() && file.length() > 1024L) {
            return file
        }
        val notes = listOf(
            NoteSegment(0.03, 0.70, 523.25, 0.34), // C5 soft attention note
            NoteSegment(0.38, 0.90, 659.25, 0.36)  // E5 warm gentle chime before voice
        )
        writeSynthesizedWav(file, 1.32, notes)
        return file
    }

    fun ensureBuiltInToneFile(context: Context, option: PrayerAlertSoundOption): File? {
        if (option == PrayerAlertSoundOption.SILENT_BANNER ||
            option == PrayerAlertSoundOption.CUSTOM_FILE ||
            option.isVoiceAlert
        ) {
            return null
        }
        val dir = File(context.filesDir, "builtin_prayer_tones").apply { mkdirs() }
        val file = File(dir, "tone_${option.code}_v1.wav")
        if (file.exists() && file.length() > 1024L) {
            return file
        }

        val (totalDurationSec, notes) = when (option) {
            PrayerAlertSoundOption.SPIRITUAL_CHIME -> {
                // Warm Hijaz-inspired sanctuary chime (plays once ~5.6s, distinct from phone notifications)
                5.6 to listOf(
                    NoteSegment(0.05, 1.50, 440.00, 0.42), // A4
                    NoteSegment(0.55, 1.50, 554.37, 0.38), // C#5
                    NoteSegment(1.05, 1.60, 659.25, 0.40), // E5
                    NoteSegment(1.75, 2.00, 880.00, 0.34), // A5
                    NoteSegment(2.75, 2.60, 659.25, 0.36), // E5 warm resolve
                    NoteSegment(2.75, 2.60, 440.00, 0.28)  // A4 root harmony
                )
            }

            PrayerAlertSoundOption.MELODIC_TAKBIR_BELL -> {
                // Reverent 2-phrase Takbir cadence (plays once ~6.8s)
                6.8 to listOf(
                    // Phrase 1
                    NoteSegment(0.05, 0.55, 523.25, 0.40), // C5
                    NoteSegment(0.52, 0.55, 587.33, 0.40), // D5
                    NoteSegment(1.00, 0.70, 659.25, 0.42), // E5
                    NoteSegment(1.62, 1.45, 783.99, 0.44), // G5
                    // Phrase 2
                    NoteSegment(3.25, 0.55, 587.33, 0.38), // D5
                    NoteSegment(3.72, 0.55, 659.25, 0.40), // E5
                    NoteSegment(4.20, 0.70, 783.99, 0.42), // G5
                    NoteSegment(4.82, 1.85, 659.25, 0.42), // E5
                    NoteSegment(4.82, 1.85, 523.25, 0.25)  // C5 base
                )
            }

            PrayerAlertSoundOption.GENTLE_FAJR_DAWN -> {
                // Soft progressive 3-wave dawn resonance (~7.4s)
                7.4 to listOf(
                    NoteSegment(0.10, 2.10, 392.00, 0.28), // G4 gentle
                    NoteSegment(0.65, 1.90, 493.88, 0.26), // B4
                    NoteSegment(2.40, 2.20, 440.00, 0.34), // A4
                    NoteSegment(2.95, 2.00, 587.33, 0.32), // D5
                    NoteSegment(4.80, 2.50, 587.33, 0.36), // D5
                    NoteSegment(5.20, 2.10, 783.99, 0.30)  // G5
                )
            }

            else -> return null
        }

        writeSynthesizedWav(file, totalDurationSec, notes)
        return file
    }

    private fun writeSynthesizedWav(
        targetFile: File,
        totalDurationSec: Double,
        notes: List<NoteSegment>
    ) {
        val totalSamples = (SAMPLE_RATE * totalDurationSec).toInt().coerceAtLeast(SAMPLE_RATE)
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt().coerceIn(0, totalSamples - 1)
            val lenSamples = (note.durationSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val endIdx = (startIdx + lenSamples).coerceAtMost(totalSamples)
            val attackSamples = (0.028 * SAMPLE_RATE).toInt().coerceAtLeast(1)

            for (i in startIdx until endIdx) {
                val localIdx = i - startIdx
                val t = localIdx.toDouble() / SAMPLE_RATE
                val attackEnv = if (localIdx < attackSamples) {
                    localIdx.toDouble() / attackSamples.toDouble()
                } else {
                    1.0
                }
                val decayEnv = exp(-2.35 * t / note.durationSec.coerceAtLeast(0.25))
                // Pure fundamental + warm 2nd & 3rd overtones for rich bell-like clarity
                val wave = sin(2.0 * PI * note.freqHz * t) +
                    0.32 * sin(2.0 * PI * (note.freqHz * 2.0) * t) * exp(-1.8 * t) +
                    0.11 * sin(2.0 * PI * (note.freqHz * 3.0) * t) * exp(-3.2 * t)

                mix[i] += note.amplitude * attackEnv * decayEnv * wave
            }
        }

        // Soft limiter to prevent clipping
        var peak = 0.0
        for (v in mix) {
            val av = kotlin.math.abs(v)
            if (av > peak) peak = av
        }
        val scale = if (peak > 0.92) 0.92 / peak else 1.0

        val pcmBytes = ByteArray(totalSamples * 2)
        val pcmBuffer = ByteBuffer.wrap(pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (v in mix) {
            val clamped = (v * scale).coerceIn(-1.0, 1.0)
            val sample16 = (clamped * 32767.0).toInt().toShort()
            pcmBuffer.putShort(sample16)
        }

        FileOutputStream(targetFile).use { out ->
            val dataSize = pcmBytes.size
            val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
                put("RIFF".toByteArray(Charsets.US_ASCII))
                putInt(36 + dataSize)
                put("WAVE".toByteArray(Charsets.US_ASCII))
                put("fmt ".toByteArray(Charsets.US_ASCII))
                putInt(16) // PCM chunk size
                putShort(1) // AudioFormat = 1 (PCM)
                putShort(1) // Mono
                putInt(SAMPLE_RATE)
                putInt(SAMPLE_RATE * 2) // ByteRate
                putShort(2) // BlockAlign
                putShort(16) // BitsPerSample
                put("data".toByteArray(Charsets.US_ASCII))
                putInt(dataSize)
            }
            out.write(header.array())
            out.write(pcmBytes)
        }
    }

    /**
     * Copies a user-picked custom audio file (MP3, WAV, OGG, M4A) from SAF into internal app storage
     * so playback works reliably offline even when screen is off or if the user moves the original file.
     */
    suspend fun importCustomAlertAudio(context: Context, sourceUri: Uri): Result<Pair<String, String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val resolver = context.contentResolver
                var displayName = "Custom_Adhan_Alert.mp3"
                var reportedSizeBytes = -1L
                resolver.query(
                    sourceUri,
                    arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIdx >= 0) {
                            val queried = cursor.getString(nameIdx)
                            if (!queried.isNullOrBlank()) {
                                displayName = queried
                            }
                        }
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            reportedSizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }

                if (reportedSizeBytes > MAX_CUSTOM_AUDIO_BYTES) {
                    error("Selected audio file exceeds the 15 MB limit.")
                }

                val mimeType = resolver.getType(sourceUri)?.lowercase(Locale.US).orEmpty()
                val rawExt = displayName.substringAfterLast('.', "").lowercase(Locale.US)
                val isSupportedAudio = mimeType.startsWith("audio/") || rawExt in ALLOWED_AUDIO_EXTENSIONS
                if (!isSupportedAudio) {
                    error("Please select a supported audio file (MP3, WAV, OGG, M4A, AAC, FLAC, or OPUS).")
                }

                val ext = rawExt.takeIf { it in ALLOWED_AUDIO_EXTENSIONS } ?: "mp3"
                val customDir = File(context.filesDir, CUSTOM_AUDIO_DIR_NAME).apply { mkdirs() }
                val destFile = File(customDir, "user_prayer_alert_${System.currentTimeMillis()}.$ext")

                try {
                    resolver.openInputStream(sourceUri)?.use { input ->
                        FileOutputStream(destFile).use { output ->
                            val buffer = ByteArray(8192)
                            var totalBytes = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                totalBytes += read
                                if (totalBytes > MAX_CUSTOM_AUDIO_BYTES) {
                                    error("Selected audio file exceeds the 15 MB limit.")
                                }
                                output.write(buffer, 0, read)
                            }
                        }
                    } ?: error("Unable to read selected audio file")

                    if (!destFile.exists() || destFile.length() < 128L) {
                        error("Selected audio file is empty")
                    }
                } catch (e: Throwable) {
                    runCatching { destFile.delete() }
                    throw e
                }

                // Clean up older custom copies only after the new audio file is validated and saved
                customDir.listFiles()
                    ?.filter { it.absolutePath != destFile.absolutePath }
                    ?.forEach { runCatching { it.delete() } }

                Pair(destFile.absolutePath, displayName)
            }
        }
}
