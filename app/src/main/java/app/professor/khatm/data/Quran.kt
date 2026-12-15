package app.professor.khatm.data

import android.content.Context

object Quran {
    const val TOTAL = 6236

    val NAMES = arrayOf(
        "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال", "التوبة", "يونس",
        "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف", "مريم", "طه",
        "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم",
        "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
        "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
        "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
        "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
        "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
        "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
        "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
        "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
        "المسد", "الإخلاص", "الفلق", "الناس"
    )

    val TRANSLATIONS = linkedMapOf(
        "ku_bamoki" to "محەمەد ساڵح بامۆکی",
        "ku_burhan" to "تەفسیری ئاسان — بورهان محەمەد ئەمین"
    )

    /** surahStart[s-1] = global index of ayah 1 of surah s; surahStart[114] = TOTAL */
    val surahStart: IntArray = IntArray(115).also { a ->
        for (i in 0 until 114) a[i + 1] = a[i] + QuranMeta.VERSE_COUNTS[i]
    }

    private val cache = HashMap<String, Array<String>>()

    fun load(ctx: Context, name: String): Array<String> = synchronized(cache) {
        cache.getOrPut(name) {
            ctx.applicationContext.assets.open("$name.txt").bufferedReader(Charsets.UTF_8)
                .readLines().filter { it.isNotEmpty() }.toTypedArray()
        }
    }

    fun ar(ctx: Context) = load(ctx, "ar")
    fun tr(ctx: Context, key: String = Prefs.translation) = load(ctx, key)
    fun tafsir(ctx: Context) = load(ctx, "tafsir_muyassar")

    fun index(surah: Int, ayah: Int) = surahStart[surah - 1] + ayah - 1

    fun surahOf(i: Int): Int {
        var lo = 0; var hi = 113
        while (lo < hi) {
            val mid = (lo + hi + 1) / 2
            if (surahStart[mid] <= i) lo = mid else hi = mid - 1
        }
        return lo + 1
    }

    fun ayahOf(i: Int) = i - surahStart[surahOf(i) - 1] + 1
    fun versesIn(s: Int) = QuranMeta.VERSE_COUNTS[s - 1]
    fun isMakki(s: Int) = QuranMeta.MAKKI[s - 1] == '1'
    fun name(s: Int) = NAMES[s - 1]

    private fun lastLE(arr: IntArray, i: Int): Int {
        var r = 0
        for (k in arr.indices) if (arr[k] <= i) r = k else break
        return r
    }
    fun juzOf(i: Int) = lastLE(QuranMeta.JUZ_START, i) + 1
    fun pageOf(i: Int) = lastLE(QuranMeta.PAGE_START, i) + 1
    fun hizbOf(i: Int) = lastLE(QuranMeta.QUARTER_START, i) / 4 + 1
    fun isSajda(i: Int) = QuranMeta.SAJDA.contains(i)

    fun ref(i: Int) = "${name(surahOf(i))} · ${Ku.num(ayahOf(i))}"

    fun audioUrl(i: Int, reciter: String = Prefs.reciter): String {
        val s = surahOf(i); val a = ayahOf(i)
        return "https://everyayah.com/data/$reciter/%03d%03d.mp3".format(java.util.Locale.US, s, a)
    }

    private val diacritics = Regex("[ؐ-ًؚ-ٰٟۖ-ۭ࣓-ࣿـ]")
    fun normalize(s: String): String = diacritics.replace(s, "")
        .replace('ٱ', 'ا').replace('أ', 'ا').replace('إ', 'ا').replace('آ', 'ا')
        .replace('ى', 'ي').replace('ی', 'ي').replace('ة', 'ه').replace('ە', 'ه')
        .replace('ك', 'ک').replace('ؤ', 'و').replace('ئ', 'ي').replace('ھ', 'ه')

    private var normAr: Array<String>? = null

    fun search(ctx: Context, query: String, limit: Int = 200): List<Int> {
        val q = normalize(query.trim())
        if (q.length < 2) return emptyList()
        val na = normAr ?: ar(ctx).map { normalize(it) }.toTypedArray().also { normAr = it }
        val t = tr(ctx)
        val out = ArrayList<Int>()
        for (i in 0 until TOTAL) {
            if (na[i].contains(q) || normalize(t[i]).contains(q)) { out.add(i); if (out.size >= limit) break }
        }
        return out
    }

    fun searchSurah(query: String): List<Int> {
        val q = normalize(query.trim()); if (q.isEmpty()) return (1..114).toList()
        q.toIntOrNull()?.let { if (it in 1..114) return listOf(it) }
        Ku.parse(query.trim())?.let { if (it in 1..114) return listOf(it) }
        return (1..114).filter { normalize(NAMES[it - 1]).contains(q) }
    }
}

object Ku {
    private const val DIGITS = "٠١٢٣٤٥٦٧٨٩"
    fun num(n: Int): String = n.toString().map { if (it.isDigit()) DIGITS[it - '0'] else it }.joinToString("")
    /** Eastern Arabic / Persian digits → 0-9 (for codes typed on a Kurdish keyboard) */
    fun latin(s: String): String = s.map { c -> when (c) { in '٠'..'٩' -> '0' + (c - '٠'); in '۰'..'۹' -> '0' + (c - '۰'); else -> c } }.joinToString("")
    fun str(s: String): String = s.map { if (it in '0'..'9') DIGITS[it - '0'] else it }.joinToString("")
    fun parse(s: String): Int? = s.map { c -> val k = DIGITS.indexOf(c); if (k >= 0) ('0' + k) else c }
        .joinToString("").toIntOrNull()
    fun time(minutesOfDay: Int): String {
        val h = (minutesOfDay / 60) % 24; val m = minutesOfDay % 60
        val h12 = if (h % 12 == 0) 12 else h % 12
        return str("%d:%02d".format(java.util.Locale.US, h12, m)) + (if (h < 12) " پ.ن" else " د.ن")
    }
    fun duration(totalMin: Int): String {
        val h = totalMin / 60; val m = totalMin % 60
        return when {
            h > 0 && m > 0 -> "${num(h)} کاتژمێر و ${num(m)} خولەک"
            h > 0 -> "${num(h)} کاتژمێر"
            else -> "${num(m)} خولەک"
        }
    }
}
