package com.example.domain.model

const val FAJR_OFFSET_15M_BEFORE_END = -1015

enum class PrayerAlertTarget(
    val id: String,
    val requestCode: Int,
    val titleBn: String,
    val titleEn: String,
    val arabicTitle: String,
    val defaultOffsetMinutes: Int = 0
) {
    FAJR("FAJR", 4101, "ফজর", "Fajr", "الفجر", 0),
    FAJR_END("FAJR_END", 4108, "ফজর শেষের সতর্কতা", "Fajr Waqt-End Reminder", "الفجر", -15),
    SUNRISE_MAKRUH("SUNRISE_MAKRUH", 4111, "সূর্যোদয়ের মাকরূহ", "Sunrise Makruh", "الشروق المكروه", 0),
    SUNRISE("SUNRISE", 4107, "সূর্যোদয় / ইশরাক", "Sunrise / Ishraq", "الشروق", 16),
    ZAWAL_MAKRUH("ZAWAL_MAKRUH", 4112, "দ্বিপ্রহর যাওয়াল মাকরূহ", "Zawal (Midday) Makruh", "الزوال المكروه", 0),
    DHUHR("DHUHR", 4102, "যোহর", "Dhuhr", "الظهر", 0),
    ASR("ASR", 4103, "আসর", "Asr", "العصر", 0),
    ASR_MAKRUH("ASR_MAKRUH", 4109, "আসর মাকরূহ সতর্কতা", "Asr Makruh Alert", "مكروه العصر", 0),
    MAGHRIB("MAGHRIB", 4104, "মাগরিব ও ইফতার", "Maghrib & Iftar", "المغرب", 0),
    ISHA("ISHA", 4105, "ইশা", "Isha", "العشاء", 0),
    ISHA_MAKRUH("ISHA_MAKRUH", 4110, "ইশা মাকরূহ (মধ্যরাত)", "Isha Makruh (Midnight)", "مكروه العشاء", 0),
    SAHRI("SAHRI", 4106, "সাহরীর শেষ সময় সতর্কতা", "Sahri Last-Time Reminder", "السحور", -15);

    val isMakruhTarget: Boolean
        get() = this == SUNRISE_MAKRUH ||
            this == ZAWAL_MAKRUH ||
            this == ASR_MAKRUH ||
            this == ISHA_MAKRUH

    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) titleBn else titleEn

    companion object {
        val fiveObligatory: List<PrayerAlertTarget> = listOf(FAJR, DHUHR, ASR, MAGHRIB, ISHA)
        val fourMakruh: List<PrayerAlertTarget> = listOf(SUNRISE_MAKRUH, ZAWAL_MAKRUH, ASR_MAKRUH, ISHA_MAKRUH)

        fun fromId(id: String?): PrayerAlertTarget =
            entries.firstOrNull { it.id == id } ?: FAJR
    }
}

enum class PrayerAlertSoundOption(
    val code: String,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    SPIRITUAL_CHIME(
        code = "spiritual_chime",
        titleBn = "মসজিদ মিনার চাইম (স্বতন্ত্র টোন)",
        titleEn = "Masjid Minaret Chime (Distinct)",
        subtitleBn = "সাধারণ নোটিফিকেশন থেকে সম্পূর্ণ আলাদা প্রশান্ত ইসলামিক টোন (১ বার বাজে)",
        subtitleEn = "Calm, unmistakable harmonic chime distinct from regular notifications (plays once)"
    ),
    MELODIC_TAKBIR_BELL(
        code = "melodic_takbir",
        titleBn = "তাকবীর ক্যাডেন্স রিমাইন্ডার",
        titleEn = "Takbir Cadence Alert",
        subtitleBn = "চার নোটের স্পষ্ট ও মার্জিত নামাজের ওয়াক্ত সংকেত (১ বার বাজে)",
        subtitleEn = "Clear 4-note reverent cadence signaling Salah entry (plays once)"
    ),
    GENTLE_FAJR_DAWN(
        code = "gentle_dawn",
        titleBn = "সুবহে সাদিক সফট এলার্ট",
        titleEn = "Gentle Dawn Resonance",
        subtitleBn = "ফজর ও সাহরীর জন্য কোমল ও দীর্ঘস্থায়ী মৃদু ধ্বনি",
        subtitleEn = "Soft progressive resonance ideal for Fajr and quiet environments"
    ),
    BANGLA_VOICE(
        code = "bangla_voice",
        titleBn = "বাংলা ভয়েস এলার্ট (কণ্ঠস্বর)",
        titleEn = "Bangla Voice Alert (Spoken)",
        subtitleBn = "মৃদু চাইম শেষে স্পষ্ট বাংলায় কোন ওয়াক্ত শুরু বা শেষ হতে বাকি তা বলবে",
        subtitleEn = "Plays a soft intro chime then announces the prayer alert in Bangla"
    ),
    ENGLISH_VOICE(
        code = "english_voice",
        titleBn = "ইংরেজি ভয়েস এলার্ট (English Voice)",
        titleEn = "English Voice Alert (Spoken)",
        subtitleBn = "মৃদু চাইম শেষে স্পষ্ট ইংরেজিতে নামাজের ওয়াক্ত ঘোষণা করবে",
        subtitleEn = "Plays a soft intro chime then announces the prayer alert in English"
    ),
    CUSTOM_FILE(
        code = "custom_file",
        titleBn = "নিজের অডিও / আযান ফাইল (MP3/WAV)",
        titleEn = "Custom Audio / Adhan File",
        subtitleBn = "ফোন থেকে আপনার পছন্দের আযান বা যেকোনো কাস্টম সাউন্ড বেছে নিন",
        subtitleEn = "Select your own Adhan or custom alert audio from your device"
    ),
    SILENT_BANNER(
        code = "silent_banner",
        titleBn = "শুধু নোটিফিকেশন (নিঃশব্দ)",
        titleEn = "Silent Alert Banner Only",
        subtitleBn = "কোনো শব্দ ছাড়াই স্ক্রিন ও নোটিফিকেশন সতর্কতা দেখাবে",
        subtitleEn = "Visual alert card and notification without audio playback"
    );

    val isVoiceAlert: Boolean
        get() = this == BANGLA_VOICE || this == ENGLISH_VOICE

    fun title(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) titleBn else titleEn

    fun subtitle(lang: AppLanguage): String =
        if (lang == AppLanguage.BANGLA) subtitleBn else subtitleEn

    companion object {
        fun fromCode(code: String?): PrayerAlertSoundOption =
            entries.firstOrNull { it.code == code } ?: SPIRITUAL_CHIME
    }
}

data class TargetAlertItemConfig(
    val target: PrayerAlertTarget,
    val enabled: Boolean = false,
    val offsetMinutes: Int = target.defaultOffsetMinutes
)

data class PrayerAlertsSettings(
    val notificationsSuspended: Boolean = false,
    val suspendedUntilEpochMs: Long = 0L,
    val soundOption: PrayerAlertSoundOption = PrayerAlertSoundOption.SPIRITUAL_CHIME,
    val customAudioPath: String = "",
    val customAudioName: String = "",
    val wakeScreenWhenOff: Boolean = true,
    val vibrateOnAlert: Boolean = true,
    val respectSilentMode: Boolean = true,
    val useAlarmAudioStream: Boolean = false,
    val fajrEnabled: Boolean = false,
    val fajrEndEnabled: Boolean = false, // Strictly OFF by default (user option only)
    val sunriseMakruhEnabled: Boolean = false,
    val zawalMakruhEnabled: Boolean = false,
    val dhuhrEnabled: Boolean = false,
    val asrEnabled: Boolean = false,
    val maghribEnabled: Boolean = false,
    val ishaEnabled: Boolean = false,
    val sahriEnabled: Boolean = false,
    val sunriseEnabled: Boolean = false,
    val asrMakruhEnabled: Boolean = false,
    val ishaMakruhEnabled: Boolean = false,
    val autoEnableSahriInRamadan: Boolean = false,
    val fajrOffsetMins: Int = 0, // Default Exact Waqt (0m)
    val fajrEndOffsetMins: Int = -15,
    val sunriseMakruhOffsetMins: Int = 0,
    val zawalMakruhOffsetMins: Int = 0,
    val dhuhrOffsetMins: Int = 0,
    val asrOffsetMins: Int = 0,
    val maghribOffsetMins: Int = 0,
    val ishaOffsetMins: Int = 0,
    val sahriOffsetMins: Int = -15,
    val sunriseOffsetMins: Int = 16,
    val asrMakruhOffsetMins: Int = 0,
    val ishaMakruhOffsetMins: Int = 0
) {
    fun isEnabled(target: PrayerAlertTarget): Boolean = when (target) {
        PrayerAlertTarget.FAJR -> fajrEnabled
        PrayerAlertTarget.FAJR_END -> fajrEndEnabled
        PrayerAlertTarget.SUNRISE_MAKRUH -> sunriseMakruhEnabled
        PrayerAlertTarget.ZAWAL_MAKRUH -> zawalMakruhEnabled
        PrayerAlertTarget.DHUHR -> dhuhrEnabled
        PrayerAlertTarget.ASR -> asrEnabled
        PrayerAlertTarget.MAGHRIB -> maghribEnabled
        PrayerAlertTarget.ISHA -> ishaEnabled
        PrayerAlertTarget.SAHRI -> sahriEnabled
        PrayerAlertTarget.SUNRISE -> sunriseEnabled
        PrayerAlertTarget.ASR_MAKRUH -> asrMakruhEnabled
        PrayerAlertTarget.ISHA_MAKRUH -> ishaMakruhEnabled
    }

    fun offsetMinutes(target: PrayerAlertTarget): Int = when (target) {
        PrayerAlertTarget.FAJR -> fajrOffsetMins
        PrayerAlertTarget.FAJR_END -> fajrEndOffsetMins
        PrayerAlertTarget.SUNRISE_MAKRUH -> sunriseMakruhOffsetMins
        PrayerAlertTarget.ZAWAL_MAKRUH -> zawalMakruhOffsetMins
        PrayerAlertTarget.DHUHR -> dhuhrOffsetMins
        PrayerAlertTarget.ASR -> asrOffsetMins
        PrayerAlertTarget.MAGHRIB -> maghribOffsetMins
        PrayerAlertTarget.ISHA -> ishaOffsetMins
        PrayerAlertTarget.SAHRI -> sahriOffsetMins
        PrayerAlertTarget.SUNRISE -> sunriseOffsetMins
        PrayerAlertTarget.ASR_MAKRUH -> asrMakruhOffsetMins
        PrayerAlertTarget.ISHA_MAKRUH -> ishaMakruhOffsetMins
    }

    fun allTargetConfigs(): List<TargetAlertItemConfig> =
        PrayerAlertTarget.entries.map { t ->
            TargetAlertItemConfig(
                target = t,
                enabled = isEnabled(t),
                offsetMinutes = offsetMinutes(t)
            )
        }

    val activeFardCount: Int
        get() = PrayerAlertTarget.fiveObligatory.count { isEnabled(it) }

    val activeMakruhCount: Int
        get() = PrayerAlertTarget.fourMakruh.count { isEnabled(it) }

    val totalActiveCount: Int
        get() = PrayerAlertTarget.entries.count { isEnabled(it) }

    fun isEffectivelySuspended(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!notificationsSuspended) return false
        return suspendedUntilEpochMs <= 0L || nowMillis < suspendedUntilEpochMs
    }

    fun isTimedSuspendActive(nowMillis: Long = System.currentTimeMillis()): Boolean =
        notificationsSuspended && suspendedUntilEpochMs > nowMillis

    fun isSahriEffectivelyActive(isTodayRamadan: Boolean, isTomorrowRamadan: Boolean): Boolean =
        sahriEnabled || (autoEnableSahriInRamadan && (isTodayRamadan || isTomorrowRamadan))

    companion object {
        /**
         * Default onboarding preset for real users: all 5 daily Fard prayers + all 4 Makruh/Forbidden windows enabled,
         * plus automatic Sahri reminder during Ramadan.
         * Data-class constructor defaults remain false so isolated unit tests retain fine-grained control.
         */
        fun defaultOnboardingPresets(): PrayerAlertsSettings = PrayerAlertsSettings(
            fajrEnabled = true,
            dhuhrEnabled = true,
            asrEnabled = true,
            maghribEnabled = true,
            ishaEnabled = true,
            sunriseMakruhEnabled = true,
            zawalMakruhEnabled = true,
            asrMakruhEnabled = true,
            ishaMakruhEnabled = true,
            autoEnableSahriInRamadan = true
        )
    }
}

enum class NotificationSuspendPreset(
    val code: String,
    val titleBn: String,
    val titleEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    ONE_HOUR(
        code = "1h",
        titleBn = "১ ঘণ্টার জন্য স্থগিত",
        titleEn = "Pause for 1 hour",
        subtitleBn = "১ ঘণ্টা পর সব এলার্ট স্বয়ংক্রিয়ভাবে চালু হবে",
        subtitleEn = "Automatically resumes all alerts in 1 hour"
    ),
    THREE_HOURS(
        code = "3h",
        titleBn = "৩ ঘণ্টার জন্য স্থগিত",
        titleEn = "Pause for 3 hours",
        subtitleBn = "মিটিং, ক্লাস বা ভ্রমণের জন্য আদর্শ",
        subtitleEn = "Ideal for meetings, classes, or travel"
    ),
    UNTIL_NEXT_FAJR(
        code = "next_fajr",
        titleBn = "পরবর্তী ফজর পর্যন্ত",
        titleEn = "Until next Fajr",
        subtitleBn = "আগামী ফজরের ওয়াক্তে স্বয়ংক্রিয়ভাবে চালু হবে",
        subtitleEn = "Auto-resumes right before the next Fajr waqt"
    ),
    UNTIL_TOMORROW_8AM(
        code = "tomorrow_8am",
        titleBn = "আগামীকাল সকাল ৮:০০ পর্যন্ত",
        titleEn = "Until tomorrow 8:00 AM",
        subtitleBn = "রাতভর নিঃশব্দ থেকে সকালে স্বয়ংক্রিয় চালু হবে",
        subtitleEn = "Stay quiet overnight and resume at 8:00 AM"
    ),
    INDEFINITE(
        code = "indefinite",
        titleBn = "পুনরায় চালু না করা পর্যন্ত",
        titleEn = "Until I resume manually",
        subtitleBn = "আপনি ট্যাপ করে চালু না করা পর্যন্ত সব এলার্ট বন্ধ থাকবে",
        subtitleEn = "Stay muted indefinitely until you tap to resume"
    );

    fun title(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) titleBn else titleEn
    fun subtitle(lang: AppLanguage): String = if (lang == AppLanguage.BANGLA) subtitleBn else subtitleEn
}
