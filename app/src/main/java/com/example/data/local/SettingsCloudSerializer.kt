package com.example.data.local

import com.example.domain.model.AmalDefinition
import com.example.domain.model.AppColorPalette
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DesignStyle
import com.example.domain.model.HeroCardDensity
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.HomeFeedSection
import com.example.domain.model.HomeUiCustomization
import com.example.domain.model.LastReadProgress
import com.example.domain.model.LiquidGlassConfig
import com.example.domain.model.NavBarHideMode
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertsSettings
import com.example.domain.model.TasbihHapticStyle
import com.example.domain.model.TasbihTapSound
import com.example.domain.model.ThemePreference
import com.example.domain.model.WaqtMinuteOffsets
import com.example.domain.model.WidgetBackgroundStyle
import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure JSON serializer/deserializer for syncing the entire [UserSettingsSnapshot]
 * to and from Cloud Firestore (`/users/{uid}/settings/app_settings`).
 *
 * Excludes strictly device-local runtime flags (`permissionsConfirmed`, `onboardingCompleted`) and device-local
 * filesystem paths (`customAudioPath`, which cannot be read across devices).
 */
object SettingsCloudSerializer {

    const val SCHEMA_VERSION = 1

    fun serialize(s: UserSettingsSnapshot): String {
        val root = JSONObject()
        root.put("v", SCHEMA_VERSION)
        root.put("appLanguage", s.appLanguage.code)
        root.put("useBanglaDigits", s.useBanglaDigits)

        root.put("location", JSONObject().apply {
            put("cityName", s.location.cityName)
            put("countryName", s.location.countryName)
            put("cityNameBn", s.location.cityNameBn)
            put("countryNameBn", s.location.countryNameBn)
            put("subAreaName", s.location.subAreaName)
            put("subAreaNameBn", s.location.subAreaNameBn)
            put("latitude", s.location.latitude.takeIf { it.isFinite() } ?: 23.8103)
            put("longitude", s.location.longitude.takeIf { it.isFinite() } ?: 90.4125)
            put("altitudeMeters", s.location.altitudeMeters.takeIf { it.isFinite() } ?: 0.0)
            put("accuracyMeters", s.location.accuracyMeters.toDouble().takeIf { it.isFinite() } ?: 0.0)
            put("isGpsDetected", s.location.isGpsDetected)
            put("timeZoneId", s.location.timeZoneId)
        })

        root.put("calculationMethod", s.calculationMethod.aladhanId)
        root.put("asrMadhab", s.asrMadhab.aladhanSchool)
        root.put("highLatitudeRule", s.highLatitudeRule.code)
        root.put("customFajrAngle", s.customFajrAngle.takeIf { it.isFinite() } ?: 18.0)
        root.put("customIshaAngle", s.customIshaAngle.takeIf { it.isFinite() } ?: 18.0)
        root.put("hijriDayOffset", s.hijriDayOffset)
        root.put("sahriWarningMinutes", s.sahriWarningMinutes)
        root.put("forbiddenBufferMinutes", s.forbiddenBufferMinutes)

        root.put("waqtOffsets", JSONObject().apply {
            put("fajr", s.waqtOffsets.fajr)
            put("sunrise", s.waqtOffsets.sunrise)
            put("dhuhr", s.waqtOffsets.dhuhr)
            put("asr", s.waqtOffsets.asr)
            put("maghrib", s.waqtOffsets.maghrib)
            put("isha", s.waqtOffsets.isha)
        })

        root.put("use24HourFormat", s.use24HourFormat)
        root.put("themePreference", s.themePreference.code)
        root.put("designStyle", s.designStyle.code)
        root.put("widgetBackgroundStyle", s.widgetBackgroundStyle.code)
        root.put("colorPalette", s.colorPalette.code)
        root.put("liquidGlassConfig", JSONObject().apply {
            put("frost", s.liquidGlassConfig.frost.toDouble().takeIf { it.isFinite() } ?: 0.80)
            put("optics", s.liquidGlassConfig.optics.toDouble().takeIf { it.isFinite() } ?: 0.65)
            put("specularEnabled", s.liquidGlassConfig.specularEnabled)
        })
        root.put("onlyProperSalahTimes", s.onlyProperSalahTimes)
        root.put("showForbiddenOnHome", s.showForbiddenOnHome)
        root.put("showNaflOnHome", s.showNaflOnHome)
        root.put("showTrackerOnHome", s.showTrackerOnHome)

        root.put("lastRead", JSONObject().apply {
            put("surahNumber", s.lastRead.surahNumber)
            put("surahEnglishName", s.lastRead.surahEnglishName)
            put("surahArabicName", s.lastRead.surahArabicName)
            put("ayahNumber", s.lastRead.ayahNumber)
        })
        root.put("arabicFontSizeSp", s.arabicFontSizeSp.toDouble().takeIf { it.isFinite() } ?: 28.0)
        root.put("quranCrossfadeMs", s.quranCrossfadeMs)

        root.put("tasbihPresetId", s.tasbihPresetId)
        root.put("tasbihTarget", s.tasbihTarget)
        root.put("tasbihCurrent", s.tasbihCurrent)
        root.put("tasbihSessionTotal", s.tasbihSessionTotal)
        root.put("tasbihLifetimeTotal", s.tasbihLifetimeTotal)
        root.put("tasbihHapticStyle", s.tasbihHapticStyle.code)
        root.put("tasbihTapSound", s.tasbihTapSound.code)
        root.put("favoriteDuaIds", JSONArray(s.favoriteDuaIds.sorted()))

        root.put("isPeriodModeActive", s.isPeriodModeActive)
        root.put("enableTabSlideTransition", s.enableTabSlideTransition)
        root.put("minFardForStreak", s.minFardForStreak)
        root.put("minAmalsForStreak", s.minAmalsForStreak)
        root.put("amalsCatalogJson", AmalDefinition.serializeList(s.amalsCatalog))

        val a = s.prayerAlerts
        root.put("prayerAlerts", JSONObject().apply {
            put("notificationsSuspended", a.notificationsSuspended)
            put("suspendedUntilEpochMs", a.suspendedUntilEpochMs)
            put("soundOption", a.soundOption.code)
            put("customAudioName", a.customAudioName)
            put("wakeScreenWhenOff", a.wakeScreenWhenOff)
            put("vibrateOnAlert", a.vibrateOnAlert)
            put("respectSilentMode", a.respectSilentMode)
            put("useAlarmAudioStream", a.useAlarmAudioStream)
            put("fajrEnabled", a.fajrEnabled)
            put("fajrEndEnabled", a.fajrEndEnabled)
            put("sunriseMakruhEnabled", a.sunriseMakruhEnabled)
            put("zawalMakruhEnabled", a.zawalMakruhEnabled)
            put("dhuhrEnabled", a.dhuhrEnabled)
            put("asrEnabled", a.asrEnabled)
            put("asrMakruhEnabled", a.asrMakruhEnabled)
            put("maghribEnabled", a.maghribEnabled)
            put("ishaEnabled", a.ishaEnabled)
            put("ishaMakruhEnabled", a.ishaMakruhEnabled)
            put("sahriEnabled", a.sahriEnabled)
            put("autoEnableSahriInRamadan", a.autoEnableSahriInRamadan)
            put("sunriseEnabled", a.sunriseEnabled)
            put("fajrOffsetMins", a.fajrOffsetMins)
            put("fajrEndOffsetMins", a.fajrEndOffsetMins)
            put("sunriseMakruhOffsetMins", a.sunriseMakruhOffsetMins)
            put("zawalMakruhOffsetMins", a.zawalMakruhOffsetMins)
            put("dhuhrOffsetMins", a.dhuhrOffsetMins)
            put("asrOffsetMins", a.asrOffsetMins)
            put("asrMakruhOffsetMins", a.asrMakruhOffsetMins)
            put("maghribOffsetMins", a.maghribOffsetMins)
            put("ishaOffsetMins", a.ishaOffsetMins)
            put("ishaMakruhOffsetMins", a.ishaMakruhOffsetMins)
            put("sahriOffsetMins", a.sahriOffsetMins)
            put("sunriseOffsetMins", a.sunriseOffsetMins)
        })

        val h = s.homeUi
        root.put("homeUi", JSONObject().apply {
            put("showDateChip", h.showDateChip)
            put("showLocationChip", h.showLocationChip)
            put("showLanguageButton", h.showLanguageButton)
            put("showThemeButton", h.showThemeButton)
            put("showAlertsButton", h.showAlertsButton)
            put("showHeroCard", h.showHeroCard)
            put("showHeroBackgroundArt", h.showHeroBackgroundArt)
            put("showHeroMethodBadge", h.showHeroMethodBadge)
            put("showHeroCountdown", h.showHeroCountdown)
            put("showHeroProgressBar", h.showHeroProgressBar)
            put("showHeroMakruhStrip", h.showHeroMakruhStrip)
            put("showHeroQuickTimesRow", h.showHeroQuickTimesRow)
            put("showPillSahri", h.showPillSahri)
            put("showPillIftar", h.showPillIftar)
            put("showPillSunrise", h.showPillSunrise)
            put("showPillSunset", h.showPillSunset)
            put("heroDensity", h.heroDensity.code)
            put("heroFontScale", h.heroFontScale.toDouble().takeIf { it.isFinite() } ?: 1.0)
            put("showPrayerTimesHeading", h.showPrayerTimesHeading)
            put("showActiveWaqtDot", h.showActiveWaqtDot)
            put("showPrayerArabicTitle", h.showPrayerArabicTitle)
            put("showNextWaqtHighlight", h.showNextWaqtHighlight)
            put("showCardMakruhLine", h.showCardMakruhLine)
            put("cardCornerRadiusDp", h.cardCornerRadiusDp)
            put("prayerCardSpacingDp", h.prayerCardSpacingDp)
            put("sectionSpacingDp", h.sectionSpacingDp)
            put("showRamadanCard", h.showRamadanCard)
            put("showPrayerTimesSection", h.showPrayerTimesSection)
            put("showQiblaCard", h.showQiblaCard)
            put("showAmalTrackerCard", h.showAmalTrackerCard)
            put("showContinueQuranCard", h.showContinueQuranCard)
            put("showDailyReflectionCard", h.showDailyReflectionCard)
            put("sectionOrder", HomeFeedSection.serializeOrder(h.sectionOrder))
            put("useFloatingNavBar", h.useFloatingNavBar)
            put("navBarHideMode", h.navBarHideMode.code)
        })

        return root.toString()
    }

    fun deserialize(
        json: String,
        currentLocal: UserSettingsSnapshot
    ): UserSettingsSnapshot? = runCatching {
        val root = JSONObject(json)

        val lang = AppLanguage.fromCode(root.optString("appLanguage", currentLocal.appLanguage.code))
        val locObj = root.optJSONObject("location")
        val location = if (locObj != null) {
            val lat = locObj.optDouble("latitude", currentLocal.location.latitude)
            val lon = locObj.optDouble("longitude", currentLocal.location.longitude)
            CityLocation(
                cityName = locObj.optString("cityName", currentLocal.location.cityName).ifBlank { "Dhaka" },
                countryName = locObj.optString("countryName", currentLocal.location.countryName).ifBlank { "Bangladesh" },
                latitude = if (lat.isFinite() && lat in -90.0..90.0) lat else currentLocal.location.latitude,
                longitude = if (lon.isFinite() && lon in -180.0..180.0) lon else currentLocal.location.longitude,
                isGpsDetected = locObj.optBoolean("isGpsDetected", currentLocal.location.isGpsDetected),
                cityNameBn = locObj.optString("cityNameBn", currentLocal.location.cityNameBn),
                countryNameBn = locObj.optString("countryNameBn", currentLocal.location.countryNameBn),
                timeZoneId = locObj.optString("timeZoneId", currentLocal.location.timeZoneId),
                subAreaName = locObj.optString("subAreaName", currentLocal.location.subAreaName),
                subAreaNameBn = locObj.optString("subAreaNameBn", currentLocal.location.subAreaNameBn),
                altitudeMeters = locObj.optDouble("altitudeMeters", currentLocal.location.altitudeMeters)
                    .takeIf { it.isFinite() } ?: 0.0,
                accuracyMeters = locObj.optDouble("accuracyMeters", currentLocal.location.accuracyMeters.toDouble())
                    .toFloat().takeIf { it.isFinite() } ?: 0f
            )
        } else {
            currentLocal.location
        }

        val offObj = root.optJSONObject("waqtOffsets")
        val waqtOffsets = if (offObj != null) {
            WaqtMinuteOffsets(
                fajr = offObj.optInt("fajr", currentLocal.waqtOffsets.fajr).coerceIn(-15, 15),
                sunrise = offObj.optInt("sunrise", currentLocal.waqtOffsets.sunrise).coerceIn(-15, 15),
                dhuhr = offObj.optInt("dhuhr", currentLocal.waqtOffsets.dhuhr).coerceIn(-15, 15),
                asr = offObj.optInt("asr", currentLocal.waqtOffsets.asr).coerceIn(-15, 15),
                maghrib = offObj.optInt("maghrib", currentLocal.waqtOffsets.maghrib).coerceIn(-15, 15),
                isha = offObj.optInt("isha", currentLocal.waqtOffsets.isha).coerceIn(-15, 15)
            )
        } else {
            currentLocal.waqtOffsets
        }

        val glassObj = root.optJSONObject("liquidGlassConfig")
        val liquidGlassConfig = if (glassObj != null) {
            val rawFrost = glassObj.optDouble("frost", currentLocal.liquidGlassConfig.frost.toDouble()).toFloat()
            val rawOptics = glassObj.optDouble("optics", currentLocal.liquidGlassConfig.optics.toDouble()).toFloat()
            LiquidGlassConfig(
                frost = (if (rawFrost.isFinite()) rawFrost else 0.80f).coerceIn(0f, 1f),
                optics = (if (rawOptics.isFinite()) rawOptics else 0.65f).coerceIn(0f, 1f),
                specularEnabled = glassObj.optBoolean("specularEnabled", currentLocal.liquidGlassConfig.specularEnabled)
            )
        } else {
            currentLocal.liquidGlassConfig
        }

        val lrObj = root.optJSONObject("lastRead")
        val lastRead = if (lrObj != null) {
            LastReadProgress(
                surahNumber = lrObj.optInt("surahNumber", currentLocal.lastRead.surahNumber).coerceIn(1, 114),
                surahEnglishName = lrObj.optString("surahEnglishName", currentLocal.lastRead.surahEnglishName)
                    .ifBlank { "Al-Fatihah" },
                surahArabicName = lrObj.optString("surahArabicName", currentLocal.lastRead.surahArabicName)
                    .ifBlank { "الفاتحة" },
                ayahNumber = lrObj.optInt("ayahNumber", currentLocal.lastRead.ayahNumber).coerceIn(1, 286)
            )
        } else {
            currentLocal.lastRead
        }

        val favDuasArray = root.optJSONArray("favoriteDuaIds")
        val favoriteDuaIds = if (favDuasArray != null) {
            buildSet {
                for (i in 0 until favDuasArray.length()) {
                    val item = favDuasArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        } else {
            currentLocal.favoriteDuaIds
        }

        val alertObj = root.optJSONObject("prayerAlerts")
        val prayerAlerts = if (alertObj != null) {
            val rawOption = PrayerAlertSoundOption.fromCode(
                alertObj.optString("soundOption", currentLocal.prayerAlerts.soundOption.code)
            )
            // Keep CUSTOM_FILE only if this device actually has a local custom audio path; otherwise fall back cleanly.
            val effectiveOption = if (
                rawOption == PrayerAlertSoundOption.CUSTOM_FILE &&
                currentLocal.prayerAlerts.customAudioPath.isBlank()
            ) {
                PrayerAlertSoundOption.SPIRITUAL_CHIME
            } else {
                rawOption
            }
            val rawSuspended = alertObj.optBoolean("notificationsSuspended", currentLocal.prayerAlerts.notificationsSuspended)
            val rawUntilMs = alertObj.optLong("suspendedUntilEpochMs", currentLocal.prayerAlerts.suspendedUntilEpochMs)
                .coerceAtLeast(0L)
            val nowMs = System.currentTimeMillis()
            val effectiveSuspended = rawSuspended && (rawUntilMs == 0L || rawUntilMs > nowMs)
            val effectiveUntilMs = if (effectiveSuspended) rawUntilMs else 0L
            PrayerAlertsSettings(
                notificationsSuspended = effectiveSuspended,
                suspendedUntilEpochMs = effectiveUntilMs,
                soundOption = effectiveOption,
                customAudioPath = currentLocal.prayerAlerts.customAudioPath,
                customAudioName = if (currentLocal.prayerAlerts.customAudioPath.isNotBlank()) {
                    currentLocal.prayerAlerts.customAudioName
                } else {
                    alertObj.optString("customAudioName", currentLocal.prayerAlerts.customAudioName)
                },
                wakeScreenWhenOff = alertObj.optBoolean("wakeScreenWhenOff", currentLocal.prayerAlerts.wakeScreenWhenOff),
                vibrateOnAlert = alertObj.optBoolean("vibrateOnAlert", currentLocal.prayerAlerts.vibrateOnAlert),
                respectSilentMode = alertObj.optBoolean("respectSilentMode", currentLocal.prayerAlerts.respectSilentMode),
                useAlarmAudioStream = alertObj.optBoolean("useAlarmAudioStream", currentLocal.prayerAlerts.useAlarmAudioStream),
                fajrEnabled = alertObj.optBoolean("fajrEnabled", currentLocal.prayerAlerts.fajrEnabled),
                fajrEndEnabled = alertObj.optBoolean("fajrEndEnabled", currentLocal.prayerAlerts.fajrEndEnabled),
                sunriseMakruhEnabled = alertObj.optBoolean("sunriseMakruhEnabled", currentLocal.prayerAlerts.sunriseMakruhEnabled),
                zawalMakruhEnabled = alertObj.optBoolean("zawalMakruhEnabled", currentLocal.prayerAlerts.zawalMakruhEnabled),
                dhuhrEnabled = alertObj.optBoolean("dhuhrEnabled", currentLocal.prayerAlerts.dhuhrEnabled),
                asrEnabled = alertObj.optBoolean("asrEnabled", currentLocal.prayerAlerts.asrEnabled),
                asrMakruhEnabled = alertObj.optBoolean("asrMakruhEnabled", currentLocal.prayerAlerts.asrMakruhEnabled),
                maghribEnabled = alertObj.optBoolean("maghribEnabled", currentLocal.prayerAlerts.maghribEnabled),
                ishaEnabled = alertObj.optBoolean("ishaEnabled", currentLocal.prayerAlerts.ishaEnabled),
                ishaMakruhEnabled = alertObj.optBoolean("ishaMakruhEnabled", currentLocal.prayerAlerts.ishaMakruhEnabled),
                sahriEnabled = alertObj.optBoolean("sahriEnabled", currentLocal.prayerAlerts.sahriEnabled),
                autoEnableSahriInRamadan = alertObj.optBoolean(
                    "autoEnableSahriInRamadan",
                    currentLocal.prayerAlerts.autoEnableSahriInRamadan
                ),
                sunriseEnabled = alertObj.optBoolean("sunriseEnabled", currentLocal.prayerAlerts.sunriseEnabled),
                fajrOffsetMins = alertObj.optInt("fajrOffsetMins", currentLocal.prayerAlerts.fajrOffsetMins),
                fajrEndOffsetMins = alertObj.optInt("fajrEndOffsetMins", currentLocal.prayerAlerts.fajrEndOffsetMins),
                sunriseMakruhOffsetMins = alertObj.optInt("sunriseMakruhOffsetMins", currentLocal.prayerAlerts.sunriseMakruhOffsetMins),
                zawalMakruhOffsetMins = alertObj.optInt("zawalMakruhOffsetMins", currentLocal.prayerAlerts.zawalMakruhOffsetMins),
                dhuhrOffsetMins = alertObj.optInt("dhuhrOffsetMins", currentLocal.prayerAlerts.dhuhrOffsetMins),
                asrOffsetMins = alertObj.optInt("asrOffsetMins", currentLocal.prayerAlerts.asrOffsetMins),
                asrMakruhOffsetMins = alertObj.optInt("asrMakruhOffsetMins", currentLocal.prayerAlerts.asrMakruhOffsetMins),
                maghribOffsetMins = alertObj.optInt("maghribOffsetMins", currentLocal.prayerAlerts.maghribOffsetMins),
                ishaOffsetMins = alertObj.optInt("ishaOffsetMins", currentLocal.prayerAlerts.ishaOffsetMins),
                ishaMakruhOffsetMins = alertObj.optInt("ishaMakruhOffsetMins", currentLocal.prayerAlerts.ishaMakruhOffsetMins),
                sahriOffsetMins = alertObj.optInt("sahriOffsetMins", currentLocal.prayerAlerts.sahriOffsetMins),
                sunriseOffsetMins = alertObj.optInt("sunriseOffsetMins", currentLocal.prayerAlerts.sunriseOffsetMins)
            )
        } else {
            currentLocal.prayerAlerts
        }

        val hObj = root.optJSONObject("homeUi")
        val homeUi = if (hObj != null) {
            val c = currentLocal.homeUi
            HomeUiCustomization(
                showDateChip = hObj.optBoolean("showDateChip", c.showDateChip),
                showLocationChip = hObj.optBoolean("showLocationChip", c.showLocationChip),
                showLanguageButton = hObj.optBoolean("showLanguageButton", c.showLanguageButton),
                showThemeButton = hObj.optBoolean("showThemeButton", c.showThemeButton),
                showAlertsButton = hObj.optBoolean("showAlertsButton", c.showAlertsButton),
                showHeroCard = hObj.optBoolean("showHeroCard", c.showHeroCard),
                showHeroBackgroundArt = hObj.optBoolean("showHeroBackgroundArt", c.showHeroBackgroundArt),
                showHeroMethodBadge = hObj.optBoolean("showHeroMethodBadge", c.showHeroMethodBadge),
                showHeroCountdown = hObj.optBoolean("showHeroCountdown", c.showHeroCountdown),
                showHeroProgressBar = hObj.optBoolean("showHeroProgressBar", c.showHeroProgressBar),
                showHeroMakruhStrip = hObj.optBoolean("showHeroMakruhStrip", c.showHeroMakruhStrip),
                showHeroQuickTimesRow = hObj.optBoolean("showHeroQuickTimesRow", c.showHeroQuickTimesRow),
                showPillSahri = hObj.optBoolean("showPillSahri", c.showPillSahri),
                showPillIftar = hObj.optBoolean("showPillIftar", c.showPillIftar),
                showPillSunrise = hObj.optBoolean("showPillSunrise", c.showPillSunrise),
                showPillSunset = hObj.optBoolean("showPillSunset", c.showPillSunset),
                heroDensity = HeroCardDensity.fromCode(hObj.optInt("heroDensity", c.heroDensity.code)),
                heroFontScale = hObj.optDouble("heroFontScale", c.heroFontScale.toDouble())
                    .toFloat().let { if (it.isFinite()) it else c.heroFontScale }.coerceIn(0.85f, 1.25f),
                showPrayerTimesHeading = hObj.optBoolean("showPrayerTimesHeading", c.showPrayerTimesHeading),
                showActiveWaqtDot = hObj.optBoolean("showActiveWaqtDot", c.showActiveWaqtDot),
                showPrayerArabicTitle = hObj.optBoolean("showPrayerArabicTitle", c.showPrayerArabicTitle),
                showNextWaqtHighlight = hObj.optBoolean("showNextWaqtHighlight", c.showNextWaqtHighlight),
                showCardMakruhLine = hObj.optBoolean("showCardMakruhLine", c.showCardMakruhLine),
                cardCornerRadiusDp = hObj.optInt("cardCornerRadiusDp", c.cardCornerRadiusDp).coerceIn(8, 28),
                prayerCardSpacingDp = hObj.optInt("prayerCardSpacingDp", c.prayerCardSpacingDp).coerceIn(4, 14),
                sectionSpacingDp = hObj.optInt("sectionSpacingDp", c.sectionSpacingDp).coerceIn(4, 18),
                showRamadanCard = hObj.optBoolean("showRamadanCard", c.showRamadanCard),
                showPrayerTimesSection = hObj.optBoolean("showPrayerTimesSection", c.showPrayerTimesSection),
                showQiblaCard = hObj.optBoolean("showQiblaCard", c.showQiblaCard),
                showAmalTrackerCard = hObj.optBoolean("showAmalTrackerCard", c.showAmalTrackerCard),
                showContinueQuranCard = hObj.optBoolean("showContinueQuranCard", c.showContinueQuranCard),
                showDailyReflectionCard = hObj.optBoolean("showDailyReflectionCard", c.showDailyReflectionCard),
                sectionOrder = HomeFeedSection.parseOrder(
                    hObj.optString("sectionOrder", HomeFeedSection.serializeOrder(c.sectionOrder))
                ),
                useFloatingNavBar = hObj.optBoolean("useFloatingNavBar", c.useFloatingNavBar),
                navBarHideMode = NavBarHideMode.fromCode(hObj.optInt("navBarHideMode", c.navBarHideMode.code))
            )
        } else {
            currentLocal.homeUi
        }

        val amalsCatalog = if (root.has("amalsCatalogJson")) {
            AmalDefinition.parseList(root.optString("amalsCatalogJson"))
        } else {
            currentLocal.amalsCatalog
        }

        val remoteTasbihLifetime = root.optInt("tasbihLifetimeTotal", currentLocal.tasbihLifetimeTotal)
            .coerceAtLeast(0)
        val clampedFard = root.optInt("minFardForStreak", currentLocal.minFardForStreak).coerceIn(0, 5)
        val clampedAmals = root.optInt("minAmalsForStreak", currentLocal.minAmalsForStreak)
            .coerceIn(0, amalsCatalog.size.coerceAtLeast(1))
        val safeMinFard = if (clampedFard == 0 && clampedAmals == 0) 1 else clampedFard

        UserSettingsSnapshot(
            appLanguage = lang,
            useBanglaDigits = root.optBoolean("useBanglaDigits", currentLocal.useBanglaDigits),
            location = location,
            calculationMethod = CalculationMethod.fromAladhanId(
                root.optInt("calculationMethod", currentLocal.calculationMethod.aladhanId)
            ),
            asrMadhab = AsrMadhab.fromSchool(
                root.optInt("asrMadhab", currentLocal.asrMadhab.aladhanSchool)
            ),
            highLatitudeRule = HighLatitudeRule.fromCode(
                root.optInt("highLatitudeRule", currentLocal.highLatitudeRule.code)
            ),
            customFajrAngle = root.optDouble("customFajrAngle", currentLocal.customFajrAngle)
                .let { if (it.isFinite()) it else currentLocal.customFajrAngle }.coerceIn(10.0, 24.0),
            customIshaAngle = root.optDouble("customIshaAngle", currentLocal.customIshaAngle)
                .let { if (it.isFinite()) it else currentLocal.customIshaAngle }.coerceIn(10.0, 24.0),
            hijriDayOffset = root.optInt("hijriDayOffset", currentLocal.hijriDayOffset).coerceIn(-2, 2),
            sahriWarningMinutes = root.optInt("sahriWarningMinutes", currentLocal.sahriWarningMinutes)
                .coerceIn(0, 10),
            forbiddenBufferMinutes = root.optInt("forbiddenBufferMinutes", currentLocal.forbiddenBufferMinutes)
                .coerceIn(10, 23),
            waqtOffsets = waqtOffsets,
            use24HourFormat = root.optBoolean("use24HourFormat", currentLocal.use24HourFormat),
            themePreference = ThemePreference.fromCode(
                root.optInt("themePreference", currentLocal.themePreference.code)
            ),
            designStyle = DesignStyle.fromCode(
                root.optInt("designStyle", currentLocal.designStyle.code)
            ),
            widgetBackgroundStyle = WidgetBackgroundStyle.fromCode(
                root.optInt("widgetBackgroundStyle", currentLocal.widgetBackgroundStyle.code)
            ),
            onlyProperSalahTimes = root.optBoolean("onlyProperSalahTimes", currentLocal.onlyProperSalahTimes),
            showForbiddenOnHome = root.optBoolean("showForbiddenOnHome", currentLocal.showForbiddenOnHome),
            showNaflOnHome = root.optBoolean("showNaflOnHome", currentLocal.showNaflOnHome),
            showTrackerOnHome = root.optBoolean("showTrackerOnHome", currentLocal.showTrackerOnHome),
            lastRead = lastRead,
            arabicFontSizeSp = root.optDouble("arabicFontSizeSp", currentLocal.arabicFontSizeSp.toDouble())
                .toFloat().let { if (it.isFinite()) it else currentLocal.arabicFontSizeSp }.coerceIn(20f, 42f),
            tasbihPresetId = root.optString("tasbihPresetId", currentLocal.tasbihPresetId).ifBlank { "subhanallah" },
            tasbihTarget = root.optInt("tasbihTarget", currentLocal.tasbihTarget).coerceIn(0, 10000),
            tasbihCurrent = root.optInt("tasbihCurrent", currentLocal.tasbihCurrent).coerceAtLeast(0),
            tasbihSessionTotal = root.optInt("tasbihSessionTotal", currentLocal.tasbihSessionTotal).coerceAtLeast(0),
            tasbihLifetimeTotal = maxOf(currentLocal.tasbihLifetimeTotal, remoteTasbihLifetime),
            tasbihHapticStyle = TasbihHapticStyle.fromCode(
                root.optString("tasbihHapticStyle", currentLocal.tasbihHapticStyle.code)
            ),
            tasbihTapSound = TasbihTapSound.fromCode(
                root.optString("tasbihTapSound", currentLocal.tasbihTapSound.code)
            ),
            favoriteDuaIds = favoriteDuaIds,
            prayerAlerts = prayerAlerts,
            homeUi = homeUi,
            isPeriodModeActive = root.optBoolean("isPeriodModeActive", currentLocal.isPeriodModeActive),
            enableTabSlideTransition = root.optBoolean("enableTabSlideTransition", currentLocal.enableTabSlideTransition),
            colorPalette = AppColorPalette.fromCode(
                root.optInt("colorPalette", currentLocal.colorPalette.code)
            ),
            liquidGlassConfig = liquidGlassConfig,
            quranCrossfadeMs = root.optInt("quranCrossfadeMs", currentLocal.quranCrossfadeMs).coerceIn(0, 800),
            minFardForStreak = safeMinFard,
            minAmalsForStreak = clampedAmals,
            amalsCatalog = amalsCatalog,
            permissionsConfirmed = currentLocal.permissionsConfirmed,
            settingsUpdatedAtMs = currentLocal.settingsUpdatedAtMs
        )
    }.getOrNull()
}
