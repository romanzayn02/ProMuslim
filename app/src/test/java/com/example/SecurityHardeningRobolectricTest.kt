package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.alarm.PrayerSoundSynthesizer
import com.example.data.repository.ProMuslimRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecurityHardeningRobolectricTest {

    @Test
    fun `custom alert audio confinement blocks directory traversal and outside files`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val allowedDir = File(context.filesDir, "custom_alert_audio").apply { mkdirs() }
        val outsideFile = File(context.filesDir, "outside_secret.mp3").apply {
            writeBytes(ByteArray(512) { 0x42 })
        }
        val validFile = File(allowedDir, "adhan_test.mp3").apply {
            writeBytes(ByteArray(512) { 0x41 })
        }

        // Direct outside path must be rejected
        assertNull(PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, outsideFile.absolutePath))

        // Path traversal escaping custom_alert_audio must be rejected
        val traversalPath = File(allowedDir, "../outside_secret.mp3").path
        assertNull(PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, traversalPath))

        // Empty / blank / system paths must be rejected
        assertNull(PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, ""))
        assertNull(PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, "/etc/hosts"))

        // Confined file inside custom_alert_audio with valid size must be accepted
        val resolved = PrayerSoundSynthesizer.isConfinedCustomAudioFile(context, validFile.absolutePath)
        assertNotNull(resolved)
        assertEquals(validFile.canonicalPath, resolved!!.path)
    }

    @Test
    fun `quran audio URL sanitizer enforces HTTPS and allowlisted CDN hosts`() {
        val trusted = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3"
        assertEquals(trusted, ProMuslimRepository.sanitizeQuranAudioUrl(trusted, 1))

        val expectedFallback = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3"
        // Cleartext HTTP rejected
        assertEquals(
            expectedFallback,
            ProMuslimRepository.sanitizeQuranAudioUrl("http://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3", 7)
        )
        // Untrusted third-party host rejected
        assertEquals(
            expectedFallback,
            ProMuslimRepository.sanitizeQuranAudioUrl("https://attacker.example/evil.mp3", 7)
        )
        // Local file URI rejected
        assertEquals(
            expectedFallback,
            ProMuslimRepository.sanitizeQuranAudioUrl("file:///data/data/com.rzlabs.muslim3/databases/pro_muslim.db", 7)
        )
        // Blank/null falls back deterministically
        assertEquals(expectedFallback, ProMuslimRepository.sanitizeQuranAudioUrl(null, 7))
        assertEquals(expectedFallback, ProMuslimRepository.sanitizeQuranAudioUrl("   ", 7))
    }
}
