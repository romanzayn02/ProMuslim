package com.example

import com.example.data.alarm.PrayerAlertScheduler
import com.example.data.alarm.PrayerVoiceAnnouncer
import com.example.data.local.AdhkarAndNamesCatalog
import com.example.data.local.BangladeshDistrictsCatalog
import com.example.data.local.SalahDuasCatalog
import com.example.data.local.SurahCatalog
import com.example.data.local.UserSettingsSnapshot
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.localization.AppStrings
import com.example.domain.model.AmalStreakCalculator
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyAmalItem
import com.example.domain.model.DuaCategory
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import com.example.domain.model.PrayerAlertsSettings
import com.example.domain.model.PrayerName
import com.example.domain.model.WaqtMinuteOffsets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs

class ExampleUnitTest {

    @Test
    fun `qibla bearing from Dhaka points west-northwest toward Makkah`() {
        val dhaka = BangladeshDistrictsCatalog.bangladesh64Districts.first()
        val bearingDhaka = SolarPrayerCalculator.calculateQiblaBearing(dhaka.latitude, dhaka.longitude)
        assertEquals(277.6f, bearingDhaka, 1.0f)
    }

    @Test
    fun `fiqh precautionary solar timings match exact Bangladesh schedule and Duha Zawal countdown`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Kurigram",
            countryName = "Bangladesh",
            latitude = 25.95,
            longitude = 89.68,
            isGpsDetected = true,
            cityNameBn = "কুড়িগ্রাম",
            countryNameBn = "বাংলাদেশ",
            timeZoneId = "Asia/Dhaka"
        )

        val solarNov18 = SolarPrayerCalculator.calculateSolarDayTimings(
            year = 2026,
            month1Based = 11,
            day = 18,
            latitude = loc.latitude,
            longitude = loc.longitude,
            timeZoneOffsetHours = 6.0,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )
        val solarNov19 = SolarPrayerCalculator.calculateSolarDayTimings(
            year = 2026,
            month1Based = 11,
            day = 19,
            latitude = loc.latitude,
            longitude = loc.longitude,
            timeZoneOffsetHours = 6.0,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )

        assertEquals("05:01", solarNov18.prayerTimings24h[PrayerName.FAJR])
        assertEquals("06:21", solarNov18.prayerTimings24h[PrayerName.SUNRISE])
        assertEquals("11:43", solarNov18.zawalStart24h)
        assertEquals("11:51", solarNov18.prayerTimings24h[PrayerName.DHUHR])
        assertEquals("15:36", solarNov18.prayerTimings24h[PrayerName.ASR])
        assertEquals("17:12", solarNov18.prayerTimings24h[PrayerName.MAGHRIB])
        assertEquals("18:32", solarNov18.prayerTimings24h[PrayerName.ISHA])
        assertEquals("05:02", solarNov19.prayerTimings24h[PrayerName.FAJR])

        // At 11:26:56 AM on Nov 18, 2026 -> Duha countdown targets Zawal start (11:43:00 AM = 964s = 00:16:04)
        val nov18At112656 = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 11, 26, 56)
            set(Calendar.MILLISECOND, 0)
        }
        val duhaSchedule = SolarPrayerCalculator.buildFullDailySchedule(
            nowCal = nov18At112656,
            nowMillis = nov18At112656.timeInMillis,
            dateIso = "2026-11-18",
            gregorianReadable = "Wednesday, 18 November 2026",
            hijriReadable = "8 Jumada al-Akhirah 1448 AH",
            location = loc,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            rawTimings24h = solarNov18.prayerTimings24h,
            offsets = WaqtMinuteOffsets(),
            sahriWarningMinutes = 0,
            forbiddenBufferMinutes = 15,
            use24HourFormat = true,
            completedIds = emptySet(),
            isLive = true,
            isViewingToday = true,
            nextDayTimings24h = solarNov19.prayerTimings24h,
            rawZawalStart24h = solarNov18.zawalStart24h,
            onlyProperSalahTimes = false
        )

        val remainingSec = (duhaSchedule.countdownTargetMillis - nov18At112656.timeInMillis) / 1000L
        assertEquals(16L * 60L + 4L, remainingSec)

        val waqtsByPrayer = duhaSchedule.obligatoryWaqts.associateBy { it.prayer }
        assertEquals("05:01 – 06:20", "${waqtsByPrayer.getValue(PrayerName.FAJR).startFormatted} – ${waqtsByPrayer.getValue(PrayerName.FAJR).endFormatted}")
        assertEquals("11:51 – 15:35", "${waqtsByPrayer.getValue(PrayerName.DHUHR).startFormatted} – ${waqtsByPrayer.getValue(PrayerName.DHUHR).endFormatted}")
        assertEquals("15:36 – 17:11", "${waqtsByPrayer.getValue(PrayerName.ASR).startFormatted} – ${waqtsByPrayer.getValue(PrayerName.ASR).endFormatted}")
        assertEquals("17:12 – 18:31", "${waqtsByPrayer.getValue(PrayerName.MAGHRIB).startFormatted} – ${waqtsByPrayer.getValue(PrayerName.MAGHRIB).endFormatted}")
        assertEquals("18:32 – 05:01", "${waqtsByPrayer.getValue(PrayerName.ISHA).startFormatted} – ${waqtsByPrayer.getValue(PrayerName.ISHA).endFormatted}")
        assertNull(duhaSchedule.activeWaqtMakruhLabelBn)
    }

    @Test
    fun `asr and isha expose live makruh windows and proper-only salah times mode excludes makruh`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Kurigram",
            countryName = "Bangladesh",
            latitude = 25.95,
            longitude = 89.68,
            timeZoneId = "Asia/Dhaka"
        )
        val solarNov18 = SolarPrayerCalculator.calculateSolarDayTimings(
            year = 2026,
            month1Based = 11,
            day = 18,
            latitude = loc.latitude,
            longitude = loc.longitude,
            timeZoneOffsetHours = 6.0,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )
        val solarNov19 = SolarPrayerCalculator.calculateSolarDayTimings(
            year = 2026,
            month1Based = 11,
            day = 19,
            latitude = loc.latitude,
            longitude = loc.longitude,
            timeZoneOffsetHours = 6.0,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )

        // 1. During Asr proper time (16:00) with onlyProperSalahTimes = true
        val duringAsrProper = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 16, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val properModeSchedule = SolarPrayerCalculator.buildFullDailySchedule(
            nowCal = duringAsrProper,
            nowMillis = duringAsrProper.timeInMillis,
            dateIso = "2026-11-18",
            gregorianReadable = "Wednesday, 18 November 2026",
            hijriReadable = "8 Jumada al-Akhirah 1448 AH",
            location = loc,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            rawTimings24h = solarNov18.prayerTimings24h,
            offsets = WaqtMinuteOffsets(),
            sahriWarningMinutes = 0,
            forbiddenBufferMinutes = 15,
            use24HourFormat = true,
            completedIds = emptySet(),
            isLive = true,
            isViewingToday = true,
            nextDayTimings24h = solarNov19.prayerTimings24h,
            rawZawalStart24h = solarNov18.zawalStart24h,
            onlyProperSalahTimes = true
        )

        val asrCardProper = properModeSchedule.obligatoryWaqts.first { it.prayer == PrayerName.ASR }
        val ishaCardProper = properModeSchedule.obligatoryWaqts.first { it.prayer == PrayerName.ISHA }

        // Proper mode excludes Asr Makruh (16:57–17:11) -> ends at 16:56, and Isha Makruh (23:07–05:01) -> ends at 23:06
        assertEquals("15:36", asrCardProper.startFormatted)
        assertEquals("16:56", asrCardProper.endFormatted)
        assertEquals("16:57 – 17:11", asrCardProper.makruhWindowFormatted)
        assertTrue(asrCardProper.isRunningNow)
        assertFalse(asrCardProper.isInMakruhNow)
        assertEquals("Asr", properModeSchedule.heroStatusTitleEn)
        assertEquals("আসর", properModeSchedule.heroStatusTitleBn)
        assertNotNull(properModeSchedule.activeWaqtMakruhLabelBn)

        assertEquals("18:32", ishaCardProper.startFormatted)
        assertEquals("23:06", ishaCardProper.endFormatted)
        assertEquals("23:07 – 05:01", ishaCardProper.makruhWindowFormatted)
        assertEquals("05:01", ishaCardProper.fullEndFormatted)

        // 2. During Isha Makruh window (23:30)
        val duringIshaMakruh = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 23, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val ishaMakruhSchedule = SolarPrayerCalculator.buildFullDailySchedule(
            nowCal = duringIshaMakruh,
            nowMillis = duringIshaMakruh.timeInMillis,
            dateIso = "2026-11-18",
            gregorianReadable = "Wednesday, 18 November 2026",
            hijriReadable = "8 Jumada al-Akhirah 1448 AH",
            location = loc,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            rawTimings24h = solarNov18.prayerTimings24h,
            offsets = WaqtMinuteOffsets(),
            sahriWarningMinutes = 0,
            forbiddenBufferMinutes = 15,
            use24HourFormat = true,
            completedIds = emptySet(),
            isLive = true,
            isViewingToday = true,
            nextDayTimings24h = solarNov19.prayerTimings24h,
            rawZawalStart24h = solarNov18.zawalStart24h,
            onlyProperSalahTimes = false
        )
        val runningIsha = ishaMakruhSchedule.obligatoryWaqts.first { it.prayer == PrayerName.ISHA }
        assertTrue(runningIsha.isRunningNow)
        assertTrue(runningIsha.isInMakruhNow)
        assertEquals("Isha", ishaMakruhSchedule.heroStatusTitleEn)
        assertEquals("ইশা", ishaMakruhSchedule.heroStatusTitleBn)
        assertNotNull(ishaMakruhSchedule.activeWaqtMakruhLabelBn)
    }

    @Test
    fun `bangla ponjika and ramadan schedule work accurately`() {
        val dhaka = BangladeshDistrictsCatalog.bangladesh64Districts.first()
        val tz = dhaka.resolveTimeZone()

        val pohelaBoishakh = Calendar.getInstance(tz).apply {
            set(2026, Calendar.APRIL, 14, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bDate1 = SolarPrayerCalculator.calculateBanglaDate(pohelaBoishakh)
        assertEquals(1, bDate1.day)
        assertEquals("বৈশাখ", bDate1.monthNameBn)
        assertEquals(1433, bDate1.year)

        val nov18 = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val bDate2 = SolarPrayerCalculator.calculateBanglaDate(nov18)
        assertEquals(3, bDate2.day)
        assertEquals("অগ্রহায়ণ", bDate2.monthNameBn)
        assertEquals(1433, bDate2.year)

        val (ramadanYear, ramadanRows) = SolarPrayerCalculator.generateUpcomingOrCurrentRamadanSchedule(
            referenceCal = nov18,
            todayIso = "2026-11-18",
            location = dhaka,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            highLatRule = HighLatitudeRule.ANGLE_BASED,
            customFajrAngle = 18.0,
            customIshaAngle = 18.0,
            offsets = WaqtMinuteOffsets(),
            sahriWarningMinutes = 0,
            hijriDayOffset = 0,
            use24HourFormat = false
        )
        assertTrue(ramadanYear >= 1448)
        assertTrue(ramadanRows.size in 29..30)

        val firstRozaIso = ramadanRows.first().dateIso
        val parts = firstRozaIso.split("-").map { it.toInt() }
        val ramCal = Calendar.getInstance(tz).apply {
            set(parts[0], parts[1] - 1, parts[2], 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val raw = SolarPrayerCalculator.calculateDailyTimings24h(
            year = parts[0],
            month1Based = parts[1],
            day = parts[2],
            latitude = dhaka.latitude,
            longitude = dhaka.longitude,
            timeZoneOffsetHours = 6.0,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI
        )
        val schedule = SolarPrayerCalculator.buildFullDailySchedule(
            nowCal = ramCal,
            nowMillis = nov18.timeInMillis,
            dateIso = firstRozaIso,
            gregorianReadable = "Ramadan Day 1",
            hijriReadable = "1 Ramadan $ramadanYear AH",
            location = dhaka,
            method = CalculationMethod.KARACHI,
            madhab = AsrMadhab.HANAFI,
            rawTimings24h = raw,
            offsets = WaqtMinuteOffsets(),
            sahriWarningMinutes = 0,
            forbiddenBufferMinutes = 15,
            use24HourFormat = false,
            completedIds = emptySet(),
            isLive = true,
            hijriDayOffset = 0,
            isViewingToday = false
        )
        assertTrue(schedule.hijriComponents.isRamadan)
        assertTrue(schedule.naflSlots.any { it.id == "TARAWIH" })
        assertFalse(schedule.obligatoryWaqts.any { it.isRunningNow })
        assertEquals("১২:৩৪", AppStrings.digits("12:34", true))
    }

    @Test
    fun `prayer alert scheduler schedules today upcoming waqts and rolls passed waqts to tomorrow`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Kurigram",
            countryName = "Bangladesh",
            latitude = 25.95,
            longitude = 89.68,
            timeZoneId = "Asia/Dhaka"
        )
        // Nov 18, 2026 at 12:00 PM -> Fajr (05:01) & Dhuhr (11:51) already passed; Asr (15:36), Maghrib (17:12), Isha (18:32) are upcoming today!
        val noonCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val settings = UserSettingsSnapshot(
            location = loc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI,
            use24HourFormat = true,
            prayerAlerts = PrayerAlertsSettings(
                fajrEnabled = true,
                dhuhrEnabled = true,
                asrEnabled = true,
                maghribEnabled = true,
                ishaEnabled = true,
                sahriEnabled = true,
                sahriOffsetMins = -15
            )
        )

        val scheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = noonCal.timeInMillis
        )
        assertEquals(6, scheduled.size)
        // Sorted chronologically: Asr today (15:36) should be very first!
        assertEquals(PrayerAlertTarget.ASR, scheduled[0].target)
        assertEquals(PrayerAlertTarget.MAGHRIB, scheduled[1].target)
        assertEquals(PrayerAlertTarget.ISHA, scheduled[2].target)
        // Tomorrow morning: Sahri (-15m before 05:02 = 04:47) comes before Fajr (05:02) and Dhuhr (11:51)
        assertEquals(PrayerAlertTarget.SAHRI, scheduled[3].target)
        assertEquals(PrayerAlertTarget.FAJR, scheduled[4].target)
        assertEquals(PrayerAlertTarget.DHUHR, scheduled[5].target)
        assertTrue(scheduled.all { it.triggerAtMillis > noonCal.timeInMillis })

        // Verify Fajr 15-minutes-before-end is strictly OFF by default
        val defaults = PrayerAlertsSettings()
        assertFalse(defaults.fajrEnabled)
        assertFalse(defaults.fajrEndEnabled)
        assertEquals(0, defaults.fajrOffsetMins)

        // When user explicitly selects Fajr 15m before waqt ends at 05:15 AM on Nov 18 (Sunrise = 06:21 -> 15m before = 06:06)
        val earlyMorningCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 5, 15, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expected0606Cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 6, 6, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val fajrBeforeEndChipSettings = settings.copy(
            prayerAlerts = PrayerAlertsSettings(
                fajrEnabled = true,
                fajrOffsetMins = FAJR_OFFSET_15M_BEFORE_END
            )
        )
        val chipScheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = fajrBeforeEndChipSettings,
            nowMillis = earlyMorningCal.timeInMillis
        )
        assertEquals(1, chipScheduled.size)
        assertEquals(expected0606Cal.timeInMillis, chipScheduled.first().triggerAtMillis)

        // Also verify optional FAJR_END target triggers at 06:06 AM when explicitly enabled
        val fajrEndTargetSettings = settings.copy(
            prayerAlerts = PrayerAlertsSettings(
                fajrEndEnabled = true,
                fajrEndOffsetMins = -15
            )
        )
        val targetScheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = fajrEndTargetSettings,
            nowMillis = earlyMorningCal.timeInMillis
        )
        assertEquals(1, targetScheduled.size)
        assertEquals(PrayerAlertTarget.FAJR_END, targetScheduled.first().target)
        assertEquals(expected0606Cal.timeInMillis, targetScheduled.first().triggerAtMillis)

        // Verify Bangla and English Voice Alert spoken scripts
        val bnDhuhr = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.BANGLA_VOICE,
            target = PrayerAlertTarget.DHUHR,
            offsetMins = 0
        )
        assertTrue(bnDhuhr.contains("যোহরের"))

        val enFajrEnd = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.ENGLISH_VOICE,
            target = PrayerAlertTarget.FAJR,
            offsetMins = FAJR_OFFSET_15M_BEFORE_END
        )
        assertTrue(enFajrEnd.contains("Fifteen minutes remaining before Fajr"))

        // Verify pre-dawn scheduling (01:30 AM on Nov 18) still schedules TODAY's evening Isha (Nov 18 at 18:32), not tomorrow's
        val preDawnCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 1, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expectedTodayIshaCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 18, 32, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val preDawnScheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = preDawnCal.timeInMillis
        )
        val ishaInstance = preDawnScheduled.first { it.target == PrayerAlertTarget.ISHA }
        assertEquals(expectedTodayIshaCal.timeInMillis, ishaInstance.triggerAtMillis)
    }

    @Test
    fun `home ui customization parses section ordering and builds layout presets accurately`() {
        val defaultParsed = com.example.domain.model.HomeFeedSection.parseOrder(null)
        assertEquals(com.example.domain.model.HomeFeedSection.defaultOrder, defaultParsed)

        // Custom partial + duplicate string preserves unique order and appends missing defaults cleanly
        val customParsed = com.example.domain.model.HomeFeedSection.parseOrder(
            "DAILY_REFLECTION, PRAYER_TIMES, DAILY_REFLECTION, UNKNOWN_TOKEN"
        )
        assertEquals(
            listOf(
                com.example.domain.model.HomeFeedSection.DAILY_REFLECTION,
                com.example.domain.model.HomeFeedSection.PRAYER_TIMES,
                com.example.domain.model.HomeFeedSection.RAMADAN_CARD,
                com.example.domain.model.HomeFeedSection.QIBLA_COMPASS,
                com.example.domain.model.HomeFeedSection.AMAL_TRACKER,
                com.example.domain.model.HomeFeedSection.NAFL_WAQTS,
                com.example.domain.model.HomeFeedSection.CONTINUE_QURAN
            ),
            customParsed
        )
        assertEquals(
            "DAILY_REFLECTION,PRAYER_TIMES,RAMADAN_CARD,QIBLA_COMPASS,AMAL_TRACKER,NAFL_WAQTS,CONTINUE_QURAN",
            com.example.domain.model.HomeFeedSection.serializeOrder(customParsed)
        )
        // Verify Qibla defaults immediately below Prayer Times
        val defaultIdxPrayers = defaultParsed.indexOf(com.example.domain.model.HomeFeedSection.PRAYER_TIMES)
        val defaultIdxQibla = defaultParsed.indexOf(com.example.domain.model.HomeFeedSection.QIBLA_COMPASS)
        assertEquals(defaultIdxPrayers + 1, defaultIdxQibla)

        val minimal = com.example.domain.model.HomeUiCustomization.forPreset(
            com.example.domain.model.HomeLayoutPreset.MINIMAL
        )
        assertFalse(minimal.showHeroQuickTimesRow)
        assertFalse(minimal.showPrayerTimesHeading)
        assertFalse(minimal.showQiblaCard)
        assertFalse(minimal.showAmalTrackerCard)
        assertFalse(minimal.showContinueQuranCard)
        assertEquals(com.example.domain.model.HeroCardDensity.COMPACT, minimal.heroDensity)

        val immersive = com.example.domain.model.HomeUiCustomization.forPreset(
            com.example.domain.model.HomeLayoutPreset.IMMERSIVE
        )
        assertTrue(immersive.showPrayerArabicTitle)
        assertTrue(immersive.showQiblaCard)
        assertEquals(com.example.domain.model.HeroCardDensity.SPACIOUS, immersive.heroDensity)
        assertEquals(4, immersive.activeQuickPillsCount)
    }

    @Test
    fun `custom amals catalog participates accurately in daily streak calculation`() {
        val customAmal = com.example.domain.model.AmalDefinition(
            id = "custom_surah_mulk",
            titleBn = "সূরা মুলক তিলাওয়াত",
            titleEn = "Recite Surah Mulk",
            subtitleBn = "প্রতি রাতে ঘুমানোর আগে",
            subtitleEn = "Every night before sleep",
            excusedDuringPeriod = false,
            isBuiltIn = false
        )
        val catalog = com.example.domain.model.AmalDefinition.defaultList + customAmal
        val summary = com.example.domain.model.AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-25",
            timeZone = java.util.TimeZone.getTimeZone("Asia/Dhaka"),
            prayersByDate = mapOf("2026-11-25" to setOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA")),
            amalsByDate = mapOf("2026-11-25" to setOf("custom_surah_mulk")),
            excuseDaysByDate = emptyMap(),
            ramadanExcusedDates = emptySet(),
            minFardForStreak = 5,
            minAmalsForStreak = 1,
            amalsCatalog = catalog
        )
        assertEquals(7, summary.amalsCatalog.size)
        assertEquals(1, summary.currentStreakDays)
        assertTrue(summary.todayMeetsStreakGoal)
        assertEquals(1, summary.todayRecord?.completedApplicableAmalsCount)
    }

    @Test
    fun `islamic foundation bd shows astronomical sunset 3 minutes before iftar and keeps asr running during makruh`() {
        val dhaka = BangladeshDistrictsCatalog.bangladesh64Districts.first()
        val tz = dhaka.resolveTimeZone()
        val solarIfb = SolarPrayerCalculator.calculateSolarDayTimings(
            year = 2026,
            month1Based = 11,
            day = 18,
            latitude = dhaka.latitude,
            longitude = dhaka.longitude,
            timeZoneOffsetHours = 6.0,
            method = CalculationMethod.ISLAMIC_FOUNDATION_BD,
            madhab = AsrMadhab.HANAFI
        )

        val maghribParts = solarIfb.prayerTimings24h.getValue(PrayerName.MAGHRIB).split(":")
        val maghribMin = maghribParts[0].toInt() * 60 + maghribParts[1].toInt()
        val asrMakruhMinute = maghribMin - 5 // 5 minutes before Maghrib (inside Asr Makruh)

        val cal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, asrMakruhMinute / 60, asrMakruhMinute % 60, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val schedule = SolarPrayerCalculator.buildFullDailySchedule(
            nowCal = cal,
            nowMillis = cal.timeInMillis,
            dateIso = "2026-11-18",
            gregorianReadable = "Wednesday, 18 November 2026",
            hijriReadable = "8 Jumada al-Akhirah 1448 AH",
            location = dhaka,
            method = CalculationMethod.ISLAMIC_FOUNDATION_BD,
            madhab = AsrMadhab.HANAFI,
            rawTimings24h = solarIfb.prayerTimings24h,
            offsets = WaqtMinuteOffsets(),
            sahriWarningMinutes = 0,
            forbiddenBufferMinutes = 15,
            use24HourFormat = true,
            completedIds = emptySet(),
            isLive = true,
            isViewingToday = true,
            rawZawalStart24h = solarIfb.zawalStart24h,
            onlyProperSalahTimes = false
        )

        val expectedSunsetMin = maghribMin - 3
        val expectedSunsetFormatted = String.format(
            java.util.Locale.US,
            "%02d:%02d",
            expectedSunsetMin / 60,
            expectedSunsetMin % 60
        )
        assertEquals(solarIfb.prayerTimings24h[PrayerName.MAGHRIB], schedule.iftarStartFormatted)
        assertEquals(expectedSunsetFormatted, schedule.sunsetFormatted)
        assertEquals(PrayerName.ASR, schedule.activeRunningWaqt?.prayer)
        assertEquals("Asr", schedule.heroStatusTitleEn)
        assertEquals("SUNSET", schedule.activeForbiddenSlot?.id)
        assertNotNull(schedule.activeWaqtMakruhLabelEn)
    }

    @Test
    fun `makruh alerts schedule accurately for asr and isha with pre-alert offsets and voice scripts`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Kurigram",
            countryName = "Bangladesh",
            latitude = 25.95,
            longitude = 89.68,
            timeZoneId = "Asia/Dhaka"
        )
        // Nov 18, 2026 at 12:00 PM -> Asr Makruh starts at 16:57, Isha Makruh (Islamic Midnight) starts at 23:07
        val noonCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expectedAsrMakruhPre = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 16, 47, 0) // -10m before 16:57
            set(Calendar.MILLISECOND, 0)
        }
        val expectedIshaMakruhExact = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 23, 7, 0) // exact Islamic Midnight
            set(Calendar.MILLISECOND, 0)
        }

        val settings = UserSettingsSnapshot(
            location = loc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI,
            forbiddenBufferMinutes = 15,
            use24HourFormat = true,
            prayerAlerts = PrayerAlertsSettings(
                useAlarmAudioStream = true,
                asrMakruhEnabled = true,
                asrMakruhOffsetMins = -10,
                ishaMakruhEnabled = true,
                ishaMakruhOffsetMins = 0
            )
        )

        val scheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = noonCal.timeInMillis
        )
        assertEquals(2, scheduled.size)
        assertEquals(PrayerAlertTarget.ASR_MAKRUH, scheduled[0].target)
        assertEquals(expectedAsrMakruhPre.timeInMillis, scheduled[0].triggerAtMillis)
        assertEquals(PrayerAlertTarget.ISHA_MAKRUH, scheduled[1].target)
        assertEquals(expectedIshaMakruhExact.timeInMillis, scheduled[1].triggerAtMillis)
        assertTrue(settings.prayerAlerts.useAlarmAudioStream)

        // Verify Bangla and English spoken scripts for Makruh targets
        val bnAsrMakruh = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.BANGLA_VOICE,
            target = PrayerAlertTarget.ASR_MAKRUH,
            offsetMins = -10
        )
        assertTrue(bnAsrMakruh.contains("আসরের মাকরূহ"))
        assertTrue(bnAsrMakruh.contains("10 মিনিট"))

        val enIshaMakruh = PrayerVoiceAnnouncer.buildSpokenScript(
            option = PrayerAlertSoundOption.ENGLISH_VOICE,
            target = PrayerAlertTarget.ISHA_MAKRUH,
            offsetMins = 0
        )
        assertTrue(enIshaMakruh.contains("Isha Makruh"))
    }

    @Test
    fun `daily amal streak calculator bridges womens period excused days without breaking streak`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val allFive = PrayerName.obligatoryList.map { it.id }.toSet()

        // History ending on 2026-11-22:
        // Nov 16: 5/5 Fard (day 1)
        // Nov 17: 5/5 Fard (day 2)
        // Nov 18..Nov 20: Period / Excused (3 days bridged -> streak protected!)
        // Nov 21: 5/5 Fard (day 3)
        // Nov 22 (today): 5/5 Fard (day 4)
        val prayersByDate = mapOf(
            "2026-11-16" to allFive,
            "2026-11-17" to allFive,
            "2026-11-21" to allFive,
            "2026-11-22" to allFive
        )
        val excuseByDate = mapOf(
            "2026-11-18" to true,
            "2026-11-19" to true,
            "2026-11-20" to true
        )
        val amalsByDate = mapOf(
            "2026-11-19" to setOf(DailyAmalItem.MORNING_ADHKAR.id, DailyAmalItem.ISTIGHFAR_DUROOD.id)
        )

        val summary = AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-22",
            timeZone = tz,
            prayersByDate = prayersByDate,
            amalsByDate = amalsByDate,
            excuseDaysByDate = excuseByDate,
            ramadanExcusedDates = setOf("2026-11-18", "2026-11-19")
        )

        assertEquals(4, summary.currentStreakDays)
        assertEquals(4, summary.bestStreakDays)
        assertEquals(3, summary.protectedExcusedDaysInStreak)
        assertFalse(summary.isStreakProtectedToday)
        assertEquals(2, summary.excusedRamadanDaysCount)
        assertEquals(14, summary.recent14Days.size)

        // Verify an excused period day excludes Salah & Witr/Tahajjud from applicable tasks
        val excusedDay = summary.recent14Days.first { it.dateIso == "2026-11-19" }
        assertTrue(excusedDay.isPeriodExcused)
        assertEquals(5, excusedDay.totalApplicableTasksCount) // 5 permissible amals (excluding WITR_TAHAJJUD & 5 Fard)
        assertEquals(2, excusedDay.completedApplicableTasksCount)

        // Verify streak stays protected when TODAY itself is a Period/Excused day
        val periodTodaySummary = AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-23",
            timeZone = tz,
            prayersByDate = prayersByDate,
            amalsByDate = amalsByDate,
            excuseDaysByDate = excuseByDate + ("2026-11-23" to true),
            ramadanExcusedDates = emptySet()
        )
        assertTrue(periodTodaySummary.isStreakProtectedToday)
        assertEquals(4, periodTodaySummary.currentStreakDays)
        assertEquals(4, periodTodaySummary.protectedExcusedDaysInStreak)

        // Verify an unexcused missed day breaks the current streak while preserving bestStreakDays
        val brokenSummary = AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-24",
            timeZone = tz,
            prayersByDate = prayersByDate + ("2026-11-24" to allFive), // 2026-11-23 was missed & not excused
            amalsByDate = emptyMap(),
            excuseDaysByDate = excuseByDate,
            ramadanExcusedDates = emptySet()
        )
        assertEquals(1, brokenSummary.currentStreakDays)
        assertEquals(4, brokenSummary.bestStreakDays)
    }

    @Test
    fun `daily amal streak calculator respects custom bare minimum fard and amal goals`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val threeFard = setOf(PrayerName.FAJR.id, PrayerName.DHUHR.id, PrayerName.ASR.id)
        val fiveFard = PrayerName.obligatoryList.map { it.id }.toSet()
        val twoAmals = setOf(DailyAmalItem.MORNING_ADHKAR.id, DailyAmalItem.QURAN_TILAWAT.id)
        val oneAmal = setOf(DailyAmalItem.MORNING_ADHKAR.id)

        // Goal: minFard = 3, minAmals = 2
        // Nov 19: 3 Fard + 2 Amals -> meets goal (day 1)
        // Nov 20: Excused period day -> bridged!
        // Nov 21: 3 Fard + 2 Amals -> meets goal (day 2)
        // Nov 22 (today): 5 Fard + 1 Amal -> does NOT meet goal yet (needs 1 more amal), streak anchors at yesterday = 2
        val summary = AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-22",
            timeZone = tz,
            prayersByDate = mapOf(
                "2026-11-19" to threeFard,
                "2026-11-21" to threeFard,
                "2026-11-22" to fiveFard
            ),
            amalsByDate = mapOf(
                "2026-11-19" to twoAmals,
                "2026-11-21" to twoAmals,
                "2026-11-22" to oneAmal
            ),
            excuseDaysByDate = mapOf("2026-11-20" to true),
            ramadanExcusedDates = emptySet(),
            minFardForStreak = 3,
            minAmalsForStreak = 2
        )

        assertEquals(3, summary.minFardForStreak)
        assertEquals(2, summary.minAmalsForStreak)
        assertFalse(summary.todayMeetsStreakGoal)
        assertEquals(2, summary.currentStreakDays)
        assertEquals(2, summary.bestStreakDays)
        assertEquals(1, summary.protectedExcusedDaysInStreak)

        // Once today completes a 2nd Amal -> streak advances to 3 and todayMeetsStreakGoal = true
        val summaryAfterTodayAmal = AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-22",
            timeZone = tz,
            prayersByDate = mapOf(
                "2026-11-19" to threeFard,
                "2026-11-21" to threeFard,
                "2026-11-22" to fiveFard
            ),
            amalsByDate = mapOf(
                "2026-11-19" to twoAmals,
                "2026-11-21" to twoAmals,
                "2026-11-22" to twoAmals
            ),
            excuseDaysByDate = mapOf("2026-11-20" to true),
            ramadanExcusedDates = emptySet(),
            minFardForStreak = 3,
            minAmalsForStreak = 2
        )
        assertTrue(summaryAfterTodayAmal.todayMeetsStreakGoal)
        assertEquals(3, summaryAfterTodayAmal.currentStreakDays)
        assertEquals(3, summaryAfterTodayAmal.bestStreakDays)

        // Amal-only goal (minFard = 0, minAmals = 2) with empty prayersByDate
        val amalOnlySummary = AmalStreakCalculator.computeSummary(
            todayIso = "2026-11-22",
            timeZone = tz,
            prayersByDate = emptyMap(),
            amalsByDate = mapOf(
                "2026-11-20" to twoAmals,
                "2026-11-21" to twoAmals,
                "2026-11-22" to twoAmals
            ),
            excuseDaysByDate = emptyMap(),
            ramadanExcusedDates = emptySet(),
            minFardForStreak = 0,
            minAmalsForStreak = 2
        )
        assertEquals(0, amalOnlySummary.minFardForStreak)
        assertEquals(2, amalOnlySummary.minAmalsForStreak)
        assertTrue(amalOnlySummary.todayMeetsStreakGoal)
        assertEquals(3, amalOnlySummary.currentStreakDays)
        assertEquals(3, amalOnlySummary.bestStreakDays)
    }

    @Test
    fun `firedTarget rescheduling advances only fired target without skipping adjacent alerts and uses distinct notification IDs`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Kurigram",
            countryName = "Bangladesh",
            latitude = 25.95,
            longitude = 89.68,
            timeZoneId = "Asia/Dhaka"
        )
        // Nov 18, 2026: Fajr = 05:01. Sahri (-10m) = 04:51, Fajr (-10m) = 04:51 (same minute),
        // or Sahri (-15m) = 04:46 and Fajr (-15m) = 04:46. Let's test Sahri at 04:46 (-15m) firing at 04:45:58
        // while Fajr (-15m) is ALSO at 04:46:00 (2 seconds later)!
        val settings = UserSettingsSnapshot(
            location = loc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI,
            use24HourFormat = true,
            prayerAlerts = PrayerAlertsSettings(
                sahriEnabled = true,
                sahriOffsetMins = -15,
                fajrEnabled = true,
                fajrOffsetMins = -15
            )
        )
        val fireInstantCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 4, 45, 57)
            set(Calendar.MILLISECOND, 0)
        }
        val expectedToday0446 = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 4, 46, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val expectedTomorrow0447 = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 19, 4, 47, 0) // Nov 19 Fajr is 05:02 -> -15m = 04:47
            set(Calendar.MILLISECOND, 0)
        }

        val rescheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = fireInstantCal.timeInMillis,
            firedTarget = PrayerAlertTarget.SAHRI,
            firedTargetAdvanceAfterMillis = expectedToday0446.timeInMillis + 5_000L
        )
        val sahriNext = rescheduled.first { it.target == PrayerAlertTarget.SAHRI }
        val fajrNext = rescheduled.first { it.target == PrayerAlertTarget.FAJR }

        // Sahri (the fired target) cleanly advances to tomorrow (Nov 19 at 04:47),
        // while Fajr (2 seconds away on Nov 18 at 04:46) stays intact for TODAY!
        assertEquals(expectedTomorrow0447.timeInMillis, sahriNext.triggerAtMillis)
        assertEquals(expectedToday0446.timeInMillis, fajrNext.triggerAtMillis)

        // Verify distinct notification IDs per target and distinct test alert ID
        val targetIds = PrayerAlertTarget.entries.map {
            com.example.data.alarm.PrayerAlertPlaybackService.notificationIdForTarget(it, isTestAlert = false)
        }
        assertEquals(PrayerAlertTarget.entries.size, targetIds.toSet().size)
        val testId = com.example.data.alarm.PrayerAlertPlaybackService.notificationIdForTarget(
            PrayerAlertTarget.FAJR,
            isTestAlert = true
        )
        assertFalse(targetIds.contains(testId))
        assertFalse(targetIds.contains(com.example.data.alarm.PrayerAlertPlaybackService.ALERT_PLAYBACK_CARRIER_ID))
    }

    @Test
    fun `app permissions snapshot enforces all required permissions before unlocking`() {
        val blocked = com.example.data.permissions.AppPermissionsSnapshot(
            hasLocation = true,
            hasNotifications = true,
            hasExactAlarms = true,
            hasFullScreenIntent = false,
            hasUnrestrictedBattery = true,
            requiresExactAlarmSetting = true,
            requiresFullScreenIntentSetting = true,
            requiresBatterySetting = true,
            isXiaomiHyperOs = false
        )
        assertEquals(5, blocked.requiredItemsCount)
        assertEquals(4, blocked.grantedItemsCount)
        assertEquals(1, blocked.remainingCount)
        assertFalse(blocked.allRequiredGranted)

        val unlocked = blocked.copy(hasFullScreenIntent = true)
        assertEquals(5, unlocked.grantedItemsCount)
        assertEquals(0, unlocked.remainingCount)
        assertTrue(unlocked.allRequiredGranted)
    }

    @Test
    fun `default onboarding presets enable 5 fard and all 4 makruh alerts with deterministic schedules and voice`() {
        val allCodes = PrayerAlertTarget.entries.map { it.requestCode }
        assertEquals(PrayerAlertTarget.entries.size, allCodes.distinct().size)
        assertEquals(4, PrayerAlertTarget.fourMakruh.size)
        assertTrue(PrayerAlertTarget.fourMakruh.all { it.isMakruhTarget })

        val defaults = PrayerAlertsSettings.defaultOnboardingPresets()
        assertEquals(5, defaults.activeFardCount)
        assertEquals(4, defaults.activeMakruhCount)
        assertEquals(9, defaults.totalActiveCount)
        assertFalse(defaults.fajrEndEnabled)
        assertFalse(defaults.sahriEnabled)
        assertFalse(defaults.sunriseEnabled)

        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Dhaka",
            countryName = "Bangladesh",
            latitude = 23.7289,
            longitude = 90.4125,
            timeZoneId = "Asia/Dhaka"
        )
        val beforeSunrise = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 5, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val settings = UserSettingsSnapshot(
            location = loc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI,
            forbiddenBufferMinutes = 15,
            use24HourFormat = true,
            prayerAlerts = defaults
        )

        val scheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = beforeSunrise.timeInMillis
        )
        assertEquals(9, scheduled.size)

        val todaySchedule = PrayerAlertScheduler.buildDayScheduleForOffset(
            settings = settings,
            referenceNowMillis = beforeSunrise.timeInMillis,
            dayDelta = 0
        )
        val expectedSunriseStart = todaySchedule.forbiddenSlots.first { it.id == "SUNRISE" }.startMillis
        val expectedZawalStart = todaySchedule.forbiddenSlots.first { it.id == "ZAWAL" }.startMillis

        assertEquals(
            expectedSunriseStart,
            scheduled.first { it.target == PrayerAlertTarget.SUNRISE_MAKRUH }.triggerAtMillis
        )
        assertEquals(
            expectedZawalStart,
            scheduled.first { it.target == PrayerAlertTarget.ZAWAL_MAKRUH }.triggerAtMillis
        )

        assertTrue(
            PrayerVoiceAnnouncer.buildSpokenScript(
                option = PrayerAlertSoundOption.BANGLA_VOICE,
                target = PrayerAlertTarget.SUNRISE_MAKRUH,
                offsetMins = 0
            ).contains("সূর্যোদয়ের")
        )
        assertTrue(
            PrayerVoiceAnnouncer.buildSpokenScript(
                option = PrayerAlertSoundOption.ENGLISH_VOICE,
                target = PrayerAlertTarget.ZAWAL_MAKRUH,
                offsetMins = 0
            ).contains("Zawal")
        )
    }

    @Test
    fun `sahri alert auto-enables in ramadan and stays off outside ramadan when manual sahri is off`() {
        val tz = TimeZone.getTimeZone("Asia/Dhaka")
        val loc = CityLocation(
            cityName = "Dhaka",
            countryName = "Bangladesh",
            latitude = 23.7289,
            longitude = 90.4125,
            timeZoneId = "Asia/Dhaka"
        )
        val autoSahriOnly = PrayerAlertsSettings(
            sahriEnabled = false,
            autoEnableSahriInRamadan = true,
            sahriOffsetMins = -15
        )
        val settings = UserSettingsSnapshot(
            location = loc,
            calculationMethod = CalculationMethod.KARACHI,
            asrMadhab = AsrMadhab.HANAFI,
            prayerAlerts = autoSahriOnly
        )

        // 1. Outside Ramadan (Nov 18, 2026) -> nothing scheduled
        val outsideCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        assertFalse(SolarPrayerCalculator.calculateHijriComponents(outsideCal).isRamadan)
        assertTrue(
            PrayerAlertScheduler.computeNextAlertInstances(
                settings = settings,
                nowMillis = outsideCal.timeInMillis
            ).isEmpty()
        )

        // 2. Find 1st day of upcoming Ramadan
        val cursor = Calendar.getInstance(tz).apply {
            set(2026, Calendar.NOVEMBER, 18, 20, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        var steps = 0
        while (steps < 370 && !SolarPrayerCalculator.calculateHijriComponents(cursor).isRamadan) {
            cursor.add(Calendar.DAY_OF_MONTH, 1)
            steps++
        }
        assertTrue(SolarPrayerCalculator.calculateHijriComponents(cursor).isRamadan)

        // Evening BEFORE 1st Ramadan (8:00 PM on last Sha'ban) -> auto-arms 1st Ramadan Sahri
        val eveOfRamadan = (cursor.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val eveScheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = eveOfRamadan.timeInMillis
        )
        assertEquals(1, eveScheduled.size)
        assertEquals(PrayerAlertTarget.SAHRI, eveScheduled.first().target)

        // 3. Mid-Ramadan afternoon -> schedules next Ramadan morning Sahri
        val midRamadan = (cursor.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, 10)
            set(Calendar.HOUR_OF_DAY, 14)
        }
        val midScheduled = PrayerAlertScheduler.computeNextAlertInstances(
            settings = settings,
            nowMillis = midRamadan.timeInMillis
        )
        assertEquals(1, midScheduled.size)
        assertEquals(PrayerAlertTarget.SAHRI, midScheduled.first().target)

        // 4. Advance to final day of Ramadan -> evening after final Sahri (tomorrow is Shawwal) stays off
        while (SolarPrayerCalculator.calculateHijriComponents(cursor).isRamadan) {
            cursor.add(Calendar.DAY_OF_MONTH, 1)
        }
        val lastRamadanEvening = (cursor.clone() as Calendar).apply {
            add(Calendar.DAY_OF_MONTH, -1)
            set(Calendar.HOUR_OF_DAY, 20)
        }
        assertTrue(SolarPrayerCalculator.calculateHijriComponents(lastRamadanEvening).isRamadan)
        assertTrue(
            PrayerAlertScheduler.computeNextAlertInstances(
                settings = settings,
                nowMillis = lastRamadanEvening.timeInMillis
            ).isEmpty()
        )
    }

    @Test
    fun `surah catalog global ayah ranges cover all 6236 ayahs accurately`() {
        assertEquals(1..7, SurahCatalog.globalAyahRangeForSurah(1))
        assertEquals(8..293, SurahCatalog.globalAyahRangeForSurah(2))
        assertEquals(6231..6236, SurahCatalog.globalAyahRangeForSurah(114))
        assertEquals(IntRange.EMPTY, SurahCatalog.globalAyahRangeForSurah(0))
        assertEquals(IntRange.EMPTY, SurahCatalog.globalAyahRangeForSurah(115))

        val totalAyahs = (1..114).sumOf { SurahCatalog.globalAyahRangeForSurah(it).count() }
        assertEquals(6236, totalAyahs)
        assertEquals(16, SurahCatalog.salahSurahNumbers.size)
        assertEquals(37, SurahCatalog.juzAmmaSurahNumbers.size)
    }

    @Test
    fun `salah duas catalog includes all essential step-by-step prayers with bilingual content`() {
        val duas = SalahDuasCatalog.salahDuas
        val ids = duas.map { it.id }.toSet()
        listOf(
            "sana",
            "taawwudh_tasmiyah",
            "ruku_tasbih",
            "qawmah_tasmi",
            "sujood_tasbih",
            "jalsa_between_sujoods",
            "tashahhud",
            "durood_ibrahim",
            "dua_masura",
            "dua_qunoot_hanafi",
            "dua_qunoot_shafii",
            "ayat_al_kursi_after_salah",
            "tasbih_fatimi",
            "dua_after_adhan"
        ).forEach { expectedId ->
            assertTrue("Missing salah dua: $expectedId", expectedId in ids)
        }
        assertTrue(duas.any { it.category == DuaCategory.INSIDE_SALAH })
        assertTrue(duas.all { it.arabic.isNotBlank() && it.pronunciationBn.isNotBlank() && it.translationBn.isNotBlank() && it.translationEn.isNotBlank() && it.referenceEn.isNotBlank() })
        assertTrue(AdhkarAndNamesCatalog.authenticDuas.containsAll(duas))
    }
}
