package com.example.domain.model

enum class HomeFeedSection(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    RAMADAN_CARD(
        id = "RAMADAN_CARD",
        titleBn = "রমজান কার্ড",
        titleEn = "Ramadan Mubarak Card",
        subtitleBn = "রমজান মাসে সাহরী-ইফতার ও দোয়া কার্ড",
        subtitleEn = "Fasting countdown & Iftar dua card during Ramadan"
    ),
    PRAYER_TIMES(
        id = "PRAYER_TIMES",
        titleBn = "৫ ওয়াক্ত নামাজের কার্ড",
        titleEn = "5 Daily Prayer Cards",
        subtitleBn = "ফজর থেকে ইশা পর্যন্ত প্রধান ওয়াক্তসমূহ",
        subtitleEn = "Core obligatory Salah timings list"
    ),
    QIBLA_COMPASS(
        id = "QIBLA_COMPASS",
        titleBn = "কিবলা কম্পাস শর্টকাট",
        titleEn = "Qibla Compass Shortcut",
        subtitleBn = "কাবার দিক ও ১-ট্যাপে লাইভ কিবলা কম্পাস",
        subtitleEn = "Kaaba bearing & 1-tap live Qibla compass"
    ),
    AMAL_TRACKER(
        id = "AMAL_TRACKER",
        titleBn = "দৈনিক আমল ও স্ট্রিক ট্র্যাকার",
        titleEn = "Daily Amal & Streak Tracker",
        subtitleBn = "আমল চেকলিস্ট, স্ট্রিক ও নারীদের বিরতি সুরক্ষা",
        subtitleEn = "Daily deeds checklist, streak & Period streak protection"
    ),
    NAFL_WAQTS(
        id = "NAFL_WAQTS",
        titleBn = "নফল নামাজের সময়সূচি",
        titleEn = "Nafl Prayer Timings",
        subtitleBn = "ইশরাক, চাশত, আওয়াবীন ও তাহাজ্জুদ",
        subtitleEn = "Ishraq, Duha, Awwabin & Tahajjud windows"
    ),
    CONTINUE_QURAN(
        id = "CONTINUE_QURAN",
        titleBn = "কুরআন তিলাওয়াত চালু রাখুন",
        titleEn = "Continue Reading Al-Qur'an",
        subtitleBn = "সর্বশেষ পঠিত সূরা ও আয়াতে দ্রুত ফিরে যান",
        subtitleEn = "Quick resume shortcut for your last-read Ayah"
    ),
    DAILY_REFLECTION(
        id = "DAILY_REFLECTION",
        titleBn = "আজকের কুরআনিক অনুপ্রেরণা",
        titleEn = "Daily Qur'anic Reflection",
        subtitleBn = "প্রতিদিনের নির্বাচিত আয়াত ও অনুবাদ",
        subtitleEn = "Daily inspiring Qur'anic verse card"
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) titleBn else titleEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) subtitleBn else subtitleEn

    companion object {
        val defaultOrder: List<HomeFeedSection> = listOf(
            RAMADAN_CARD,
            PRAYER_TIMES,
            QIBLA_COMPASS,
            AMAL_TRACKER,
            NAFL_WAQTS,
            CONTINUE_QURAN,
            DAILY_REFLECTION
        )

        fun parseOrder(encoded: String?): List<HomeFeedSection> {
            if (encoded.isNullOrBlank()) return defaultOrder
            val parsed = encoded.split(",")
                .mapNotNull { token -> entries.firstOrNull { it.id == token.trim() } }
                .distinct()
            val missing = defaultOrder.filter { it !in parsed }
            return parsed + missing
        }

        fun serializeOrder(order: List<HomeFeedSection>): String =
            order.distinct().joinToString(",") { it.id }
    }
}

enum class HeroCardDensity(
    val code: Int,
    val labelBn: String,
    val labelEn: String
) {
    COMPACT(0, "কম্প্যাক্ট", "Compact"),
    STANDARD(1, "স্ট্যান্ডার্ড", "Standard"),
    SPACIOUS(2, "প্রশস্ত", "Spacious");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn

    companion object {
        fun fromCode(code: Int): HeroCardDensity =
            entries.firstOrNull { it.code == code } ?: STANDARD
    }
}

enum class HomeLayoutPreset(
    val id: String,
    val labelBn: String,
    val labelEn: String
) {
    STANDARD("STANDARD", "স্ট্যান্ডার্ড", "Standard"),
    MINIMAL("MINIMAL", "মিনিমাল ক্লিন", "Minimal Clean"),
    COMPACT("COMPACT", "কম্প্যাক্ট", "Compact Focus"),
    IMMERSIVE("IMMERSIVE", "সম্পূর্ণ ভিউ", "Full Sanctuary");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn
}

enum class NavBarHideMode(
    val code: Int,
    val labelBn: String,
    val labelEn: String
) {
    AUTO_COLLAPSE(0, "ছোট বাটন", "Collapse"),
    AUTO_HIDE(1, "লুকান", "Hide"),
    ALWAYS_VISIBLE(2, "সবসময়", "Always");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn

    companion object {
        fun fromCode(code: Int): NavBarHideMode =
            entries.firstOrNull { it.code == code } ?: AUTO_COLLAPSE
    }
}

data class HomeUiCustomization(
    // Top bar modular toggles
    val showDateChip: Boolean = true,
    val showLocationChip: Boolean = true,
    val showLanguageButton: Boolean = true,
    val showThemeButton: Boolean = true,
    val showAlertsButton: Boolean = true,

    // Hero card modular toggles & styling
    val showHeroCard: Boolean = true,
    val showHeroBackgroundArt: Boolean = true,
    val showHeroMethodBadge: Boolean = true,
    val showHeroCountdown: Boolean = true,
    val showHeroProgressBar: Boolean = true,
    val showHeroMakruhStrip: Boolean = true,
    val showHeroQuickTimesRow: Boolean = true,
    val showPillSahri: Boolean = true,
    val showPillIftar: Boolean = true,
    val showPillSunrise: Boolean = true,
    val showPillSunset: Boolean = true,
    val heroDensity: HeroCardDensity = HeroCardDensity.STANDARD,
    val heroFontScale: Float = 1.0f,

    // Prayer cards & feed styling
    val showPrayerTimesHeading: Boolean = true,
    val showActiveWaqtDot: Boolean = true,
    val showPrayerArabicTitle: Boolean = false,
    val showNextWaqtHighlight: Boolean = true,
    val showCardMakruhLine: Boolean = true,
    val cardCornerRadiusDp: Int = 18,
    val prayerCardSpacingDp: Int = 7,
    val sectionSpacingDp: Int = 10,

    // Feed section visibility & custom ordering
    val showRamadanCard: Boolean = true,
    val showPrayerTimesSection: Boolean = true,
    val showQiblaCard: Boolean = true,
    val showAmalTrackerCard: Boolean = false,
    val showContinueQuranCard: Boolean = true,
    val showDailyReflectionCard: Boolean = true,
    val sectionOrder: List<HomeFeedSection> = HomeFeedSection.defaultOrder,

    // Navigation shell styling
    val useFloatingNavBar: Boolean = true,
    val navBarHideMode: NavBarHideMode = NavBarHideMode.AUTO_COLLAPSE
) {
    val activeQuickPillsCount: Int
        get() = listOf(showPillSahri, showPillIftar, showPillSunrise, showPillSunset).count { it }

    companion object {
        fun forPreset(preset: HomeLayoutPreset): HomeUiCustomization = when (preset) {
            HomeLayoutPreset.STANDARD -> HomeUiCustomization()
            HomeLayoutPreset.MINIMAL -> HomeUiCustomization(
                showDateChip = true,
                showLocationChip = true,
                showLanguageButton = false,
                showThemeButton = false,
                showAlertsButton = true,
                showHeroCard = true,
                showHeroBackgroundArt = false,
                showHeroMethodBadge = false,
                showHeroCountdown = true,
                showHeroProgressBar = false,
                showHeroMakruhStrip = true,
                showHeroQuickTimesRow = false,
                heroDensity = HeroCardDensity.COMPACT,
                heroFontScale = 0.95f,
                showPrayerTimesHeading = false,
                showActiveWaqtDot = true,
                showPrayerArabicTitle = false,
                showNextWaqtHighlight = false,
                showCardMakruhLine = true,
                cardCornerRadiusDp = 14,
                prayerCardSpacingDp = 6,
                sectionSpacingDp = 8,
                showRamadanCard = true,
                showPrayerTimesSection = true,
                showQiblaCard = false,
                showAmalTrackerCard = false,
                showContinueQuranCard = false,
                showDailyReflectionCard = false,
                useFloatingNavBar = true
            )
            HomeLayoutPreset.COMPACT -> HomeUiCustomization(
                showHeroBackgroundArt = true,
                showHeroQuickTimesRow = true,
                heroDensity = HeroCardDensity.COMPACT,
                heroFontScale = 0.92f,
                cardCornerRadiusDp = 14,
                prayerCardSpacingDp = 5,
                sectionSpacingDp = 7
            )
            HomeLayoutPreset.IMMERSIVE -> HomeUiCustomization(
                showHeroBackgroundArt = true,
                showHeroMethodBadge = true,
                showHeroCountdown = true,
                showHeroProgressBar = true,
                showHeroMakruhStrip = true,
                showHeroQuickTimesRow = true,
                heroDensity = HeroCardDensity.SPACIOUS,
                heroFontScale = 1.10f,
                showPrayerArabicTitle = true,
                showAmalTrackerCard = true,
                cardCornerRadiusDp = 22,
                prayerCardSpacingDp = 8,
                sectionSpacingDp = 12
            )
        }
    }
}
