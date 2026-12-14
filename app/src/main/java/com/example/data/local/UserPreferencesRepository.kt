package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AmalDefinition
import com.example.domain.model.AppLanguage
import com.example.domain.model.AsrMadhab
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.HeroCardDensity
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.HomeFeedSection
import com.example.domain.model.HomeLayoutPreset
import com.example.domain.model.HomeUiCustomization
import com.example.domain.model.FAJR_OFFSET_15M_BEFORE_END
import com.example.domain.model.LastReadProgress
import com.example.domain.model.NavBarHideMode
import com.example.domain.model.PrayerAlertSoundOption
import com.example.domain.model.PrayerAlertTarget
import com.example.domain.model.PrayerAlertsSettings
import com.example.domain.model.PrayerName
import com.example.domain.model.AppColorPalette
import com.example.domain.model.DesignStyle
import com.example.domain.model.LiquidGlassConfig
import com.example.domain.model.TasbihHapticStyle
import com.example.domain.model.TasbihTapSound
import com.example.domain.model.ThemePreference
import com.example.domain.model.WaqtMinuteOffsets
import com.example.domain.model.WidgetBackgroundStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "pro_muslim_prefs_v2")

data class UserSettingsSnapshot(
    val appLanguage: AppLanguage = AppLanguage.BANGLA,
    val useBanglaDigits: Boolean = true,
    val location: CityLocation = BangladeshDistrictsCatalog.defaultLocation,
    val calculationMethod: CalculationMethod = CalculationMethod.KARACHI,
    val asrMadhab: AsrMadhab = AsrMadhab.HANAFI,
    val highLatitudeRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
    val customFajrAngle: Double = 18.0,
    val customIshaAngle: Double = 18.0,
    val hijriDayOffset: Int = 0,
    val sahriWarningMinutes: Int = 0,
    val forbiddenBufferMinutes: Int = 15,
    val waqtOffsets: WaqtMinuteOffsets = WaqtMinuteOffsets(),
    val use24HourFormat: Boolean = false,
    val themePreference: ThemePreference = ThemePreference.SYSTEM,
    val designStyle: DesignStyle = DesignStyle.M3_EXPRESSIVE,
    val widgetBackgroundStyle: WidgetBackgroundStyle = WidgetBackgroundStyle.SOLID,
    val onlyProperSalahTimes: Boolean = false,
    val showForbiddenOnHome: Boolean = true,
    val showNaflOnHome: Boolean = true,
    val showTrackerOnHome: Boolean = true,
    val lastRead: LastReadProgress = LastReadProgress(1, "Al-Fatihah", "الفاتحة", 1),
    val arabicFontSizeSp: Float = 28f,
    val tasbihPresetId: String = "subhanallah",
    val tasbihTarget: Int = 33,
    val tasbihCurrent: Int = 0,
    val tasbihSessionTotal: Int = 0,
    val tasbihLifetimeTotal: Int = 0,
    val tasbihHapticStyle: TasbihHapticStyle = TasbihHapticStyle.LIGHT,
    val tasbihTapSound: TasbihTapSound = TasbihTapSound.IPHONE_TAP,
    val favoriteDuaIds: Set<String> = emptySet(),
    val prayerAlerts: PrayerAlertsSettings = PrayerAlertsSettings(),
    val homeUi: HomeUiCustomization = HomeUiCustomization(),
    val isPeriodModeActive: Boolean = false,
    val enableTabSlideTransition: Boolean = true,
    val colorPalette: AppColorPalette = AppColorPalette.DYNAMIC_MATERIAL_YOU,
    val liquidGlassConfig: LiquidGlassConfig = LiquidGlassConfig(),
    val quranCrossfadeMs: Int = 0,
    val minFardForStreak: Int = 5,
    val minAmalsForStreak: Int = 1,
    val amalsCatalog: List<AmalDefinition> = AmalDefinition.defaultList,
    val permissionsConfirmed: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val settingsUpdatedAtMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val USE_BANGLA_DIGITS = booleanPreferencesKey("use_bangla_digits")

        val CITY_NAME = stringPreferencesKey("city_name")
        val COUNTRY_NAME = stringPreferencesKey("country_name")
        val CITY_NAME_BN = stringPreferencesKey("city_name_bn")
        val COUNTRY_NAME_BN = stringPreferencesKey("country_name_bn")
        val SUB_AREA_NAME = stringPreferencesKey("sub_area_name")
        val SUB_AREA_NAME_BN = stringPreferencesKey("sub_area_name_bn")
        val LATITUDE = doublePreferencesKey("latitude")
        val LONGITUDE = doublePreferencesKey("longitude")
        val ALTITUDE_METERS = doublePreferencesKey("altitude_meters")
        val ACCURACY_METERS = floatPreferencesKey("accuracy_meters")
        val IS_GPS = booleanPreferencesKey("is_gps")
        val TIMEZONE_ID = stringPreferencesKey("timezone_id")

        val CALC_METHOD_ID = intPreferencesKey("calc_method_id")
        val ASR_SCHOOL = intPreferencesKey("asr_school")
        val HIGH_LAT_RULE = intPreferencesKey("high_lat_rule")
        val CUSTOM_FAJR_ANGLE = doublePreferencesKey("custom_fajr_angle")
        val CUSTOM_ISHA_ANGLE = doublePreferencesKey("custom_isha_angle")
        val HIJRI_OFFSET = intPreferencesKey("hijri_offset")
        val SAHRI_WARNING_MINS = intPreferencesKey("sahri_warning_mins")
        val FORBIDDEN_BUFFER_MINS = intPreferencesKey("forbidden_buffer_mins")

        val OFFSET_FAJR = intPreferencesKey("offset_fajr")
        val OFFSET_SUNRISE = intPreferencesKey("offset_sunrise")
        val OFFSET_DHUHR = intPreferencesKey("offset_dhuhr")
        val OFFSET_ASR = intPreferencesKey("offset_asr")
        val OFFSET_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFFSET_ISHA = intPreferencesKey("offset_isha")

        val USE_24H = booleanPreferencesKey("use_24h")
        val THEME_PREF = intPreferencesKey("theme_pref")
        val DESIGN_STYLE = intPreferencesKey("design_style")
        val WIDGET_BG_STYLE = intPreferencesKey("widget_bg_style")
        val ONLY_PROPER_SALAH_TIMES = booleanPreferencesKey("only_proper_salah_times")
        val SHOW_FORBIDDEN_HOME = booleanPreferencesKey("show_forbidden_home")
        val SHOW_NAFL_HOME = booleanPreferencesKey("show_nafl_home")
        val SHOW_TRACKER_HOME = booleanPreferencesKey("show_tracker_home")

        val LAST_SURAH_NUM = intPreferencesKey("last_surah_num")
        val LAST_SURAH_EN = stringPreferencesKey("last_surah_en")
        val LAST_SURAH_AR = stringPreferencesKey("last_surah_ar")
        val LAST_AYAH_NUM = intPreferencesKey("last_ayah_num")
        val ARABIC_FONT_SIZE = floatPreferencesKey("arabic_font_size")

        val TASBIH_PRESET_ID = stringPreferencesKey("tasbih_preset_id")
        val TASBIH_TARGET = intPreferencesKey("tasbih_target")
        val TASBIH_CURRENT = intPreferencesKey("tasbih_current")
        val TASBIH_SESSION = intPreferencesKey("tasbih_session")
        val TASBIH_LIFETIME = intPreferencesKey("tasbih_lifetime")
        val TASBIH_HAPTIC_STYLE = stringPreferencesKey("tasbih_haptic_style")
        val TASBIH_TAP_SOUND = stringPreferencesKey("tasbih_tap_sound")
        val FAVORITE_DUA_IDS = stringSetPreferencesKey("favorite_dua_ids")

        val ALERT_NOTIFICATIONS_SUSPENDED = booleanPreferencesKey("alert_notifications_suspended")
        val ALERT_SUSPENDED_UNTIL_MS = longPreferencesKey("alert_suspended_until_ms")
        val ALERT_SOUND_OPTION = stringPreferencesKey("alert_sound_option")
        val ALERT_CUSTOM_PATH = stringPreferencesKey("alert_custom_path")
        val ALERT_CUSTOM_NAME = stringPreferencesKey("alert_custom_name")
        val ALERT_WAKE_SCREEN = booleanPreferencesKey("alert_wake_screen")
        val ALERT_VIBRATE = booleanPreferencesKey("alert_vibrate")
        val ALERT_RESPECT_SILENT = booleanPreferencesKey("alert_respect_silent")
        val ALERT_USE_ALARM_STREAM = booleanPreferencesKey("alert_use_alarm_stream")

        val ALERT_FAJR_ENABLED = booleanPreferencesKey("alert_fajr_enabled")
        val ALERT_FAJR_END_ENABLED = booleanPreferencesKey("alert_fajr_end_enabled")
        val ALERT_SUNRISE_MAKRUH_ENABLED = booleanPreferencesKey("alert_sunrise_makruh_enabled")
        val ALERT_ZAWAL_MAKRUH_ENABLED = booleanPreferencesKey("alert_zawal_makruh_enabled")
        val ALERT_DHUHR_ENABLED = booleanPreferencesKey("alert_dhuhr_enabled")
        val ALERT_ASR_ENABLED = booleanPreferencesKey("alert_asr_enabled")
        val ALERT_ASR_MAKRUH_ENABLED = booleanPreferencesKey("alert_asr_makruh_enabled")
        val ALERT_MAGHRIB_ENABLED = booleanPreferencesKey("alert_maghrib_enabled")
        val ALERT_ISHA_ENABLED = booleanPreferencesKey("alert_isha_enabled")
        val ALERT_ISHA_MAKRUH_ENABLED = booleanPreferencesKey("alert_isha_makruh_enabled")
        val ALERT_SAHRI_ENABLED = booleanPreferencesKey("alert_sahri_enabled")
        val ALERT_AUTO_SAHRI_RAMADAN = booleanPreferencesKey("alert_auto_sahri_ramadan")
        val ALERT_SUNRISE_ENABLED = booleanPreferencesKey("alert_sunrise_enabled")

        val ALERT_FAJR_OFFSET = intPreferencesKey("alert_fajr_offset")
        val ALERT_FAJR_END_OFFSET = intPreferencesKey("alert_fajr_end_offset")
        val ALERT_SUNRISE_MAKRUH_OFFSET = intPreferencesKey("alert_sunrise_makruh_offset")
        val ALERT_ZAWAL_MAKRUH_OFFSET = intPreferencesKey("alert_zawal_makruh_offset")
        val ALERT_DHUHR_OFFSET = intPreferencesKey("alert_dhuhr_offset")
        val ALERT_ASR_OFFSET = intPreferencesKey("alert_asr_offset")
        val ALERT_ASR_MAKRUH_OFFSET = intPreferencesKey("alert_asr_makruh_offset")
        val ALERT_MAGHRIB_OFFSET = intPreferencesKey("alert_maghrib_offset")
        val ALERT_ISHA_OFFSET = intPreferencesKey("alert_isha_offset")
        val ALERT_ISHA_MAKRUH_OFFSET = intPreferencesKey("alert_isha_makruh_offset")
        val ALERT_SAHRI_OFFSET = intPreferencesKey("alert_sahri_offset")
        val ALERT_SUNRISE_OFFSET = intPreferencesKey("alert_sunrise_offset")

        // Daily Amal Tracker & Women's Period / Excuse Mode
        val AMAL_PERIOD_MODE_ACTIVE = booleanPreferencesKey("amal_period_mode_active")
        val AMAL_MIN_FARD_FOR_STREAK = intPreferencesKey("amal_min_fard_for_streak")
        val AMAL_MIN_AMALS_FOR_STREAK = intPreferencesKey("amal_min_amals_for_streak")
        val AMAL_CUSTOM_LIST_JSON = stringPreferencesKey("amal_custom_list_json")
        val ENABLE_TAB_SLIDE_TRANSITION = booleanPreferencesKey("enable_tab_slide_transition")
        val COLOR_PALETTE_CODE = intPreferencesKey("color_palette_code")
        val LIQUID_GLASS_FROST = floatPreferencesKey("liquid_glass_frost")
        val LIQUID_GLASS_OPTICS = floatPreferencesKey("liquid_glass_optics")
        val LIQUID_GLASS_SPECULAR = booleanPreferencesKey("liquid_glass_specular")
        val QURAN_CROSSFADE_MS = intPreferencesKey("quran_crossfade_ms")

        // Home UI Customization (Morphe-style granular patches)
        val HOME_SHOW_DATE_CHIP = booleanPreferencesKey("home_show_date_chip")
        val HOME_SHOW_LOCATION_CHIP = booleanPreferencesKey("home_show_location_chip")
        val HOME_SHOW_LANG_BTN = booleanPreferencesKey("home_show_lang_btn")
        val HOME_SHOW_THEME_BTN = booleanPreferencesKey("home_show_theme_btn")
        val HOME_SHOW_ALERTS_BTN = booleanPreferencesKey("home_show_alerts_btn")

        val HOME_SHOW_HERO_CARD = booleanPreferencesKey("home_show_hero_card")
        val HOME_SHOW_HERO_BG_ART = booleanPreferencesKey("home_show_hero_bg_art")
        val HOME_SHOW_HERO_METHOD = booleanPreferencesKey("home_show_hero_method")
        val HOME_SHOW_HERO_COUNTDOWN = booleanPreferencesKey("home_show_hero_countdown")
        val HOME_SHOW_HERO_PROGRESS = booleanPreferencesKey("home_show_hero_progress")
        val HOME_SHOW_HERO_MAKRUH = booleanPreferencesKey("home_show_hero_makruh")
        val HOME_SHOW_HERO_QUICK_ROW = booleanPreferencesKey("home_show_hero_quick_row")
        val HOME_SHOW_PILL_SAHRI = booleanPreferencesKey("home_show_pill_sahri")
        val HOME_SHOW_PILL_IFTAR = booleanPreferencesKey("home_show_pill_iftar")
        val HOME_SHOW_PILL_SUNRISE = booleanPreferencesKey("home_show_pill_sunrise")
        val HOME_SHOW_PILL_SUNSET = booleanPreferencesKey("home_show_pill_sunset")
        val HOME_HERO_DENSITY = intPreferencesKey("home_hero_density")
        val HOME_HERO_FONT_SCALE = floatPreferencesKey("home_hero_font_scale")

        val HOME_SHOW_PRAYER_HEADING = booleanPreferencesKey("home_show_prayer_heading")
        val HOME_SHOW_ACTIVE_DOT = booleanPreferencesKey("home_show_active_dot")
        val HOME_SHOW_PRAYER_ARABIC = booleanPreferencesKey("home_show_prayer_arabic")
        val HOME_SHOW_NEXT_HIGHLIGHT = booleanPreferencesKey("home_show_next_highlight")
        val HOME_SHOW_CARD_MAKRUH = booleanPreferencesKey("home_show_card_makruh")
        val HOME_CARD_CORNER_RADIUS = intPreferencesKey("home_card_corner_radius")
        val HOME_PRAYER_CARD_SPACING = intPreferencesKey("home_prayer_card_spacing")
        val HOME_SECTION_SPACING = intPreferencesKey("home_section_spacing")

        val HOME_SHOW_RAMADAN_CARD = booleanPreferencesKey("home_show_ramadan_card")
        val HOME_SHOW_PRAYER_SECTION = booleanPreferencesKey("home_show_prayer_section")
        val HOME_SHOW_QIBLA_CARD = booleanPreferencesKey("home_show_qibla_card")
        val HOME_SHOW_AMAL_TRACKER = booleanPreferencesKey("home_show_amal_tracker")
        val HOME_SHOW_CONTINUE_QURAN = booleanPreferencesKey("home_show_continue_quran")
        val HOME_SHOW_DAILY_REFLECTION = booleanPreferencesKey("home_show_daily_reflection")
        val HOME_SECTION_ORDER = stringPreferencesKey("home_section_order")

        val HOME_USE_FLOATING_NAV = booleanPreferencesKey("home_use_floating_nav")
        val HOME_NAV_BAR_HIDE_MODE = intPreferencesKey("home_nav_bar_hide_mode")
        val PERMISSIONS_CONFIRMED = booleanPreferencesKey("permissions_confirmed")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val SETTINGS_UPDATED_AT_MS = longPreferencesKey("settings_updated_at_ms")
        val LAST_CLOUD_SYNCED_UID = stringPreferencesKey("last_cloud_synced_uid")
    }

    val settingsFlow: Flow<UserSettingsSnapshot> = context.dataStore.data.map { prefs ->
        val lang = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE] ?: AppLanguage.BANGLA.code)
        val banglaDigits = prefs[Keys.USE_BANGLA_DIGITS] ?: (lang == AppLanguage.BANGLA)
        val defaultLoc = BangladeshDistrictsCatalog.defaultLocation
        val hasSavedCity = prefs[Keys.CITY_NAME] != null
        val rawSavedLat = prefs[Keys.LATITUDE] ?: defaultLoc.latitude
        val savedCityName = CityLocation.sanitizePlacePart(prefs[Keys.CITY_NAME] ?: defaultLoc.cityName)
            .ifBlank { defaultLoc.cityName }
        val isGps = prefs[Keys.IS_GPS] ?: false
        // Migrate legacy Uttara Dhaka default (23.8103) to central Dhaka (23.7289) if non-GPS Dhaka
        val savedLat = if (!isGps && savedCityName == "Dhaka" && kotlin.math.abs(rawSavedLat - 23.8103) < 0.001) {
            23.7289
        } else {
            rawSavedLat
        }
        val savedLon = prefs[Keys.LONGITUDE] ?: defaultLoc.longitude
        val savedTz = prefs[Keys.TIMEZONE_ID].orEmpty().ifBlank {
            BangladeshDistrictsCatalog.findNearestBundledCity(savedLat, savedLon)?.timeZoneId.orEmpty()
        }

        UserSettingsSnapshot(
            appLanguage = lang,
            useBanglaDigits = banglaDigits,
            location = CityLocation(
                cityName = savedCityName,
                countryName = prefs[Keys.COUNTRY_NAME] ?: defaultLoc.countryName,
                latitude = savedLat,
                longitude = savedLon,
                isGpsDetected = isGps,
                cityNameBn = if (hasSavedCity) {
                    CityLocation.sanitizePlacePart(prefs[Keys.CITY_NAME_BN].orEmpty())
                } else {
                    defaultLoc.cityNameBn
                },
                countryNameBn = if (hasSavedCity) {
                    prefs[Keys.COUNTRY_NAME_BN].orEmpty()
                } else {
                    defaultLoc.countryNameBn
                },
                timeZoneId = savedTz,
                subAreaName = CityLocation.sanitizePlacePart(prefs[Keys.SUB_AREA_NAME].orEmpty()),
                subAreaNameBn = CityLocation.sanitizePlacePart(prefs[Keys.SUB_AREA_NAME_BN].orEmpty()),
                altitudeMeters = prefs[Keys.ALTITUDE_METERS] ?: 0.0,
                accuracyMeters = prefs[Keys.ACCURACY_METERS] ?: 0f
            ),
            calculationMethod = CalculationMethod.fromAladhanId(
                prefs[Keys.CALC_METHOD_ID] ?: CalculationMethod.KARACHI.aladhanId
            ),
            asrMadhab = AsrMadhab.fromSchool(
                prefs[Keys.ASR_SCHOOL] ?: AsrMadhab.HANAFI.aladhanSchool
            ),
            highLatitudeRule = HighLatitudeRule.fromCode(prefs[Keys.HIGH_LAT_RULE] ?: 0),
            customFajrAngle = prefs[Keys.CUSTOM_FAJR_ANGLE] ?: 18.0,
            customIshaAngle = prefs[Keys.CUSTOM_ISHA_ANGLE] ?: 18.0,
            hijriDayOffset = prefs[Keys.HIJRI_OFFSET] ?: 0,
            sahriWarningMinutes = prefs[Keys.SAHRI_WARNING_MINS] ?: 0,
            forbiddenBufferMinutes = (prefs[Keys.FORBIDDEN_BUFFER_MINS] ?: 15).coerceIn(10, 23),
            waqtOffsets = WaqtMinuteOffsets(
                fajr = prefs[Keys.OFFSET_FAJR] ?: 0,
                sunrise = prefs[Keys.OFFSET_SUNRISE] ?: 0,
                dhuhr = prefs[Keys.OFFSET_DHUHR] ?: 0,
                asr = prefs[Keys.OFFSET_ASR] ?: 0,
                maghrib = prefs[Keys.OFFSET_MAGHRIB] ?: 0,
                isha = prefs[Keys.OFFSET_ISHA] ?: 0
            ),
            use24HourFormat = prefs[Keys.USE_24H] ?: false,
            themePreference = ThemePreference.fromCode(prefs[Keys.THEME_PREF] ?: 0),
            designStyle = DesignStyle.fromCode(prefs[Keys.DESIGN_STYLE] ?: DesignStyle.M3_EXPRESSIVE.code),
            widgetBackgroundStyle = WidgetBackgroundStyle.fromCode(
                prefs[Keys.WIDGET_BG_STYLE] ?: WidgetBackgroundStyle.SOLID.code
            ),
            onlyProperSalahTimes = prefs[Keys.ONLY_PROPER_SALAH_TIMES] ?: false,
            showForbiddenOnHome = prefs[Keys.SHOW_FORBIDDEN_HOME] ?: true,
            showNaflOnHome = prefs[Keys.SHOW_NAFL_HOME] ?: true,
            showTrackerOnHome = prefs[Keys.SHOW_TRACKER_HOME] ?: true,
            lastRead = LastReadProgress(
                surahNumber = prefs[Keys.LAST_SURAH_NUM] ?: 1,
                surahEnglishName = prefs[Keys.LAST_SURAH_EN] ?: "Al-Fatihah",
                surahArabicName = prefs[Keys.LAST_SURAH_AR] ?: "الفاتحة",
                ayahNumber = prefs[Keys.LAST_AYAH_NUM] ?: 1
            ),
            arabicFontSizeSp = prefs[Keys.ARABIC_FONT_SIZE] ?: 28f,
            tasbihPresetId = prefs[Keys.TASBIH_PRESET_ID] ?: "subhanallah",
            tasbihTarget = prefs[Keys.TASBIH_TARGET] ?: 33,
            tasbihCurrent = prefs[Keys.TASBIH_CURRENT] ?: 0,
            tasbihSessionTotal = prefs[Keys.TASBIH_SESSION] ?: 0,
            tasbihLifetimeTotal = prefs[Keys.TASBIH_LIFETIME] ?: 0,
            tasbihHapticStyle = TasbihHapticStyle.fromCode(prefs[Keys.TASBIH_HAPTIC_STYLE]),
            tasbihTapSound = TasbihTapSound.fromCode(prefs[Keys.TASBIH_TAP_SOUND]),
            favoriteDuaIds = prefs[Keys.FAVORITE_DUA_IDS] ?: emptySet(),
            prayerAlerts = PrayerAlertsSettings(
                notificationsSuspended = prefs[Keys.ALERT_NOTIFICATIONS_SUSPENDED] ?: false,
                suspendedUntilEpochMs = prefs[Keys.ALERT_SUSPENDED_UNTIL_MS] ?: 0L,
                soundOption = PrayerAlertSoundOption.fromCode(prefs[Keys.ALERT_SOUND_OPTION]),
                customAudioPath = prefs[Keys.ALERT_CUSTOM_PATH].orEmpty(),
                customAudioName = prefs[Keys.ALERT_CUSTOM_NAME].orEmpty(),
                wakeScreenWhenOff = prefs[Keys.ALERT_WAKE_SCREEN] ?: true,
                vibrateOnAlert = prefs[Keys.ALERT_VIBRATE] ?: true,
                respectSilentMode = prefs[Keys.ALERT_RESPECT_SILENT] ?: true,
                useAlarmAudioStream = prefs[Keys.ALERT_USE_ALARM_STREAM] ?: false,
                fajrEnabled = prefs[Keys.ALERT_FAJR_ENABLED] ?: true,
                fajrEndEnabled = prefs[Keys.ALERT_FAJR_END_ENABLED] ?: false,
                sunriseMakruhEnabled = prefs[Keys.ALERT_SUNRISE_MAKRUH_ENABLED] ?: true,
                zawalMakruhEnabled = prefs[Keys.ALERT_ZAWAL_MAKRUH_ENABLED] ?: true,
                dhuhrEnabled = prefs[Keys.ALERT_DHUHR_ENABLED] ?: true,
                asrEnabled = prefs[Keys.ALERT_ASR_ENABLED] ?: true,
                asrMakruhEnabled = prefs[Keys.ALERT_ASR_MAKRUH_ENABLED] ?: true,
                maghribEnabled = prefs[Keys.ALERT_MAGHRIB_ENABLED] ?: true,
                ishaEnabled = prefs[Keys.ALERT_ISHA_ENABLED] ?: true,
                ishaMakruhEnabled = prefs[Keys.ALERT_ISHA_MAKRUH_ENABLED] ?: true,
                sahriEnabled = prefs[Keys.ALERT_SAHRI_ENABLED] ?: false,
                autoEnableSahriInRamadan = prefs[Keys.ALERT_AUTO_SAHRI_RAMADAN] ?: true,
                sunriseEnabled = prefs[Keys.ALERT_SUNRISE_ENABLED] ?: false,
                fajrOffsetMins = prefs[Keys.ALERT_FAJR_OFFSET] ?: 0,
                fajrEndOffsetMins = prefs[Keys.ALERT_FAJR_END_OFFSET] ?: -15,
                sunriseMakruhOffsetMins = prefs[Keys.ALERT_SUNRISE_MAKRUH_OFFSET] ?: 0,
                zawalMakruhOffsetMins = prefs[Keys.ALERT_ZAWAL_MAKRUH_OFFSET] ?: 0,
                dhuhrOffsetMins = prefs[Keys.ALERT_DHUHR_OFFSET] ?: 0,
                asrOffsetMins = prefs[Keys.ALERT_ASR_OFFSET] ?: 0,
                asrMakruhOffsetMins = prefs[Keys.ALERT_ASR_MAKRUH_OFFSET] ?: 0,
                maghribOffsetMins = prefs[Keys.ALERT_MAGHRIB_OFFSET] ?: 0,
                ishaOffsetMins = prefs[Keys.ALERT_ISHA_OFFSET] ?: 0,
                ishaMakruhOffsetMins = prefs[Keys.ALERT_ISHA_MAKRUH_OFFSET] ?: 0,
                sahriOffsetMins = prefs[Keys.ALERT_SAHRI_OFFSET] ?: -15,
                sunriseOffsetMins = prefs[Keys.ALERT_SUNRISE_OFFSET] ?: 16
            ),
            homeUi = readHomeUiFromPrefs(prefs),
            isPeriodModeActive = prefs[Keys.AMAL_PERIOD_MODE_ACTIVE] ?: false,
            enableTabSlideTransition = prefs[Keys.ENABLE_TAB_SLIDE_TRANSITION] ?: true,
            colorPalette = AppColorPalette.fromCode(
                prefs[Keys.COLOR_PALETTE_CODE] ?: AppColorPalette.DYNAMIC_MATERIAL_YOU.code
            ),
            liquidGlassConfig = LiquidGlassConfig(
                frost = (prefs[Keys.LIQUID_GLASS_FROST] ?: 0.80f).coerceIn(0f, 1f),
                optics = (prefs[Keys.LIQUID_GLASS_OPTICS] ?: 0.65f).coerceIn(0f, 1f),
                specularEnabled = prefs[Keys.LIQUID_GLASS_SPECULAR] ?: true
            ),
            quranCrossfadeMs = (prefs[Keys.QURAN_CROSSFADE_MS] ?: 0).coerceIn(0, 800),
            minFardForStreak = (prefs[Keys.AMAL_MIN_FARD_FOR_STREAK] ?: 5).coerceIn(0, 5),
            minAmalsForStreak = (prefs[Keys.AMAL_MIN_AMALS_FOR_STREAK] ?: 1).coerceIn(
                0,
                AmalDefinition.parseList(prefs[Keys.AMAL_CUSTOM_LIST_JSON]).size.coerceAtLeast(1)
            ),
            amalsCatalog = AmalDefinition.parseList(prefs[Keys.AMAL_CUSTOM_LIST_JSON]),
            permissionsConfirmed = prefs[Keys.PERMISSIONS_CONFIRMED] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: (prefs[Keys.PERMISSIONS_CONFIRMED] ?: false),
            settingsUpdatedAtMs = prefs[Keys.SETTINGS_UPDATED_AT_MS] ?: 0L
        ).also { snapshot ->
            cachedSnapshot = snapshot
        }
    }

    private suspend inline fun editUserSettings(
        crossinline block: (MutablePreferences) -> Unit
    ) {
        context.dataStore.edit { prefs ->
            block(prefs)
            prefs[Keys.SETTINGS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    companion object {
        @Volatile
        var cachedSnapshot: UserSettingsSnapshot? = null
            private set
    }

    suspend fun setLanguage(language: AppLanguage) {
        editUserSettings { prefs ->
            prefs[Keys.APP_LANGUAGE] = language.code
            prefs[Keys.USE_BANGLA_DIGITS] = (language == AppLanguage.BANGLA)
        }
    }

    suspend fun setUseBanglaDigits(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.USE_BANGLA_DIGITS] = enabled
        }
    }

    suspend fun updateLocation(location: CityLocation, stampAsUserEdit: Boolean = true) {
        val applyBlock: (MutablePreferences) -> Unit = { prefs ->
            prefs[Keys.CITY_NAME] = location.cityName
            prefs[Keys.COUNTRY_NAME] = location.countryName
            prefs[Keys.CITY_NAME_BN] = location.cityNameBn
            prefs[Keys.COUNTRY_NAME_BN] = location.countryNameBn
            prefs[Keys.SUB_AREA_NAME] = location.subAreaName
            prefs[Keys.SUB_AREA_NAME_BN] = location.subAreaNameBn
            prefs[Keys.LATITUDE] = location.latitude
            prefs[Keys.LONGITUDE] = location.longitude
            prefs[Keys.ALTITUDE_METERS] = location.altitudeMeters
            prefs[Keys.ACCURACY_METERS] = location.accuracyMeters
            prefs[Keys.IS_GPS] = location.isGpsDetected
            prefs[Keys.TIMEZONE_ID] = location.timeZoneId
        }
        if (stampAsUserEdit) {
            editUserSettings(applyBlock)
        } else {
            context.dataStore.edit(applyBlock)
        }
    }

    suspend fun updateCalculationMethod(method: CalculationMethod) {
        editUserSettings { prefs ->
            prefs[Keys.CALC_METHOD_ID] = method.aladhanId
        }
    }

    suspend fun updateAsrMadhab(madhab: AsrMadhab) {
        editUserSettings { prefs ->
            prefs[Keys.ASR_SCHOOL] = madhab.aladhanSchool
        }
    }

    suspend fun updateHighLatitudeRule(rule: HighLatitudeRule) {
        editUserSettings { prefs ->
            prefs[Keys.HIGH_LAT_RULE] = rule.code
        }
    }

    suspend fun updateCustomAngles(fajrAngle: Double, ishaAngle: Double) {
        editUserSettings { prefs ->
            prefs[Keys.CUSTOM_FAJR_ANGLE] = fajrAngle.coerceIn(10.0, 24.0)
            prefs[Keys.CUSTOM_ISHA_ANGLE] = ishaAngle.coerceIn(10.0, 24.0)
        }
    }

    suspend fun updateHijriOffset(days: Int) {
        editUserSettings { prefs ->
            prefs[Keys.HIJRI_OFFSET] = days.coerceIn(-2, 2)
        }
    }

    suspend fun updateSahriWarningMinutes(minutes: Int) {
        editUserSettings { prefs ->
            prefs[Keys.SAHRI_WARNING_MINS] = minutes.coerceIn(0, 10)
        }
    }

    suspend fun updateForbiddenBufferMinutes(minutes: Int) {
        editUserSettings { prefs ->
            prefs[Keys.FORBIDDEN_BUFFER_MINS] = minutes.coerceIn(10, 23)
        }
    }

    suspend fun updatePrayerMinuteOffset(prayer: PrayerName, deltaMinutes: Int) {
        editUserSettings { prefs ->
            val clamped = deltaMinutes.coerceIn(-15, 15)
            when (prayer) {
                PrayerName.FAJR -> prefs[Keys.OFFSET_FAJR] = clamped
                PrayerName.SUNRISE -> prefs[Keys.OFFSET_SUNRISE] = clamped
                PrayerName.DHUHR -> prefs[Keys.OFFSET_DHUHR] = clamped
                PrayerName.ASR -> prefs[Keys.OFFSET_ASR] = clamped
                PrayerName.MAGHRIB -> prefs[Keys.OFFSET_MAGHRIB] = clamped
                PrayerName.ISHA -> prefs[Keys.OFFSET_ISHA] = clamped
            }
        }
    }

    suspend fun resetAllMinuteOffsets() {
        editUserSettings { prefs ->
            prefs[Keys.OFFSET_FAJR] = 0
            prefs[Keys.OFFSET_SUNRISE] = 0
            prefs[Keys.OFFSET_DHUHR] = 0
            prefs[Keys.OFFSET_ASR] = 0
            prefs[Keys.OFFSET_MAGHRIB] = 0
            prefs[Keys.OFFSET_ISHA] = 0
        }
    }

    suspend fun applyBangladeshStandardPreset() {
        editUserSettings { prefs ->
            prefs[Keys.CALC_METHOD_ID] = CalculationMethod.KARACHI.aladhanId
            prefs[Keys.ASR_SCHOOL] = AsrMadhab.HANAFI.aladhanSchool
            prefs[Keys.HIGH_LAT_RULE] = HighLatitudeRule.ANGLE_BASED.code
            prefs[Keys.FORBIDDEN_BUFFER_MINS] = 15
            prefs[Keys.SAHRI_WARNING_MINS] = 0
            prefs[Keys.OFFSET_FAJR] = 0
            prefs[Keys.OFFSET_SUNRISE] = 0
            prefs[Keys.OFFSET_DHUHR] = 0
            prefs[Keys.OFFSET_ASR] = 0
            prefs[Keys.OFFSET_MAGHRIB] = 0
            prefs[Keys.OFFSET_ISHA] = 0
        }
    }

    suspend fun setUse24HourFormat(use24h: Boolean) {
        editUserSettings { prefs -> prefs[Keys.USE_24H] = use24h }
    }

    suspend fun setThemePreference(pref: ThemePreference) {
        editUserSettings { prefs -> prefs[Keys.THEME_PREF] = pref.code }
    }

    suspend fun setDesignStyle(style: DesignStyle) {
        editUserSettings { prefs -> prefs[Keys.DESIGN_STYLE] = style.code }
    }

    suspend fun setWidgetBackgroundStyle(style: WidgetBackgroundStyle) {
        editUserSettings { prefs -> prefs[Keys.WIDGET_BG_STYLE] = style.code }
    }

    /**
     * Cycles through the 4 flagship visual presets in order:
     * M3E Light -> M3E Dark -> Liquid Glass Light -> Liquid Glass Dark -> M3E Light
     */
    suspend fun cycleVisualMode(currentStyle: DesignStyle, currentlyDark: Boolean) {
        val (nextStyle, nextTheme) = when {
            currentStyle == DesignStyle.M3_EXPRESSIVE && !currentlyDark ->
                DesignStyle.M3_EXPRESSIVE to ThemePreference.DARK
            currentStyle == DesignStyle.M3_EXPRESSIVE && currentlyDark ->
                DesignStyle.LIQUID_GLASS to ThemePreference.LIGHT
            currentStyle == DesignStyle.LIQUID_GLASS && !currentlyDark ->
                DesignStyle.LIQUID_GLASS to ThemePreference.DARK
            else ->
                DesignStyle.M3_EXPRESSIVE to ThemePreference.LIGHT
        }
        editUserSettings { prefs ->
            prefs[Keys.DESIGN_STYLE] = nextStyle.code
            prefs[Keys.THEME_PREF] = nextTheme.code
        }
    }

    suspend fun toggleDarkTheme(currentlyDark: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.THEME_PREF] = if (currentlyDark) ThemePreference.LIGHT.code else ThemePreference.DARK.code
        }
    }

    suspend fun setOnlyProperSalahTimes(enabled: Boolean) {
        editUserSettings { prefs -> prefs[Keys.ONLY_PROPER_SALAH_TIMES] = enabled }
    }

    suspend fun setShowForbiddenOnHome(show: Boolean) {
        editUserSettings { prefs -> prefs[Keys.SHOW_FORBIDDEN_HOME] = show }
    }

    suspend fun setShowNaflOnHome(show: Boolean) {
        editUserSettings { prefs -> prefs[Keys.SHOW_NAFL_HOME] = show }
    }

    suspend fun setShowTrackerOnHome(show: Boolean) {
        editUserSettings { prefs -> prefs[Keys.SHOW_TRACKER_HOME] = show }
    }

    suspend fun saveLastRead(surahNumber: Int, englishName: String, arabicName: String, ayahNumber: Int) {
        editUserSettings { prefs ->
            prefs[Keys.LAST_SURAH_NUM] = surahNumber
            prefs[Keys.LAST_SURAH_EN] = englishName
            prefs[Keys.LAST_SURAH_AR] = arabicName
            prefs[Keys.LAST_AYAH_NUM] = ayahNumber
        }
    }

    suspend fun setArabicFontSize(sizeSp: Float) {
        editUserSettings { prefs ->
            prefs[Keys.ARABIC_FONT_SIZE] = sizeSp.coerceIn(20f, 42f)
        }
    }

    suspend fun adjustArabicFontSize(deltaSp: Float) {
        editUserSettings { prefs ->
            val current = prefs[Keys.ARABIC_FONT_SIZE] ?: 28f
            prefs[Keys.ARABIC_FONT_SIZE] = (current + deltaSp).coerceIn(20f, 42f)
        }
    }

    suspend fun incrementTasbih() {
        editUserSettings { prefs ->
            val target = prefs[Keys.TASBIH_TARGET] ?: 33
            val current = prefs[Keys.TASBIH_CURRENT] ?: 0
            val nextCurrent = if (target > 0 && current >= target) 1 else current + 1
            prefs[Keys.TASBIH_CURRENT] = nextCurrent
            prefs[Keys.TASBIH_SESSION] = (prefs[Keys.TASBIH_SESSION] ?: 0) + 1
            prefs[Keys.TASBIH_LIFETIME] = (prefs[Keys.TASBIH_LIFETIME] ?: 0) + 1
        }
    }

    suspend fun resetTasbihSession() {
        editUserSettings { prefs ->
            prefs[Keys.TASBIH_CURRENT] = 0
            prefs[Keys.TASBIH_SESSION] = 0
        }
    }

    suspend fun mergeTasbihLifetimeTotal(remoteTotal: Int) {
        if (remoteTotal <= 0) return
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.TASBIH_LIFETIME] ?: 0
            if (remoteTotal > current) {
                prefs[Keys.TASBIH_LIFETIME] = remoteTotal
            }
        }
    }

    suspend fun selectTasbihPreset(presetId: String, recommendedTarget: Int) {
        editUserSettings { prefs ->
            prefs[Keys.TASBIH_PRESET_ID] = presetId
            prefs[Keys.TASBIH_TARGET] = recommendedTarget
            prefs[Keys.TASBIH_CURRENT] = 0
        }
    }

    suspend fun setTasbihTarget(target: Int) {
        editUserSettings { prefs ->
            prefs[Keys.TASBIH_TARGET] = target
            prefs[Keys.TASBIH_CURRENT] = 0
        }
    }

    suspend fun setTasbihHapticStyle(style: TasbihHapticStyle) {
        editUserSettings { prefs ->
            prefs[Keys.TASBIH_HAPTIC_STYLE] = style.code
        }
    }

    suspend fun setTasbihTapSound(sound: TasbihTapSound) {
        editUserSettings { prefs ->
            prefs[Keys.TASBIH_TAP_SOUND] = sound.code
        }
    }

    suspend fun toggleFavoriteDua(duaId: String) {
        editUserSettings { prefs ->
            val current = prefs[Keys.FAVORITE_DUA_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_DUA_IDS] = if (duaId in current) current - duaId else current + duaId
        }
    }

    suspend fun updateAlertSoundOption(option: PrayerAlertSoundOption) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_SOUND_OPTION] = option.code
        }
    }

    suspend fun updateCustomAlertAudio(filePath: String, displayName: String) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_CUSTOM_PATH] = filePath
            prefs[Keys.ALERT_CUSTOM_NAME] = displayName
            prefs[Keys.ALERT_SOUND_OPTION] = PrayerAlertSoundOption.CUSTOM_FILE.code
        }
    }

    suspend fun setWakeScreenWhenOff(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_WAKE_SCREEN] = enabled
        }
    }

    suspend fun setVibrateOnAlert(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_VIBRATE] = enabled
        }
    }

    suspend fun setRespectSilentMode(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_RESPECT_SILENT] = enabled
        }
    }

    suspend fun setUseAlarmAudioStream(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_USE_ALARM_STREAM] = enabled
        }
    }

    suspend fun setNotificationsSuspended(suspended: Boolean, untilEpochMs: Long = 0L) {
        val safeUntil = if (suspended && untilEpochMs > 0L) untilEpochMs else 0L
        editUserSettings { prefs ->
            prefs[Keys.ALERT_NOTIFICATIONS_SUSPENDED] = suspended
            prefs[Keys.ALERT_SUSPENDED_UNTIL_MS] = safeUntil
        }
    }

    suspend fun clearExpiredSuspensionIfNeeded(nowMillis: Long = System.currentTimeMillis()): Boolean {
        var cleared = false
        context.dataStore.edit { prefs ->
            val isSuspended = prefs[Keys.ALERT_NOTIFICATIONS_SUSPENDED] ?: false
            val untilMs = prefs[Keys.ALERT_SUSPENDED_UNTIL_MS] ?: 0L
            if (isSuspended && untilMs > 0L && nowMillis >= untilMs) {
                prefs[Keys.ALERT_NOTIFICATIONS_SUSPENDED] = false
                prefs[Keys.ALERT_SUSPENDED_UNTIL_MS] = 0L
                prefs[Keys.SETTINGS_UPDATED_AT_MS] = nowMillis
                cleared = true
            }
        }
        return cleared
    }

    suspend fun setPeriodModeActive(active: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.AMAL_PERIOD_MODE_ACTIVE] = active
        }
    }

    suspend fun setEnableTabSlideTransition(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ENABLE_TAB_SLIDE_TRANSITION] = enabled
        }
    }

    suspend fun setColorPalette(palette: AppColorPalette) {
        editUserSettings { prefs ->
            prefs[Keys.COLOR_PALETTE_CODE] = palette.code
        }
    }

    suspend fun setLiquidGlassFrost(frost: Float) {
        editUserSettings { prefs ->
            prefs[Keys.LIQUID_GLASS_FROST] = frost.coerceIn(0f, 1f)
        }
    }

    suspend fun setLiquidGlassOptics(optics: Float) {
        editUserSettings { prefs ->
            prefs[Keys.LIQUID_GLASS_OPTICS] = optics.coerceIn(0f, 1f)
        }
    }

    suspend fun setLiquidGlassSpecularEnabled(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.LIQUID_GLASS_SPECULAR] = enabled
        }
    }

    suspend fun setQuranCrossfadeMs(crossfadeMs: Int) {
        editUserSettings { prefs ->
            prefs[Keys.QURAN_CROSSFADE_MS] = crossfadeMs.coerceIn(0, 800)
        }
    }

    suspend fun setStreakMinimumGoal(minFard: Int, minAmals: Int) {
        val clampedFard = minFard.coerceIn(0, 5)
        val clampedAmals = minAmals.coerceIn(0, AmalDefinition.MAX_CUSTOM_AMALS)
        val safeFard = if (clampedFard == 0 && clampedAmals == 0) 1 else clampedFard
        editUserSettings { prefs ->
            prefs[Keys.AMAL_MIN_FARD_FOR_STREAK] = safeFard
            prefs[Keys.AMAL_MIN_AMALS_FOR_STREAK] = clampedAmals
        }
    }

    suspend fun setTargetAlertEnabled(target: PrayerAlertTarget, enabled: Boolean) {
        editUserSettings { prefs ->
            when (target) {
                PrayerAlertTarget.FAJR -> prefs[Keys.ALERT_FAJR_ENABLED] = enabled
                PrayerAlertTarget.FAJR_END -> prefs[Keys.ALERT_FAJR_END_ENABLED] = enabled
                PrayerAlertTarget.SUNRISE_MAKRUH -> prefs[Keys.ALERT_SUNRISE_MAKRUH_ENABLED] = enabled
                PrayerAlertTarget.ZAWAL_MAKRUH -> prefs[Keys.ALERT_ZAWAL_MAKRUH_ENABLED] = enabled
                PrayerAlertTarget.DHUHR -> prefs[Keys.ALERT_DHUHR_ENABLED] = enabled
                PrayerAlertTarget.ASR -> prefs[Keys.ALERT_ASR_ENABLED] = enabled
                PrayerAlertTarget.ASR_MAKRUH -> prefs[Keys.ALERT_ASR_MAKRUH_ENABLED] = enabled
                PrayerAlertTarget.MAGHRIB -> prefs[Keys.ALERT_MAGHRIB_ENABLED] = enabled
                PrayerAlertTarget.ISHA -> prefs[Keys.ALERT_ISHA_ENABLED] = enabled
                PrayerAlertTarget.ISHA_MAKRUH -> prefs[Keys.ALERT_ISHA_MAKRUH_ENABLED] = enabled
                PrayerAlertTarget.SAHRI -> prefs[Keys.ALERT_SAHRI_ENABLED] = enabled
                PrayerAlertTarget.SUNRISE -> prefs[Keys.ALERT_SUNRISE_ENABLED] = enabled
            }
        }
    }

    suspend fun setAllFiveFardAlertsEnabled(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_FAJR_ENABLED] = enabled
            prefs[Keys.ALERT_DHUHR_ENABLED] = enabled
            prefs[Keys.ALERT_ASR_ENABLED] = enabled
            prefs[Keys.ALERT_MAGHRIB_ENABLED] = enabled
            prefs[Keys.ALERT_ISHA_ENABLED] = enabled
        }
    }

    suspend fun setAllFourMakruhAlertsEnabled(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_SUNRISE_MAKRUH_ENABLED] = enabled
            prefs[Keys.ALERT_ZAWAL_MAKRUH_ENABLED] = enabled
            prefs[Keys.ALERT_ASR_MAKRUH_ENABLED] = enabled
            prefs[Keys.ALERT_ISHA_MAKRUH_ENABLED] = enabled
        }
    }

    suspend fun setAutoEnableSahriInRamadan(enabled: Boolean) {
        editUserSettings { prefs ->
            prefs[Keys.ALERT_AUTO_SAHRI_RAMADAN] = enabled
        }
    }

    suspend fun setTargetAlertOffset(target: PrayerAlertTarget, offsetMinutes: Int) {
        editUserSettings { prefs ->
            val clamped = if (target == PrayerAlertTarget.FAJR && offsetMinutes == FAJR_OFFSET_15M_BEFORE_END) {
                FAJR_OFFSET_15M_BEFORE_END
            } else {
                offsetMinutes.coerceIn(-45, 45)
            }
            when (target) {
                PrayerAlertTarget.FAJR -> prefs[Keys.ALERT_FAJR_OFFSET] = clamped
                PrayerAlertTarget.FAJR_END -> prefs[Keys.ALERT_FAJR_END_OFFSET] = clamped
                PrayerAlertTarget.SUNRISE_MAKRUH -> prefs[Keys.ALERT_SUNRISE_MAKRUH_OFFSET] = clamped
                PrayerAlertTarget.ZAWAL_MAKRUH -> prefs[Keys.ALERT_ZAWAL_MAKRUH_OFFSET] = clamped
                PrayerAlertTarget.DHUHR -> prefs[Keys.ALERT_DHUHR_OFFSET] = clamped
                PrayerAlertTarget.ASR -> prefs[Keys.ALERT_ASR_OFFSET] = clamped
                PrayerAlertTarget.ASR_MAKRUH -> prefs[Keys.ALERT_ASR_MAKRUH_OFFSET] = clamped
                PrayerAlertTarget.MAGHRIB -> prefs[Keys.ALERT_MAGHRIB_OFFSET] = clamped
                PrayerAlertTarget.ISHA -> prefs[Keys.ALERT_ISHA_OFFSET] = clamped
                PrayerAlertTarget.ISHA_MAKRUH -> prefs[Keys.ALERT_ISHA_MAKRUH_OFFSET] = clamped
                PrayerAlertTarget.SAHRI -> prefs[Keys.ALERT_SAHRI_OFFSET] = clamped
                PrayerAlertTarget.SUNRISE -> prefs[Keys.ALERT_SUNRISE_OFFSET] = clamped
            }
        }
    }

    suspend fun saveHomeUiCustomization(config: HomeUiCustomization) {
        editUserSettings { prefs ->
            writeHomeUiToPrefs(prefs, config)
        }
    }

    suspend fun updateHomeUiCustomization(transform: (HomeUiCustomization) -> HomeUiCustomization) {
        editUserSettings { prefs ->
            val current = readHomeUiFromPrefs(prefs)
            writeHomeUiToPrefs(prefs, transform(current))
        }
    }

    suspend fun moveHomeFeedSection(section: HomeFeedSection, direction: Int) {
        editUserSettings { prefs ->
            val current = readHomeUiFromPrefs(prefs)
            val order = current.sectionOrder.toMutableList()
            val idx = order.indexOf(section)
            if (idx == -1) return@editUserSettings
            val targetIdx = idx + direction
            if (targetIdx !in order.indices) return@editUserSettings
            order[idx] = order[targetIdx]
            order[targetIdx] = section
            prefs[Keys.HOME_SECTION_ORDER] = HomeFeedSection.serializeOrder(order)
        }
    }

    suspend fun setHomeFeedSectionOrder(order: List<HomeFeedSection>) {
        val normalized = (order + HomeFeedSection.defaultOrder).distinct()
        editUserSettings { prefs ->
            prefs[Keys.HOME_SECTION_ORDER] = HomeFeedSection.serializeOrder(normalized)
        }
    }

    suspend fun upsertAmalDefinition(item: AmalDefinition) {
        val cleanTitleBn = item.titleBn.trim().take(80)
        val cleanTitleEn = item.titleEn.trim().take(80)
        if (cleanTitleBn.isEmpty() && cleanTitleEn.isEmpty()) return
        val normalized = item.copy(
            id = item.id.ifBlank { AmalDefinition.generateCustomId() },
            titleBn = cleanTitleBn.ifEmpty { cleanTitleEn },
            titleEn = cleanTitleEn.ifEmpty { cleanTitleBn },
            subtitleBn = item.subtitleBn.trim().take(160),
            subtitleEn = item.subtitleEn.trim().take(160)
        )
        editUserSettings { prefs ->
            val current = AmalDefinition.parseList(prefs[Keys.AMAL_CUSTOM_LIST_JSON]).toMutableList()
            val existingIdx = current.indexOfFirst { it.id == normalized.id }
            if (existingIdx >= 0) {
                current[existingIdx] = normalized
            } else if (current.size < AmalDefinition.MAX_CUSTOM_AMALS) {
                current.add(normalized)
            }
            prefs[Keys.AMAL_CUSTOM_LIST_JSON] = AmalDefinition.serializeList(current)
        }
    }

    suspend fun deleteAmalDefinition(amalId: String) {
        editUserSettings { prefs ->
            val current = AmalDefinition.parseList(prefs[Keys.AMAL_CUSTOM_LIST_JSON]).toMutableList()
            if (current.size <= 1) return@editUserSettings
            val removed = current.removeAll { it.id == amalId }
            if (removed) {
                prefs[Keys.AMAL_CUSTOM_LIST_JSON] = AmalDefinition.serializeList(current)
                val curMinAmals = prefs[Keys.AMAL_MIN_AMALS_FOR_STREAK] ?: 1
                if (curMinAmals > current.size) {
                    prefs[Keys.AMAL_MIN_AMALS_FOR_STREAK] = current.size
                }
            }
        }
    }

    suspend fun resetAmalsCatalog() {
        editUserSettings { prefs ->
            prefs[Keys.AMAL_CUSTOM_LIST_JSON] = AmalDefinition.serializeList(AmalDefinition.defaultList)
        }
    }

    suspend fun applyHomeLayoutPreset(preset: HomeLayoutPreset) {
        val basePreset = HomeUiCustomization.forPreset(preset)
        editUserSettings { prefs ->
            // Preserve the user's custom feed section order and bottom navigation style/hiding mode
            val preservedOrder = prefs[Keys.HOME_SECTION_ORDER]?.let { HomeFeedSection.parseOrder(it) }
                ?: basePreset.sectionOrder
            val preservedFloatingNav = prefs[Keys.HOME_USE_FLOATING_NAV] ?: basePreset.useFloatingNavBar
            val preservedHideMode = prefs[Keys.HOME_NAV_BAR_HIDE_MODE]?.let { NavBarHideMode.fromCode(it) }
                ?: basePreset.navBarHideMode
            val mergedConfig = basePreset.copy(
                sectionOrder = preservedOrder,
                useFloatingNavBar = preservedFloatingNav,
                navBarHideMode = preservedHideMode
            )
            writeHomeUiToPrefs(prefs, mergedConfig)
            when (preset) {
                HomeLayoutPreset.MINIMAL -> {
                    prefs[Keys.SHOW_NAFL_HOME] = false
                    prefs[Keys.SHOW_TRACKER_HOME] = false
                }
                HomeLayoutPreset.STANDARD, HomeLayoutPreset.COMPACT, HomeLayoutPreset.IMMERSIVE -> {
                    prefs[Keys.SHOW_NAFL_HOME] = true
                    prefs[Keys.SHOW_TRACKER_HOME] = true
                }
            }
        }
    }

    suspend fun setPermissionsConfirmed(confirmed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.PERMISSIONS_CONFIRMED] = confirmed
            if (confirmed && prefs[Keys.ONBOARDING_COMPLETED] == null) {
                prefs[Keys.ONBOARDING_COMPLETED] = false
            }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    suspend fun stampLocalSettingsUpdatedNow(): Long {
        val now = System.currentTimeMillis()
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.SETTINGS_UPDATED_AT_MS] ?: 0L
            if (current <= 0L) {
                prefs[Keys.SETTINGS_UPDATED_AT_MS] = now
            }
        }
        return now
    }

    suspend fun getLastCloudSyncedUid(): String? {
        return context.dataStore.data.first()[Keys.LAST_CLOUD_SYNCED_UID]
    }

    suspend fun setLastCloudSyncedUid(uid: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_CLOUD_SYNCED_UID] = uid
        }
    }

    /**
     * Applies a full settings JSON snapshot pulled from Cloud Firestore if it is newer than
     * the local settings timestamp (or if [forceApply] is true for an initial account restore).
     */
    suspend fun applyCloudSettingsJson(
        settingsJson: String,
        cloudUpdatedAtMs: Long,
        forceApply: Boolean = false
    ): Boolean {
        val currentLocal = settingsFlow.first()
        if (!forceApply) {
            if (cloudUpdatedAtMs <= 0L) return false
            if (currentLocal.settingsUpdatedAtMs >= cloudUpdatedAtMs && currentLocal.settingsUpdatedAtMs > 0L) {
                return false
            }
        }
        val parsed = SettingsCloudSerializer.deserialize(settingsJson, currentLocal) ?: return false
        val effectiveTimestampMs = if (cloudUpdatedAtMs > 0L) cloudUpdatedAtMs else System.currentTimeMillis()

        context.dataStore.edit { prefs ->
            prefs[Keys.APP_LANGUAGE] = parsed.appLanguage.code
            prefs[Keys.USE_BANGLA_DIGITS] = parsed.useBanglaDigits

            prefs[Keys.CITY_NAME] = parsed.location.cityName
            prefs[Keys.COUNTRY_NAME] = parsed.location.countryName
            prefs[Keys.CITY_NAME_BN] = parsed.location.cityNameBn
            prefs[Keys.COUNTRY_NAME_BN] = parsed.location.countryNameBn
            prefs[Keys.SUB_AREA_NAME] = parsed.location.subAreaName
            prefs[Keys.SUB_AREA_NAME_BN] = parsed.location.subAreaNameBn
            prefs[Keys.LATITUDE] = parsed.location.latitude
            prefs[Keys.LONGITUDE] = parsed.location.longitude
            prefs[Keys.ALTITUDE_METERS] = parsed.location.altitudeMeters
            prefs[Keys.ACCURACY_METERS] = parsed.location.accuracyMeters
            prefs[Keys.IS_GPS] = parsed.location.isGpsDetected
            prefs[Keys.TIMEZONE_ID] = parsed.location.timeZoneId

            prefs[Keys.CALC_METHOD_ID] = parsed.calculationMethod.aladhanId
            prefs[Keys.ASR_SCHOOL] = parsed.asrMadhab.aladhanSchool
            prefs[Keys.HIGH_LAT_RULE] = parsed.highLatitudeRule.code
            prefs[Keys.CUSTOM_FAJR_ANGLE] = parsed.customFajrAngle
            prefs[Keys.CUSTOM_ISHA_ANGLE] = parsed.customIshaAngle
            prefs[Keys.HIJRI_OFFSET] = parsed.hijriDayOffset
            prefs[Keys.SAHRI_WARNING_MINS] = parsed.sahriWarningMinutes
            prefs[Keys.FORBIDDEN_BUFFER_MINS] = parsed.forbiddenBufferMinutes

            prefs[Keys.OFFSET_FAJR] = parsed.waqtOffsets.fajr
            prefs[Keys.OFFSET_SUNRISE] = parsed.waqtOffsets.sunrise
            prefs[Keys.OFFSET_DHUHR] = parsed.waqtOffsets.dhuhr
            prefs[Keys.OFFSET_ASR] = parsed.waqtOffsets.asr
            prefs[Keys.OFFSET_MAGHRIB] = parsed.waqtOffsets.maghrib
            prefs[Keys.OFFSET_ISHA] = parsed.waqtOffsets.isha

            prefs[Keys.USE_24H] = parsed.use24HourFormat
            prefs[Keys.THEME_PREF] = parsed.themePreference.code
            prefs[Keys.DESIGN_STYLE] = parsed.designStyle.code
            prefs[Keys.WIDGET_BG_STYLE] = parsed.widgetBackgroundStyle.code
            prefs[Keys.COLOR_PALETTE_CODE] = parsed.colorPalette.code
            prefs[Keys.LIQUID_GLASS_FROST] = parsed.liquidGlassConfig.frost
            prefs[Keys.LIQUID_GLASS_OPTICS] = parsed.liquidGlassConfig.optics
            prefs[Keys.LIQUID_GLASS_SPECULAR] = parsed.liquidGlassConfig.specularEnabled
            prefs[Keys.ONLY_PROPER_SALAH_TIMES] = parsed.onlyProperSalahTimes
            prefs[Keys.SHOW_FORBIDDEN_HOME] = parsed.showForbiddenOnHome
            prefs[Keys.SHOW_NAFL_HOME] = parsed.showNaflOnHome
            prefs[Keys.SHOW_TRACKER_HOME] = parsed.showTrackerOnHome

            prefs[Keys.LAST_SURAH_NUM] = parsed.lastRead.surahNumber
            prefs[Keys.LAST_SURAH_EN] = parsed.lastRead.surahEnglishName
            prefs[Keys.LAST_SURAH_AR] = parsed.lastRead.surahArabicName
            prefs[Keys.LAST_AYAH_NUM] = parsed.lastRead.ayahNumber
            prefs[Keys.ARABIC_FONT_SIZE] = parsed.arabicFontSizeSp
            prefs[Keys.QURAN_CROSSFADE_MS] = parsed.quranCrossfadeMs

            prefs[Keys.TASBIH_PRESET_ID] = parsed.tasbihPresetId
            prefs[Keys.TASBIH_TARGET] = parsed.tasbihTarget
            prefs[Keys.TASBIH_CURRENT] = parsed.tasbihCurrent
            prefs[Keys.TASBIH_SESSION] = parsed.tasbihSessionTotal
            prefs[Keys.TASBIH_LIFETIME] = maxOf(prefs[Keys.TASBIH_LIFETIME] ?: 0, parsed.tasbihLifetimeTotal)
            prefs[Keys.TASBIH_HAPTIC_STYLE] = parsed.tasbihHapticStyle.code
            prefs[Keys.TASBIH_TAP_SOUND] = parsed.tasbihTapSound.code
            prefs[Keys.FAVORITE_DUA_IDS] = parsed.favoriteDuaIds

            val a = parsed.prayerAlerts
            prefs[Keys.ALERT_NOTIFICATIONS_SUSPENDED] = a.notificationsSuspended
            prefs[Keys.ALERT_SUSPENDED_UNTIL_MS] = a.suspendedUntilEpochMs
            prefs[Keys.ALERT_SOUND_OPTION] = a.soundOption.code
            prefs[Keys.ALERT_CUSTOM_NAME] = a.customAudioName
            prefs[Keys.ALERT_WAKE_SCREEN] = a.wakeScreenWhenOff
            prefs[Keys.ALERT_VIBRATE] = a.vibrateOnAlert
            prefs[Keys.ALERT_RESPECT_SILENT] = a.respectSilentMode
            prefs[Keys.ALERT_USE_ALARM_STREAM] = a.useAlarmAudioStream
            prefs[Keys.ALERT_FAJR_ENABLED] = a.fajrEnabled
            prefs[Keys.ALERT_FAJR_END_ENABLED] = a.fajrEndEnabled
            prefs[Keys.ALERT_SUNRISE_MAKRUH_ENABLED] = a.sunriseMakruhEnabled
            prefs[Keys.ALERT_ZAWAL_MAKRUH_ENABLED] = a.zawalMakruhEnabled
            prefs[Keys.ALERT_DHUHR_ENABLED] = a.dhuhrEnabled
            prefs[Keys.ALERT_ASR_ENABLED] = a.asrEnabled
            prefs[Keys.ALERT_ASR_MAKRUH_ENABLED] = a.asrMakruhEnabled
            prefs[Keys.ALERT_MAGHRIB_ENABLED] = a.maghribEnabled
            prefs[Keys.ALERT_ISHA_ENABLED] = a.ishaEnabled
            prefs[Keys.ALERT_ISHA_MAKRUH_ENABLED] = a.ishaMakruhEnabled
            prefs[Keys.ALERT_SAHRI_ENABLED] = a.sahriEnabled
            prefs[Keys.ALERT_AUTO_SAHRI_RAMADAN] = a.autoEnableSahriInRamadan
            prefs[Keys.ALERT_SUNRISE_ENABLED] = a.sunriseEnabled
            prefs[Keys.ALERT_FAJR_OFFSET] = a.fajrOffsetMins
            prefs[Keys.ALERT_FAJR_END_OFFSET] = a.fajrEndOffsetMins
            prefs[Keys.ALERT_SUNRISE_MAKRUH_OFFSET] = a.sunriseMakruhOffsetMins
            prefs[Keys.ALERT_ZAWAL_MAKRUH_OFFSET] = a.zawalMakruhOffsetMins
            prefs[Keys.ALERT_DHUHR_OFFSET] = a.dhuhrOffsetMins
            prefs[Keys.ALERT_ASR_OFFSET] = a.asrOffsetMins
            prefs[Keys.ALERT_ASR_MAKRUH_OFFSET] = a.asrMakruhOffsetMins
            prefs[Keys.ALERT_MAGHRIB_OFFSET] = a.maghribOffsetMins
            prefs[Keys.ALERT_ISHA_OFFSET] = a.ishaOffsetMins
            prefs[Keys.ALERT_ISHA_MAKRUH_OFFSET] = a.ishaMakruhOffsetMins
            prefs[Keys.ALERT_SAHRI_OFFSET] = a.sahriOffsetMins
            prefs[Keys.ALERT_SUNRISE_OFFSET] = a.sunriseOffsetMins

            prefs[Keys.AMAL_PERIOD_MODE_ACTIVE] = parsed.isPeriodModeActive
            prefs[Keys.ENABLE_TAB_SLIDE_TRANSITION] = parsed.enableTabSlideTransition
            prefs[Keys.AMAL_MIN_FARD_FOR_STREAK] = parsed.minFardForStreak
            prefs[Keys.AMAL_MIN_AMALS_FOR_STREAK] = parsed.minAmalsForStreak
            prefs[Keys.AMAL_CUSTOM_LIST_JSON] = AmalDefinition.serializeList(parsed.amalsCatalog)

            writeHomeUiToPrefs(prefs, parsed.homeUi)
            prefs[Keys.SETTINGS_UPDATED_AT_MS] = effectiveTimestampMs
        }
        return true
    }

    private fun readHomeUiFromPrefs(
        prefs: androidx.datastore.preferences.core.Preferences
    ): HomeUiCustomization = HomeUiCustomization(
        showDateChip = prefs[Keys.HOME_SHOW_DATE_CHIP] ?: true,
        showLocationChip = prefs[Keys.HOME_SHOW_LOCATION_CHIP] ?: true,
        showLanguageButton = prefs[Keys.HOME_SHOW_LANG_BTN] ?: true,
        showThemeButton = prefs[Keys.HOME_SHOW_THEME_BTN] ?: true,
        showAlertsButton = prefs[Keys.HOME_SHOW_ALERTS_BTN] ?: true,
        showHeroCard = prefs[Keys.HOME_SHOW_HERO_CARD] ?: true,
        showHeroBackgroundArt = prefs[Keys.HOME_SHOW_HERO_BG_ART] ?: true,
        showHeroMethodBadge = prefs[Keys.HOME_SHOW_HERO_METHOD] ?: true,
        showHeroCountdown = prefs[Keys.HOME_SHOW_HERO_COUNTDOWN] ?: true,
        showHeroProgressBar = prefs[Keys.HOME_SHOW_HERO_PROGRESS] ?: true,
        showHeroMakruhStrip = prefs[Keys.HOME_SHOW_HERO_MAKRUH] ?: true,
        showHeroQuickTimesRow = prefs[Keys.HOME_SHOW_HERO_QUICK_ROW] ?: true,
        showPillSahri = prefs[Keys.HOME_SHOW_PILL_SAHRI] ?: true,
        showPillIftar = prefs[Keys.HOME_SHOW_PILL_IFTAR] ?: true,
        showPillSunrise = prefs[Keys.HOME_SHOW_PILL_SUNRISE] ?: true,
        showPillSunset = prefs[Keys.HOME_SHOW_PILL_SUNSET] ?: true,
        heroDensity = HeroCardDensity.fromCode(prefs[Keys.HOME_HERO_DENSITY] ?: HeroCardDensity.STANDARD.code),
        heroFontScale = (prefs[Keys.HOME_HERO_FONT_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
        showPrayerTimesHeading = prefs[Keys.HOME_SHOW_PRAYER_HEADING] ?: true,
        showActiveWaqtDot = prefs[Keys.HOME_SHOW_ACTIVE_DOT] ?: true,
        showPrayerArabicTitle = prefs[Keys.HOME_SHOW_PRAYER_ARABIC] ?: false,
        showNextWaqtHighlight = prefs[Keys.HOME_SHOW_NEXT_HIGHLIGHT] ?: true,
        showCardMakruhLine = prefs[Keys.HOME_SHOW_CARD_MAKRUH] ?: true,
        cardCornerRadiusDp = (prefs[Keys.HOME_CARD_CORNER_RADIUS] ?: 18).coerceIn(8, 28),
        prayerCardSpacingDp = (prefs[Keys.HOME_PRAYER_CARD_SPACING] ?: 7).coerceIn(4, 14),
        sectionSpacingDp = (prefs[Keys.HOME_SECTION_SPACING] ?: 10).coerceIn(4, 18),
        showRamadanCard = prefs[Keys.HOME_SHOW_RAMADAN_CARD] ?: true,
        showPrayerTimesSection = prefs[Keys.HOME_SHOW_PRAYER_SECTION] ?: true,
        showQiblaCard = prefs[Keys.HOME_SHOW_QIBLA_CARD] ?: true,
        showAmalTrackerCard = prefs[Keys.HOME_SHOW_AMAL_TRACKER] ?: false,
        showContinueQuranCard = prefs[Keys.HOME_SHOW_CONTINUE_QURAN] ?: true,
        showDailyReflectionCard = prefs[Keys.HOME_SHOW_DAILY_REFLECTION] ?: true,
        sectionOrder = HomeFeedSection.parseOrder(prefs[Keys.HOME_SECTION_ORDER]),
        useFloatingNavBar = prefs[Keys.HOME_USE_FLOATING_NAV] ?: true,
        navBarHideMode = NavBarHideMode.fromCode(
            prefs[Keys.HOME_NAV_BAR_HIDE_MODE] ?: NavBarHideMode.AUTO_COLLAPSE.code
        )
    )

    private fun writeHomeUiToPrefs(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        c: HomeUiCustomization
    ) {
        prefs[Keys.HOME_SHOW_DATE_CHIP] = c.showDateChip
        prefs[Keys.HOME_SHOW_LOCATION_CHIP] = c.showLocationChip
        prefs[Keys.HOME_SHOW_LANG_BTN] = c.showLanguageButton
        prefs[Keys.HOME_SHOW_THEME_BTN] = c.showThemeButton
        prefs[Keys.HOME_SHOW_ALERTS_BTN] = c.showAlertsButton
        prefs[Keys.HOME_SHOW_HERO_CARD] = c.showHeroCard
        prefs[Keys.HOME_SHOW_HERO_BG_ART] = c.showHeroBackgroundArt
        prefs[Keys.HOME_SHOW_HERO_METHOD] = c.showHeroMethodBadge
        prefs[Keys.HOME_SHOW_HERO_COUNTDOWN] = c.showHeroCountdown
        prefs[Keys.HOME_SHOW_HERO_PROGRESS] = c.showHeroProgressBar
        prefs[Keys.HOME_SHOW_HERO_MAKRUH] = c.showHeroMakruhStrip
        prefs[Keys.HOME_SHOW_HERO_QUICK_ROW] = c.showHeroQuickTimesRow
        prefs[Keys.HOME_SHOW_PILL_SAHRI] = c.showPillSahri
        prefs[Keys.HOME_SHOW_PILL_IFTAR] = c.showPillIftar
        prefs[Keys.HOME_SHOW_PILL_SUNRISE] = c.showPillSunrise
        prefs[Keys.HOME_SHOW_PILL_SUNSET] = c.showPillSunset
        prefs[Keys.HOME_HERO_DENSITY] = c.heroDensity.code
        prefs[Keys.HOME_HERO_FONT_SCALE] = c.heroFontScale.coerceIn(0.85f, 1.25f)
        prefs[Keys.HOME_SHOW_PRAYER_HEADING] = c.showPrayerTimesHeading
        prefs[Keys.HOME_SHOW_ACTIVE_DOT] = c.showActiveWaqtDot
        prefs[Keys.HOME_SHOW_PRAYER_ARABIC] = c.showPrayerArabicTitle
        prefs[Keys.HOME_SHOW_NEXT_HIGHLIGHT] = c.showNextWaqtHighlight
        prefs[Keys.HOME_SHOW_CARD_MAKRUH] = c.showCardMakruhLine
        prefs[Keys.HOME_CARD_CORNER_RADIUS] = c.cardCornerRadiusDp.coerceIn(8, 28)
        prefs[Keys.HOME_PRAYER_CARD_SPACING] = c.prayerCardSpacingDp.coerceIn(4, 14)
        prefs[Keys.HOME_SECTION_SPACING] = c.sectionSpacingDp.coerceIn(4, 18)
        prefs[Keys.HOME_SHOW_RAMADAN_CARD] = c.showRamadanCard
        prefs[Keys.HOME_SHOW_PRAYER_SECTION] = c.showPrayerTimesSection
        prefs[Keys.HOME_SHOW_QIBLA_CARD] = c.showQiblaCard
        prefs[Keys.HOME_SHOW_AMAL_TRACKER] = c.showAmalTrackerCard
        prefs[Keys.HOME_SHOW_CONTINUE_QURAN] = c.showContinueQuranCard
        prefs[Keys.HOME_SHOW_DAILY_REFLECTION] = c.showDailyReflectionCard
        prefs[Keys.HOME_SECTION_ORDER] = HomeFeedSection.serializeOrder(c.sectionOrder)
        prefs[Keys.HOME_USE_FLOATING_NAV] = c.useFloatingNavBar
        prefs[Keys.HOME_NAV_BAR_HIDE_MODE] = c.navBarHideMode.code
    }
}
