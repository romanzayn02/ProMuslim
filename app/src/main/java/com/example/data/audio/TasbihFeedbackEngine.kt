package com.example.data.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.domain.model.TasbihHapticStyle
import com.example.domain.model.TasbihTapSound
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Low-latency iPhone Taptic-inspired haptic & synthesized tap-sound feedback engine for Digital Tasbih.
 *
 * - Haptics: Uses Android's hardware linear-actuator VibrationEffect.Composition primitives
 *   (PRIMITIVE_TICK / PRIMITIVE_CLICK / PRIMITIVE_THUD / PRIMITIVE_QUICK_RISE) on API 30+,
 *   falling back cleanly to predefined VibrationEffects (API 29) and calibrated pulses (API 24-28).
 * - Audio: Synthesizes tiny 16-bit PCM WAV transients (iPhone Tock, Wooden Bead, Soft Tick,
 *   and a subtle Target-Complete double chime) into app cache and plays via SoundPool (<10ms latency)
 *   so rapid consecutive taps overlap smoothly without clipping.
 */
class TasbihFeedbackEngine(context: Context) {

    private val appContext = context.applicationContext
    private val vibrator: Vibrator? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }.getOrNull()

    private val soundPool: SoundPool? = runCatching {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        SoundPool.Builder()
            .setMaxStreams(4)
            .setAudioAttributes(attrs)
            .build()
    }.getOrNull()

    private val soundIds = mutableMapOf<TasbihTapSound, Int>()
    private var completeSoundId: Int = 0
    @Volatile
    private var released = false

    init {
        preloadSounds()
    }

    private fun preloadSounds() {
        val pool = soundPool ?: return
        runCatching {
            val dir = File(appContext.cacheDir, "tasbih_fx_v1").apply {
                if (!exists()) mkdirs()
            }
            val iphoneFile = ensureWav(dir, "iphone_tap.wav", ::synthesizeIphoneTap)
            val beadFile = ensureWav(dir, "wood_bead.wav", ::synthesizeWoodBead)
            val tickFile = ensureWav(dir, "soft_tick.wav", ::synthesizeSoftTick)
            val completeFile = ensureWav(dir, "cycle_complete.wav", ::synthesizeCycleComplete)

            soundIds[TasbihTapSound.IPHONE_TAP] = pool.load(iphoneFile.absolutePath, 1)
            soundIds[TasbihTapSound.WOOD_BEAD] = pool.load(beadFile.absolutePath, 1)
            soundIds[TasbihTapSound.SOFT_TICK] = pool.load(tickFile.absolutePath, 1)
            completeSoundId = pool.load(completeFile.absolutePath, 1)
        }
    }

    fun playTapFeedback(
        hapticStyle: TasbihHapticStyle,
        tapSound: TasbihTapSound,
        isCycleComplete: Boolean
    ) {
        if (released) return
        if (hapticStyle != TasbihHapticStyle.OFF) {
            triggerHaptic(hapticStyle, isCycleComplete)
        }
        if (tapSound != TasbihTapSound.OFF) {
            triggerSound(tapSound, isCycleComplete)
        }
    }

    fun previewHaptic(style: TasbihHapticStyle) {
        if (released || style == TasbihHapticStyle.OFF) return
        triggerHaptic(style, isCycleComplete = false)
    }

    fun previewSound(sound: TasbihTapSound) {
        if (released || sound == TasbihTapSound.OFF) return
        triggerSound(sound, isCycleComplete = false)
    }

    private fun triggerSound(sound: TasbihTapSound, isCycleComplete: Boolean) {
        val pool = soundPool ?: return
        val id = if (isCycleComplete && completeSoundId > 0) {
            completeSoundId
        } else {
            soundIds[sound] ?: 0
        }
        if (id > 0) {
            runCatching {
                val vol = if (isCycleComplete) 0.78f else 0.72f
                pool.play(id, vol, vol, 1, 0, 1.0f)
            }
        }
    }

    private fun triggerHaptic(style: TasbihHapticStyle, isCycleComplete: Boolean) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val supportsTickAndClick = vib.areAllPrimitivesSupported(
                    VibrationEffect.Composition.PRIMITIVE_TICK,
                    VibrationEffect.Composition.PRIMITIVE_CLICK
                )
                if (supportsTickAndClick) {
                    val supportsLowTick = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                        vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_LOW_TICK)
                    val comp = VibrationEffect.startComposition()
                    if (isCycleComplete) {
                        when (style) {
                            TasbihHapticStyle.LIGHT -> {
                                val prim = if (supportsLowTick) {
                                    VibrationEffect.Composition.PRIMITIVE_LOW_TICK
                                } else {
                                    VibrationEffect.Composition.PRIMITIVE_TICK
                                }
                                comp.addPrimitive(prim, 0.35f)
                                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.38f, 55)
                            }
                            TasbihHapticStyle.MEDIUM -> {
                                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.55f)
                                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.65f, 58)
                            }
                            TasbihHapticStyle.STRONG -> {
                                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.85f)
                                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1.0f, 60)
                            }
                            TasbihHapticStyle.OFF -> return
                        }
                    } else {
                        when (style) {
                            TasbihHapticStyle.LIGHT -> {
                                // Whisper-soft iPhone Taptic light tap tuned for strong X-axis linear motors
                                if (supportsLowTick) {
                                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.30f)
                                } else {
                                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.20f)
                                }
                            }
                            TasbihHapticStyle.MEDIUM -> {
                                comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.52f)
                            }
                            TasbihHapticStyle.STRONG -> {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                                    vib.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_THUD)
                                ) {
                                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_THUD, 0.92f)
                                } else {
                                    comp.addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 0.90f)
                                }
                            }
                            TasbihHapticStyle.OFF -> return
                        }
                    }
                    vib.vibrate(comp.compose())
                    return
                }
            }

            // Prefer fine-grained amplitude control over fixed predefined effects so Light stays genuinely gentle
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vib.hasAmplitudeControl()) {
                if (isCycleComplete) {
                    val (dur1, amp1, dur2, amp2) = when (style) {
                        TasbihHapticStyle.LIGHT -> listOf(6, 48, 8, 68)
                        TasbihHapticStyle.MEDIUM -> listOf(12, 115, 16, 145)
                        TasbihHapticStyle.STRONG -> listOf(20, 210, 26, 250)
                        TasbihHapticStyle.OFF -> return
                    }
                    vib.vibrate(
                        VibrationEffect.createWaveform(
                            longArrayOf(0L, dur1.toLong(), 55L, dur2.toLong()),
                            intArrayOf(0, amp1, 0, amp2),
                            -1
                        )
                    )
                } else {
                    val (ms, amp) = when (style) {
                        TasbihHapticStyle.LIGHT -> 5L to 36
                        TasbihHapticStyle.MEDIUM -> 11L to 105
                        TasbihHapticStyle.STRONG -> 22L to 215
                        TasbihHapticStyle.OFF -> return
                    }
                    vib.vibrate(VibrationEffect.createOneShot(ms, amp))
                }
                return
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val effectId = if (isCycleComplete) {
                    VibrationEffect.EFFECT_DOUBLE_CLICK
                } else {
                    when (style) {
                        TasbihHapticStyle.LIGHT -> VibrationEffect.EFFECT_TICK
                        TasbihHapticStyle.MEDIUM -> VibrationEffect.EFFECT_CLICK
                        TasbihHapticStyle.STRONG -> VibrationEffect.EFFECT_HEAVY_CLICK
                        TasbihHapticStyle.OFF -> return
                    }
                }
                vib.vibrate(VibrationEffect.createPredefined(effectId))
                return
            }

            @Suppress("DEPRECATION")
            val ms = when {
                isCycleComplete -> 32L
                style == TasbihHapticStyle.LIGHT -> 6L
                style == TasbihHapticStyle.MEDIUM -> 14L
                else -> 24L
            }
            @Suppress("DEPRECATION")
            vib.vibrate(ms)
        }
    }

    fun release() {
        released = true
        runCatching { soundPool?.release() }
        soundIds.clear()
    }

    private fun ensureWav(dir: File, name: String, generator: () -> ShortArray): File {
        val file = File(dir, name)
        if (file.exists() && file.length() > 44L) return file
        val samples = generator()
        writeMonoPcmWav(file, samples, SAMPLE_RATE)
        return file
    }

    /**
     * Crisp iOS-style tactile "tock" tap (~12ms): quick low-mid damped body + delicate initial snap.
     */
    private fun synthesizeIphoneTap(): ShortArray {
        val count = (SAMPLE_RATE * 0.014).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0006).coerceAtMost(1.0)
            // Primary woody-tactile resonance (~840 Hz downward pitch bend to ~520 Hz)
            val bodyFreq = 840.0 - 320.0 * (t / 0.014)
            val body = sin(2.0 * PI * bodyFreq * t) * exp(-t * 360.0)
            // Crisp click transient (~2150 Hz) in the first 3ms
            val snap = sin(2.0 * PI * 2150.0 * t) * exp(-t * 1100.0) * 0.45
            val sample = (body * 0.78 + snap) * attack
            out[i] = (sample.coerceIn(-1.0, 1.0) * 24000.0).toInt().toShort()
        }
        return out
    }

    /**
     * Authentic wooden Tasbih bead knock (~20ms): warm hollow wood harmonics + subtle contact click.
     */
    private fun synthesizeWoodBead(): ShortArray {
        val count = (SAMPLE_RATE * 0.022).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0005).coerceAtMost(1.0)
            val fundamental = sin(2.0 * PI * 1260.0 * t) * exp(-t * 240.0) * 0.72
            val overtone = sin(2.0 * PI * 2740.0 * t) * exp(-t * 480.0) * 0.36
            val click = sin(2.0 * PI * 4200.0 * t) * exp(-t * 1350.0) * 0.25
            val sample = (fundamental + overtone + click) * attack
            out[i] = (sample.coerceIn(-1.0, 1.0) * 23500.0).toInt().toShort()
        }
        return out
    }

    /**
     * Gentle crystalline micro-tick (~9ms): ultra-light mechanical detent click.
     */
    private fun synthesizeSoftTick(): ShortArray {
        val count = (SAMPLE_RATE * 0.009).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val attack = (t / 0.0004).coerceAtMost(1.0)
            val tone = sin(2.0 * PI * 2950.0 * t) * exp(-t * 680.0) * 0.65
            val sub = sin(2.0 * PI * 1450.0 * t) * exp(-t * 520.0) * 0.35
            val sample = (tone + sub) * attack
            out[i] = (sample.coerceIn(-1.0, 1.0) * 20000.0).toInt().toShort()
        }
        return out
    }

    /**
     * Subtle two-note completion chime (A5 -> E6, ~210ms) when completing a 33 / 99 / 100 dhikr cycle.
     */
    private fun synthesizeCycleComplete(): ShortArray {
        val count = (SAMPLE_RATE * 0.22).toInt()
        val out = ShortArray(count)
        val secondNoteStart = 0.068
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE
            val n1Attack = (t / 0.003).coerceAtMost(1.0)
            val note1 = sin(2.0 * PI * 880.0 * t) * exp(-t * 24.0) * n1Attack * 0.55
            val note2 = if (t >= secondNoteStart) {
                val t2 = t - secondNoteStart
                val n2Attack = (t2 / 0.003).coerceAtMost(1.0)
                (sin(2.0 * PI * 1318.5 * t2) * 0.65 + sin(2.0 * PI * 2637.0 * t2) * 0.15) *
                    exp(-t2 * 22.0) * n2Attack
            } else {
                0.0
            }
            val sample = (note1 + note2).coerceIn(-1.0, 1.0)
            out[i] = (sample * 21000.0).toInt().toShort()
        }
        return out
    }

    private fun writeMonoPcmWav(file: File, samples: ShortArray, sampleRate: Int) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // byte rate
            putShort(2) // block align
            putShort(16) // bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        val pcm = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcm.putShort(s)
        }
        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcm.array())
        }
    }

    companion object {
        private const val SAMPLE_RATE = 44_100
    }
}
