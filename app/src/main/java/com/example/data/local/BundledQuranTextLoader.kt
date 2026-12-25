package com.example.data.local

import android.content.Context
import com.example.data.repository.ProMuslimRepository
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream

/**
 * Streaming offline reader for the bundled 114-Surah compressed NDJSON asset (`quran_full_text.json.gz`).
 * Format per line: `{"s":1,"a":[[ayahInSurah,globalAyah,juz,"arabic","en","bn"],...]}`.
 */
object BundledQuranTextLoader {

    const val ASSET_FILE_NAME = "quran_full_text.json.gz"

    fun loadSurahFromAssets(
        context: Context,
        surahNumber: Int,
        surahMeta: SurahEntity? = SurahCatalog.all114Surahs.firstOrNull { it.number == surahNumber },
        bookmarkedAyahNumbers: Set<Int> = emptySet()
    ): List<AyahEntity> {
        if (surahNumber !in 1..114) return emptyList()
        return runCatching {
            context.assets.open(ASSET_FILE_NAME).use { rawStream ->
                GZIPInputStream(rawStream).use { gzipStream ->
                    BufferedReader(InputStreamReader(gzipStream, Charsets.UTF_8)).use { reader ->
                        val prefix = "{\"s\":$surahNumber,"
                        var lineIndex = 0
                        var line = reader.readLine()
                        while (line != null) {
                            lineIndex++
                            if (lineIndex == surahNumber && line.startsWith(prefix)) {
                                return@use parseSurahLine(line, surahMeta, bookmarkedAyahNumbers)
                            }
                            if (line.startsWith(prefix)) {
                                return@use parseSurahLine(line, surahMeta, bookmarkedAyahNumbers)
                            }
                            line = reader.readLine()
                        }
                        emptyList()
                    }
                }
            }
        }.getOrDefault(emptyList())
    }

    internal fun parseSurahLine(
        line: String,
        surahMeta: SurahEntity? = null,
        bookmarkedAyahNumbers: Set<Int> = emptySet()
    ): List<AyahEntity> {
        val root = JSONObject(line)
        val surahNumber = root.getInt("s")
        val resolvedMeta = surahMeta ?: SurahCatalog.all114Surahs.firstOrNull { it.number == surahNumber }
        val surahEn = resolvedMeta?.englishName ?: "Surah $surahNumber"
        val surahAr = resolvedMeta?.arabicName.orEmpty()
        val ayahsArr = root.getJSONArray("a")
        val result = ArrayList<AyahEntity>(ayahsArr.length())
        for (i in 0 until ayahsArr.length()) {
            val tuple = ayahsArr.getJSONArray(i)
            val ayahInSurah = tuple.getInt(0)
            val globalAyah = tuple.getInt(1)
            val juz = tuple.getInt(2)
            val arabicText = tuple.getString(3)
            val translationEn = tuple.getString(4)
            val translationBn = tuple.getString(5)
            result.add(
                AyahEntity(
                    surahNumber = surahNumber,
                    surahEnglishName = surahEn,
                    surahArabicName = surahAr,
                    ayahNumberInSurah = ayahInSurah,
                    globalAyahNumber = globalAyah,
                    arabicText = arabicText,
                    translationText = translationEn,
                    translationBn = translationBn,
                    audioUrl = ProMuslimRepository.sanitizeQuranAudioUrl(null, globalAyah),
                    juz = juz,
                    isBookmarked = ayahInSurah in bookmarkedAyahNumbers
                )
            )
        }
        return result
    }
}
