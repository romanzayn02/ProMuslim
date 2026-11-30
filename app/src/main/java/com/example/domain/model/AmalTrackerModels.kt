package com.example.domain.model

import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

enum class DailyAmalItem(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String,
    val excusedDuringPeriod: Boolean
) {
    MORNING_ADHKAR(
        id = "MORNING_ADHKAR",
        titleBn = "সকালের মাসনূন জিকির",
        titleEn = "Morning Adhkar",
        subtitleBn = "ফজরের পর আয়াতুল কুরসী, ৩ কুল ও সকালের দোয়া",
        subtitleEn = "Ayat al-Kursi, 3 Quls & morning remembrance",
        excusedDuringPeriod = false
    ),
    EVENING_ADHKAR(
        id = "EVENING_ADHKAR",
        titleBn = "সন্ধ্যার মাসনূন জিকির",
        titleEn = "Evening Adhkar",
        subtitleBn = "আসর বা মাগরিবের পর সন্ধ্যার মাসনূন জিকির",
        subtitleEn = "Evening protection & remembrance adhkar",
        excusedDuringPeriod = false
    ),
    QURAN_TILAWAT(
        id = "QURAN_TILAWAT",
        titleBn = "কুরআন তিলাওয়াত / শ্রবণ",
        titleEn = "Qur'an Reading / Listening",
        subtitleBn = "প্রতিদিন অন্তত কয়েক আয়াত পড়া বা তিলাওয়াত শোনা",
        subtitleEn = "Daily verses recited or listened to with reflection",
        excusedDuringPeriod = false
    ),
    ISTIGHFAR_DUROOD(
        id = "ISTIGHFAR_DUROOD",
        titleBn = "ইস্তিগফার ও দরূদ শরীফ",
        titleEn = "Istighfar & Durood",
        subtitleBn = "তাসবীহ, আস্তাগফিরুল্লাহ ও নবীজী (সা.)-এর উপর দরূদ",
        subtitleEn = "Daily repentance & salutations upon the Prophet (SAW)",
        excusedDuringPeriod = false
    ),
    WITR_TAHAJJUD(
        id = "WITR_TAHAJJUD",
        titleBn = "বিতর / তাহাজ্জুদ নামাজ",
        titleEn = "Witr / Tahajjud Salah",
        subtitleBn = "রাতের নফল ও বিতর নামাজ আদায়",
        subtitleEn = "Night voluntary prayer & Witr Salah",
        excusedDuringPeriod = true
    ),
    SADAQAH_GOOD_DEED(
        id = "SADAQAH_GOOD_DEED",
        titleBn = "সাদাকাহ বা একটি নেক কাজ",
        titleEn = "Sadaqah / Good Deed",
        subtitleBn = "দান, হাসিমুখে কথা বা কারো উপকার করা",
        subtitleEn = "Charity, kindness, or helping someone for Allah's sake",
        excusedDuringPeriod = false
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) titleBn else titleEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) subtitleBn else subtitleEn

    fun toDefinition(): AmalDefinition = AmalDefinition(
        id = id,
        titleBn = titleBn,
        titleEn = titleEn,
        subtitleBn = subtitleBn,
        subtitleEn = subtitleEn,
        excusedDuringPeriod = excusedDuringPeriod,
        isBuiltIn = true
    )
}

data class AmalDefinition(
    val id: String,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String = "",
    val subtitleEn: String = "",
    val excusedDuringPeriod: Boolean = false,
    val isBuiltIn: Boolean = false
) {
    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) titleBn.ifBlank { titleEn } else titleEn.ifBlank { titleBn }

    fun subtitle(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) subtitleBn.ifBlank { subtitleEn } else subtitleEn.ifBlank { subtitleBn }

    companion object {
        const val MAX_CUSTOM_AMALS = 25

        val defaultList: List<AmalDefinition> = DailyAmalItem.entries.map { it.toDefinition() }

        fun generateCustomId(): String {
            val suffix = (System.currentTimeMillis() % 1_000_000_000L).toString()
            val rand = (1000..9999).random()
            return "custom_${suffix}_$rand"
        }

        fun serializeList(list: List<AmalDefinition>): String {
            val arr = JSONArray()
            list.take(MAX_CUSTOM_AMALS).forEach { item ->
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("titleBn", item.titleBn)
                    put("titleEn", item.titleEn)
                    put("subtitleBn", item.subtitleBn)
                    put("subtitleEn", item.subtitleEn)
                    put("excusedDuringPeriod", item.excusedDuringPeriod)
                    put("isBuiltIn", item.isBuiltIn)
                })
            }
            return arr.toString()
        }

        fun parseList(rawJson: String?): List<AmalDefinition> {
            if (rawJson.isNullOrBlank()) return defaultList
            return runCatching {
                val arr = JSONArray(rawJson)
                val out = mutableListOf<AmalDefinition>()
                val seenIds = mutableSetOf<String>()
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").trim().take(64)
                    if (id.isEmpty() || !seenIds.add(id)) continue
                    val titleBn = obj.optString("titleBn").trim().take(80)
                    val titleEn = obj.optString("titleEn").trim().take(80)
                    if (titleBn.isEmpty() && titleEn.isEmpty()) continue
                    out.add(
                        AmalDefinition(
                            id = id,
                            titleBn = titleBn.ifEmpty { titleEn },
                            titleEn = titleEn.ifEmpty { titleBn },
                            subtitleBn = obj.optString("subtitleBn").trim().take(160),
                            subtitleEn = obj.optString("subtitleEn").trim().take(160),
                            excusedDuringPeriod = obj.optBoolean("excusedDuringPeriod", false),
                            isBuiltIn = obj.optBoolean("isBuiltIn", false)
                        )
                    )
                    if (out.size >= MAX_CUSTOM_AMALS) break
                }
                if (out.isEmpty()) defaultList else out
            }.getOrElse { defaultList }
        }
    }
}

data class AmalDayRecord(
    val dateIso: String,
    val dayOfMonth: Int,
    val weekdayShortEn: String,
    val weekdayShortBn: String,
    val completedPrayerIds: Set<String> = emptySet(),
    val completedAmalIds: Set<String> = emptySet(),
    val isPeriodExcused: Boolean = false,
    val isRamadanDay: Boolean = false,
    val isToday: Boolean = false,
    val amalsCatalog: List<AmalDefinition> = AmalDefinition.defaultList
) {
    val fardCompletedCount: Int
        get() = PrayerName.obligatoryList.count { it.id in completedPrayerIds }

    val applicableAmals: List<AmalDefinition>
        get() = if (isPeriodExcused) {
            amalsCatalog.filter { !it.excusedDuringPeriod }
        } else {
            amalsCatalog
        }

    val completedApplicableAmalsCount: Int
        get() = applicableAmals.count { it.id in completedAmalIds }

    val totalApplicableTasksCount: Int
        get() = if (isPeriodExcused) {
            applicableAmals.size
        } else {
            PrayerName.obligatoryList.size + applicableAmals.size
        }

    val completedApplicableTasksCount: Int
        get() = if (isPeriodExcused) {
            completedApplicableAmalsCount
        } else {
            fardCompletedCount + completedApplicableAmalsCount
        }

    val progressFraction: Float
        get() = if (totalApplicableTasksCount == 0) {
            0f
        } else {
            (completedApplicableTasksCount.toFloat() / totalApplicableTasksCount.toFloat()).coerceIn(0f, 1f)
        }

    val isFullSalahDay: Boolean
        get() = !isPeriodExcused && fardCompletedCount == PrayerName.obligatoryList.size

    fun meetsStreakGoal(minFard: Int, minAmals: Int): Boolean {
        if (isPeriodExcused) return false
        val reqFard = minFard.coerceIn(0, PrayerName.obligatoryList.size)
        val reqAmals = minAmals.coerceIn(0, applicableAmals.size)
        if (reqFard == 0 && reqAmals == 0) {
            return fardCompletedCount >= 1 || completedApplicableAmalsCount >= 1
        }
        return fardCompletedCount >= reqFard && completedApplicableAmalsCount >= reqAmals
    }

    fun weekdayShort(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) weekdayShortBn else weekdayShortEn
}

data class AmalStreakSummary(
    val currentStreakDays: Int = 0,
    val bestStreakDays: Int = 0,
    val protectedExcusedDaysInStreak: Int = 0,
    val isStreakProtectedToday: Boolean = false,
    val excusedRamadanDaysCount: Int = 0,
    val minFardForStreak: Int = 5,
    val minAmalsForStreak: Int = 1,
    val todayMeetsStreakGoal: Boolean = false,
    val recent14Days: List<AmalDayRecord> = emptyList(),
    val todayRecord: AmalDayRecord? = null,
    val amalsCatalog: List<AmalDefinition> = AmalDefinition.defaultList
)

object AmalStreakCalculator {

    private val banglaWeekdays = mapOf(
        Calendar.SATURDAY to "শনি",
        Calendar.SUNDAY to "রবি",
        Calendar.MONDAY to "সোম",
        Calendar.TUESDAY to "মঙ্গল",
        Calendar.WEDNESDAY to "বুধ",
        Calendar.THURSDAY to "বৃহ",
        Calendar.FRIDAY to "শুক্র"
    )

    private val englishWeekdays = mapOf(
        Calendar.SATURDAY to "Sat",
        Calendar.SUNDAY to "Sun",
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri"
    )

    /**
     * Computes 14-day history, current streak, and best streak using configurable bare-minimum
     * thresholds for Fard Salah (0..5) and Daily Amals (0..6).
     * Days marked as Period/Excuse preserve and bridge the streak continuously so women
     * never lose their streak during menstruation (Hayd) or postnatal (Nifas) days.
     */
    fun computeSummary(
        todayIso: String,
        timeZone: TimeZone,
        prayersByDate: Map<String, Set<String>>,
        amalsByDate: Map<String, Set<String>>,
        excuseDaysByDate: Map<String, Boolean>,
        ramadanExcusedDates: Set<String>,
        minFardForStreak: Int = 5,
        minAmalsForStreak: Int = 0,
        amalsCatalog: List<AmalDefinition> = AmalDefinition.defaultList
    ): AmalStreakSummary {
        val activeCatalog = amalsCatalog.ifEmpty { AmalDefinition.defaultList }
        val rawFard = minFardForStreak.coerceIn(0, PrayerName.obligatoryList.size)
        val rawAmals = minAmalsForStreak.coerceIn(0, activeCatalog.size)
        val effectiveMinFard = if (rawFard == 0 && rawAmals == 0) 1 else rawFard
        val effectiveMinAmals = rawAmals

        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { this.timeZone = timeZone }
        val todayCal = Calendar.getInstance(timeZone).apply {
            val parsed = runCatching { isoFmt.parse(todayIso) }.getOrNull()
            if (parsed != null) {
                time = parsed
            }
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val normalizedTodayIso = isoFmt.format(todayCal.time)

        // Build recent 14 days (oldest -> today)
        val recent14 = (-13..0).map { offset ->
            val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val iso = isoFmt.format(cal.time)
            val dow = cal.get(Calendar.DAY_OF_WEEK)
            AmalDayRecord(
                dateIso = iso,
                dayOfMonth = cal.get(Calendar.DAY_OF_MONTH),
                weekdayShortEn = englishWeekdays[dow] ?: "",
                weekdayShortBn = banglaWeekdays[dow] ?: "",
                completedPrayerIds = prayersByDate[iso].orEmpty(),
                completedAmalIds = amalsByDate[iso].orEmpty(),
                isPeriodExcused = excuseDaysByDate[iso] == true,
                isRamadanDay = iso in ramadanExcusedDates,
                isToday = iso == normalizedTodayIso,
                amalsCatalog = activeCatalog
            )
        }

        val todayRec = recent14.lastOrNull()

        fun isExcused(iso: String): Boolean = excuseDaysByDate[iso] == true

        fun meetsDayGoal(iso: String): Boolean {
            if (isExcused(iso)) return false
            val prayerSet = prayersByDate[iso].orEmpty()
            val amalSet = amalsByDate[iso].orEmpty()
            val fardCount = PrayerName.obligatoryList.count { it.id in prayerSet }
            val amalCount = activeCatalog.count { it.id in amalSet }
            return fardCount >= effectiveMinFard && amalCount >= effectiveMinAmals
        }

        // 1. Current Streak (walking backward from today; if today is still in progress, anchor at yesterday)
        val todayMet = meetsDayGoal(normalizedTodayIso)
        val startOffset = if (todayMet || isExcused(normalizedTodayIso)) 0 else -1
        var currentStreak = 0
        var hasSeenQualifyingDayInStreak = false
        var cursorOffset = startOffset

        for (step in 0 until 365) {
            val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, cursorOffset) }
            val iso = isoFmt.format(cal.time)
            when {
                meetsDayGoal(iso) -> {
                    currentStreak += 1
                    hasSeenQualifyingDayInStreak = true
                }
                isExcused(iso) -> {
                    // Bridge excused days seamlessly without breaking streak
                }
                else -> break
            }
            cursorOffset -= 1
        }

        // Recount excused days bridged between today and the oldest qualifying day in the active streak
        val actualProtectedExcused = if (hasSeenQualifyingDayInStreak) {
            var count = 0
            var scan = startOffset
            var remainingQualifying = currentStreak
            while (remainingQualifying > 0 && scan >= startOffset - 365) {
                val cal = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, scan) }
                val iso = isoFmt.format(cal.time)
                when {
                    meetsDayGoal(iso) -> remainingQualifying -= 1
                    isExcused(iso) -> count += 1
                    else -> break
                }
                scan -= 1
            }
            count
        } else if (isExcused(normalizedTodayIso)) {
            1
        } else {
            0
        }

        // 2. Best Streak across all recorded history (earliest recorded date -> today)
        val allRecordedDates = (
            prayersByDate.keys +
                amalsByDate.keys +
                excuseDaysByDate.filterValues { it }.keys
            ).sorted()
        var bestStreak = currentStreak
        if (allRecordedDates.isNotEmpty()) {
            val earliestParsed = runCatching { isoFmt.parse(allRecordedDates.first()) }.getOrNull()
            if (earliestParsed != null) {
                val scanCal = Calendar.getInstance(timeZone).apply {
                    time = earliestParsed
                    set(Calendar.HOUR_OF_DAY, 12)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                var running = 0
                var guard = 0
                while (!scanCal.after(todayCal) && guard < 1500) {
                    val iso = isoFmt.format(scanCal.time)
                    when {
                        meetsDayGoal(iso) -> {
                            running += 1
                            if (running > bestStreak) bestStreak = running
                        }
                        isExcused(iso) -> {
                            // Keep running streak alive across excused period days
                        }
                        else -> {
                            running = 0
                        }
                    }
                    scanCal.add(Calendar.DAY_OF_YEAR, 1)
                    guard += 1
                }
            }
        }

        return AmalStreakSummary(
            currentStreakDays = currentStreak,
            bestStreakDays = bestStreak,
            protectedExcusedDaysInStreak = actualProtectedExcused,
            isStreakProtectedToday = isExcused(normalizedTodayIso),
            excusedRamadanDaysCount = ramadanExcusedDates.count { excuseDaysByDate[it] == true },
            minFardForStreak = effectiveMinFard,
            minAmalsForStreak = effectiveMinAmals,
            todayMeetsStreakGoal = todayMet,
            recent14Days = recent14,
            todayRecord = todayRec,
            amalsCatalog = activeCatalog
        )
    }
}
