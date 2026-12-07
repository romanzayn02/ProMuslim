package com.example.domain.model

import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.roundToInt

enum class AppLanguage(val code: String, val nativeLabel: String) {
    BANGLA("bn", "বাংলা"),
    ENGLISH("en", "English");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BANGLA
    }
}

enum class ThemePreference(val code: Int, val labelBn: String, val labelEn: String) {
    SYSTEM(0, "সিস্টেম ডিফল্ট", "System Default"),
    LIGHT(1, "লাইট", "Light"),
    DARK(2, "ডার্ক", "Dark");

    companion object {
        fun fromCode(code: Int): ThemePreference =
            entries.firstOrNull { it.code == code } ?: SYSTEM
    }
}

enum class DesignStyle(
    val code: Int,
    val labelBn: String,
    val labelEn: String,
    val shortLabelBn: String,
    val shortLabelEn: String
) {
    M3_EXPRESSIVE(
        code = 0,
        labelBn = "Material 3 Expressive",
        labelEn = "Material 3 Expressive",
        shortLabelBn = "M3E",
        shortLabelEn = "M3E"
    ),
    LIQUID_GLASS(
        code = 1,
        labelBn = "Apple Liquid Glass",
        labelEn = "Apple Liquid Glass",
        shortLabelBn = "Glass",
        shortLabelEn = "Glass"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn
    fun shortLabel(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) shortLabelBn else shortLabelEn

    companion object {
        fun fromCode(code: Int): DesignStyle =
            entries.firstOrNull { it.code == code } ?: M3_EXPRESSIVE
    }
}

enum class AppColorPalette(
    val code: Int,
    val labelBn: String,
    val labelEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    DYNAMIC_MATERIAL_YOU(
        code = 0,
        labelBn = "ওয়ালপেপার (Material You)",
        labelEn = "Wallpaper (Material You)",
        subtitleBn = "অ্যান্ড্রয়েড ওয়ালপেপার থেকে অটোমেটিক কালার টোন",
        subtitleEn = "Adaptive color toning from your device wallpaper"
    ),
    SANCTUARY_EMERALD(
        code = 1,
        labelBn = "স্যাংচুয়ারি এমারেল্ড",
        labelEn = "Sanctuary Emerald",
        subtitleBn = "আলাবাস্টার ও গভীর পান্না সবুজ",
        subtitleEn = "Warm alabaster & sculpted jade emerald"
    ),
    MEDINA_SAPPHIRE(
        code = 2,
        labelBn = "মদিনা স্যাফায়ার",
        labelEn = "Medina Sapphire",
        subtitleBn = "নীলাভ কোয়ার্টজ ও স্যাফায়ার টিল",
        subtitleEn = "Cool sky quartz & deep indigo sapphire"
    ),
    AMBER_PARCHMENT(
        code = 3,
        labelBn = "অ্যাম্বার পার্সমেন্ট",
        labelEn = "Amber Parchment",
        subtitleBn = "সোনালি বালি ও উষ্ণ এসপ্রেসো",
        subtitleEn = "Golden sandstone & warm espresso bronze"
    ),
    MIDNIGHT_PLUM(
        code = 4,
        labelBn = "মিডনাইট প্লাম",
        labelEn = "Midnight Plum",
        subtitleBn = "ল্যাভেন্ডার মিস্ট ও অ্যামেথিস্ট",
        subtitleEn = "Airy lavender mist & smoked amethyst"
    );

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) subtitleBn else subtitleEn

    companion object {
        fun fromCode(code: Int): AppColorPalette =
            entries.firstOrNull { it.code == code } ?: DYNAMIC_MATERIAL_YOU
    }
}

data class LiquidGlassConfig(
    val frost: Float = 0.80f,
    val optics: Float = 0.65f,
    val specularEnabled: Boolean = true
) {
    val safeFrost: Float get() = frost.coerceIn(0f, 1f)
    val safeOptics: Float get() = optics.coerceIn(0f, 1f)
}

enum class AsrMadhab(
    val aladhanSchool: Int,
    val shadowFactor: Double,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    HANAFI(
        aladhanSchool = 1,
        shadowFactor = 2.0,
        titleBn = "হানাফি মাজহাব",
        titleEn = "Hanafi",
        subtitleBn = "বস্তুর ছায়া দ্বিগুণ হলে আসরের ওয়াক্ত শুরু হয়",
        subtitleEn = "Asr begins when shadow equals twice object length + noon shadow"
    ),
    STANDARD(
        aladhanSchool = 0,
        shadowFactor = 1.0,
        titleBn = "শাফেঈ / মালেকী / হাম্বলী",
        titleEn = "Standard (Shafi'i, Maliki, Hanbali)",
        subtitleBn = "বস্তুর ছায়া সমপরিমাণ হলে আসরের ওয়াক্ত শুরু হয়",
        subtitleEn = "Asr begins when shadow equals object length + noon shadow"
    );

    companion object {
        fun fromSchool(school: Int): AsrMadhab =
            if (school == 0) STANDARD else HANAFI
    }
}

enum class HighLatitudeRule(val code: Int, val titleBn: String, val titleEn: String) {
    ANGLE_BASED(0, "কোণ ভিত্তিক (Angle-Based)", "Angle-Based (Recommended)"),
    MIDDLE_OF_NIGHT(1, "রাতের অর্ধেক (Middle of Night)", "Middle of the Night"),
    ONE_SEVENTH(2, "রাতের এক-সপ্তমাংশ (1/7th Night)", "One-Seventh of the Night");

    companion object {
        fun fromCode(code: Int): HighLatitudeRule =
            entries.firstOrNull { it.code == code } ?: ANGLE_BASED
    }
}

enum class PrayerName(
    val id: String,
    val displayTitleEn: String,
    val displayTitleBn: String,
    val arabicTitle: String,
    val isObligatory: Boolean
) {
    FAJR("FAJR", "Fajr", "ফজর", "الفجر", true),
    SUNRISE("SUNRISE", "Sunrise", "সূর্যোদয়", "الشروق", false),
    DHUHR("DHUHR", "Dhuhr", "যোহর", "الظهر", true),
    ASR("ASR", "Asr", "আসর", "العصر", true),
    MAGHRIB("MAGHRIB", "Maghrib", "মাগরিব", "المغرب", true),
    ISHA("ISHA", "Isha", "ইশা", "العشاء", true);

    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) displayTitleBn else displayTitleEn

    companion object {
        val obligatoryList: List<PrayerName> = entries.filter { it.isObligatory }
    }
}

enum class CalculationMethod(
    val aladhanId: Int,
    val titleEn: String,
    val titleBn: String,
    val regionSubtitleEn: String,
    val regionSubtitleBn: String,
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaFixedMinutes: Int? = null,
    val zawalPreTransitMinutes: Double = 3.0,
    val dhuhrPostTransitMinutes: Double = 2.0,
    val maghribPostSunsetMinutes: Double = 0.0,
    val useFiqhPrecautionaryRounding: Boolean = false
) {
    KARACHI(
        aladhanId = 1,
        titleEn = "Bangladesh / Karachi Standard (Exact Fiqh)",
        titleBn = "বাংলাদেশ / করাচি স্ট্যান্ডার্ড (নির্ভুল ফিকহী সময়)",
        regionSubtitleEn = "Fajr 18° • Isha 18° • Precautionary Zawal & Solar Rounding (Bangladesh)",
        regionSubtitleBn = "ফজর ১৮° • ইশা ১৮° • সতর্কতামূলক যাওয়াল ও সূক্ষ্ম অক্ষাংশ-দ্রাঘিমাংশ ভিত্তিক সময়",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        zawalPreTransitMinutes = 3.0,
        dhuhrPostTransitMinutes = 4.0,
        maghribPostSunsetMinutes = 0.0,
        useFiqhPrecautionaryRounding = true
    ),
    ISLAMIC_FOUNDATION_BD(
        aladhanId = 101,
        titleEn = "Islamic Foundation Bangladesh (With +3m Iftar Margin)",
        titleBn = "ইসলামিক ফাউন্ডেশন বাংলাদেশ (+৩ মি. ইফতার মার্জিন)",
        regionSubtitleEn = "Fajr 18° • Isha 18° • +3 min Sunset/Iftar precautionary margin",
        regionSubtitleBn = "ফজর ১৮° • ইশা ১৮° • সূর্যাস্ত ও ইফতারে +৩ মিনিট অতিরিক্ত সতর্কতামূলক মার্জিন",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        zawalPreTransitMinutes = 3.0,
        dhuhrPostTransitMinutes = 4.0,
        maghribPostSunsetMinutes = 3.0,
        useFiqhPrecautionaryRounding = true
    ),
    MWL(
        aladhanId = 3,
        titleEn = "Muslim World League (MWL)",
        titleBn = "মুসলিম ওয়ার্ল্ড লীগ (MWL)",
        regionSubtitleEn = "Fajr 18° • Isha 17° (Europe, Far East)",
        regionSubtitleBn = "ফজর ১৮° • ইশা ১৭° (ইউরোপ, দূরপ্রাচ্য)",
        fajrAngle = 18.0,
        ishaAngle = 17.0
    ),
    UMM_AL_QURA(
        aladhanId = 4,
        titleEn = "Umm Al-Qura University, Makkah",
        titleBn = "উম্মুল কুরা বিশ্ববিদ্যালয়, মক্কা",
        regionSubtitleEn = "Fajr 18.5° • Isha 90 min (Saudi Arabia & Gulf)",
        regionSubtitleBn = "ফজর ১৮.৫° • ইশা ৯০ মিনিট (সৌদি আরব ও উপসাগরীয় অঞ্চল)",
        fajrAngle = 18.5,
        ishaAngle = 0.0,
        ishaFixedMinutes = 90
    ),
    EGYPTIAN(
        aladhanId = 5,
        titleEn = "Egyptian General Authority of Survey",
        titleBn = "মিশরীয় জেনারেল অথরিটি অব সার্ভে",
        regionSubtitleEn = "Fajr 19.5° • Isha 17.5° (Africa, Levant)",
        regionSubtitleBn = "ফজর ১৯.৫° • ইশা ১৭.৫° (মিশর, সিরিয়া, আফ্রিকা)",
        fajrAngle = 19.5,
        ishaAngle = 17.5
    ),
    ISNA(
        aladhanId = 2,
        titleEn = "Islamic Society of North America (ISNA)",
        titleBn = "ইসলামিক সোসাইটি অব নর্থ আমেরিকা (ISNA)",
        regionSubtitleEn = "Fajr 15° • Isha 15° (USA & Canada)",
        regionSubtitleBn = "ফজর ১৫° • ইশা ১৫° (যুক্তরাষ্ট্র ও কানাডা)",
        fajrAngle = 15.0,
        ishaAngle = 15.0
    ),
    KEMENAG(
        aladhanId = 20,
        titleEn = "Kemenag / MABIMS (Southeast Asia)",
        titleBn = "কেমেনাগ / মাবিমস (দক্ষিণ-পূর্ব এশিয়া)",
        regionSubtitleEn = "Fajr 20° • Isha 18° (Indonesia, Malaysia, Singapore)",
        regionSubtitleBn = "ফজর ২০° • ইশা ১৮° (ইন্দোনেশিয়া, মালয়েশিয়া, সিঙ্গাপুর)",
        fajrAngle = 20.0,
        ishaAngle = 18.0
    ),
    CUSTOM(
        aladhanId = 99,
        titleEn = "Custom Fajr & Isha Angles",
        titleBn = "কাস্টম ফজর ও ইশা কোণ",
        regionSubtitleEn = "Configure custom twilight angles in Settings",
        regionSubtitleBn = "সেটিংস থেকে নিজের পছন্দমতো কোণ নির্ধারণ করুন",
        fajrAngle = 18.0,
        ishaAngle = 18.0,
        zawalPreTransitMinutes = 3.0,
        dhuhrPostTransitMinutes = 4.0,
        useFiqhPrecautionaryRounding = true
    );

    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) titleBn else titleEn

    fun subtitle(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) regionSubtitleBn else regionSubtitleEn

    companion object {
        fun fromAladhanId(id: Int): CalculationMethod =
            entries.firstOrNull { it.aladhanId == id } ?: KARACHI
    }
}

data class WaqtMinuteOffsets(
    val fajr: Int = 0,
    val sunrise: Int = 0,
    val dhuhr: Int = 0,
    val asr: Int = 0,
    val maghrib: Int = 0,
    val isha: Int = 0
) {
    fun forPrayer(prayer: PrayerName): Int = when (prayer) {
        PrayerName.FAJR -> fajr
        PrayerName.SUNRISE -> sunrise
        PrayerName.DHUHR -> dhuhr
        PrayerName.ASR -> asr
        PrayerName.MAGHRIB -> maghrib
        PrayerName.ISHA -> isha
    }
}

data class CityLocation(
    val cityName: String,
    val countryName: String,
    val latitude: Double,
    val longitude: Double,
    val isGpsDetected: Boolean = false,
    val cityNameBn: String = "",
    val countryNameBn: String = "",
    val timeZoneId: String = "",
    val subAreaName: String = "",
    val subAreaNameBn: String = "",
    val altitudeMeters: Double = 0.0,
    val accuracyMeters: Float = 0f
) {
    fun displayCity(lang: AppLanguage): String {
        val bnClean = sanitizePlacePart(cityNameBn)
        val enClean = sanitizePlacePart(cityName)
        return if (lang == AppLanguage.BANGLA && bnClean.isNotBlank()) bnClean else enClean.ifBlank { cityName }
    }

    fun displaySubArea(lang: AppLanguage): String {
        val bnClean = sanitizePlacePart(subAreaNameBn)
        val enClean = sanitizePlacePart(subAreaName)
        return if (lang == AppLanguage.BANGLA && bnClean.isNotBlank()) bnClean else enClean
    }

    /**
     * Compact label ideal for the single-line top bar: shows "Area, City" if sub-area exists,
     * otherwise "City" (in Bangladesh) or "City, Country".
     */
    fun compactHeaderLabel(lang: AppLanguage): String {
        val sub = displaySubArea(lang).trim()
        val city = displayCity(lang).trim()
        if (sub.isNotBlank() && !sub.equals(city, ignoreCase = true)) {
            return "$sub, $city"
        }
        return city
    }

    fun displayLabel(lang: AppLanguage): String {
        val sub = displaySubArea(lang).trim()
        val c = displayCity(lang).trim()
        val country = if (lang == AppLanguage.BANGLA && countryNameBn.isNotBlank()) {
            countryNameBn
        } else {
            countryName
        }
        val mainPlace = if (sub.isNotBlank() && !sub.equals(c, ignoreCase = true)) "$sub, $c" else c
        return if (country.isNotBlank()) "$mainPlace, $country" else mainPlace
    }

    val displayLabel: String
        get() = displayLabel(AppLanguage.ENGLISH)

    fun formattedPreciseCoords(): String {
        val latDir = if (latitude >= 0) "N" else "S"
        val lonDir = if (longitude >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f° %s, %.5f° %s",
            abs(latitude),
            latDir,
            abs(longitude),
            lonDir
        )
    }

    /**
     * Local solar meridian difference in minutes compared to central Dhaka (90.4125°E).
     * Positive means sun rises/sets earlier (east of Dhaka, e.g. Sylhet/Chattogram);
     * Negative means sun rises/sets later (west of Dhaka, e.g. Rajshahi/Khulna).
     */
    fun solarMinutesRelativeToDhaka(): Double = (longitude - 90.4125) * 4.0

    fun resolveTimeZone(): TimeZone {
        if (timeZoneId.isNotBlank()) {
            val tz = TimeZone.getTimeZone(timeZoneId)
            if (tz.id != "GMT" || timeZoneId.startsWith("GMT") || timeZoneId.equals("UTC", ignoreCase = true)) {
                return tz
            }
        }
        if (countryName.contains("Bangladesh", ignoreCase = true) || countryNameBn == "বাংলাদেশ") {
            return TimeZone.getTimeZone("Asia/Dhaka")
        }
        if (isGpsDetected && latitude in 20.5..26.7 && longitude in 88.0..92.7) {
            return TimeZone.getTimeZone("Asia/Dhaka")
        }
        val approxOffsetHours = (longitude / 15.0).roundToInt().coerceIn(-12, 14)
        val sign = if (approxOffsetHours >= 0) "+" else ""
        return TimeZone.getTimeZone("GMT$sign$approxOffsetHours")
    }

    companion object {
        private val PLUS_CODE_PREFIX_REGEX =
            Regex("^[0-9A-Za-z]{2,8}\\+[0-9A-Za-z]{2,5}(?:\\s*,\\s*|\\s+|$)")
        private val RAW_COORDS_REGEX =
            Regex("^-?\\d+(?:\\.\\d+)?\\s*,\\s*-?\\d+(?:\\.\\d+)?$")

        /**
         * Removes Google Plus Codes / Open Location Codes (e.g., "4M68+3F9") and raw numeric
         * coordinate strings that Android Geocoder may return in `featureName` for rural areas.
         */
        fun sanitizePlacePart(raw: String): String {
            val trimmed = raw.trim()
            if (trimmed.isBlank()) return ""
            val cleaned = PLUS_CODE_PREFIX_REGEX.replaceFirst(trimmed, "").trim()
            if (cleaned.isBlank()) return ""
            if (RAW_COORDS_REGEX.matches(cleaned)) return ""
            if (!cleaned.any { it.isLetter() }) return ""
            return cleaned
        }
    }
}

data class HijriDateComponents(
    val day: Int,
    val monthNumber: Int, // 1..12 (9 = Ramadan)
    val year: Int,
    val monthNameEn: String,
    val monthNameBn: String
) {
    val isRamadan: Boolean get() = monthNumber == 9
    fun formattedEn(): String = "$day $monthNameEn $year AH"
    fun formattedBn(): String = "$day $monthNameBn $year হিজরি"
}

data class BanglaCalendarDate(
    val day: Int,
    val monthIndex: Int, // 0..11
    val year: Int,
    val monthNameBn: String,
    val monthNameEn: String,
    val seasonBn: String,
    val seasonEn: String
) {
    fun formattedBn(): String = "$day $monthNameBn $year বঙ্গাব্দ ($seasonBn)"
    fun formattedEn(): String = "$day $monthNameEn $year BS ($seasonEn)"
}

data class RamadanDayScheduleItem(
    val rozaNumber: Int,
    val dateIso: String,
    val gregorianShortEn: String,
    val gregorianShortBn: String,
    val weekdayShortEn: String,
    val weekdayShortBn: String,
    val sahriEndFormatted: String,
    val fajrStartFormatted: String,
    val iftarFormatted: String,
    val isToday: Boolean = false
)

data class ObligatoryWaqtCardModel(
    val prayer: PrayerName,
    val startFormatted: String,
    val endFormatted: String,
    val fullEndFormatted: String = endFormatted,
    val preferredEndFormatted: String? = null,
    val makruhWindowFormatted: String? = null,
    val waqtSummaryBn: String,
    val waqtSummaryEn: String,
    val makruhNoteBn: String,
    val makruhNoteEn: String,
    val startMillis: Long,
    val endMillis: Long,
    val makruhStartMillis: Long? = null,
    val isRunningNow: Boolean = false,
    val isInMakruhNow: Boolean = false,
    val onlyProperModeActive: Boolean = false,
    val isNextUpcoming: Boolean = false,
    val isCompleted: Boolean = false,
    val progressFraction: Float = 0f
)

data class ForbiddenTimeSlot(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val startFormatted: String,
    val endFormatted: String,
    val reasonBn: String,
    val reasonEn: String,
    val startMillis: Long,
    val endMillis: Long,
    val isActiveNow: Boolean = false
)

data class NaflWaqtSlot(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val arabicTitle: String,
    val startFormatted: String,
    val endFormatted: String,
    val noteBn: String,
    val noteEn: String,
    val startMillis: Long,
    val endMillis: Long,
    val isActiveNow: Boolean = false
)

data class DailyPrayerSchedule(
    val gregorianDateLabel: String,
    val hijriDateLabel: String,
    val banglaDateLabelBn: String,
    val banglaDateLabelEn: String,
    val compactDatePillBn: String,
    val compactDatePillEn: String,
    val dateIso: String,
    val isViewingToday: Boolean,
    val hijriComponents: HijriDateComponents,
    val daysUntilRamadan: Int,
    val ramadanCountdownLabelBn: String?,
    val ramadanCountdownLabelEn: String?,
    val ramadanTargetEpochMillis: Long?,
    val location: CityLocation,
    val method: CalculationMethod,
    val madhab: AsrMadhab,
    val onlyProperSalahTimes: Boolean = false,
    val obligatoryWaqts: List<ObligatoryWaqtCardModel>,
    val forbiddenSlots: List<ForbiddenTimeSlot>,
    val naflSlots: List<NaflWaqtSlot>,
    val sahriEndFormatted: String,
    val iftarStartFormatted: String,
    val sunriseFormatted: String,
    val sunsetFormatted: String,
    val islamicMidnightFormatted: String,
    val asrMakruhWindowFormatted: String = "",
    val ishaMakruhWindowFormatted: String = "",
    val activeRunningWaqt: ObligatoryWaqtCardModel?,
    val activeForbiddenSlot: ForbiddenTimeSlot?,
    val activeWaqtMakruhLabelBn: String? = null,
    val activeWaqtMakruhLabelEn: String? = null,
    val heroStatusTitleBn: String,
    val heroStatusTitleEn: String,
    val heroSubtitleBn: String,
    val heroSubtitleEn: String,
    val countdownTargetMillis: Long,
    val currentWindowProgress: Float,
    val isFromLiveApi: Boolean
)

enum class WidgetBackgroundStyle(val code: Int) {
    SOLID(0),
    FROSTED(1),
    TRANSPARENT(2);

    fun label(lang: AppLanguage): String = when (this) {
        SOLID -> if (lang == AppLanguage.BANGLA) "সলিড" else "Solid"
        FROSTED -> if (lang == AppLanguage.BANGLA) "ফ্রস্টেড" else "Frosted"
        TRANSPARENT -> if (lang == AppLanguage.BANGLA) "স্বচ্ছ" else "Transparent"
    }

    companion object {
        fun fromCode(code: Int): WidgetBackgroundStyle =
            entries.firstOrNull { it.code == code } ?: SOLID
    }
}
