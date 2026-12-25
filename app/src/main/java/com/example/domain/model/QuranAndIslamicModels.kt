package com.example.domain.model

data class SurahSummary(
    val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val banglaName: String,
    val banglaMeaning: String,
    val revelationType: String,
    val ayahCount: Int
) {
    fun displayName(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA && banglaName.isNotBlank()) banglaName else englishName

    fun displayMeaning(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA && banglaMeaning.isNotBlank()) banglaMeaning else englishTranslation

    fun displayRevelation(lang: AppLanguage): String = when {
        lang == AppLanguage.BANGLA && revelationType.equals("Meccan", ignoreCase = true) -> "মাক্কী"
        lang == AppLanguage.BANGLA && revelationType.equals("Medinan", ignoreCase = true) -> "মাদানী"
        else -> revelationType
    }
}

data class AyahItem(
    val surahNumber: Int,
    val surahEnglishName: String,
    val surahArabicName: String,
    val ayahNumberInSurah: Int,
    val globalAyahNumber: Int,
    val arabicText: String,
    val translationText: String,
    val translationBn: String = "",
    val audioUrl: String,
    val juz: Int,
    val isBookmarked: Boolean
) {
    fun displayTranslation(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA && translationBn.isNotBlank()) translationBn else translationText
}

data class LastReadProgress(
    val surahNumber: Int,
    val surahEnglishName: String,
    val surahArabicName: String,
    val ayahNumber: Int
)

enum class DuaCategory(val labelEn: String, val labelBn: String) {
    ALL("All", "সকল দোয়া"),
    INSIDE_SALAH("Inside Salah", "নামাজের দোয়া"),
    MORNING_EVENING("Morning & Evening", "সকাল ও সন্ধ্যা"),
    AFTER_SALAH("After Prayer", "নামাজের পর"),
    PROTECTION("Protection & Relief", "নিরাপত্তা ও মুক্তি"),
    FORGIVENESS("Forgiveness", "ক্ষমা প্রার্থনা"),
    DAILY_LIFE("Daily Life", "দৈনন্দিন আমল");

    fun label(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) labelBn else labelEn
}

data class DuaItem(
    val id: String,
    val titleEn: String,
    val titleBn: String,
    val category: DuaCategory,
    val arabic: String,
    val transliterationEn: String,
    val pronunciationBn: String,
    val translationEn: String,
    val translationBn: String,
    val referenceEn: String,
    val referenceBn: String,
    val targetCount: Int,
    val stepBadgeEn: String = "",
    val stepBadgeBn: String = ""
) {
    fun title(lang: AppLanguage) = if (lang == AppLanguage.BANGLA) titleBn else titleEn
    fun pronunciation(lang: AppLanguage) = if (lang == AppLanguage.BANGLA) pronunciationBn else transliterationEn
    fun translation(lang: AppLanguage) = if (lang == AppLanguage.BANGLA) translationBn else translationEn
    fun reference(lang: AppLanguage) = if (lang == AppLanguage.BANGLA) referenceBn else referenceEn
    fun stepBadge(lang: AppLanguage) = if (lang == AppLanguage.BANGLA) stepBadgeBn else stepBadgeEn
}

data class AsmaUlHusnaItem(
    val number: Int,
    val arabic: String,
    val transliteration: String,
    val transliterationBn: String,
    val meaningEn: String,
    val meaningBn: String,
    val reflectionEn: String,
    val reflectionBn: String
) {
    fun displayName(lang: AppLanguage) =
        if (lang == AppLanguage.BANGLA) transliterationBn else transliteration

    fun displayMeaning(lang: AppLanguage) =
        if (lang == AppLanguage.BANGLA) meaningBn else meaningEn

    fun displayReflection(lang: AppLanguage) =
        if (lang == AppLanguage.BANGLA) reflectionBn else reflectionEn
}

data class DhikrPreset(
    val id: String,
    val arabic: String,
    val transliterationEn: String,
    val transliterationBn: String,
    val meaningEn: String,
    val meaningBn: String,
    val recommendedTarget: Int
) {
    fun displayName(lang: AppLanguage) =
        if (lang == AppLanguage.BANGLA) transliterationBn else transliterationEn

    fun displayMeaning(lang: AppLanguage) =
        if (lang == AppLanguage.BANGLA) meaningBn else meaningEn
}

enum class TasbihHapticStyle(
    val code: String,
    val labelEn: String,
    val labelBn: String
) {
    OFF("off", "Off", "বন্ধ"),
    LIGHT("light", "Light", "হালকা"),
    MEDIUM("medium", "Medium", "মাঝারি"),
    STRONG("strong", "Strong", "তীব্র");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn

    companion object {
        fun fromCode(code: String?): TasbihHapticStyle =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: LIGHT
    }
}

enum class TasbihTapSound(
    val code: String,
    val labelEn: String,
    val labelBn: String
) {
    OFF("off", "Off", "নিঃশব্দ"),
    IPHONE_TAP("iphone_tap", "iPhone Tap", "আইফোন ট্যাপ"),
    WOOD_BEAD("wood_bead", "Wood Bead", "তাসবিহ দানা"),
    SOFT_TICK("soft_tick", "Soft Tick", "মৃদু টিক");

    fun label(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) labelBn else labelEn

    companion object {
        fun fromCode(code: String?): TasbihTapSound =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: IPHONE_TAP
    }
}
