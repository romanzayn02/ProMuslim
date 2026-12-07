package com.example.domain.calculator

import com.example.domain.model.AsrMadhab
import com.example.domain.model.BanglaCalendarDate
import com.example.domain.model.CalculationMethod
import com.example.domain.model.CityLocation
import com.example.domain.model.DailyPrayerSchedule
import com.example.domain.model.ForbiddenTimeSlot
import com.example.domain.model.HighLatitudeRule
import com.example.domain.model.HijriDateComponents
import com.example.domain.model.NaflWaqtSlot
import com.example.domain.model.ObligatoryWaqtCardModel
import com.example.domain.model.PrayerName
import com.example.domain.model.RamadanDayScheduleItem
import com.example.domain.model.WaqtMinuteOffsets
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

data class SolarDayTimings(
    val prayerTimings24h: Map<PrayerName, String>,
    val zawalStart24h: String
)

/**
 * Multi-Pass Iterative Astronomical Solar Prayer Time Engine,
 * Start-to-End Waqt Calculator, Forbidden/Makruh Window Engine,
 * Official Revised Bangladesh Bangla Ponjika (বঙ্গাব্দ), Hijri & Ramadan Engine,
 * and Geodesic Qibla Calculator.
 */
object SolarPrayerCalculator {

    const val KAABA_LATITUDE = 21.422487
    const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088
    private const val MINUTE_MS = 60_000L
    private const val DAY_MS = 24L * 3_600_000L

    private val hijriMonthsEn = listOf(
        "Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani",
        "Jumada al-Ula", "Jumada al-Akhirah", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhu al-Qi'dah", "Dhu al-Hijjah"
    )

    private val hijriMonthsBn = listOf(
        "মুহাররম", "সফর", "রবিউল আউয়াল", "রবিউস সানি",
        "জমাদিউল আউয়াল", "জমাদিউস সানি", "রজব", "শাবান",
        "রমজান", "শাওয়াল", "যিলকদ", "যিলহজ"
    )

    private val banglaMonthsBn = listOf(
        "বৈশাখ", "জ্যৈষ্ঠ", "আষাঢ়", "শ্রাবণ", "ভাদ্র", "আশ্বিন",
        "কার্তিক", "অগ্রহায়ণ", "পৌষ", "মাঘ", "ফাল্গুন", "চৈত্র"
    )

    private val banglaMonthsEn = listOf(
        "Boishakh", "Joishtho", "Asharh", "Shrabon", "Bhadro", "Ashwin",
        "Kartik", "Ogrohayon", "Poush", "Magh", "Falgun", "Choitro"
    )

    private val banglaSeasonsBn = listOf(
        "গ্রীষ্মকাল", "বর্ষাকাল", "শরৎকাল", "হেমন্তকাল", "শীতকাল", "বসন্তকাল"
    )

    private val banglaSeasonsEn = listOf(
        "Summer", "Monsoon", "Autumn", "Late Autumn", "Winter", "Spring"
    )

    /**
     * High-precision iterative solar timing calculation evaluating solar declination and
     * equation of time at the exact local hour of each solar event, plus horizon elevation dip
     * and Fiqh-safe precautionary minute rounding (floor for Fajr/Sunrise/Zawal-Start, ceil for Dhuhr/Asr/Maghrib/Isha).
     */
    fun calculateSolarDayTimings(
        year: Int,
        month1Based: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        timeZoneOffsetHours: Double,
        method: CalculationMethod,
        madhab: AsrMadhab = AsrMadhab.HANAFI,
        highLatRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
        customFajrAngle: Double = 18.0,
        customIshaAngle: Double = 18.0,
        altitudeMeters: Double = 0.0
    ): SolarDayTimings {
        val jd0 = julianDay(year, month1Based, day)

        fun sunAtLocalHour(localHour: Double): Pair<Double, Double> {
            val utcDays = (localHour - timeZoneOffsetHours) / 24.0
            return sunPosition(jd0 + utcDays)
        }

        // 1. Iterative Solar Transit (Noon / Istiwa)
        var solarNoonHours = 12.0 + timeZoneOffsetHours - longitude / 15.0
        repeat(2) {
            val (_, eqTime) = sunAtLocalHour(solarNoonHours)
            solarNoonHours = fixHour(12.0 + timeZoneOffsetHours - longitude / 15.0 - eqTime)
        }

        // Horizon dip due to observer altitude above sea level
        val elevationDipDeg = 0.0347 * sqrt(altitudeMeters.coerceAtLeast(0.0))
        val sunriseHorizonDeg = 0.8333 + elevationDipDeg

        // 2. Iterative Sunrise & Sunset
        var sunriseHours = solarNoonHours - 6.0
        repeat(2) {
            val (decl, eqT) = sunAtLocalHour(sunriseHours)
            val noonAtEvent = 12.0 + timeZoneOffsetHours - longitude / 15.0 - eqT
            val offset = hourAngleForElevation(-sunriseHorizonDeg, latitude, decl)
            sunriseHours = fixHour(noonAtEvent - offset)
        }

        var sunsetHours = solarNoonHours + 6.0
        repeat(2) {
            val (decl, eqT) = sunAtLocalHour(sunsetHours)
            val noonAtEvent = 12.0 + timeZoneOffsetHours - longitude / 15.0 - eqT
            val offset = hourAngleForElevation(-sunriseHorizonDeg, latitude, decl)
            sunsetHours = fixHour(noonAtEvent + offset)
        }

        val nightDurationHours = fixHour(sunriseHours - sunsetHours + 24.0)

        val effectiveFajrAngle = if (method == CalculationMethod.CUSTOM) customFajrAngle else method.fajrAngle
        val effectiveIshaAngle = if (method == CalculationMethod.CUSTOM) customIshaAngle else method.ishaAngle

        // 3. Iterative Fajr
        val maxFajrPortion = nightPortion(highLatRule, effectiveFajrAngle) * nightDurationHours
        var fajrEst = sunriseHours - 1.5
        var safeFajrHours = fixHour(sunriseHours - maxFajrPortion)
        repeat(2) {
            val (decl, eqT) = sunAtLocalHour(fajrEst)
            val noonAtEvent = 12.0 + timeZoneOffsetHours - longitude / 15.0 - eqT
            val sunriseOffset = hourAngleForElevation(-sunriseHorizonDeg, latitude, decl)
            val rawFajrOffset = hourAngleForElevationOrNull(-effectiveFajrAngle, latitude, decl)
            safeFajrHours = if (rawFajrOffset != null && (rawFajrOffset - sunriseOffset) <= maxFajrPortion) {
                fixHour(noonAtEvent - rawFajrOffset)
            } else {
                fixHour(sunriseHours - maxFajrPortion)
            }
            fajrEst = safeFajrHours
        }

        // 4. Iterative Asr (Hanafi 2x / Standard 1x shadow)
        val shadowFactor = madhab.shadowFactor
        var asrHours = solarNoonHours + 3.5
        repeat(2) {
            val (decl, eqT) = sunAtLocalHour(asrHours)
            val noonAtEvent = 12.0 + timeZoneOffsetHours - longitude / 15.0 - eqT
            val asrAltRad = atan(1.0 / (shadowFactor + tan(degToRad(abs(latitude - decl)))))
            val asrAltDeg = radToDeg(asrAltRad)
            val asrOffset = hourAngleForElevation(asrAltDeg, latitude, decl)
            asrHours = fixHour(noonAtEvent + asrOffset)
        }

        // 5. Iterative Isha
        val safeIshaHours = if (method.ishaFixedMinutes != null && method != CalculationMethod.CUSTOM) {
            fixHour(sunsetHours + method.ishaFixedMinutes / 60.0)
        } else {
            val maxIshaPortion = nightPortion(highLatRule, effectiveIshaAngle) * nightDurationHours
            var ishaEst = sunsetHours + 1.5
            var computedIsha = fixHour(sunsetHours + maxIshaPortion)
            repeat(2) {
                val (decl, eqT) = sunAtLocalHour(ishaEst)
                val noonAtEvent = 12.0 + timeZoneOffsetHours - longitude / 15.0 - eqT
                val sunsetOffset = hourAngleForElevation(-sunriseHorizonDeg, latitude, decl)
                val rawIshaOffset = hourAngleForElevationOrNull(-effectiveIshaAngle, latitude, decl)
                computedIsha = if (rawIshaOffset != null && (rawIshaOffset - sunsetOffset) <= maxIshaPortion) {
                    fixHour(noonAtEvent + rawIshaOffset)
                } else {
                    fixHour(sunsetHours + maxIshaPortion)
                }
                ishaEst = computedIsha
            }
            computedIsha
        }

        val zawalStartHours = fixHour(solarNoonHours - method.zawalPreTransitMinutes / 60.0)
        val dhuhrStartHours = fixHour(solarNoonHours + method.dhuhrPostTransitMinutes / 60.0)
        val maghribStartHours = fixHour(sunsetHours + method.maghribPostSunsetMinutes / 60.0)

        return if (method.useFiqhPrecautionaryRounding) {
            SolarDayTimings(
                prayerTimings24h = mapOf(
                    PrayerName.FAJR to hoursTo24hFloor(safeFajrHours),
                    PrayerName.SUNRISE to hoursTo24hFloor(sunriseHours),
                    PrayerName.DHUHR to hoursTo24hCeil(dhuhrStartHours),
                    PrayerName.ASR to hoursTo24hCeil(asrHours),
                    PrayerName.MAGHRIB to hoursTo24hCeil(maghribStartHours),
                    PrayerName.ISHA to hoursTo24hCeil(safeIshaHours)
                ),
                zawalStart24h = hoursTo24hFloor(zawalStartHours)
            )
        } else {
            SolarDayTimings(
                prayerTimings24h = mapOf(
                    PrayerName.FAJR to hoursTo24hString(safeFajrHours),
                    PrayerName.SUNRISE to hoursTo24hString(sunriseHours),
                    PrayerName.DHUHR to hoursTo24hString(dhuhrStartHours),
                    PrayerName.ASR to hoursTo24hString(asrHours),
                    PrayerName.MAGHRIB to hoursTo24hString(maghribStartHours),
                    PrayerName.ISHA to hoursTo24hString(safeIshaHours)
                ),
                zawalStart24h = hoursTo24hString(zawalStartHours)
            )
        }
    }

    fun calculateDailyTimings24h(
        year: Int,
        month1Based: Int,
        day: Int,
        latitude: Double,
        longitude: Double,
        timeZoneOffsetHours: Double,
        method: CalculationMethod,
        madhab: AsrMadhab = AsrMadhab.HANAFI,
        highLatRule: HighLatitudeRule = HighLatitudeRule.ANGLE_BASED,
        customFajrAngle: Double = 18.0,
        customIshaAngle: Double = 18.0,
        altitudeMeters: Double = 0.0
    ): Map<PrayerName, String> = calculateSolarDayTimings(
        year = year,
        month1Based = month1Based,
        day = day,
        latitude = latitude,
        longitude = longitude,
        timeZoneOffsetHours = timeZoneOffsetHours,
        method = method,
        madhab = madhab,
        highLatRule = highLatRule,
        customFajrAngle = customFajrAngle,
        customIshaAngle = customIshaAngle,
        altitudeMeters = altitudeMeters
    ).prayerTimings24h

    /**
     * Builds the complete daily prayer schedule for either Today (live countdowns & active highlights)
     * or any user-selected date from the Calendar (past/future inspection, including Ramadan).
     */
    fun buildFullDailySchedule(
        nowCal: Calendar,
        nowMillis: Long,
        dateIso: String,
        gregorianReadable: String,
        hijriReadable: String,
        location: CityLocation,
        method: CalculationMethod,
        madhab: AsrMadhab,
        rawTimings24h: Map<PrayerName, String>,
        offsets: WaqtMinuteOffsets,
        sahriWarningMinutes: Int,
        forbiddenBufferMinutes: Int,
        use24HourFormat: Boolean,
        completedIds: Set<String>,
        isLive: Boolean,
        hijriDayOffset: Int = 0,
        isViewingToday: Boolean = true,
        prevDayTimings24h: Map<PrayerName, String>? = null,
        nextDayTimings24h: Map<PrayerName, String>? = null,
        rawZawalStart24h: String? = null,
        onlyProperSalahTimes: Boolean = false
    ): DailyPrayerSchedule {
        fun epochOnDay(dayCal: Calendar, map: Map<PrayerName, String>, prayer: PrayerName): Long {
            val raw = map[prayer] ?: "00:00"
            val offsetMs = offsets.forPrayer(prayer) * MINUTE_MS
            return parseTimeTodayMillis(dayCal, raw) + offsetMs
        }

        val fajrStart = epochOnDay(nowCal, rawTimings24h, PrayerName.FAJR)
        val sunriseStart = epochOnDay(nowCal, rawTimings24h, PrayerName.SUNRISE)
        val dhuhrStart = epochOnDay(nowCal, rawTimings24h, PrayerName.DHUHR)
        val asrStart = epochOnDay(nowCal, rawTimings24h, PrayerName.ASR)
        val maghribStart = epochOnDay(nowCal, rawTimings24h, PrayerName.MAGHRIB)
        val ishaStart = epochOnDay(nowCal, rawTimings24h, PrayerName.ISHA)

        val prevCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
        val nextCal = (nowCal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, 1) }

        // Keep the displayed 24-hour cycle cohesive with yesterday's/today's/tomorrow's actual solar day timings
        val nextFajrStart = epochOnDay(nextCal, nextDayTimings24h ?: rawTimings24h, PrayerName.FAJR)
        val prevIshaStart = epochOnDay(prevCal, prevDayTimings24h ?: rawTimings24h, PrayerName.ISHA)
        val prevMaghribStart = epochOnDay(prevCal, prevDayTimings24h ?: rawTimings24h, PrayerName.MAGHRIB)

        val forbMins = forbiddenBufferMinutes.coerceIn(10, 23)
        // Sunrise forbidden runs [sunriseStart, sunriseForbiddenBoundary)
        val sunriseForbiddenBoundary = sunriseStart + forbMins * MINUTE_MS
        val sunriseForbiddenDisplayEnd = sunriseForbiddenBoundary - MINUTE_MS

        // Zawal forbidden runs [zawalStart, dhuhrStart)
        val computedZawalStart = if (!rawZawalStart24h.isNullOrBlank()) {
            (parseTimeTodayMillis(nowCal, rawZawalStart24h) + offsets.dhuhr * MINUTE_MS)
                .coerceAtMost(dhuhrStart - 4L * MINUTE_MS)
        } else {
            dhuhrStart - 8L * MINUTE_MS
        }
        val zawalStart = computedZawalStart
        val zawalDisplayEnd = dhuhrStart - MINUTE_MS

        // Sunset forbidden & Asr Makruh runs [sunsetForbiddenStart, maghribStart)
        val sunsetForbiddenStart = maghribStart - forbMins * MINUTE_MS
        val sunsetForbiddenDisplayEnd = maghribStart - MINUTE_MS

        val isPreDawn = isViewingToday && nowMillis < fajrStart
        val effectiveIshaStart = if (isPreDawn) prevIshaStart else ishaStart
        val effectiveNextFajrStart = if (isPreDawn) fajrStart else nextFajrStart
        val effectiveSunsetForNight = if (isPreDawn) prevMaghribStart else maghribStart

        val activeNightDuration = (effectiveNextFajrStart - effectiveSunsetForNight).coerceAtLeast(MINUTE_MS)
        val rawMidnightMillis = effectiveSunsetForNight + activeNightDuration / 2L
        val effectiveMidnight = ((rawMidnightMillis + 30_000L) / MINUTE_MS) * MINUTE_MS
        val rawTahajjudStart = effectiveSunsetForNight + (activeNightDuration * 2L) / 3L
        val effectiveTahajjudStart = ((rawTahajjudStart + 30_000L) / MINUTE_MS) * MINUTE_MS

        fun fmt(millis: Long): String = formatEpochTime(nowCal.timeZone, millis, use24HourFormat)

        val sahriEndMillis = fajrStart - (sahriWarningMinutes.coerceIn(0, 10) * MINUTE_MS)
        val iftarStartMillis = maghribStart

        // Non-overlapping displayed end minutes for full waqts (each ends 1 minute before next begins)
        val fajrDisplayEnd = sunriseStart - MINUTE_MS
        val dhuhrDisplayEnd = asrStart - MINUTE_MS
        val asrProperDisplayEnd = sunsetForbiddenStart - MINUTE_MS
        val asrFullDisplayEnd = maghribStart - MINUTE_MS
        val maghribDisplayEnd = ishaStart - MINUTE_MS
        val ishaProperDisplayEnd = effectiveMidnight - MINUTE_MS
        val ishaFullDisplayEnd = effectiveNextFajrStart - MINUTE_MS

        val asrDisplayedEndStr = if (onlyProperSalahTimes) fmt(asrProperDisplayEnd) else fmt(asrFullDisplayEnd)
        val ishaDisplayedEndStr = if (onlyProperSalahTimes) fmt(ishaProperDisplayEnd) else fmt(ishaFullDisplayEnd)

        val asrMakruhWindowStr = "${fmt(sunsetForbiddenStart)} – ${fmt(asrFullDisplayEnd)}"
        val ishaMakruhWindowStr = "${fmt(effectiveMidnight)} – ${fmt(ishaFullDisplayEnd)}"

        fun progressIn(start: Long, endExclusive: Long): Float {
            if (!isViewingToday || nowMillis !in start until endExclusive || endExclusive <= start) return 0f
            return ((nowMillis - start).toFloat() / (endExclusive - start).toFloat()).coerceIn(0f, 1f)
        }

        val hijriComp = calculateHijriComponents(nowCal, hijriDayOffset)
        val banglaDate = calculateBanglaDate(nowCal)
        val daysToRamadan = daysUntilNextRamadan(nowCal, hijriDayOffset)
        val compactDateEn = SimpleDateFormat("d MMM yyyy", Locale.US).apply {
            timeZone = nowCal.timeZone
        }.format(nowCal.time)
        val compactDateBn = localizeShortGregorianBn(compactDateEn)

        val forbiddenSlots = listOf(
            ForbiddenTimeSlot(
                id = "SUNRISE",
                titleBn = "সূর্যোদয়ের নিষিদ্ধ সময়",
                titleEn = "Sunrise Forbidden Window",
                startFormatted = fmt(sunriseStart),
                endFormatted = fmt(sunriseForbiddenDisplayEnd),
                reasonBn = "সূর্য ওঠা শুরু হওয়া থেকে সম্পূর্ণ উঁচুতে ওঠা পর্যন্ত ($forbMins মিনিট) যেকোনো ফরজ, কাজা বা নফল নামাজ পড়া নিষিদ্ধ।",
                reasonEn = "All prayers (Fard, Qada, Nafl) are strictly prohibited from sunrise until the sun rises clear of the horizon ($forbMins mins).",
                startMillis = sunriseStart,
                endMillis = sunriseForbiddenBoundary,
                isActiveNow = isViewingToday && nowMillis in sunriseStart until sunriseForbiddenBoundary
            ),
            ForbiddenTimeSlot(
                id = "ZAWAL",
                titleBn = "দ্বিপ্রহর / যাওয়ালের নিষিদ্ধ সময়",
                titleEn = "Midday Zenith (Zawal) Forbidden Window",
                startFormatted = fmt(zawalStart),
                endFormatted = fmt(zawalDisplayEnd),
                reasonBn = "ঠিক দ্বিপ্রহরে সূর্য মধ্য আকাশে স্থির থাকা থেকে পশ্চিম দিকে ঢলে পড়ার আগ পর্যন্ত সকল নামাজ নিষিদ্ধ।",
                reasonEn = "All prayers are prohibited while the sun is directly at its zenith (Istiwa) right before Dhuhr begins.",
                startMillis = zawalStart,
                endMillis = dhuhrStart,
                isActiveNow = isViewingToday && nowMillis in zawalStart until dhuhrStart
            ),
            ForbiddenTimeSlot(
                id = "SUNSET",
                titleBn = "সূর্যাস্তের মাকরূহ তাহরীমী / নিষিদ্ধ সময়",
                titleEn = "Sunset Forbidden & Asr Makruh Window",
                startFormatted = fmt(sunsetForbiddenStart),
                endFormatted = fmt(sunsetForbiddenDisplayEnd),
                reasonBn = "সূর্যাস্তের পূর্বের $forbMins মিনিট সকল নফল ও কাজা নামাজ নিষিদ্ধ। কেবল ওই দিনের আসরের ফরজ বাকি থাকলে মাকরূহ সহকারে আদায় করা যাবে।",
                reasonEn = "During the last $forbMins mins before sunset, all Nafl & Qada prayers are forbidden. Only today's unprayed Asr Fard may still be offered (with Makruh dislike).",
                startMillis = sunsetForbiddenStart,
                endMillis = maghribStart,
                isActiveNow = isViewingToday && nowMillis in sunsetForbiddenStart until maghribStart
            )
        )

        val asrEndBoundaryForCard = if (onlyProperSalahTimes) sunsetForbiddenStart else maghribStart
        val ishaEndBoundaryForCard = if (onlyProperSalahTimes) effectiveMidnight else effectiveNextFajrStart

        val rawObligatory = listOf(
            ObligatoryWaqtCardModel(
                prayer = PrayerName.FAJR,
                startFormatted = fmt(fajrStart),
                endFormatted = fmt(fajrDisplayEnd),
                fullEndFormatted = fmt(fajrDisplayEnd),
                preferredEndFormatted = null,
                makruhWindowFormatted = null,
                waqtSummaryBn = "সুবহে সাদিক থেকে সূর্যোদয়ের পূর্ব পর্যন্ত",
                waqtSummaryEn = "From true dawn until before Sunrise",
                makruhNoteBn = "ফজরের ফরজ আদায়ের পর সূর্যোদয়ের নিষিদ্ধ সময় শেষ হওয়া (${fmt(sunriseForbiddenBoundary)}) পর্যন্ত নফল নামাজ পড়া যাবে না।",
                makruhNoteEn = "No Nafl prayers after Fajr Fard until Sunrise clears (${fmt(sunriseForbiddenBoundary)}).",
                startMillis = fajrStart,
                endMillis = sunriseStart,
                isRunningNow = isViewingToday && nowMillis in fajrStart until sunriseStart,
                isCompleted = PrayerName.FAJR.id in completedIds,
                progressFraction = progressIn(fajrStart, sunriseStart)
            ),
            ObligatoryWaqtCardModel(
                prayer = PrayerName.DHUHR,
                startFormatted = fmt(dhuhrStart),
                endFormatted = fmt(dhuhrDisplayEnd),
                fullEndFormatted = fmt(dhuhrDisplayEnd),
                preferredEndFormatted = null,
                makruhWindowFormatted = null,
                waqtSummaryBn = "যাওয়াল শেষ হওয়ার পর থেকে আসরের পূর্ব পর্যন্ত",
                waqtSummaryEn = "After Zawal until before Asr",
                makruhNoteBn = "যোহরের ঠিক আগে যাওয়ালের সময় (${fmt(zawalStart)} – ${fmt(zawalDisplayEnd)}) নামাজ নিষিদ্ধ।",
                makruhNoteEn = "Directly before Dhuhr (${fmt(zawalStart)} – ${fmt(zawalDisplayEnd)}) is Zawal forbidden time.",
                startMillis = dhuhrStart,
                endMillis = asrStart,
                isRunningNow = isViewingToday && nowMillis in dhuhrStart until asrStart,
                isCompleted = PrayerName.DHUHR.id in completedIds,
                progressFraction = progressIn(dhuhrStart, asrStart)
            ),
            ObligatoryWaqtCardModel(
                prayer = PrayerName.ASR,
                startFormatted = fmt(asrStart),
                endFormatted = asrDisplayedEndStr,
                fullEndFormatted = fmt(asrFullDisplayEnd),
                preferredEndFormatted = fmt(asrProperDisplayEnd),
                makruhWindowFormatted = asrMakruhWindowStr,
                waqtSummaryBn = "উত্তম সময় শেষ ${fmt(asrProperDisplayEnd)} • মাকরূহ $asrMakruhWindowStr",
                waqtSummaryEn = "Proper until ${fmt(asrProperDisplayEnd)} • Makruh $asrMakruhWindowStr",
                makruhNoteBn = "${fmt(sunsetForbiddenStart)} থেকে ${fmt(asrFullDisplayEnd)} পর্যন্ত বিনা ওজরে আসর বিলম্ব করা মাকরূহ তাহরীমী।",
                makruhNoteEn = "Delaying Asr into $asrMakruhWindowStr without valid excuse is Makruh Tahrimi.",
                startMillis = asrStart,
                endMillis = asrEndBoundaryForCard,
                makruhStartMillis = sunsetForbiddenStart,
                isRunningNow = isViewingToday && nowMillis in asrStart until maghribStart,
                isInMakruhNow = isViewingToday && nowMillis in sunsetForbiddenStart until maghribStart,
                onlyProperModeActive = onlyProperSalahTimes,
                isCompleted = PrayerName.ASR.id in completedIds,
                progressFraction = progressIn(asrStart, asrEndBoundaryForCard)
            ),
            ObligatoryWaqtCardModel(
                prayer = PrayerName.MAGHRIB,
                startFormatted = fmt(maghribStart),
                endFormatted = fmt(maghribDisplayEnd),
                fullEndFormatted = fmt(maghribDisplayEnd),
                preferredEndFormatted = null,
                makruhWindowFormatted = null,
                waqtSummaryBn = "সূর্যাস্তের পর থেকে ইশার পূর্ব পর্যন্ত",
                waqtSummaryEn = "From Sunset until before Isha",
                makruhNoteBn = "বিনা কারণে আকাশে ঘন তারকা ফুটে ওঠা পর্যন্ত মাগরিব বিলম্ব করা মাকরূহ।",
                makruhNoteEn = "Delaying Maghrib unnecessarily until stars appear densely is Makruh.",
                startMillis = maghribStart,
                endMillis = ishaStart,
                isRunningNow = isViewingToday && nowMillis in maghribStart until ishaStart,
                isCompleted = PrayerName.MAGHRIB.id in completedIds,
                progressFraction = progressIn(maghribStart, ishaStart)
            ),
            ObligatoryWaqtCardModel(
                prayer = PrayerName.ISHA,
                startFormatted = fmt(effectiveIshaStart),
                endFormatted = ishaDisplayedEndStr,
                fullEndFormatted = fmt(ishaFullDisplayEnd),
                preferredEndFormatted = fmt(ishaProperDisplayEnd),
                makruhWindowFormatted = ishaMakruhWindowStr,
                waqtSummaryBn = "উত্তম সময় শেষ ${fmt(ishaProperDisplayEnd)} • মাকরূহ $ishaMakruhWindowStr",
                waqtSummaryEn = "Proper until ${fmt(ishaProperDisplayEnd)} • Makruh $ishaMakruhWindowStr",
                makruhNoteBn = "শরয়ী মধ্যরাত (${fmt(effectiveMidnight)}) থেকে ${fmt(ishaFullDisplayEnd)} পর্যন্ত বিনা কারণে ইশা বিলম্ব করা মাকরূহ।",
                makruhNoteEn = "Delaying Isha into $ishaMakruhWindowStr (past Islamic Midnight) without valid reason is Makruh.",
                startMillis = effectiveIshaStart,
                endMillis = ishaEndBoundaryForCard,
                makruhStartMillis = effectiveMidnight,
                isRunningNow = isViewingToday && nowMillis in effectiveIshaStart until effectiveNextFajrStart,
                isInMakruhNow = isViewingToday && nowMillis in effectiveMidnight until effectiveNextFajrStart,
                onlyProperModeActive = onlyProperSalahTimes,
                isCompleted = PrayerName.ISHA.id in completedIds,
                progressFraction = progressIn(effectiveIshaStart, ishaEndBoundaryForCard)
            )
        )

        val nextObligatoryPrayerName: PrayerName = when {
            nowMillis < fajrStart -> PrayerName.FAJR
            nowMillis < dhuhrStart -> PrayerName.DHUHR
            nowMillis < asrStart -> PrayerName.ASR
            nowMillis < maghribStart -> PrayerName.MAGHRIB
            nowMillis < ishaStart -> PrayerName.ISHA
            else -> PrayerName.FAJR
        }

        val markedObligatory = rawObligatory.map { card ->
            card.copy(
                isNextUpcoming = isViewingToday && !card.isRunningNow && card.prayer == nextObligatoryPrayerName
            )
        }

        val ishraqStart = sunriseForbiddenBoundary
        val ishraqEnd = (sunriseStart + 110L * MINUTE_MS).coerceAtMost(zawalStart)
        val chashtStart = ishraqStart
        val chashtDisplayEnd = zawalStart - MINUTE_MS
        val awwabinStart = maghribStart + 12L * MINUTE_MS
        val awwabinDisplayEnd = maghribDisplayEnd

        val baseNaflSlots = mutableListOf(
            NaflWaqtSlot(
                id = "ISHRAQ",
                titleBn = "ইশরাক",
                titleEn = "Ishraq",
                arabicTitle = "الإشراق",
                startFormatted = fmt(ishraqStart),
                endFormatted = fmt(ishraqEnd - MINUTE_MS),
                noteBn = "সূর্যোদয়ের নিষিদ্ধ সময় শেষ হওয়ার পর ২–৪ রাকাত নফল নামাজ",
                noteEn = "2–4 Rakats voluntary prayer shortly after Sunrise clears",
                startMillis = ishraqStart,
                endMillis = ishraqEnd,
                isActiveNow = isViewingToday && nowMillis in ishraqStart until ishraqEnd
            ),
            NaflWaqtSlot(
                id = "CHASHT_DUHA",
                titleBn = "চাশত / সালাতুদ দুহা",
                titleEn = "Chasht (Salatul Duha)",
                arabicTitle = "صلاة الضحى",
                startFormatted = fmt(chashtStart),
                endFormatted = fmt(chashtDisplayEnd),
                noteBn = "সকাল থেকে দ্বিপ্রহরের (যাওয়াল) আগ পর্যন্ত ২–৮ রাকাত সালাতুদ দুহা",
                noteEn = "Forenoon voluntary prayer extending until just before Zawal",
                startMillis = chashtStart,
                endMillis = zawalStart,
                isActiveNow = isViewingToday && nowMillis in chashtStart until zawalStart
            ),
            NaflWaqtSlot(
                id = "AWWABIN",
                titleBn = "আওয়াবীন",
                titleEn = "Awwabin",
                arabicTitle = "صلاة الأوابين",
                startFormatted = fmt(awwabinStart),
                endFormatted = fmt(awwabinDisplayEnd),
                noteBn = "মাগরিবের ফরজ ও সুন্নতের পর ইশার পূর্ব পর্যন্ত ৬ রাকাত নফল",
                noteEn = "Voluntary prayer offered after Maghrib until Isha begins",
                startMillis = awwabinStart,
                endMillis = ishaStart,
                isActiveNow = isViewingToday && nowMillis in awwabinStart until ishaStart
            )
        )

        if (hijriComp.isRamadan) {
            val tarawihStart = effectiveIshaStart + 20L * MINUTE_MS
            baseNaflSlots.add(
                NaflWaqtSlot(
                    id = "TARAWIH",
                    titleBn = "তারাবীহ (মাহে রমজান)",
                    titleEn = "Salatul Tarawih (Ramadan)",
                    arabicTitle = "صلاة التراويح",
                    startFormatted = fmt(tarawihStart),
                    endFormatted = fmt(ishaFullDisplayEnd),
                    noteBn = "ইশার ফরজ ও সুন্নত নামাজের পর সুন্নতে মুআক্কাদা তারাবীহ নামাজ",
                    noteEn = "Emphasized Sunnah night prayer offered after Isha Fard & Sunnah during Ramadan",
                    startMillis = tarawihStart,
                    endMillis = effectiveNextFajrStart,
                    isActiveNow = isViewingToday && nowMillis in tarawihStart until effectiveNextFajrStart
                )
            )
        }

        baseNaflSlots.add(
            NaflWaqtSlot(
                id = "TAHAJJUD",
                titleBn = "তাহাজ্জুদ (শেষ তৃতীয়াংশ)",
                titleEn = "Tahajjud (Last Third)",
                arabicTitle = "التهجد",
                startFormatted = fmt(effectiveTahajjudStart),
                endFormatted = fmt(ishaFullDisplayEnd),
                noteBn = "রাতের শেষ তৃতীয়াংশে দোয়া কবুলের শ্রেষ্ঠ সময় (সুবহে সাদিকের আগ পর্যন্ত)",
                noteEn = "Blessed last third of the night until true dawn (Fajr)",
                startMillis = effectiveTahajjudStart,
                endMillis = effectiveNextFajrStart,
                isActiveNow = isViewingToday && nowMillis in effectiveTahajjudStart until effectiveNextFajrStart
            )
        )

        val activeForbidden = forbiddenSlots.firstOrNull { it.isActiveNow }
        val activeWaqt = markedObligatory.firstOrNull { it.isRunningNow }

        val heroTitleBn: String
        val heroTitleEn: String
        val heroSubBn: String
        val heroSubEn: String
        val countdownTarget: Long
        val heroProgress: Float
        var activeMakruhBannerBn: String? = null
        var activeMakruhBannerEn: String? = null

        if (!isViewingToday) {
            heroTitleBn = if (hijriComp.isRamadan) {
                "রমজান রোজা #${hijriComp.day} • $compactDateBn"
            } else {
                "নির্বাচিত তারিখ: $compactDateBn"
            }
            heroTitleEn = if (hijriComp.isRamadan) {
                "Ramadan Fast #${hijriComp.day} • $compactDateEn"
            } else {
                "Selected Date: $compactDateEn"
            }
            heroSubBn = "${hijriComp.formattedBn()} • ফজর ${fmt(fajrStart)} • মাগরিব ${fmt(maghribStart)}"
            heroSubEn = "${hijriComp.formattedEn()} • Fajr ${fmt(fajrStart)} • Maghrib ${fmt(maghribStart)}"
            countdownTarget = nowMillis
            heroProgress = 1f
        } else {
            when {
                activeForbidden != null && activeForbidden.id != "SUNSET" -> {
                    heroTitleBn = activeForbidden.titleBn
                    heroTitleEn = activeForbidden.titleEn
                    heroSubBn = "এখন নামাজ পড়া নিষিদ্ধ • শেষ হবে ${fmt(activeForbidden.endMillis)}"
                    heroSubEn = "Prayer prohibited now • Ends at ${fmt(activeForbidden.endMillis)}"
                    countdownTarget = activeForbidden.endMillis
                    heroProgress = progressIn(activeForbidden.startMillis, activeForbidden.endMillis)
                }

                activeWaqt != null -> {
                    when (activeWaqt.prayer) {
                        PrayerName.ASR -> {
                            heroTitleBn = "আসর"
                            heroTitleEn = "Asr"
                            if (activeWaqt.isInMakruhNow) {
                                heroSubBn = "মাকরূহ সময়: $asrMakruhWindowStr • মাগরিব ${fmt(maghribStart)}"
                                heroSubEn = "Makruh: $asrMakruhWindowStr • Maghrib ${fmt(maghribStart)}"
                                activeMakruhBannerBn = "সতর্কতা: এখন আসরের মাকরূহ সময় চলছে ($asrMakruhWindowStr)"
                                activeMakruhBannerEn = "Warning: Asr Makruh time is running ($asrMakruhWindowStr)"
                                countdownTarget = maghribStart
                                heroProgress = progressIn(sunsetForbiddenStart, maghribStart)
                            } else {
                                heroSubBn = "${activeWaqt.startFormatted} – ${activeWaqt.endFormatted}"
                                heroSubEn = "${activeWaqt.startFormatted} – ${activeWaqt.endFormatted}"
                                activeMakruhBannerBn = "উত্তম সময় শেষ ${fmt(asrProperDisplayEnd)} • মাকরূহ: $asrMakruhWindowStr"
                                activeMakruhBannerEn = "Proper ends ${fmt(asrProperDisplayEnd)} • Makruh: $asrMakruhWindowStr"
                                countdownTarget = if (onlyProperSalahTimes) sunsetForbiddenStart else maghribStart
                                heroProgress = if (onlyProperSalahTimes) {
                                    progressIn(asrStart, sunsetForbiddenStart)
                                } else {
                                    progressIn(asrStart, maghribStart)
                                }
                            }
                        }

                        PrayerName.ISHA -> {
                            heroTitleBn = "ইশা"
                            heroTitleEn = "Isha"
                            if (activeWaqt.isInMakruhNow) {
                                heroSubBn = "মাকরূহ সময়: $ishaMakruhWindowStr"
                                heroSubEn = "Makruh: $ishaMakruhWindowStr"
                                activeMakruhBannerBn = "সতর্কতা: মধ্যরাতের পর ইশার মাকরূহ সময় চলছে ($ishaMakruhWindowStr)"
                                activeMakruhBannerEn = "Warning: Post-midnight Isha Makruh time active ($ishaMakruhWindowStr)"
                                countdownTarget = effectiveNextFajrStart
                                heroProgress = progressIn(effectiveMidnight, effectiveNextFajrStart)
                            } else {
                                heroSubBn = "${activeWaqt.startFormatted} – ${activeWaqt.endFormatted}"
                                heroSubEn = "${activeWaqt.startFormatted} – ${activeWaqt.endFormatted}"
                                activeMakruhBannerBn = "উত্তম সময় শেষ ${fmt(ishaProperDisplayEnd)} • মাকরূহ: $ishaMakruhWindowStr"
                                activeMakruhBannerEn = "Proper ends ${fmt(ishaProperDisplayEnd)} • Makruh: $ishaMakruhWindowStr"
                                countdownTarget = if (onlyProperSalahTimes) effectiveMidnight else effectiveNextFajrStart
                                heroProgress = if (onlyProperSalahTimes) {
                                    progressIn(effectiveIshaStart, effectiveMidnight)
                                } else {
                                    progressIn(effectiveIshaStart, effectiveNextFajrStart)
                                }
                            }
                        }

                        else -> {
                            heroTitleBn = activeWaqt.prayer.displayTitleBn
                            heroTitleEn = activeWaqt.prayer.displayTitleEn
                            heroSubBn = "${activeWaqt.startFormatted} – ${activeWaqt.endFormatted}"
                            heroSubEn = "${activeWaqt.startFormatted} – ${activeWaqt.endFormatted}"
                            countdownTarget = activeWaqt.endMillis
                            heroProgress = activeWaqt.progressFraction
                        }
                    }
                }

                else -> {
                    val isDuhaTime = nowMillis in ishraqStart until zawalStart
                    if (isDuhaTime) {
                        val isEarlyIshraq = nowMillis < ishraqEnd
                        heroTitleBn = if (isEarlyIshraq) "ইশরাক ও চাশত" else "সালাতুদ দুহা (চাশত)"
                        heroTitleEn = if (isEarlyIshraq) "Ishraq & Duha" else "Salatul Duha (Chasht)"
                        heroSubBn = "শেষ হবে ${fmt(zawalStart)} (যাওয়াল শুরু) • পরবর্তী: যোহর ${fmt(dhuhrStart)}"
                        heroSubEn = "Ends at ${fmt(zawalStart)} (Zawal) • Next: Dhuhr ${fmt(dhuhrStart)}"
                        countdownTarget = zawalStart
                        heroProgress = progressIn(ishraqStart, zawalStart)
                    } else {
                        heroTitleBn = "পরবর্তী: ${nextObligatoryPrayerName.displayTitleBn}"
                        heroTitleEn = "Next: ${nextObligatoryPrayerName.displayTitleEn}"
                        val target = when (nextObligatoryPrayerName) {
                            PrayerName.FAJR -> if (nowMillis < fajrStart) fajrStart else nextFajrStart
                            PrayerName.DHUHR -> dhuhrStart
                            PrayerName.ASR -> asrStart
                            PrayerName.MAGHRIB -> maghribStart
                            PrayerName.ISHA -> ishaStart
                            PrayerName.SUNRISE -> sunriseStart
                        }
                        heroSubBn = "শুরু ${fmt(target)}"
                        heroSubEn = "Starts at ${fmt(target)}"
                        countdownTarget = target
                        heroProgress = 0f
                    }
                }
            }
        }

        // Ramadan Live Fasting Target (Sahri End vs Iftar Start)
        var ramadanCountdownLabelBn: String? = null
        var ramadanCountdownLabelEn: String? = null
        var ramadanTargetMillis: Long? = null
        if (hijriComp.isRamadan && isViewingToday) {
            val nextSahriMillis = nextFajrStart - (sahriWarningMinutes.coerceIn(0, 10) * MINUTE_MS)
            when {
                nowMillis < sahriEndMillis -> {
                    ramadanCountdownLabelBn = "সাহরীর বাকি সময়"
                    ramadanCountdownLabelEn = "Sahri Ends In"
                    ramadanTargetMillis = sahriEndMillis
                }
                nowMillis < iftarStartMillis -> {
                    ramadanCountdownLabelBn = "ইফতারের বাকি সময়"
                    ramadanCountdownLabelEn = "Iftar Starts In"
                    ramadanTargetMillis = iftarStartMillis
                }
                else -> {
                    ramadanCountdownLabelBn = "আগামী সাহরীর বাকি"
                    ramadanCountdownLabelEn = "Next Sahri In"
                    ramadanTargetMillis = nextSahriMillis
                }
            }
        }

        val actualSunsetMillis = maghribStart - (method.maghribPostSunsetMinutes.roundToInt() * MINUTE_MS)

        return DailyPrayerSchedule(
            gregorianDateLabel = gregorianReadable,
            hijriDateLabel = hijriReadable,
            banglaDateLabelBn = banglaDate.formattedBn(),
            banglaDateLabelEn = banglaDate.formattedEn(),
            compactDatePillBn = compactDateBn,
            compactDatePillEn = compactDateEn,
            dateIso = dateIso,
            isViewingToday = isViewingToday,
            hijriComponents = hijriComp,
            daysUntilRamadan = daysToRamadan,
            ramadanCountdownLabelBn = ramadanCountdownLabelBn,
            ramadanCountdownLabelEn = ramadanCountdownLabelEn,
            ramadanTargetEpochMillis = ramadanTargetMillis,
            location = location,
            method = method,
            madhab = madhab,
            onlyProperSalahTimes = onlyProperSalahTimes,
            obligatoryWaqts = markedObligatory,
            forbiddenSlots = forbiddenSlots,
            naflSlots = baseNaflSlots,
            sahriEndFormatted = fmt(sahriEndMillis),
            iftarStartFormatted = fmt(iftarStartMillis),
            sunriseFormatted = fmt(sunriseStart),
            sunsetFormatted = fmt(actualSunsetMillis),
            islamicMidnightFormatted = fmt(effectiveMidnight),
            asrMakruhWindowFormatted = asrMakruhWindowStr,
            ishaMakruhWindowFormatted = ishaMakruhWindowStr,
            activeRunningWaqt = activeWaqt,
            activeForbiddenSlot = activeForbidden,
            activeWaqtMakruhLabelBn = activeMakruhBannerBn,
            activeWaqtMakruhLabelEn = activeMakruhBannerEn,
            heroStatusTitleBn = heroTitleBn,
            heroStatusTitleEn = heroTitleEn,
            heroSubtitleBn = heroSubBn,
            heroSubtitleEn = heroSubEn,
            countdownTargetMillis = countdownTarget,
            currentWindowProgress = heroProgress,
            isFromLiveApi = isLive
        )
    }

    /**
     * Generates the full 29/30-day Ramadan Sahri & Iftar Timetable for the current or upcoming Ramadan
     * at the user's exact coordinates and calculation settings.
     */
    fun generateUpcomingOrCurrentRamadanSchedule(
        referenceCal: Calendar,
        todayIso: String,
        location: CityLocation,
        method: CalculationMethod,
        madhab: AsrMadhab,
        highLatRule: HighLatitudeRule,
        customFajrAngle: Double,
        customIshaAngle: Double,
        offsets: WaqtMinuteOffsets,
        sahriWarningMinutes: Int,
        hijriDayOffset: Int,
        use24HourFormat: Boolean
    ): Pair<Int, List<RamadanDayScheduleItem>> {
        val tz = location.resolveTimeZone()
        val cursor = (referenceCal.clone() as Calendar).apply {
            timeZone = tz
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val currentHijri = calculateHijriComponents(cursor, hijriDayOffset)
        if (currentHijri.isRamadan) {
            // Rewind to 1st of current Ramadan
            var safety = 0
            while (safety < 35) {
                val prev = (cursor.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, -1) }
                if (calculateHijriComponents(prev, hijriDayOffset).isRamadan) {
                    cursor.add(Calendar.DAY_OF_MONTH, -1)
                    safety++
                } else {
                    break
                }
            }
        } else {
            // Advance to 1st of upcoming Ramadan
            var safety = 0
            while (safety < 370 && !calculateHijriComponents(cursor, hijriDayOffset).isRamadan) {
                cursor.add(Calendar.DAY_OF_MONTH, 1)
                safety++
            }
        }

        val ramadanHijriYear = calculateHijriComponents(cursor, hijriDayOffset).year
        val isoFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = tz }
        val shortDateFmt = SimpleDateFormat("d MMM", Locale.US).apply { timeZone = tz }
        val weekdayFmt = SimpleDateFormat("EEE", Locale.US).apply { timeZone = tz }

        val rows = mutableListOf<RamadanDayScheduleItem>()
        var roza = 1
        while (roza <= 30) {
            val hComp = calculateHijriComponents(cursor, hijriDayOffset)
            if (!hComp.isRamadan && roza > 1) break

            val y = cursor.get(Calendar.YEAR)
            val m = cursor.get(Calendar.MONTH) + 1
            val d = cursor.get(Calendar.DAY_OF_MONTH)
            val tzHours = currentTimeZoneOffsetHours(tz, cursor.timeInMillis)

            val raw = calculateDailyTimings24h(
                year = y,
                month1Based = m,
                day = d,
                latitude = location.latitude,
                longitude = location.longitude,
                timeZoneOffsetHours = tzHours,
                method = method,
                madhab = madhab,
                highLatRule = highLatRule,
                customFajrAngle = customFajrAngle,
                customIshaAngle = customIshaAngle,
                altitudeMeters = location.altitudeMeters
            )

            val fajrMs = parseTimeTodayMillis(cursor, raw[PrayerName.FAJR] ?: "04:50") +
                offsets.fajr * MINUTE_MS
            val sahriMs = fajrMs - (sahriWarningMinutes.coerceIn(0, 10) * MINUTE_MS)
            val iftarMs = parseTimeTodayMillis(cursor, raw[PrayerName.MAGHRIB] ?: "18:00") +
                offsets.maghrib * MINUTE_MS

            val iso = isoFmt.format(cursor.time)
            val shortEn = shortDateFmt.format(cursor.time)
            val wkEn = weekdayFmt.format(cursor.time)

            rows.add(
                RamadanDayScheduleItem(
                    rozaNumber = roza,
                    dateIso = iso,
                    gregorianShortEn = shortEn,
                    gregorianShortBn = localizeShortGregorianBn(shortEn),
                    weekdayShortEn = wkEn,
                    weekdayShortBn = localizeShortWeekdayBn(wkEn),
                    sahriEndFormatted = formatEpochTime(tz, sahriMs, use24HourFormat),
                    fajrStartFormatted = formatEpochTime(tz, fajrMs, use24HourFormat),
                    iftarFormatted = formatEpochTime(tz, iftarMs, use24HourFormat),
                    isToday = iso == todayIso
                )
            )

            cursor.add(Calendar.DAY_OF_MONTH, 1)
            roza++
        }

        return Pair(ramadanHijriYear, rows)
    }

    fun calculateQiblaBearing(latitude: Double, longitude: Double): Float {
        val lat1 = degToRad(latitude)
        val lon1 = degToRad(longitude)
        val lat2 = degToRad(KAABA_LATITUDE)
        val lon2 = degToRad(KAABA_LONGITUDE)

        val dLon = lon2 - lon1
        val y = sin(dLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLon)
        val bearingDeg = (radToDeg(atan2(y, x)) + 360.0) % 360.0
        return bearingDeg.toFloat()
    }

    fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Int {
        val dLat = degToRad(KAABA_LATITUDE - latitude)
        val dLon = degToRad(KAABA_LONGITUDE - longitude)
        val lat1 = degToRad(latitude)
        val lat2 = degToRad(KAABA_LATITUDE)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
        return (EARTH_RADIUS_KM * c).roundToInt()
    }

    /**
     * Structured Hijri Date calculator with moon-sighting day adjustment.
     */
    fun calculateHijriComponents(calendar: Calendar, hijriDayOffset: Int = 0): HijriDateComponents {
        val adjusted = (calendar.clone() as Calendar).apply {
            if (hijriDayOffset != 0) add(Calendar.DAY_OF_MONTH, hijriDayOffset)
        }
        val day = adjusted.get(Calendar.DAY_OF_MONTH)
        val month = adjusted.get(Calendar.MONTH) + 1
        val year = adjusted.get(Calendar.YEAR)

        val jd = julianDay(year, month, day)
        val lInit = floor(jd - 1948439.5 + 10632.0).toLong()
        val n = (lInit - 1L) / 10631L
        var l = lInit - 10631L * n + 354L
        val j = ((10985L - l) / 5316L) * ((50L * l) / 17719L) +
            (l / 5670L) * ((43L * l) / 15238L)
        l = l - ((30L - j) / 15L) * ((17719L * j) / 50L) -
            (j / 16L) * ((15238L * j) / 43L) + 29L
        val hijriMonth = ((24L * l) / 709L).toInt().coerceIn(1, 12)
        val hijriDay = (l - (709L * hijriMonth) / 24L).toInt().coerceIn(1, 30)
        val hijriYear = (30L * n + j - 30L).toInt()

        val idx = hijriMonth - 1
        return HijriDateComponents(
            day = hijriDay,
            monthNumber = hijriMonth,
            year = hijriYear,
            monthNameEn = hijriMonthsEn[idx],
            monthNameBn = hijriMonthsBn[idx]
        )
    }

    fun calculateHijriDateString(calendar: Calendar, hijriDayOffset: Int = 0): String =
        calculateHijriComponents(calendar, hijriDayOffset).formattedEn()

    fun daysUntilNextRamadan(calendar: Calendar, hijriDayOffset: Int = 0): Int {
        val current = calculateHijriComponents(calendar, hijriDayOffset)
        if (current.isRamadan) return 0
        val probe = (calendar.clone() as Calendar)
        for (days in 1..360) {
            probe.add(Calendar.DAY_OF_MONTH, 1)
            if (calculateHijriComponents(probe, hijriDayOffset).isRamadan) {
                return days
            }
        }
        return 0
    }

    /**
     * Official Revised Bangladesh Bangla Academy Calendar (বঙ্গাব্দ) calculator:
     * - 1 Boishakh = April 14
     * - Months 1..6 (Boishakh–Ashwin) = 31 days each
     * - Months 7..10 & 12 (Kartik–Magh, Choitro) = 30 days each
     * - Month 11 (Falgun) = 29 days (30 days in Gregorian leap years)
     */
    fun calculateBanglaDate(calendar: Calendar): BanglaCalendarDate {
        val gYear = calendar.get(Calendar.YEAR)
        val gMonth0 = calendar.get(Calendar.MONTH)
        val gDay = calendar.get(Calendar.DAY_OF_MONTH)

        val isBeforePohelaBoishakh = (gMonth0 < Calendar.APRIL) || (gMonth0 == Calendar.APRIL && gDay < 14)
        val banglaYear = if (isBeforePohelaBoishakh) gYear - 594 else gYear - 593
        val startGregorianYear = if (isBeforePohelaBoishakh) gYear - 1 else gYear
        val falgunGoalGregorianYear = startGregorianYear + 1
        val isFalgunLeap = GregorianCalendar().isLeapYear(falgunGoalGregorianYear)

        val startOfBoishakh = GregorianCalendar(calendar.timeZone).apply {
            set(startGregorianYear, Calendar.APRIL, 14, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val targetMidnight = GregorianCalendar(calendar.timeZone).apply {
            set(gYear, gMonth0, gDay, 0, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val elapsedDays = (((targetMidnight.timeInMillis - startOfBoishakh.timeInMillis) + 43_200_000L) / DAY_MS)
            .toInt()
            .coerceAtLeast(0)

        val monthLengths = intArrayOf(
            31, 31, 31, 31, 31, 31,
            30, 30, 30, 30,
            if (isFalgunLeap) 30 else 29,
            30
        )

        var rem = elapsedDays
        var mIdx = 0
        while (mIdx < 11 && rem >= monthLengths[mIdx]) {
            rem -= monthLengths[mIdx]
            mIdx++
        }
        val bDay = (rem + 1).coerceIn(1, 31)
        val seasonIdx = (mIdx / 2).coerceIn(0, 5)

        return BanglaCalendarDate(
            day = bDay,
            monthIndex = mIdx,
            year = banglaYear,
            monthNameBn = banglaMonthsBn[mIdx],
            monthNameEn = banglaMonthsEn[mIdx],
            seasonBn = banglaSeasonsBn[seasonIdx],
            seasonEn = banglaSeasonsEn[seasonIdx]
        )
    }

    private fun localizeShortGregorianBn(shortEn: String): String {
        val map = listOf(
            "Jan" to "জানু", "Feb" to "ফেব্রু", "Mar" to "মার্চ", "Apr" to "এপ্রিল",
            "May" to "মে", "Jun" to "জুন", "Jul" to "জুলাই", "Aug" to "আগস্ট",
            "Sep" to "সেপ্টে", "Oct" to "অক্টো", "Nov" to "নভে", "Dec" to "ডিসে"
        )
        var out = shortEn
        for ((k, v) in map) out = out.replace(k, v)
        return out
    }

    private fun localizeShortWeekdayBn(wkEn: String): String = when (wkEn.take(3).lowercase(Locale.US)) {
        "sat" -> "শনি"
        "sun" -> "রবি"
        "mon" -> "সোম"
        "tue" -> "মঙ্গল"
        "wed" -> "বুধ"
        "thu" -> "বৃহঃ"
        "fri" -> "শুক্র"
        else -> wkEn
    }

    fun formatEpochTime(tz: TimeZone, epochMillis: Long, use24Hour: Boolean): String {
        val cal = Calendar.getInstance(tz).apply { timeInMillis = epochMillis }
        val h24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        return if (use24Hour) {
            String.format(Locale.US, "%02d:%02d", h24, min)
        } else {
            val amPm = if (h24 >= 12) "PM" else "AM"
            val h12 = when {
                h24 == 0 -> 12
                h24 > 12 -> h24 - 12
                else -> h24
            }
            String.format(Locale.US, "%d:%02d %s", h12, min, amPm)
        }
    }

    fun parseTimeTodayMillis(baseDay: Calendar, time24: String): Long {
        val clean = time24.substringBefore(" ").trim()
        val parts = clean.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 0
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val cal = (baseDay.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, h)
            set(Calendar.MINUTE, m)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun currentTimeZoneOffsetHours(
        tz: TimeZone = TimeZone.getDefault(),
        timeMillis: Long = System.currentTimeMillis()
    ): Double = tz.getOffset(timeMillis) / 3_600_000.0

    private fun nightPortion(rule: HighLatitudeRule, angle: Double): Double = when (rule) {
        HighLatitudeRule.ANGLE_BASED -> angle / 60.0
        HighLatitudeRule.MIDDLE_OF_NIGHT -> 0.5
        HighLatitudeRule.ONE_SEVENTH -> 1.0 / 7.0
    }

    private fun hourAngleForElevationOrNull(elevationDeg: Double, latDeg: Double, declDeg: Double): Double? {
        val num = sin(degToRad(elevationDeg)) - sin(degToRad(latDeg)) * sin(degToRad(declDeg))
        val den = cos(degToRad(latDeg)) * cos(degToRad(declDeg))
        if (abs(den) < 1e-9) return null
        val ratio = num / den
        if (ratio < -1.0 || ratio > 1.0) return null
        return radToDeg(acos(ratio)) / 15.0
    }

    private fun hourAngleForElevation(elevationDeg: Double, latDeg: Double, declDeg: Double): Double {
        val num = sin(degToRad(elevationDeg)) - sin(degToRad(latDeg)) * sin(degToRad(declDeg))
        val den = cos(degToRad(latDeg)) * cos(degToRad(declDeg))
        val ratio = (num / den).coerceIn(-1.0, 1.0)
        return radToDeg(acos(ratio)) / 15.0
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fixAngle(357.529 + 0.98560028 * d)
        val q = fixAngle(280.459 + 0.98564736 * d)
        val l = fixAngle(q + 1.915 * sin(degToRad(g)) + 0.020 * sin(degToRad(2.0 * g)))

        val e = 23.439 - 0.00000036 * d
        val ra = radToDeg(atan2(cos(degToRad(e)) * sin(degToRad(l)), cos(degToRad(l)))) / 15.0
        val decl = radToDeg(asin(sin(degToRad(e)) * sin(degToRad(l))))
        var eqTime = q / 15.0 - fixHour(ra)
        if (eqTime > 12.0) eqTime -= 24.0
        if (eqTime < -12.0) eqTime += 24.0
        return Pair(decl, eqTime)
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
    }

    private fun hoursTo24hString(hours: Double): String {
        val totalMinutes = floor(fixHour(hours) * 60.0 + 0.5).toInt()
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun hoursTo24hFloor(hours: Double): String {
        val totalMinutes = floor(fixHour(hours) * 60.0).toInt()
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun hoursTo24hCeil(hours: Double): String {
        val totalMinutes = ceil(fixHour(hours) * 60.0 - 1e-9).toInt().coerceAtLeast(0)
        val h = (totalMinutes / 60) % 24
        val m = totalMinutes % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    private fun fixAngle(a: Double): Double {
        val res = a % 360.0
        return if (res < 0) res + 360.0 else res
    }

    private fun fixHour(h: Double): Double {
        val res = h % 24.0
        return if (res < 0) res + 24.0 else res
    }

    private fun degToRad(d: Double): Double = Math.toRadians(d)
    private fun radToDeg(r: Double): Double = Math.toDegrees(r)
}
