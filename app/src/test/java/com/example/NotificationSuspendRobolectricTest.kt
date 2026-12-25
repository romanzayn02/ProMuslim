package com.example

import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.local.SettingsCloudSerializer
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.NotificationSuspendPreset
import com.example.domain.model.PrayerAlertsSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationSuspendRobolectricTest {

    private val dhakaTz: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")
    private val kurigramLoc = CityLocation(
        cityName = "Kurigram",
        countryName = "Bangladesh",
        latitude = 25.95,
        longitude = 89.68,
        timeZoneId = "Asia/Dhaka"
    )

    @Test
    fun `effective suspension state distinguishes active indefinite future-timed and expired`() {
        val now = 1_800_000_000_000L

        val active = PrayerAlertsSettings(notificationsSuspended = false, suspendedUntilEpochMs = 0L)
        assertFalse(active.isEffectivelySuspended(now))
        assertFalse(active.isTimedSuspendActive(now))

        val indefinite = PrayerAlertsSettings(notificationsSuspended = true, suspendedUntilEpochMs = 0L)
        assertTrue(indefinite.isEffectivelySuspended(now))
        assertFalse(indefinite.isTimedSuspendActive(now))

        val timedFuture = PrayerAlertsSettings(
            notificationsSuspended = true,
            suspendedUntilEpochMs = now + 3_600_000L
        )
        assertTrue(timedFuture.isEffectivelySuspended(now))
        assertTrue(timedFuture.isTimedSuspendActive(now))

        val timedExpired = PrayerAlertsSettings(
            notificationsSuspended = true,
            suspendedUntilEpochMs = now - 1_000L
        )
        assertFalse(timedExpired.isEffectivelySuspended(now))
        assertFalse(timedExpired.isTimedSuspendActive(now))
    }

    @Test
    fun `suspended notifications suppress all scheduled alerts while preserving individual toggles`() {
        val noonCal = Calendar.getInstance(dhakaTz).apply {
            set(2026, Calendar.NOVEMBER, 18, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = noonCal.timeInMillis

        val enabledAlerts = PrayerAlertsSettings(
            fajrEnabled = true,
            dhuhrEnabled = true,
            asrEnabled = true,
            maghribEnabled = true,
            ishaEnabled = true
        )
        val baseSettings = UserSettingsSnapshot(
            location = kurigramLoc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI,
            use24HourFormat = true,
            prayerAlerts = enabledAlerts
        )

        // Active -> 5 upcoming alerts scheduled
        val activeScheduled = PrayerAlertScheduler.computeNextAlertInstances(baseSettings, now)
        assertEquals(5, activeScheduled.size)

        // Indefinitely suspended -> 0 scheduled, individual toggles preserved
        val mutedIndefinite = baseSettings.copy(
            prayerAlerts = enabledAlerts.copy(notificationsSuspended = true, suspendedUntilEpochMs = 0L)
        )
        assertTrue(PrayerAlertScheduler.computeNextAlertInstances(mutedIndefinite, now).isEmpty())
        assertEquals(5, mutedIndefinite.prayerAlerts.activeFardCount)

        // Timed pause in future -> 0 scheduled during window, 5 scheduled immediately after expiry
        val resumeAt = now + 3_600_000L
        val timedPaused = baseSettings.copy(
            prayerAlerts = enabledAlerts.copy(
                notificationsSuspended = true,
                suspendedUntilEpochMs = resumeAt
            )
        )
        assertTrue(PrayerAlertScheduler.computeNextAlertInstances(timedPaused, now).isEmpty())
        assertEquals(
            5,
            PrayerAlertScheduler.computeNextAlertInstances(timedPaused, resumeAt + 1_000L).size
        )
    }

    @Test
    fun `timed suspend presets compute accurate resume timestamps`() {
        // Nov 18, 2026 at 12:00 PM Dhaka time (today's Fajr 05:01 already passed, tomorrow's Fajr is 05:02)
        val noonCal = Calendar.getInstance(dhakaTz).apply {
            set(2026, Calendar.NOVEMBER, 18, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = noonCal.timeInMillis
        val settings = UserSettingsSnapshot(
            location = kurigramLoc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI
        )

        assertEquals(
            now + 3_600_000L,
            PrayerAlertScheduler.computePresetResumeEpochMillis(
                NotificationSuspendPreset.ONE_HOUR,
                settings,
                now
            )
        )
        assertEquals(
            now + 3L * 3_600_000L,
            PrayerAlertScheduler.computePresetResumeEpochMillis(
                NotificationSuspendPreset.THREE_HOURS,
                settings,
                now
            )
        )
        assertEquals(
            0L,
            PrayerAlertScheduler.computePresetResumeEpochMillis(
                NotificationSuspendPreset.INDEFINITE,
                settings,
                now
            )
        )

        // Next Fajr resumes 1 minute before tomorrow's Fajr (Nov 19 at 05:01)
        val expectedFajrResume = Calendar.getInstance(dhakaTz).apply {
            set(2026, Calendar.NOVEMBER, 19, 5, 1, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(
            expectedFajrResume,
            PrayerAlertScheduler.computePresetResumeEpochMillis(
                NotificationSuspendPreset.UNTIL_NEXT_FAJR,
                settings,
                now
            )
        )

        // Until tomorrow 8:00 AM -> Nov 19 at 08:00
        val expectedTomorrow8Am = Calendar.getInstance(dhakaTz).apply {
            set(2026, Calendar.NOVEMBER, 19, 8, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        assertEquals(
            expectedTomorrow8Am,
            PrayerAlertScheduler.computePresetResumeEpochMillis(
                NotificationSuspendPreset.UNTIL_TOMORROW_8AM,
                settings,
                now
            )
        )
    }

    @Test
    fun `settings cloud serializer round-trips suspend flags and ignores expired timed pauses`() {
        val futureMs = System.currentTimeMillis() + 7_200_000L
        val timedSnapshot = UserSettingsSnapshot(
            prayerAlerts = PrayerAlertsSettings(
                notificationsSuspended = true,
                suspendedUntilEpochMs = futureMs,
                fajrEnabled = true,
                maghribEnabled = true
            )
        )
        val jsonTimed = SettingsCloudSerializer.serialize(timedSnapshot)
        val restoredTimed = SettingsCloudSerializer.deserialize(jsonTimed, UserSettingsSnapshot())
        assertNotNull(restoredTimed)
        assertTrue(restoredTimed!!.prayerAlerts.notificationsSuspended)
        assertEquals(futureMs, restoredTimed.prayerAlerts.suspendedUntilEpochMs)
        assertTrue(restoredTimed.prayerAlerts.fajrEnabled)
        assertTrue(restoredTimed.prayerAlerts.maghribEnabled)

        // Indefinite suspend round-trips cleanly
        val indefiniteSnapshot = UserSettingsSnapshot(
            prayerAlerts = PrayerAlertsSettings(
                notificationsSuspended = true,
                suspendedUntilEpochMs = 0L
            )
        )
        val restoredIndefinite = SettingsCloudSerializer.deserialize(
            SettingsCloudSerializer.serialize(indefiniteSnapshot),
            UserSettingsSnapshot()
        )
        assertNotNull(restoredIndefinite)
        assertTrue(restoredIndefinite!!.prayerAlerts.notificationsSuspended)
        assertEquals(0L, restoredIndefinite.prayerAlerts.suspendedUntilEpochMs)

        // Expired timed pause from cloud automatically clears on restore
        val expiredSnapshot = UserSettingsSnapshot(
            prayerAlerts = PrayerAlertsSettings(
                notificationsSuspended = true,
                suspendedUntilEpochMs = System.currentTimeMillis() - 60_000L
            )
        )
        val restoredExpired = SettingsCloudSerializer.deserialize(
            SettingsCloudSerializer.serialize(expiredSnapshot),
            UserSettingsSnapshot()
        )
        assertNotNull(restoredExpired)
        assertFalse(restoredExpired!!.prayerAlerts.notificationsSuspended)
        assertEquals(0L, restoredExpired.prayerAlerts.suspendedUntilEpochMs)

        // All 4 Makruh alerts + offsets + autoEnableSahriInRamadan round-trip cleanly
        val makruhSnapshot = UserSettingsSnapshot(
            prayerAlerts = PrayerAlertsSettings(
                sunriseMakruhEnabled = true,
                sunriseMakruhOffsetMins = -5,
                zawalMakruhEnabled = true,
                zawalMakruhOffsetMins = -10,
                asrMakruhEnabled = true,
                ishaMakruhEnabled = true,
                autoEnableSahriInRamadan = true
            )
        )
        val restoredMakruh = SettingsCloudSerializer.deserialize(
            SettingsCloudSerializer.serialize(makruhSnapshot),
            UserSettingsSnapshot()
        )
        assertNotNull(restoredMakruh)
        assertTrue(restoredMakruh!!.prayerAlerts.sunriseMakruhEnabled)
        assertEquals(-5, restoredMakruh.prayerAlerts.sunriseMakruhOffsetMins)
        assertTrue(restoredMakruh.prayerAlerts.zawalMakruhEnabled)
        assertEquals(-10, restoredMakruh.prayerAlerts.zawalMakruhOffsetMins)
        assertTrue(restoredMakruh.prayerAlerts.autoEnableSahriInRamadan)
        assertEquals(4, restoredMakruh.prayerAlerts.activeMakruhCount)
    }

    @Test
    fun `bundled quran text loader parses ndjson surah line preserving bookmarks and audio urls`() {
        val sampleLine =
            """{"s":112,"a":[[1,6222,30,"قُلْ هُوَ ٱللَّهُ أَحَدٌ","Say, He is Allah, One","বলুন, তিনি আল্লাহ, এক"],[2,6223,30,"ٱللَّهُ ٱلصَّمَدُ","Allah, the Eternal Refuge","আল্লাহ অমুখাপেক্ষী"]]}"""
        val parsed = com.example.data.local.BundledQuranTextLoader.parseSurahLine(
            line = sampleLine,
            bookmarkedAyahNumbers = setOf(2)
        )
        assertEquals(2, parsed.size)
        assertEquals(112, parsed[0].surahNumber)
        assertEquals(6222, parsed[0].globalAyahNumber)
        assertEquals("https://cdn.islamic.network/quran/audio/128/ar.alafasy/6222.mp3", parsed[0].audioUrl)
        assertFalse(parsed[0].isBookmarked)
        assertTrue(parsed[1].isBookmarked)
        assertEquals("আল্লাহ অমুখাপেক্ষী", parsed[1].translationBn)
    }
}
