package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "surahs")
data class SurahEntity(
    @PrimaryKey val number: Int,
    val arabicName: String,
    val englishName: String,
    val englishTranslation: String,
    val banglaName: String = "",
    val banglaMeaning: String = "",
    val revelationType: String,
    val ayahCount: Int
)

@Entity(
    tableName = "ayahs",
    primaryKeys = ["surahNumber", "ayahNumberInSurah"]
)
data class AyahEntity(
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
    val isBookmarked: Boolean = false
)

@Entity(tableName = "prayer_cache")
data class PrayerCacheEntity(
    @PrimaryKey val cacheKey: String,
    val dateIso: String,
    val gregorianReadable: String,
    val hijriReadable: String,
    val fajr: String,
    val sunrise: String,
    val dhuhr: String,
    val asr: String,
    val maghrib: String,
    val isha: String,
    val fetchedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "prayer_completions",
    primaryKeys = ["dateIso", "prayerId"]
)
data class PrayerCompletionEntity(
    val dateIso: String,
    val prayerId: String,
    val isCompleted: Boolean
)

@Entity(
    tableName = "amal_completions",
    primaryKeys = ["dateIso", "amalId"]
)
data class DailyAmalCompletionEntity(
    val dateIso: String,
    val amalId: String,
    val isCompleted: Boolean
)

@Entity(tableName = "daily_excuse_days")
data class DailyExcuseDayEntity(
    @PrimaryKey val dateIso: String,
    val isExcused: Boolean,
    val isRamadanDay: Boolean = false
)
