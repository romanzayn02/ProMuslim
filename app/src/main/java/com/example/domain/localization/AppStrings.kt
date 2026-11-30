package com.example.domain.localization

import com.example.domain.model.AppLanguage

object AppStrings {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    fun digits(input: String, useBanglaDigits: Boolean): String {
        if (!useBanglaDigits) return input
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Converts any Bengali numerals ('০'..'৯') or Arabic-Indic numerals ('٠'..'٩') to ASCII '0'..'9'
     * so search queries like "৩৬" or "১" match numeric IDs cleanly.
     */
    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch - '০')).toChar())
                in '٠'..'٩' -> sb.append(('0'.code + (ch - '٠')).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun number(value: Int, useBanglaDigits: Boolean): String =
        digits(value.toString(), useBanglaDigits)

    fun tr(lang: AppLanguage, bn: String, en: String): String =
        if (lang == AppLanguage.BANGLA) bn else en

    fun localizeHijriMonth(hijriEn: String, lang: AppLanguage, useBanglaDigits: Boolean): String {
        if (lang != AppLanguage.BANGLA) return digits(hijriEn, useBanglaDigits)
        val monthMap = mapOf(
            "Muharram" to "মুহাররম",
            "Safar" to "সফর",
            "Rabi' al-Awwal" to "রবিউল আউয়াল",
            "Rabi al-Awwal" to "রবিউল আউয়াল",
            "Rabi' al-Thani" to "রবিউস সানি",
            "Rabi al-Thani" to "রবিউস সানি",
            "Jumada al-Ula" to "জমাদিউল আউয়াল",
            "Jumada al-Akhirah" to "জমাদিউস সানি",
            "Rajab" to "রজব",
            "Sha'ban" to "শাবান",
            "Shaban" to "শাবান",
            "Ramadan" to "রমজান",
            "Shawwal" to "শাওয়াল",
            "Dhu al-Qi'dah" to "যিলকদ",
            "Dhu al-Qadah" to "যিলকদ",
            "Dhu al-Hijjah" to "যিলহজ"
        )
        var out = hijriEn.replace(" AH", " হিজরি")
        for ((enM, bnM) in monthMap) {
            out = out.replace(enM, bnM, ignoreCase = true)
        }
        return digits(out, useBanglaDigits)
    }

    fun localizeGregorianDate(gregorianEn: String, lang: AppLanguage, useBanglaDigits: Boolean): String {
        if (lang != AppLanguage.BANGLA) return digits(gregorianEn, useBanglaDigits)
        val replacements = listOf(
            "Saturday" to "শনিবার",
            "Sunday" to "রবিবার",
            "Monday" to "সোমবার",
            "Tuesday" to "মঙ্গলবার",
            "Wednesday" to "বুধবার",
            "Thursday" to "বৃহস্পতিবার",
            "Friday" to "শুক্রবার",
            "January" to "জানুয়ারি",
            "February" to "ফেব্রুয়ারি",
            "March" to "মার্চ",
            "April" to "এপ্রিল",
            "May" to "মে",
            "June" to "জুন",
            "July" to "জুলাই",
            "August" to "আগস্ট",
            "September" to "সেপ্টেম্বর",
            "October" to "অক্টোবর",
            "November" to "নভেম্বর",
            "December" to "ডিসেম্বর"
        )
        var out = gregorianEn
        for ((enW, bnW) in replacements) {
            out = out.replace(enW, bnW)
        }
        return digits(out, useBanglaDigits)
    }
}
