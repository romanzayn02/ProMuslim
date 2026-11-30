package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.alarm.PrayerAlertPlaybackService
import com.example.data.alarm.PrayerVoiceAnnouncer
import com.example.data.local.AdhkarAndNamesCatalog
import com.example.data.local.BangladeshDistrictsCatalog
import com.example.data.local.SurahCatalog
import com.example.domain.model.AppLanguage
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `package name, app name, and Bangla Islamic catalogs are valid`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals(BuildConfig.APPLICATION_ID, context.packageName)
        assertEquals("Pro Muslim", context.getString(R.string.app_name))
        assertEquals(64, BangladeshDistrictsCatalog.bangladesh64Districts.size)
        assertEquals(114, SurahCatalog.all114Surahs.size)
        assertTrue(SurahCatalog.all114Surahs.all { it.banglaName.isNotBlank() && it.banglaMeaning.isNotBlank() })
        assertEquals(99, AdhkarAndNamesCatalog.asmaUlHusna99.size)
        assertTrue(AdhkarAndNamesCatalog.authenticDuas.all { it.translationBn.isNotBlank() })
    }

    @Test
    fun `prayer alert notification deletes legacy v1 channel, sets ALARM category for wake, and routes vibration channels`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Simulate legacy v1 channel from prior install
        nm.createNotificationChannel(
            NotificationChannel(
                "pro_muslim_waqt_alerts_v1",
                "Legacy",
                NotificationManager.IMPORTANCE_HIGH
            )
        )

        PrayerAlertPlaybackService.ensureChannel(context)

        assertNull(nm.getNotificationChannel("pro_muslim_waqt_alerts_v1"))

        val vibChannel = nm.getNotificationChannel(PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS)
        assertNotNull(vibChannel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, vibChannel!!.importance)
        assertTrue(vibChannel.shouldVibrate())
        assertEquals(Notification.VISIBILITY_PUBLIC, vibChannel.lockscreenVisibility)

        val noVibChannel = nm.getNotificationChannel(PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS_NO_VIB)
        assertNotNull(noVibChannel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, noVibChannel!!.importance)
        assertFalse(noVibChannel.shouldVibrate())

        val audibleFallbackChannel = nm.getNotificationChannel(
            PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS_AUDIBLE_FALLBACK
        )
        assertNotNull(audibleFallbackChannel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, audibleFallbackChannel!!.importance)
        assertNotNull(audibleFallbackChannel.sound)

        val fgPreviewChannel = nm.getNotificationChannel(PrayerAlertPlaybackService.CHANNEL_ID_FOREGROUND_PLAYBACK)
        assertNotNull(fgPreviewChannel)
        assertEquals(NotificationManager.IMPORTANCE_LOW, fgPreviewChannel!!.importance)

        val bannerOnlyNotif = PrayerAlertPlaybackService.buildWaqtNotification(
            context = context,
            notificationId = PrayerAlertPlaybackService.notificationIdForTarget(PrayerAlertTarget.FAJR_END),
            lang = AppLanguage.ENGLISH,
            useBnDigits = false,
            target = PrayerAlertTarget.FAJR_END,
            waqtWindow = "05:01 – 06:20",
            offsetMins = -15,
            attachFullScreenIntent = false,
            isTestAlert = false,
            vibrateEnabled = false
        )
        assertEquals(R.drawable.ic_stat_prayer_alert, bannerOnlyNotif.smallIcon.resId)
        assertNull(bannerOnlyNotif.fullScreenIntent)
        assertEquals(Notification.CATEGORY_REMINDER, bannerOnlyNotif.category)
        assertEquals(PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS_NO_VIB, bannerOnlyNotif.channelId)

        val wakeNotif = PrayerAlertPlaybackService.buildWaqtNotification(
            context = context,
            notificationId = PrayerAlertPlaybackService.notificationIdForTarget(PrayerAlertTarget.MAGHRIB),
            lang = AppLanguage.BANGLA,
            useBnDigits = true,
            target = PrayerAlertTarget.MAGHRIB,
            waqtWindow = "17:12 – 18:31",
            offsetMins = 0,
            attachFullScreenIntent = true,
            isTestAlert = false,
            vibrateEnabled = true
        )
        assertEquals(R.drawable.ic_stat_prayer_alert, wakeNotif.smallIcon.resId)
        assertNotNull(wakeNotif.fullScreenIntent)
        assertEquals(Notification.CATEGORY_ALARM, wakeNotif.category)
        assertEquals(Notification.VISIBILITY_PUBLIC, wakeNotif.visibility)
        assertEquals(PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS, wakeNotif.channelId)

        val fallbackAudibleNotif = PrayerAlertPlaybackService.buildWaqtNotification(
            context = context,
            notificationId = PrayerAlertPlaybackService.notificationIdForTarget(PrayerAlertTarget.ISHA, isTestAlert = true),
            lang = AppLanguage.BANGLA,
            useBnDigits = true,
            target = PrayerAlertTarget.ISHA,
            waqtWindow = "18:31 – 04:56",
            offsetMins = 0,
            attachFullScreenIntent = false,
            isTestAlert = true,
            vibrateEnabled = true,
            useAudibleFallbackChannel = true
        )
        assertEquals(
            PrayerAlertPlaybackService.CHANNEL_ID_PRAYER_ALERTS_AUDIBLE_FALLBACK,
            fallbackAudibleNotif.channelId
        )
        assertNull(fallbackAudibleNotif.fullScreenIntent)

        // Verify Qur'an background playback channel and broadcast-backed delete intent
        com.example.data.audio.QuranAudioPlaybackService.ensureChannel(context)
        val quranChannel = nm.getNotificationChannel(com.example.data.audio.QuranAudioPlaybackService.CHANNEL_ID)
        assertNotNull(quranChannel)
        val quranNotif = com.example.data.audio.QuranAudioPlaybackService.buildNotification(
            context = context,
            state = com.example.data.audio.AudioPlaybackState(
                isPlaying = false,
                isBuffering = false,
                activeSurahNumber = 1,
                activeSurahName = "Al-Fatihah",
                activeAyahNumber = 1,
                totalAyahsInQueue = 7,
                canSkipPrevious = false,
                canSkipNext = true
            )
        )
        assertEquals(com.example.data.audio.QuranAudioPlaybackService.CHANNEL_ID, quranNotif.channelId)
        assertNotNull(quranNotif.deleteIntent)
    }

    @Test
    fun `bangla voice announcer generates non-empty natural scripts`() {
        val fajrScript = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.BANGLA_VOICE,
            target = PrayerAlertTarget.FAJR,
            offsetMins = 0
        )
        assertTrue(fajrScript.contains("ফজরের"))

        val fajrEndScript = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.BANGLA_VOICE,
            target = PrayerAlertTarget.FAJR,
            offsetMins = FAJR_OFFSET_15M_BEFORE_END
        )
        assertTrue(fajrEndScript.contains("পনেরো মিনিট"))

        val maghribScript = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.BANGLA_VOICE,
            target = PrayerAlertTarget.MAGHRIB,
            offsetMins = 0
        )
        assertTrue(maghribScript.contains("মাগরিবের"))
        assertTrue(maghribScript.contains("ইফতারের"))
    }

    @Test
    fun `lock-screen test alarm schedules AlarmClock and receiver posts notification synchronously`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager
        org.robolectric.shadows.ShadowAlarmManager.setCanScheduleExactAlarms(true)
        val scheduler = com.example.data.alarm.PrayerAlertScheduler(context)

        val triggerAt = scheduler.scheduleDelayedLockScreenTestAlert(
            delaySeconds = 10,
            target = PrayerAlertTarget.ASR,
            waqtWindow = "15:36 – 17:11",
            offsetMins = 0,
            settings = com.example.data.local.UserSettingsSnapshot()
        )
        val nextAlarmClock = alarmManager.nextAlarmClock
        assertNotNull(nextAlarmClock)
        assertEquals(triggerAt, nextAlarmClock!!.triggerTime)

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val postedId = PrayerAlertPlaybackService.postSynchronousWaqtNotificationFromReceiver(
            context = context,
            target = PrayerAlertTarget.ASR,
            waqtWindow = "15:36 – 17:11",
            offsetMins = 0,
            isTestAlert = true,
            lang = AppLanguage.ENGLISH,
            useBnDigits = false,
            wakeScreen = true,
            vibrate = true
        )
        assertEquals(PrayerAlertPlaybackService.TEST_ALERT_NOTIFICATION_ID, postedId)
        assertTrue(nm.activeNotifications.any { it.id == postedId })
    }

    @Test
    fun `settings cloud serializer round-trips full settings cleanly and falls back custom audio on fresh device`() {
        val original = com.example.data.local.UserSettingsSnapshot(
            appLanguage = AppLanguage.ENGLISH,
            useBanglaDigits = false,
            location = com.example.domain.model.CityLocation(
                cityName = "Sylhet",
                countryName = "Bangladesh",
                latitude = 24.8949,
                longitude = 91.8687,
                isGpsDetected = true,
                cityNameBn = "সিলেট",
                countryNameBn = "বাংলাদেশ",
                timeZoneId = "Asia/Dhaka",
                subAreaName = "Zindabazar",
                subAreaNameBn = "জিন্দাবাজার",
                altitudeMeters = 28.0,
                accuracyMeters = 12.5f
            ),
            calculationMethod = com.example.domain.model.CalculationMethod.CUSTOM,
            asrMadhab = com.example.domain.model.AsrMadhab.STANDARD,
            highLatitudeRule = com.example.domain.model.HighLatitudeRule.ONE_SEVENTH,
            customFajrAngle = 19.5,
            customIshaAngle = 17.5,
            hijriDayOffset = -1,
            sahriWarningMinutes = 3,
            forbiddenBufferMinutes = 16,
            waqtOffsets = com.example.domain.model.WaqtMinuteOffsets(
                fajr = 2, sunrise = -1, dhuhr = 1, asr = -2, maghrib = 3, isha = 4
            ),
            use24HourFormat = true,
            themePreference = com.example.domain.model.ThemePreference.DARK,
            designStyle = com.example.domain.model.DesignStyle.LIQUID_GLASS,
            onlyProperSalahTimes = true,
            showForbiddenOnHome = false,
            showNaflOnHome = false,
            showTrackerOnHome = false,
            lastRead = com.example.domain.model.LastReadProgress(
                surahNumber = 36,
                surahEnglishName = "Ya-Sin",
                surahArabicName = "يس",
                ayahNumber = 42
            ),
            arabicFontSizeSp = 34f,
            tasbihPresetId = "alhamdulillah",
            tasbihTarget = 100,
            tasbihCurrent = 47,
            tasbihSessionTotal = 147,
            tasbihLifetimeTotal = 5400,
            favoriteDuaIds = setOf("morning_1", "travel_2"),
            prayerAlerts = com.example.domain.model.PrayerAlertsSettings(
                soundOption = PrayerAlertSoundOption.CUSTOM_FILE,
                customAudioPath = "/data/user/0/app/files/custom_adhan.mp3",
                customAudioName = "Makkah Adhan.mp3",
                wakeScreenWhenOff = false,
                vibrateOnAlert = false,
                respectSilentMode = true,
                useAlarmAudioStream = false,
                fajrEnabled = true,
                dhuhrEnabled = true,
                asrMakruhEnabled = true,
                asrMakruhOffsetMins = -10,
                ishaEnabled = true,
                sahriEnabled = true,
                sahriOffsetMins = -15
            ),
            homeUi = com.example.domain.model.HomeUiCustomization(
                showDateChip = false,
                showQiblaCard = false,
                heroDensity = com.example.domain.model.HeroCardDensity.COMPACT,
                heroFontScale = 1.15f,
                cardCornerRadiusDp = 24,
                useFloatingNavBar = false,
                navBarHideMode = com.example.domain.model.NavBarHideMode.AUTO_HIDE
            ),
            isPeriodModeActive = true,
            enableTabSlideTransition = false,
            colorPalette = com.example.domain.model.AppColorPalette.MEDINA_SAPPHIRE,
            liquidGlassConfig = com.example.domain.model.LiquidGlassConfig(
                frost = 0.72f,
                optics = 0.65f,
                specularEnabled = false
            ),
            quranCrossfadeMs = 350,
            minFardForStreak = 3,
            minAmalsForStreak = 2,
            amalsCatalog = com.example.domain.model.AmalDefinition.defaultList + com.example.domain.model.AmalDefinition(
                id = "custom_charity",
                titleBn = "দৈনিক সদকা",
                titleEn = "Daily Charity",
                subtitleBn = "যতটুকু সম্ভব",
                subtitleEn = "Any amount",
                excusedDuringPeriod = false,
                isBuiltIn = false
            ),
            permissionsConfirmed = true
        )

        val json = com.example.data.local.SettingsCloudSerializer.serialize(original)
        assertTrue(json.length in 100..24000)

        // Restore onto a fresh device with permissionsConfirmed = false and no local custom audio file
        val freshLocal = com.example.data.local.UserSettingsSnapshot(
            tasbihLifetimeTotal = 200,
            permissionsConfirmed = false
        )
        val restored = com.example.data.local.SettingsCloudSerializer.deserialize(json, freshLocal)
        assertNotNull(restored)
        restored!!

        assertEquals(AppLanguage.ENGLISH, restored.appLanguage)
        assertFalse(restored.useBanglaDigits)
        assertEquals("Sylhet", restored.location.cityName)
        assertEquals("Zindabazar", restored.location.subAreaName)
        assertEquals(com.example.domain.model.CalculationMethod.CUSTOM, restored.calculationMethod)
        assertEquals(19.5, restored.customFajrAngle, 0.001)
        assertEquals(com.example.domain.model.DesignStyle.LIQUID_GLASS, restored.designStyle)
        assertEquals(com.example.domain.model.AppColorPalette.MEDINA_SAPPHIRE, restored.colorPalette)
        assertEquals(0.72f, restored.liquidGlassConfig.frost, 0.001f)
        assertEquals(36, restored.lastRead.surahNumber)
        assertEquals(42, restored.lastRead.ayahNumber)
        assertEquals(5400, restored.tasbihLifetimeTotal)
        assertEquals(setOf("morning_1", "travel_2"), restored.favoriteDuaIds)
        assertEquals(com.example.domain.model.NavBarHideMode.AUTO_HIDE, restored.homeUi.navBarHideMode)
        assertFalse(restored.homeUi.useFloatingNavBar)
        assertFalse(restored.homeUi.showQiblaCard)
        assertEquals(350, restored.quranCrossfadeMs)
        assertEquals(3, restored.minFardForStreak)
        assertEquals(2, restored.minAmalsForStreak)
        assertEquals(7, restored.amalsCatalog.size)
        assertEquals("custom_charity", restored.amalsCatalog.last().id)
        assertEquals("Daily Charity", restored.amalsCatalog.last().titleEn)
        assertTrue(restored.isPeriodModeActive)
        // Fresh device lacks local customAudioPath -> falls back cleanly to SPIRITUAL_CHIME
        assertEquals(PrayerAlertSoundOption.SPIRITUAL_CHIME, restored.prayerAlerts.soundOption)
        // Device-local permissionsConfirmed stays false on the fresh device
        assertFalse(restored.permissionsConfirmed)
    }
}


