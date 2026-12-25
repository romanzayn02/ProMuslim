package com.example.data.local

import com.example.domain.model.CityLocation

object SurahCatalog {

    val popularCities: List<CityLocation> = BangladeshDistrictsCatalog.allBundledLocations

    private fun s(
        num: Int,
        ar: String,
        en: String,
        enMean: String,
        bn: String,
        bnMean: String,
        rev: String,
        ayahs: Int
    ) = SurahEntity(num, ar, en, enMean, bn, bnMean, rev, ayahs)

    val all114Surahs: List<SurahEntity> = listOf(
        s(1, "الفاتحة", "Al-Fatihah", "The Opener", "আল-ফাতিহা", "সূচনা", "Meccan", 7),
        s(2, "البقرة", "Al-Baqarah", "The Cow", "আল-বাকারা", "বকনা-বাছুর", "Medinan", 286),
        s(3, "آل عمران", "Ali 'Imran", "Family of Imran", "আলে-ইমরান", "ইমরানের পরিবার", "Medinan", 200),
        s(4, "النساء", "An-Nisa", "The Women", "আন-নিসা", "নারী", "Medinan", 176),
        s(5, "المائدة", "Al-Ma'idah", "The Table Spread", "আল-মায়িদাহ", "খাদ্য পরিবেশিত টেবিল", "Medinan", 120),
        s(6, "الأنعام", "Al-An'am", "The Cattle", "আল-আনআম", "গৃহপালিত পশু", "Meccan", 165),
        s(7, "الأعراف", "Al-A'raf", "The Heights", "আল-আরাফ", "উঁচু স্থানসমূহ", "Meccan", 206),
        s(8, "الأنفال", "Al-Anfal", "The Spoils of War", "আল-আনফাল", "যুদ্ধলব্ধ সম্পদ", "Medinan", 75),
        s(9, "التوبة", "At-Tawbah", "The Repentance", "আত-তাওবাহ", "অনুশোচনা", "Medinan", 129),
        s(10, "يونس", "Yunus", "Jonah", "ইউনুস", "নবী ইউনুস", "Meccan", 109),
        s(11, "هود", "Hud", "Hud", "হুদ", "নবী হুদ", "Meccan", 123),
        s(12, "يوسف", "Yusuf", "Joseph", "ইউসুফ", "নবী ইউসুফ", "Meccan", 111),
        s(13, "الرعد", "Ar-Ra'd", "The Thunder", "আর-রাদ", "বজ্রনাদ", "Medinan", 43),
        s(14, "إبراهيم", "Ibrahim", "Abraham", "ইবরাহীম", "নবী ইবরাহীম", "Meccan", 52),
        s(15, "الحجر", "Al-Hijr", "The Rocky Tract", "আল-হিজর", "পাথুরে ভূখণ্ড", "Meccan", 99),
        s(16, "النحل", "An-Nahl", "The Bee", "আন-নাহল", "মৌমাছি", "Meccan", 128),
        s(17, "الإسراء", "Al-Isra", "The Night Journey", "বনী-ইসরাঈল (আল-ইসরা)", "রাতের ভ্রমণ", "Meccan", 111),
        s(18, "الكهف", "Al-Kahf", "The Cave", "আল-কাহফ", "গুহা", "Meccan", 110),
        s(19, "مريم", "Maryam", "Mary", "মারইয়াম", "মারইয়াম", "Meccan", 98),
        s(20, "طه", "Taha", "Ta-Ha", "ত্বা-হা", "ত্বা-হা", "Meccan", 135),
        s(21, "الأنبياء", "Al-Anbiya", "The Prophets", "আল-আম্বিয়া", "নবীগণ", "Meccan", 112),
        s(22, "الحج", "Al-Hajj", "The Pilgrimage", "আল-হজ্জ", "হজ্জ", "Medinan", 78),
        s(23, "المؤمنون", "Al-Mu'minun", "The Believers", "আল-মুমিনূন", "মুমিনগণ", "Meccan", 118),
        s(24, "النور", "An-Nur", "The Light", "আন-নূর", "জ্যোতি", "Medinan", 64),
        s(25, "الفرقان", "Al-Furqan", "The Criterion", "আল-ফুরকান", "সত্য-মিথ্যার মানদণ্ড", "Meccan", 77),
        s(26, "الشعراء", "Ash-Shu'ara", "The Poets", "আশ-শুআরা", "কবিগণ", "Meccan", 227),
        s(27, "النمل", "An-Naml", "The Ant", "আন-নামল", "পিপীলিকা", "Meccan", 93),
        s(28, "القصص", "Al-Qasas", "The Stories", "আল-কাসাস", "কাহিনীসমূহ", "Meccan", 88),
        s(29, "العنكبوت", "Al-'Ankabut", "The Spider", "আল-আনকাবূত", "মাকড়সা", "Meccan", 69),
        s(30, "الروم", "Ar-Rum", "The Romans", "আর-রূম", "রোমান জাতি", "Meccan", 60),
        s(31, "لقمان", "Luqman", "Luqman", "লুকমান", "জ্ঞানী লুকমান", "Meccan", 34),
        s(32, "السجدة", "As-Sajdah", "The Prostration", "আস-সাজদাহ", "সিজদা", "Meccan", 30),
        s(33, "الأحزاب", "Al-Ahzab", "The Combined Forces", "আল-আহযাব", "সম্মিলিত বাহিনী", "Medinan", 73),
        s(34, "سبأ", "Saba", "Sheba", "সাবা", "সাবা সম্প্রদায়", "Meccan", 54),
        s(35, "فاطر", "Fatir", "Originator", "ফাতির", "আদি স্রষ্টা", "Meccan", 45),
        s(36, "يس", "Ya-Sin", "Ya Sin", "ইয়াসীন", "ইয়াসীন", "Meccan", 83),
        s(37, "الصافات", "As-Saffat", "Those Who Set The Ranks", "আস-সাফফাত", "সারিবদ্ধ ফেরেশতাগণ", "Meccan", 182),
        s(38, "ص", "Sad", "The Letter Saad", "সোয়াদ", "সোয়াদ", "Meccan", 88),
        s(39, "الزمر", "Az-Zumar", "The Troops", "আয-যুমার", "দলসমূহ", "Meccan", 75),
        s(40, "غافر", "Ghafir", "The Forgiver", "আল-মুমিন (গাফির)", "ক্ষমাকারী", "Meccan", 85),
        s(41, "فصلت", "Fussilat", "Explained in Detail", "হা-মীম সাজদাহ (ফুসসিলাত)", "সুস্পষ্ট বিবরণ", "Meccan", 54),
        s(42, "الشورى", "Ash-Shuraa", "The Consultation", "আশ-শূরা", "পরামর্শ", "Meccan", 53),
        s(43, "الزخرف", "Az-Zukhruf", "The Ornaments of Gold", "আয-যুখরুফ", "স্বর্ণালংকার", "Meccan", 89),
        s(44, "الدخان", "Ad-Dukhan", "The Smoke", "আদ-দুখান", "ধোঁয়া", "Meccan", 59),
        s(45, "الجاثية", "Al-Jathiyah", "The Crouching", "আল-জাসিয়াহ", "নতজানু", "Meccan", 37),
        s(46, "الأحقاف", "Al-Ahqaf", "The Wind-Curved Sandhills", "আল-আহকাফ", "বালুর পাহাড়", "Meccan", 35),
        s(47, "محمد", "Muhammad", "Muhammad", "মুহাম্মাদ", "নবী মুহাম্মাদ (সা.)", "Medinan", 38),
        s(48, "الفتح", "Al-Fath", "The Victory", "আল-ফাতহ", "সুস্পষ্ট বিজয়", "Medinan", 29),
        s(49, "الحجرات", "Al-Hujurat", "The Rooms", "আল-হুজুরাত", "বাসগৃহসমূহ", "Medinan", 18),
        s(50, "ق", "Qaf", "The Letter Qaf", "ক্বাফ", "ক্বাফ", "Meccan", 45),
        s(51, "الذاريات", "Adh-Dhariyat", "The Winnowing Winds", "আয-যারিয়াত", "বিক্ষেপকারী বাতাস", "Meccan", 60),
        s(52, "الطور", "At-Tur", "The Mount", "আত-তূর", "তূর পাহাড়", "Meccan", 49),
        s(53, "النجم", "An-Najm", "The Star", "আন-নাজম", "নক্ষত্র", "Meccan", 62),
        s(54, "القمر", "Al-Qamar", "The Moon", "আল-কামার", "চন্দ্র", "Meccan", 55),
        s(55, "الرحمن", "Ar-Rahman", "The Beneficent", "আর-রাহমান", "পরম করুণাময়", "Medinan", 78),
        s(56, "الواقعة", "Al-Waqi'ah", "The Inevitable", "আল-ওয়াকিয়াহ", "নিশ্চিত ঘটনা", "Meccan", 96),
        s(57, "الحديد", "Al-Hadid", "The Iron", "আল-হাদীদ", "লোহা", "Medinan", 29),
        s(58, "المجادلة", "Al-Mujadila", "The Pleading Woman", "আল-মুজাদালাহ", "অনুযোগকারিণী", "Medinan", 22),
        s(59, "الحشر", "Al-Hashr", "The Exile", "আল-হাশর", "সমাবেশ", "Medinan", 24),
        s(60, "الممتحنة", "Al-Mumtahanah", "She That Is To Be Examined", "আল-মুমতাহিনাহ", "পরীক্ষার্থী নারী", "Medinan", 13),
        s(61, "الصف", "As-Saf", "The Ranks", "আস-সাফ", "সারিবদ্ধ সৈন্যদল", "Medinan", 14),
        s(62, "الجمعة", "Al-Jumu'ah", "The Congregation, Friday", "আল-জুমুআহ", "জুমার দিন", "Medinan", 11),
        s(63, "المنافقون", "Al-Munafiqun", "The Hypocrites", "আল-মুনাফিকূন", "মুনাফিকগণ", "Medinan", 11),
        s(64, "التغابن", "At-Taghabun", "The Mutual Disillusion", "আত-তাগাবুন", "মোহমুক্তি", "Medinan", 18),
        s(65, "الطلاق", "At-Talaq", "The Divorce", "আত-তালাক", "তালাক", "Medinan", 12),
        s(66, "التحريم", "At-Tahrim", "The Prohibition", "আত-তাহরীম", "নিষিদ্ধকরণ", "Medinan", 12),
        s(67, "الملك", "Al-Mulk", "The Sovereignty", "আল-মুলক", "সার্বভৌম কর্তৃত্ব", "Meccan", 30),
        s(68, "القلم", "Al-Qalam", "The Pen", "আল-কলম", "কলম", "Meccan", 52),
        s(69, "الحاقة", "Al-Haqqah", "The Reality", "আল-হাক্কাহ", "নিশ্চিত সত্য", "Meccan", 52),
        s(70, "المعارج", "Al-Ma'arij", "The Ascending Stairways", "আল-মাআরিজ", "উন্নয়নের সোপান", "Meccan", 44),
        s(71, "نوح", "Nuh", "Noah", "নূহ", "নবী নূহ", "Meccan", 28),
        s(72, "الجن", "Al-Jinn", "The Jinn", "আল-জিন", "জিন জাতি", "Meccan", 28),
        s(73, "المزمل", "Al-Muzzammil", "The Enshrouded One", "আল-মুযযাম্মিল", "বস্ত্রাচ্ছাদনকারী", "Meccan", 20),
        s(74, "المدثر", "Al-Muddaththir", "The Cloaked One", "আল-মুদ্দাসসির", "চাদরাবৃত", "Meccan", 56),
        s(75, "القيامة", "Al-Qiyamah", "The Resurrection", "আল-কিয়ামাহ", "পুনরুথান", "Meccan", 40),
        s(76, "الإنسان", "Al-Insan", "The Man", "আল-ইনসান (আদ-দাহর)", "মানুষ", "Medinan", 31),
        s(77, "المرسلات", "Al-Mursalat", "The Emissaries", "আল-মুরসালাত", "প্রেরিত বায়ু", "Meccan", 50),
        s(78, "النبأ", "An-Naba", "The Tidings", "আন-নাবা", "মহাসংবাদ", "Meccan", 40),
        s(79, "النازعات", "An-Nazi'at", "Those Who Drag Forth", "আন-নাযিয়াত", "প্রচেষ্টাকারী ফেরেশতা", "Meccan", 46),
        s(80, "عبس", "'Abasa", "He Frowned", "আবাসা", "ভ্রুকুটি করলেন", "Meccan", 42),
        s(81, "التكوير", "At-Takwir", "The Overthrowing", "আত-তাকভীর", "অন্ধকারাচ্ছন্ন হওয়া", "Meccan", 29),
        s(82, "الانفطار", "Al-Infitar", "The Cleaving", "আল-ইনফিতার", "বিদীর্ণ হওয়া", "Meccan", 19),
        s(83, "المطففين", "Al-Mutaffifin", "The Defrauding", "আল-মুতাফফিফীন", "ওজনে কম দানকারী", "Meccan", 36),
        s(84, "الانشقاق", "Al-Inshiqaq", "The Sundering", "আল-ইনশিকাক", "খণ্ড-বিখণ্ড হওয়া", "Meccan", 25),
        s(85, "البروج", "Al-Buruj", "The Mansions of the Stars", "আল-বুরূজ", "নক্ষত্রপুঞ্জ", "Meccan", 22),
        s(86, "الطارق", "At-Tariq", "The Nightcomer", "আত-তারিক", "রাতের আগন্তুক", "Meccan", 17),
        s(87, "الأعلى", "Al-A'la", "The Most High", "আল-আলা", "সর্বোন্নত", "Meccan", 19),
        s(88, "الغاشية", "Al-Ghashiyah", "The Overwhelming", "আল-গাশিয়াহ", "বিহ্বলকারী ঘটনা", "Meccan", 26),
        s(89, "الفجر", "Al-Fajr", "The Dawn", "আল-ফজর", "ভোরবেলা", "Meccan", 30),
        s(90, "البلد", "Al-Balad", "The City", "আল-বালাদ", "নগরী", "Meccan", 20),
        s(91, "الشمس", "Ash-Shams", "The Sun", "আশ-শামস", "সূর্য", "Meccan", 15),
        s(92, "الليل", "Al-Layl", "The Night", "আল-লাইল", "রাত্রি", "Meccan", 21),
        s(93, "الضحى", "Ad-Duhaa", "The Morning Hours", "আদ-দুহা", "পূর্বাহ্ণের কিরণ", "Meccan", 11),
        s(94, "الشرح", "Ash-Sharh", "The Relief", "আল-ইনশিরাহ", "বক্ষ প্রশস্তকরণ", "Meccan", 8),
        s(95, "التين", "At-Tin", "The Fig", "আত-তীন", "ডুমুর", "Meccan", 8),
        s(96, "العلق", "Al-'Alaq", "The Clot", "আল-আলাক", "রক্তপিণ্ড", "Meccan", 19),
        s(97, "القدر", "Al-Qadr", "The Power", "আল-কদর", "মহিমান্বিত রজনী", "Meccan", 5),
        s(98, "البينة", "Al-Bayyinah", "The Clear Proof", "আল-বাইয়্যিনাহ", "সুস্পষ্ট প্রমাণ", "Medinan", 8),
        s(99, "الزلزلة", "Az-Zalzalah", "The Earthquake", "আয-যিলযাল", "ভূমিকম্প", "Medinan", 8),
        s(100, "العاديات", "Al-'Adiyat", "The Courser", "আল-আদিয়াত", "অভিযানকারী অশ্বরাজি", "Meccan", 11),
        s(101, "القارعة", "Al-Qari'ah", "The Calamity", "আল-কারিআহ", "মহাখটখটানি", "Meccan", 11),
        s(102, "التكاثر", "At-Takathur", "The Rivalry in World Increase", "আত-তাকাসুর", "প্রাচুর্যের প্রতিযোগিতা", "Meccan", 8),
        s(103, "العصر", "Al-'Asr", "The Declining Day", "আল-আসর", "সময় / অপরাহ্ণ", "Meccan", 3),
        s(104, "الهمزة", "Al-Humazah", "The Traducer", "আল-হুমাযাহ", "পরনিন্দাকারী", "Meccan", 9),
        s(105, "الفيل", "Al-Fil", "The Elephant", "আল-ফীল", "হাতি", "Meccan", 5),
        s(106, "قريش", "Quraysh", "Quraysh", "কুরাইশ", "কুরাইশ গোত্র", "Meccan", 4),
        s(107, "الماعون", "Al-Ma'un", "The Small Kindnesses", "আল-মাঊন", "নিত্যপ্রয়োজনীয় বস্তু", "Meccan", 7),
        s(108, "الكوثر", "Al-Kawthar", "The Abundance", "আল-কাওসার", "প্রাচুর্যপূর্ণ ঝর্ণা", "Meccan", 3),
        s(109, "الكافرون", "Al-Kafirun", "The Disbelievers", "আল-কাফিরূন", "অবিশ্বাসীগণ", "Meccan", 6),
        s(110, "النصر", "An-Nasr", "The Divine Support", "আন-নাসর", "আল্লাহর সাহায্য", "Medinan", 3),
        s(111, "المسد", "Al-Masad", "The Palm Fiber", "আল-লাহাব (মাসাদ)", "খেজুরের পাকানো রশি", "Meccan", 5),
        s(112, "الإخلاص", "Al-Ikhlas", "The Sincerity", "আল-ইখলাস", "একনিষ্ঠতা", "Meccan", 4),
        s(113, "الفلق", "Al-Falaq", "The Daybreak", "আল-ফালাক", "নিশির অবসান / ঊষা", "Meccan", 5),
        s(114, "الناس", "An-Nas", "Mankind", "আন-নাস", "মানবজাতি", "Meccan", 6)
    )

    /**
     * Frequently recited Salah Surahs (Al-Fatihah, Ad-Duha to Al-Qadr, Al-Asr, and last 10 Surahs).
     */
    val salahSurahNumbers: List<Int> = listOf(
        1, 93, 94, 95, 97, 103, 105, 106, 107, 108, 109, 110, 111, 112, 113, 114
    )

    /**
     * Juz' Amma / Para 30 (Surah An-Naba 78 through Surah An-Nas 114).
     */
    val juzAmmaSurahNumbers: List<Int> = (78..114).toList()

    /**
     * Returns the inclusive 1-based global ayah range for a given Surah (1..114),
     * e.g., Surah 1 -> 1..7, Surah 2 -> 8..293, Surah 114 -> 6231..6236.
     */
    fun globalAyahRangeForSurah(surahNumber: Int): IntRange {
        if (surahNumber !in 1..114) return IntRange.EMPTY
        var start = 1
        for (surah in all114Surahs) {
            if (surah.number == surahNumber) {
                return start until (start + surah.ayahCount)
            }
            start += surah.ayahCount
        }
        return IntRange.EMPTY
    }

    val preBundledAyahs: List<AyahEntity> = listOf(
        // Surah 1: Al-Fatihah
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 1, 1, "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "In the name of Allah, the Entirely Merciful, the Especially Merciful.", "পরম করুণাময় অসীম দয়ালু আল্লাহর নামে শুরু করছি।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/1.mp3", 1),
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 2, 2, "ٱلْحَمْدُ لِلَّهِ رَبِّ ٱلْعَٰلَمِينَ", "[All] praise is [due] to Allah, Lord of the worlds -", "যাবতীয় প্রশংসা বিশ্বজগতের প্রতিপালক আল্লাহরই জন্য।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/2.mp3", 1),
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 3, 3, "ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", "The Entirely Merciful, the Especially Merciful,", "যিনি পরম করুণাময়, অতি দয়ালু।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/3.mp3", 1),
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 4, 4, "مَٰلِكِ يَوْمِ ٱلدِّينِ", "Sovereign of the Day of Recompense.", "বিচার দিবসের একমাত্র অধিপতি।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/4.mp3", 1),
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 5, 5, "إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ", "It is You we worship and You we ask for help.", "আমরা কেবল আপনারই ইবাদত করি এবং আপনারই কাছে সাহায্য প্রার্থনা করি।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/5.mp3", 1),
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 6, 6, "ٱهْدِنَا ٱلصِّرَٰطَ ٱلْمُسْتَقِيمَ", "Guide us to the straight path -", "আমাদেরকে সরল-সঠিক পথ প্রদর্শন করুন।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6.mp3", 1),
        AyahEntity(1, "Al-Fatihah", "الفاتحة", 7, 7, "صِرَٰطَ ٱلَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ ٱلْمَغْضُوبِ عَلَيْهِمْ وَلَا ٱلضَّآلِّينَ", "The path of those upon whom You have bestowed favor, not of those who have evoked [Your] anger or of those who are astray.", "তাদের পথ, যাদের প্রতি আপনি অনুগ্রহ দান করেছেন; তাদের পথ নয়, যারা ক্রোধনিপতিত ও পথভ্রষ্ট।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/7.mp3", 1),
        // Surah 112: Al-Ikhlas
        AyahEntity(112, "Al-Ikhlas", "الإخلاص", 1, 6222, "قُلْ هُوَ ٱللَّهُ أَحَدٌ", "Say, 'He is Allah, [who is] One,", "বলুন, তিনি আল্লাহ, এক ও অদ্বিতীয়।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6222.mp3", 30),
        AyahEntity(112, "Al-Ikhlas", "الإخلاص", 2, 6223, "ٱللَّهُ ٱلصَّمَدُ", "Allah, the Eternal Refuge.", "আল্লাহ অমুখাপেক্ষী (সকলেই তাঁর মুখাপেক্ষী)।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6223.mp3", 30),
        AyahEntity(112, "Al-Ikhlas", "الإخلاص", 3, 6224, "لَمْ يَلِدْ وَلَمْ يُولَدْ", "He neither begets nor is born,", "তিনি কাউকে জন্ম দেননি এবং তাঁকেও জন্ম দেওয়া হয়নি।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6224.mp3", 30),
        AyahEntity(112, "Al-Ikhlas", "الإخلاص", 4, 6225, "وَلَمْ يَكُن لَّهُۥ كُفُوًا أَحَدٌۢ", "Nor is there to Him any equivalent.'", "এবং তাঁর সমতুল্য কেউই নেই।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6225.mp3", 30),
        // Surah 113: Al-Falaq
        AyahEntity(113, "Al-Falaq", "الفلق", 1, 6226, "قُلْ أَعُوذُ بِرَبِّ ٱلْفَلَقِ", "Say, 'I seek refuge in the Lord of daybreak", "বলুন, আমি আশ্রয় গ্রহণ করছি প্রভাতের পালনকর্তার,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6226.mp3", 30),
        AyahEntity(113, "Al-Falaq", "الفلق", 2, 6227, "مِن شَرِّ مَا خَلَقَ", "From the evil of that which He created", "তিনি যা সৃষ্টি করেছেন তার অনিষ্ট থেকে,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6227.mp3", 30),
        AyahEntity(113, "Al-Falaq", "الفلق", 3, 6228, "وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ", "And from the evil of darkness when it settles", "অন্ধকার রাত্রির অনিষ্ট থেকে যখন তা সমাগত হয়,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6228.mp3", 30),
        AyahEntity(113, "Al-Falaq", "الفلق", 4, 6229, "وَمِن شَرِّ ٱلنَّفَّٰثَٰتِ فِى ٱلْعُقَدِ", "And from the evil of the blowers in knots", "গ্রন্থিতে ফুঁৎকার দিয়ে জাদুকারিণীদের অনিষ্ট থেকে,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6229.mp3", 30),
        AyahEntity(113, "Al-Falaq", "الفلق", 5, 6230, "وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ", "And from the evil of an envier when he envies.'", "এবং হিংসুকের অনিষ্ট থেকে যখন সে হিংসা করে।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6230.mp3", 30),
        // Surah 114: An-Nas
        AyahEntity(114, "An-Nas", "الناس", 1, 6231, "قُلْ أَعُوذُ بِرَبِّ ٱلنَّاسِ", "Say, 'I seek refuge in the Lord of mankind,", "বলুন, আমি আশ্রয় গ্রহণ করছি মানুষের পালনকর্তার,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6231.mp3", 30),
        AyahEntity(114, "An-Nas", "الناس", 2, 6232, "مَلِكِ ٱلنَّاسِ", "The Sovereign of mankind,", "মানুষের অধিপতির,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6232.mp3", 30),
        AyahEntity(114, "An-Nas", "الناس", 3, 6233, "إِلَٰهِ ٱلنَّاسِ", "The God of mankind,", "মানুষের সত্য ইলাহের কাছে,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6233.mp3", 30),
        AyahEntity(114, "An-Nas", "الناس", 4, 6234, "مِن شَرِّ ٱلْوَسْوَاسِ ٱلْخَنَّاسِ", "From the evil of the retreating whisperer -", "আত্মগোপনকারী কুমন্ত্রণাদাতার অনিষ্ট থেকে,", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6234.mp3", 30),
        AyahEntity(114, "An-Nas", "الناس", 5, 6235, "ٱلَّذِى يُوَسْوِسُ فِى صُدُورِ ٱلنَّاسِ", "Who whispers [evil] into the breasts of mankind -", "যে মানুষের অন্তরে কুমন্ত্রণা দেয়—", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6235.mp3", 30),
        AyahEntity(114, "An-Nas", "الناس", 6, 6236, "مِنَ ٱلْجِنَّةِ وَٱلنَّاسِ", "From among the jinn and mankind.'", "জিনের মধ্য থেকে অথবা মানুষের মধ্য থেকে।", "https://cdn.islamic.network/quran/audio/128/ar.alafasy/6236.mp3", 30)
    )
}
