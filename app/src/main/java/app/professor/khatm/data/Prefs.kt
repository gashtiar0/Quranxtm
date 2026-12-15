package app.professor.khatm.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableStateOf
import java.time.LocalDate
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

/** App settings + khatm state. Backed by SharedPreferences and observable from Compose. */
object Prefs {
    private lateinit var sp: SharedPreferences
    private val inited get() = ::sp.isInitialized

    fun init(ctx: Context) {
        if (inited) return
        sp = ctx.applicationContext.getSharedPreferences("khatm", Context.MODE_PRIVATE)
        props.forEach { it.load() }
        if (reciter == "Abdul_Basit_Murattal_64kbps") reciter = "Abdul_Basit_Murattal_192kbps"
        if (reciter == "Husary_64kbps") reciter = "Husary_128kbps"
    }

    private val props = mutableListOf<P<*>>()

    private class P<T>(val key: String, val def: T) : ReadWriteProperty<Any?, T> {
        val state = mutableStateOf(def)
        @Suppress("UNCHECKED_CAST")
        fun load() {
            state.value = when (def) {
                is Int -> sp.getInt(key, def) as T
                is Long -> sp.getLong(key, def) as T
                is Float -> sp.getFloat(key, def) as T
                is Boolean -> sp.getBoolean(key, def) as T
                is String -> (sp.getString(key, def) ?: def) as T
                else -> def
            }
        }
        override fun getValue(thisRef: Any?, property: KProperty<*>): T = state.value
        override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
            state.value = value
            val e = sp.edit()
            when (value) {
                is Int -> e.putInt(key, value)
                is Long -> e.putLong(key, value)
                is Float -> e.putFloat(key, value)
                is Boolean -> e.putBoolean(key, value)
                is String -> e.putString(key, value)
            }
            e.apply()
        }
    }

    private fun <T> p(key: String, def: T): P<T> = P(key, def).also { props.add(it) }

    // ---- Khatm ----
    var position by p("position", 0)            // global index of next ayah to read
    var khatmCount by p("khatmCount", 0)
    var khatmStartDay by p("khatmStartDay", LocalDate.now().toEpochDay())
    var goalDays by p("goalDays", 30)
    var dayStartDay by p("dayStartDay", -1L)
    var dayStartPos by p("dayStartPos", 0)
    var readLog by p("readLog", "")               // "epochDay:count;..."
    var bookmarks by p("bookmarks", "")           // "idx,idx"
    var justCompleted by p("justCompleted", false)

    // ---- Lock screen ----
    var lockEnabled by p("lockEnabled", true)
    var postsEnabled by p("postsEnabled", true)      // receive posts from the app's admin
    var postsList by p("postsList", "[]")
    var postsLastId by p("postsLastId", "")
    var postsUnread by p("postsUnread", 0)
    var postsRead by p("postsRead", "")              // ids of posts the user has opened, comma separated
    var adminKey by p("adminKey", "")                // admin's private signing key (only on the admin's phone)
    val serviceNeeded get() = lockEnabled || postsEnabled
    var lockTafsir by p("lockTafsir", false)        // show the tafsir inline on the screen-on card
    var lockMode by p("lockMode", 0)              // 0 = khatm (show where you stopped), 1 = hifz (memorisation)
    var hifzLockHide by p("hifzLockHide", 0)      // hide mode on the hifz lock card
    var hifzSurah by p("hifzSurah", 0)            // surah chosen for the hifz lock card (0 = not chosen)
    var hifzSurahPos by p("hifzSurahPos", 0)
    var hifzTafsir by p("hifzTafsir", "")           // tafsir shown under each ayah on the hifz card ("" = none)      // last ayah (0-based in surah) seen on the hifz lock card
    var tafsirKey by p("tafsirKey", "ku_burhan")
    var lockTrigger by p("lockTrigger2", 1)       // 0 = on lock screen, 1 = after unlock, 2 = both
    var ayahsPerShow by p("ayahsPerShow", 1)
    var minGapMin by p("minGapMin", 0)            // 0 = every time
    var quietEnabled by p("quietEnabled", false)
    var quietFrom by p("quietFrom", 23 * 60)
    var quietTo by p("quietTo", 5 * 60)
    var lastShown by p("lastShown", 0L)
    var showLockExtras by p("showLockExtras", true)

    // ---- Reading ----
    var showTranslation by p("showTranslation", true)
    var translation by p("translation", "ku_bamoki")
    var reciter by p("reciter", "Alafasy_128kbps")
    var arabicSize by p("arabicSize", 28)
    var transSize by p("transSize", 16)
    var theme by p("theme", 0)                    // 0 system, 1 light, 2 dark
    var palette by p("palette", 0)
    var popupStyle by p("popupStyle", 0)          // 0 floating card, 1 full screen
    var lastReadSurah by p("lastReadSurah", 1)
    var lastReadAyah by p("lastReadAyah", 1)

    // ---- Prayer ----
    var lat by p("lat", 36.1911f)
    var lng by p("lng", 44.0092f)
    var city by p("city", "هەولێر")
    var method by p("method", 0)
    var asrHanafi by p("asrHanafi", false)
    var adjust by p("adjust", "0,0,0,0,0,0")
    var useOfficial by p("useOfficial", true)    // Kurdistan official tables

    // ---- Reminders ----
    var notifPrayer by p("notifPrayer", true)
    var notifMulk by p("notifMulk", true)
    var mulkTime by p("mulkTime", 22 * 60)
    var notifMorning by p("notifMorning", true)
    var morningTime by p("morningTime", 6 * 60 + 30)
    var notifEvening by p("notifEvening", true)
    var eveningTime by p("eveningTime", 17 * 60)
    var notifKahf by p("notifKahf", true)
    var notifSleep by p("notifSleep", false)

    // ---- Daily done markers ----
    var morningDone by p("morningDone", -1L)
    var eveningDone by p("eveningDone", -1L)
    var mulkDone by p("mulkDone", -1L)
    var kahfDone by p("kahfDone", -1L)

    var tasbihTotal by p("tasbihTotal", 0)

    // ---- Hiding / memorisation ----
    var popupHide by p("popupHide", 0)            // 0 show, 1 blur, 2 first-word hint, 3 hide every word
    var readerHide by p("readerHide", 2)

    // ---- Adhan ----
    var adhanEnabled by p("adhanEnabled2", true)
    var adhanVoice by p("adhanVoice", "Athan Makkah.mp3")
    var fajrVoice by p("fajrVoice", "Athan Al-fajer - Malek chebae.mp3")
    var adhanMask by p("adhanMask", "11111")     // fajr, dhuhr, asr, maghrib, isha
    var customAdhan by p("customAdhan", "")       // content:// uri
    var adhanVolume by p("adhanVolume2", 100)
    var adhanBoost by p("adhanBoost", true)       // loudness enhancer for quiet recordings

    // ---- Audio ----
    var audioSpeed by p("audioSpeed", 1.0f)
    var continuousPlay by p("continuousPlay", true)

    // ---- More reminders ----
    var notifFast by p("notifFast", true)
    var notifAyah by p("notifAyah", true)
    var ayahTime by p("ayahTime", 10 * 60)

    // ---- Hifz planner ----
    var hifzFrom by p("hifzFrom", -1)
    var hifzTo by p("hifzTo", -1)
    var hifzPos by p("hifzPos", -1)
    var hifzPerDay by p("hifzPerDay", 5)
    var hifzItems by p("hifzItems", "")           // "start-end:stage:dueDay;"
    var quizBest by p("quizBest", 0)
    var mushafSize by p("mushafSize", 24)
    var tajweed by p("tajweed", false)
    var mushafPage by p("mushafPage", 1)

    // ---- Prayer tracker ----
    var prayerLog by p("prayerLog", "")           // "epochDay:bits;"
    var qada by p("qada", "0,0,0,0,0")
    var onboarded by p("onboarded", false)

    fun today(): Long = LocalDate.now().toEpochDay()

    fun exportJson(): String {
        val o = org.json.JSONObject()
        sp.all.forEach { (k, v) -> o.put(k, org.json.JSONArray().put(v?.javaClass?.simpleName ?: "").put(v)) }
        return o.toString(2)
    }

    fun importJson(json: String): Boolean = try {
        val o = org.json.JSONObject(json); val e = sp.edit()
        o.keys().forEach { k ->
            val a = o.getJSONArray(k)
            when (a.getString(0)) {
                "Integer" -> e.putInt(k, a.getInt(1)); "Long" -> e.putLong(k, a.getLong(1))
                "Float" -> e.putFloat(k, a.getDouble(1).toFloat()); "Boolean" -> e.putBoolean(k, a.getBoolean(1))
                "String" -> e.putString(k, a.getString(1))
            }
        }
        e.commit(); props.forEach { it.load() }; true
    } catch (e: Exception) { false }

    // ---------------- Khatm logic ----------------
    private fun ensureDay() {
        val t = today()
        if (dayStartDay != t) { dayStartDay = t; dayStartPos = position }
    }

    fun logMap(): MutableMap<Long, Int> {
        val m = sortedMapOf<Long, Int>()
        readLog.split(';').filter { it.contains(':') }.forEach {
            val (d, c) = it.split(':'); m[d.toLong()] = c.toIntOrNull() ?: 0
        }
        return m
    }

    private fun saveLog(m: Map<Long, Int>) {
        val cutoff = today() - 120
        readLog = m.filterKeys { it >= cutoff }.entries.joinToString(";") { "${it.key}:${it.value}" }
    }

    /** Mark [n] ayat as read starting from current position. Returns true if khatm completed. */
    fun markRead(n: Int): Boolean {
        ensureDay()
        val m = logMap(); val t = today()
        m[t] = (m[t] ?: 0) + n
        saveLog(m)
        val np = position + n
        return if (np >= Quran.TOTAL) {
            khatmCount += 1
            position = 0
            khatmStartDay = t
            dayStartPos = 0
            justCompleted = true
            true
        } else { position = np; false }
    }

    fun moveTo(idx: Int) {
        ensureDay()
        position = idx.coerceIn(0, Quran.TOTAL - 1)
        dayStartPos = position
    }

    fun todayRead(): Int = logMap()[today()] ?: 0

    fun dailyTarget(): Int {
        ensureDay()
        val elapsed = (today() - khatmStartDay).toInt()
        val daysLeft = (goalDays - elapsed).coerceAtLeast(1)
        val remaining = Quran.TOTAL - dayStartPos
        return ((remaining + daysLeft - 1) / daysLeft).coerceAtLeast(1)
    }

    fun streak(): Int {
        val m = logMap(); var d = today(); var s = 0
        if ((m[d] ?: 0) == 0) d -= 1
        while ((m[d] ?: 0) > 0) { s++; d-- }
        return s
    }

    fun bookmarkSet(): Set<Int> = bookmarks.split(',').mapNotNull { it.toIntOrNull() }.toSet()
    fun toggleBookmark(i: Int) {
        val s = bookmarkSet().toMutableSet(); if (!s.add(i)) s.remove(i)
        bookmarks = s.sorted().joinToString(",")
    }

    fun prayedBits(day: Long = today()): Int =
        prayerLog.split(';').firstOrNull { it.startsWith("$day:") }?.substringAfter(':')?.toIntOrNull() ?: 0

    fun togglePrayed(k: Int, day: Long = today()) {
        val m = prayerLog.split(';').filter { it.contains(':') }.associate { it.substringBefore(':').toLong() to (it.substringAfter(':').toIntOrNull() ?: 0) }.toMutableMap()
        m[day] = (m[day] ?: 0) xor (1 shl k)
        val cutoff = today() - 60
        prayerLog = m.filterKeys { it >= cutoff }.entries.joinToString(";") { "${it.key}:${it.value}" }
    }

    fun qadaArr(): IntArray { val a = qada.split(',').map { it.toIntOrNull() ?: 0 }; return IntArray(5) { a.getOrElse(it) { 0 } } }
    fun setQada(i: Int, v: Int) { val a = qadaArr(); a[i] = v.coerceAtLeast(0); qada = a.joinToString(",") }
    fun adhanOn(k: Int) = adhanMask.getOrElse(k) { '1' } == '1'
    fun setAdhanOn(k: Int, on: Boolean) { val c = adhanMask.padEnd(5, '1').toCharArray(); c[k] = if (on) '1' else '0'; adhanMask = String(c) }

    fun adjustArr(): IntArray {
        val a = adjust.split(',').map { it.trim().toIntOrNull() ?: 0 }
        return IntArray(6) { a.getOrElse(it) { 0 } }
    }
    fun setAdjust(i: Int, v: Int) { val a = adjustArr(); a[i] = v; adjust = a.joinToString(",") }
}
