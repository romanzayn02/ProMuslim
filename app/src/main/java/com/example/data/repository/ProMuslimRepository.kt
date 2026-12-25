package com.example.data.repository

import android.content.Context
import com.example.data.local.AyahEntity
import com.example.data.local.BangladeshDistrictsCatalog
import com.example.data.local.BundledQuranTextLoader
import com.example.data.local.DailyAmalCompletionEntity
import com.example.data.local.DailyExcuseDayEntity
import com.example.data.local.PrayerCompletionEntity
import com.example.data.local.ProMuslimDao
import com.example.data.local.SurahCatalog
import com.example.data.local.UserSettingsSnapshot
import com.example.data.remote.AlQuranCloudApiService
import com.example.data.remote.GeocodingApiService
import com.example.domain.calculator.SolarPrayerCalculator
import com.example.domain.model.AyahItem
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyAmalItem
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.PrayerName
import com.example.domain.model.SurahSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.ConcurrentHashMap

data class BaseTimingsRecord(
    val dateIso: String,
    val gregorianReadable: String,
    val hijriReadable: String,
    val rawMap: Map<PrayerName, String>,
    val prevDayRawMap: Map<PrayerName, String>,
    val nextDayRawMap: Map<PrayerName, String>,
    val zawalStart24h: String,
    val timeZoneId: String,
    val isLive: Boolean,
    val isViewingToday: Boolean
)

class ProMuslimRepository(
    private val dao: ProMuslimDao,
    private val quranApi: AlQuranCloudApiService,
    private val geocodingApi: GeocodingApiService,
    private val appContext: Context? = null
) {

    private val pendingRemoteBookmarks: MutableSet<Pair<Int, Int>> = ConcurrentHashMap.newKeySet()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        dao.upsertSurahs(SurahCatalog.all114Surahs)
        val existingFatihah = dao.getAyahsForSurahSnapshot(1)
        if (existingFatihah.isEmpty() || existingFatihah.first().translationBn.isBlank()) {
            val preBundledSurahs = SurahCatalog.preBundledAyahs.map { it.surahNumber }.distinct()
            val existingBookmarks = buildSet {
                for (surahNum in preBundledSurahs) {
                    dao.getBookmarkedAyahNumbersInSurah(surahNum).forEach {
                        add(it.surahNumber to it.ayahNumberInSurah)
                    }
                }
            }
            val merged = SurahCatalog.preBundledAyahs.map { ayah ->
                val key = ayah.surahNumber to ayah.ayahNumberInSurah
                if (key in existingBookmarks || key in pendingRemoteBookmarks) {
                    ayah.copy(isBookmarked = true)
                } else {
                    ayah
                }
            }
            dao.upsertAyahs(merged)
        }
    }

    fun observeAllSurahs(): Flow<List<SurahSummary>> =
        dao.observeAllSurahs().map { entities ->
            val source = if (entities.isEmpty()) SurahCatalog.all114Surahs else entities
            val banglaMap = SurahCatalog.all114Surahs.associateBy { it.number }
            source.map {
                val fallback = banglaMap[it.number]
                SurahSummary(
                    number = it.number,
                    arabicName = it.arabicName,
                    englishName = it.englishName,
                    englishTranslation = it.englishTranslation,
                    banglaName = it.banglaName.ifBlank { fallback?.banglaName.orEmpty() },
                    banglaMeaning = it.banglaMeaning.ifBlank { fallback?.banglaMeaning.orEmpty() },
                    revelationType = it.revelationType,
                    ayahCount = it.ayahCount
                )
            }
        }

    fun observeBookmarkedAyahs(): Flow<List<AyahItem>> =
        dao.observeBookmarkedAyahs().map { list -> list.map { it.toDomain() } }

    fun observeAyahsForSurah(surahNumber: Int): Flow<List<AyahItem>> =
        dao.observeAyahsForSurah(surahNumber).map { list -> list.map { it.toDomain() } }

    suspend fun fetchAndCacheSurahIfNeeded(surahNumber: Int, forceRefresh: Boolean = false): Result<Unit> =
        withContext(Dispatchers.IO) {
            val existing = dao.getAyahsForSurahSnapshot(surahNumber)
            val expectedCount = SurahCatalog.all114Surahs
                .firstOrNull { it.number == surahNumber }?.ayahCount ?: 0

            val hasBangla = existing.isNotEmpty() && existing.first().translationBn.isNotBlank()
            if (!forceRefresh && existing.size >= expectedCount && expectedCount > 0 && hasBangla) {
                return@withContext Result.success(Unit)
            }

            // Instant 100% offline load from bundled compressed 114-Surah text asset
            if (!forceRefresh && appContext != null) {
                val pendingForSurah = pendingRemoteBookmarks
                    .filter { it.first == surahNumber }
                    .map { it.second }
                    .toSet()
                val bookmarkedSet = dao.getBookmarkedAyahNumbersInSurah(surahNumber)
                    .map { it.ayahNumberInSurah }
                    .toSet() + pendingForSurah
                val bundledEntities = BundledQuranTextLoader.loadSurahFromAssets(
                    context = appContext,
                    surahNumber = surahNumber,
                    surahMeta = SurahCatalog.all114Surahs.firstOrNull { it.number == surahNumber },
                    bookmarkedAyahNumbers = bookmarkedSet
                )
                if (bundledEntities.isNotEmpty()) {
                    dao.upsertAyahs(bundledEntities)
                    for (ayahNum in pendingForSurah) {
                        pendingRemoteBookmarks.remove(surahNumber to ayahNum)
                    }
                    return@withContext Result.success(Unit)
                }
            }

            runCatching {
                val response = quranApi.getSurahEditions(surahNumber)
                val editions = response.data ?: error("Empty Surah response")
                val arabicEdition = editions.firstOrNull {
                    it.edition?.identifier == "quran-uthmani"
                } ?: editions.firstOrNull() ?: error("Missing Arabic edition")
                val englishEdition = editions.firstOrNull {
                    it.edition?.identifier == "en.sahih"
                }
                val banglaEdition = editions.firstOrNull {
                    it.edition?.identifier == "bn.bengali"
                }
                val audioEdition = editions.firstOrNull {
                    it.edition?.identifier == "ar.alafasy"
                }

                val surahMeta = SurahCatalog.all114Surahs.firstOrNull { it.number == surahNumber }
                val pendingForSurah = pendingRemoteBookmarks
                    .filter { it.first == surahNumber }
                    .map { it.second }
                    .toSet()
                val bookmarkedSet = dao.getBookmarkedAyahNumbersInSurah(surahNumber)
                    .map { it.ayahNumberInSurah }
                    .toSet() + pendingForSurah

                val entities = arabicEdition.ayahs.mapIndexed { index, arAyah ->
                    val ayahInSurah = arAyah.numberInSurah
                    val cleanedArabic = stripLeadingBismillahIfApplicable(
                        surahNumber = surahNumber,
                        ayahInSurah = ayahInSurah,
                        rawText = arAyah.text
                    )
                    val translationEn = englishEdition?.ayahs?.getOrNull(index)?.text.orEmpty()
                    val translationBn = banglaEdition?.ayahs?.getOrNull(index)?.text.orEmpty()
                    val audioUrl = sanitizeQuranAudioUrl(
                        rawUrl = audioEdition?.ayahs?.getOrNull(index)?.audio,
                        globalAyahNumber = arAyah.number
                    )

                    AyahEntity(
                        surahNumber = surahNumber,
                        surahEnglishName = surahMeta?.englishName ?: arabicEdition.englishName,
                        surahArabicName = surahMeta?.arabicName ?: arabicEdition.name,
                        ayahNumberInSurah = ayahInSurah,
                        globalAyahNumber = arAyah.number,
                        arabicText = cleanedArabic,
                        translationText = translationEn,
                        translationBn = translationBn,
                        audioUrl = audioUrl,
                        juz = arAyah.juz,
                        isBookmarked = ayahInSurah in bookmarkedSet
                    )
                }

                dao.upsertAyahs(entities)
                for (ayahNum in pendingForSurah) {
                    pendingRemoteBookmarks.remove(surahNumber to ayahNum)
                }
            }
        }

    suspend fun toggleAyahBookmark(surahNumber: Int, ayahNumber: Int, currentlyBookmarked: Boolean) {
        if (currentlyBookmarked) {
            pendingRemoteBookmarks.remove(surahNumber to ayahNumber)
        }
        dao.setAyahBookmarked(surahNumber, ayahNumber, !currentlyBookmarked)
    }

    fun observePrayerCompletions(dateIso: String): Flow<Set<String>> =
        dao.observeCompletionsForDate(dateIso).map { list ->
            list.filter { it.isCompleted }.map { it.prayerId }.toSet()
        }

    fun observeAllCompletedPrayersByDate(): Flow<Map<String, Set<String>>> =
        dao.observeAllCompletedPrayers().map { list ->
            list.groupBy { it.dateIso }.mapValues { (_, items) -> items.map { it.prayerId }.toSet() }
        }

    fun observeAllCompletedAmalsByDate(): Flow<Map<String, Set<String>>> =
        dao.observeAllCompletedAmals().map { list ->
            list.groupBy { it.dateIso }.mapValues { (_, items) -> items.map { it.amalId }.toSet() }
        }

    fun observeAllExcuseDays(): Flow<List<DailyExcuseDayEntity>> =
        dao.observeAllExcuseDays()

    suspend fun togglePrayerCompletion(
        dateIso: String,
        prayerName: PrayerName,
        @Suppress("UNUSED_PARAMETER") currentlyCompleted: Boolean = false
    ) {
        if (!prayerName.isObligatory || dateIso.isBlank()) return
        withContext(Dispatchers.IO) {
            dao.flipPrayerCompletion(dateIso, prayerName.id)
        }
    }

    suspend fun toggleAmalCompletion(
        dateIso: String,
        amal: DailyAmalItem,
        currentlyCompleted: Boolean = false
    ) {
        toggleAmalCompletion(dateIso, amal.id, currentlyCompleted)
    }

    suspend fun toggleAmalCompletion(
        dateIso: String,
        amalId: String,
        @Suppress("UNUSED_PARAMETER") currentlyCompleted: Boolean = false
    ) {
        if (dateIso.isBlank() || amalId.isBlank()) return
        withContext(Dispatchers.IO) {
            dao.flipAmalCompletion(dateIso, amalId)
        }
    }

    suspend fun setExcuseDay(dateIso: String, isExcused: Boolean, isRamadanDay: Boolean) {
        if (dateIso.isBlank()) return
        withContext(Dispatchers.IO) {
            dao.upsertExcuseDay(
                DailyExcuseDayEntity(
                    dateIso = dateIso,
                    isExcused = isExcused,
                    isRamadanDay = isRamadanDay
                )
            )
        }
    }

    suspend fun mergeRemoteDailyLog(
        dateIso: String,
        completedPrayerIds: Set<String>,
        completedAmalIds: Set<String>,
        isExcused: Boolean,
        isRamadanDay: Boolean,
        isInitialUnion: Boolean = false
    ) = withContext(Dispatchers.IO) {
        if (dateIso.length != 10) return@withContext
        if (isInitialUnion) {
            dao.mergeDailyLogUnionFromRemote(
                dateIso = dateIso,
                completedPrayerIds = completedPrayerIds,
                completedAmalIds = completedAmalIds,
                isExcused = isExcused,
                isRamadanDay = isRamadanDay
            )
        } else {
            dao.reconcileDailyLogFromRemote(
                dateIso = dateIso,
                completedPrayerIds = completedPrayerIds,
                completedAmalIds = completedAmalIds,
                isExcused = isExcused,
                isRamadanDay = isRamadanDay
            )
        }
    }

    /**
     * Marks a remotely synced bookmark in Room. Returns `true` if the Ayah row already existed
     * locally and was updated, or `false` if the Surah is not yet cached (the key is retained
     * in [pendingRemoteBookmarks] so it is applied automatically as soon as the Surah is cached).
     */
    suspend fun applyRemoteBookmark(surahNumber: Int, ayahNumber: Int): Boolean = withContext(Dispatchers.IO) {
        if (surahNumber !in 1..114 || ayahNumber !in 1..286) return@withContext false
        val updated = dao.setAyahBookmarked(surahNumber, ayahNumber, true)
        if (updated > 0) {
            pendingRemoteBookmarks.remove(surahNumber to ayahNumber)
            true
        } else {
            pendingRemoteBookmarks.add(surahNumber to ayahNumber)
            false
        }
    }

    suspend fun removeRemoteBookmark(surahNumber: Int, ayahNumber: Int) = withContext(Dispatchers.IO) {
        if (surahNumber !in 1..114 || ayahNumber !in 1..286) return@withContext
        pendingRemoteBookmarks.remove(surahNumber to ayahNumber)
        dao.setAyahBookmarked(surahNumber, ayahNumber, false)
    }

    /**
     * Computes high-precision prayer timings for either Today (when selectedDateIso == null)
     * or any chosen Calendar date ("yyyy-MM-dd") using exact 5-decimal coordinates and elevation.
     */
    suspend fun loadBaseTimingsRecord(
        settings: UserSettingsSnapshot,
        selectedDateIso: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): BaseTimingsRecord = withContext(Dispatchers.Default) {
        val location = settings.location
        val cityTz = location.resolveTimeZone()
        val isoFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = cityTz }
        val todayIso = isoFormatter.format(nowMillis)

        val targetCal = Calendar.getInstance(cityTz).apply { timeInMillis = nowMillis }
        val effectiveDateIso: String
        val isToday: Boolean

        if (!selectedDateIso.isNullOrBlank() && selectedDateIso != todayIso) {
            val parts = selectedDateIso.split("-")
            val y = parts.getOrNull(0)?.toIntOrNull()
            val m = parts.getOrNull(1)?.toIntOrNull()
            val d = parts.getOrNull(2)?.toIntOrNull()
            if (y != null && m != null && d != null) {
                targetCal.set(y, m - 1, d, 12, 0, 0)
                targetCal.set(Calendar.MILLISECOND, 0)
                effectiveDateIso = selectedDateIso
                isToday = false
            } else {
                effectiveDateIso = todayIso
                isToday = true
            }
        } else {
            effectiveDateIso = todayIso
            isToday = true
        }

        val gregorianReadable = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.US).apply {
            timeZone = cityTz
        }.format(targetCal.time)

        fun computeForCal(c: Calendar) = SolarPrayerCalculator.calculateSolarDayTimings(
            year = c.get(Calendar.YEAR),
            month1Based = c.get(Calendar.MONTH) + 1,
            day = c.get(Calendar.DAY_OF_MONTH),
            latitude = location.latitude,
            longitude = location.longitude,
            timeZoneOffsetHours = SolarPrayerCalculator.currentTimeZoneOffsetHours(
                cityTz,
                (c.clone() as Calendar).apply {
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }.timeInMillis
            ),
            method = settings.calculationMethod,
            madhab = settings.asrMadhab,
            highLatRule = settings.highLatitudeRule,
            customFajrAngle = settings.customFajrAngle,
            customIshaAngle = settings.customIshaAngle,
            altitudeMeters = location.altitudeMeters
        )

        val todaySolar = computeForCal(targetCal)
        val prevCal = (targetCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val nextCal = (targetCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }
        val prevSolar = computeForCal(prevCal)
        val nextSolar = computeForCal(nextCal)

        val hijriReadable = SolarPrayerCalculator.calculateHijriDateString(
            targetCal,
            settings.hijriDayOffset
        )

        BaseTimingsRecord(
            dateIso = effectiveDateIso,
            gregorianReadable = gregorianReadable,
            hijriReadable = hijriReadable,
            rawMap = todaySolar.prayerTimings24h,
            prevDayRawMap = prevSolar.prayerTimings24h,
            nextDayRawMap = nextSolar.prayerTimings24h,
            zawalStart24h = todaySolar.zawalStart24h,
            timeZoneId = cityTz.id,
            isLive = true,
            isViewingToday = isToday
        )
    }

    fun computeLiveScheduleFromRecord(
        record: BaseTimingsRecord,
        settings: UserSettingsSnapshot,
        completedIds: Set<String>,
        nowMillis: Long
    ): DailyPrayerSchedule {
        val tz = if (record.timeZoneId.isNotBlank()) {
            TimeZone.getTimeZone(record.timeZoneId)
        } else {
            settings.location.resolveTimeZone()
        }
        val cal = Calendar.getInstance(tz).apply {
            if (record.isViewingToday) {
                timeInMillis = nowMillis
            } else {
                val parts = record.dateIso.split("-")
                val y = parts.getOrNull(0)?.toIntOrNull() ?: get(Calendar.YEAR)
                val m = (parts.getOrNull(1)?.toIntOrNull() ?: 1) - 1
                val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
                set(y, m, d, 12, 0, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
        return SolarPrayerCalculator.buildFullDailySchedule(
            nowCal = cal,
            nowMillis = nowMillis,
            dateIso = record.dateIso,
            gregorianReadable = record.gregorianReadable,
            hijriReadable = record.hijriReadable,
            location = settings.location,
            method = settings.calculationMethod,
            madhab = settings.asrMadhab,
            rawTimings24h = record.rawMap,
            offsets = settings.waqtOffsets,
            sahriWarningMinutes = settings.sahriWarningMinutes,
            forbiddenBufferMinutes = settings.forbiddenBufferMinutes,
            use24HourFormat = settings.use24HourFormat,
            completedIds = completedIds,
            isLive = record.isLive,
            hijriDayOffset = settings.hijriDayOffset,
            isViewingToday = record.isViewingToday,
            prevDayTimings24h = record.prevDayRawMap,
            nextDayTimings24h = record.nextDayRawMap,
            rawZawalStart24h = record.zawalStart24h,
            onlyProperSalahTimes = settings.onlyProperSalahTimes
        )
    }

    suspend fun searchCitiesOnline(query: String): List<CityLocation> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext BangladeshDistrictsCatalog.allBundledLocations

        val localMatches = BangladeshDistrictsCatalog.allBundledLocations.filter {
            it.cityName.contains(trimmed, ignoreCase = true) ||
                it.cityNameBn.contains(trimmed) ||
                it.countryName.contains(trimmed, ignoreCase = true) ||
                it.countryNameBn.contains(trimmed)
        }

        if (trimmed.length < 2) return@withContext localMatches.ifEmpty { BangladeshDistrictsCatalog.allBundledLocations }

        val apiResults = runCatching {
            geocodingApi.searchCities(query = trimmed, count = 20).results.orEmpty().map { dto ->
                val isBangladesh = dto.country?.contains("Bangladesh", ignoreCase = true) == true
                val districtOrAdmin = dto.admin2?.takeIf { it.isNotBlank() } ?: dto.admin1.orEmpty()
                val hasDistinctSubArea = districtOrAdmin.isNotBlank() &&
                    !dto.name.equals(districtOrAdmin, ignoreCase = true)

                val matchedBundledDistrict = if (isBangladesh) {
                    BangladeshDistrictsCatalog.bangladesh64Districts.firstOrNull {
                        districtOrAdmin.contains(it.cityName, ignoreCase = true) ||
                            dto.name.equals(it.cityName, ignoreCase = true)
                    }
                } else {
                    null
                }

                val mainCityEn = if (hasDistinctSubArea && isBangladesh) {
                    matchedBundledDistrict?.cityName ?: districtOrAdmin
                } else {
                    dto.name
                }
                val subAreaEn = if (hasDistinctSubArea && isBangladesh) dto.name else ""
                val countryDesc = listOfNotNull(dto.admin1, dto.country)
                    .filter { it.isNotBlank() }
                    .distinct()
                    .joinToString(", ")

                CityLocation(
                    cityName = mainCityEn,
                    countryName = if (isBangladesh) "Bangladesh" else countryDesc,
                    latitude = dto.latitude,
                    longitude = dto.longitude,
                    isGpsDetected = false,
                    cityNameBn = matchedBundledDistrict?.cityNameBn.orEmpty(),
                    countryNameBn = if (isBangladesh) "বাংলাদেশ" else "",
                    timeZoneId = dto.timezone.orEmpty().ifBlank {
                        if (isBangladesh) "Asia/Dhaka" else ""
                    },
                    subAreaName = subAreaEn,
                    altitudeMeters = (dto.elevation ?: 0.0).coerceAtLeast(0.0)
                )
            }
        }.getOrDefault(emptyList())

        (localMatches + apiResults).distinctBy {
            "${it.subAreaName.lowercase(Locale.US)}_${it.cityName.lowercase(Locale.US)}_${String.format(Locale.US, "%.2f", it.latitude)}_${String.format(Locale.US, "%.2f", it.longitude)}"
        }
    }

    private fun stripLeadingBismillahIfApplicable(
        surahNumber: Int,
        ayahInSurah: Int,
        rawText: String
    ): String {
        if (surahNumber == 1 || surahNumber == 9 || ayahInSurah != 1) return rawText.trim()
        val prefixes = listOf(
            "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "بسم الله الرحمن الرحيم"
        )
        for (prefix in prefixes) {
            if (rawText.startsWith(prefix)) {
                val remainder = rawText.removePrefix(prefix).trim()
                if (remainder.isNotEmpty()) return remainder
            }
        }
        return rawText.trim()
    }

    private fun AyahEntity.toDomain() = AyahItem(
        surahNumber = surahNumber,
        surahEnglishName = surahEnglishName,
        surahArabicName = surahArabicName,
        ayahNumberInSurah = ayahNumberInSurah,
        globalAyahNumber = globalAyahNumber,
        arabicText = arabicText,
        translationText = translationText,
        translationBn = translationBn,
        audioUrl = audioUrl,
        juz = juz,
        isBookmarked = isBookmarked
    )

    companion object {
        private val ALLOWED_QURAN_AUDIO_HOSTS = setOf(
            "cdn.islamic.network",
            "audio.qurancdn.com"
        )

        internal fun sanitizeQuranAudioUrl(rawUrl: String?, globalAyahNumber: Int): String {
            val safeGlobal = globalAyahNumber.coerceIn(1, 6236)
            val fallback = "https://cdn.islamic.network/quran/audio/128/ar.alafasy/$safeGlobal.mp3"
            val trimmed = rawUrl?.trim().orEmpty()
            if (trimmed.isEmpty()) return fallback
            val uri = runCatching { java.net.URI(trimmed) }.getOrNull() ?: return fallback
            val scheme = uri.scheme?.lowercase(Locale.US)
            val host = uri.host?.lowercase(Locale.US)
            val hostAllowed = host != null && ALLOWED_QURAN_AUDIO_HOSTS.any { allowed ->
                host == allowed || host.endsWith(".$allowed")
            }
            return if (scheme == "https" && hostAllowed) trimmed else fallback
        }
    }
}
