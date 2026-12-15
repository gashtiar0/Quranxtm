package app.professor.khatm.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * All tafsirs. Three are bundled in the app (work offline); the rest come from the free
 * Tafsir API (github.com/spa5k/tafsir_api, pinned release) or QuranEnc.com one ayah at a time and are
 * cached on the phone, so each ayah needs the internet only once.
 */
object Tafsir {
    class Src(val key: String, val name: String, val group: Int, val offline: Boolean = false, val rtlArabic: Boolean = false)

    const val G_KURDISH = 0
    const val G_ARABIC = 1
    const val G_OTHER = 2
    val GROUPS = listOf("کوردی", "عەرەبی", "زمانەکانی تر")

    val SOURCES = listOf(
        // ---- Kurdish ----
        Src("ku_burhan", "تەفسیری ئاسان (بورهان)", G_KURDISH, offline = true),
        Src("ku_bamoki", "بامۆکی", G_KURDISH, offline = true),
        Src("kurdish-mokhtasar", "پوختەی تەفسیر (موختەسەر)", G_KURDISH),
        Src("qe:kurdish_bamoki", "بامۆکی (پێداچوونەوەی ڕواد + پەراوێز)", G_KURDISH),
        Src("kurd-tafsir-rebar", "تەفسیری ڕێبەر", G_KURDISH),
        Src("bulk:sanahi", "تەفسیرا ساناهی — تەحسین دۆسکی (بادینی)", G_KURDISH),
        // ---- Arabic ----
        Src("tafsir_muyassar", "التفسير الميسر", G_ARABIC, offline = true, rtlArabic = true),
        Src("ar-tafsir-ibn-kathir", "تفسير ابن كثير", G_ARABIC, rtlArabic = true),
        Src("ar-tafsir-as-saadi", "تفسير السعدي", G_ARABIC, rtlArabic = true),
        Src("ar-tafsir-al-jalalayn", "تفسير الجلالين", G_ARABIC, rtlArabic = true),
        Src("ar-tafsir-al-tabari", "تفسير الطبري", G_ARABIC, rtlArabic = true),
        Src("ar-tafseer-al-qurtubi", "تفسير القرطبي", G_ARABIC, rtlArabic = true),
        Src("ar-tafsir-al-baghawi", "تفسير البغوي", G_ARABIC, rtlArabic = true),
        Src("ar-tafsir-al-mukhtasar", "المختصر في التفسير", G_ARABIC, rtlArabic = true),
        Src("ar-tafsir-al-wasit", "التفسير الوسيط (طنطاوي)", G_ARABIC, rtlArabic = true),
        Src("ar-tafseer-tahrir-al-tanwir", "التحرير والتنوير (ابن عاشور)", G_ARABIC, rtlArabic = true),
        Src("tafsir-ibn-uthaymeen", "تفسير ابن عثيمين", G_ARABIC, rtlArabic = true),
        Src("adwa-al-bayan", "أضواء البيان (الشنقيطي)", G_ARABIC, rtlArabic = true),
        Src("fath-al-qadir-al-shawkani", "فتح القدير (الشوكاني)", G_ARABIC, rtlArabic = true),
        Src("tafsir-al-baydawi", "تفسير البيضاوي", G_ARABIC, rtlArabic = true),
        Src("tafsir-al-razi", "تفسير الرازي", G_ARABIC, rtlArabic = true),
        Src("tafsir-al-alusi", "روح المعاني (الآلوسي)", G_ARABIC, rtlArabic = true),
        Src("tafsir-al-nasafi", "تفسير النسفي", G_ARABIC, rtlArabic = true),
        Src("tafsir-ibn-juzay", "التسهيل (ابن جزي)", G_ARABIC, rtlArabic = true),
        Src("al-kashshaf-al-zamakhshari", "الكشاف (الزمخشري)", G_ARABIC, rtlArabic = true),
        Src("al-wajiz-wahidi", "الوجيز (الواحدي)", G_ARABIC, rtlArabic = true),
        Src("ar-tafseer-tanwir-al-miqbas", "تنوير المقباس (ابن عباس)", G_ARABIC, rtlArabic = true),
        Src("tadabbur-wa-amal", "تدبر وعمل", G_ARABIC, rtlArabic = true),
        Src("al-muyassar-fi-al-gharib", "غريب القرآن (الميسر)", G_ARABIC, rtlArabic = true),
        Src("al-i-rab-al-muyassar", "إعراب القرآن (الميسر)", G_ARABIC, rtlArabic = true),
        // ---- Other languages ----
        Src("persian-mokhtasar", "فارسی — موختەسەر", G_OTHER),
        Src("fr-tafsir-as-saadi", "فارسی — سەعدی", G_OTHER),
        Src("turkish-mokhtasar", "Türkçe — Muhtasar", G_OTHER),
        Src("tr-tafsir-ibne-kathir", "Türkçe — İbn Kesir", G_OTHER),
        Src("en-tafisr-ibn-kathir", "English — Ibn Kathir", G_OTHER),
        Src("en-al-jalalayn", "English — Jalalayn", G_OTHER),
        Src("en-tafsir-al-mukhtasar", "English — Al-Mukhtasar", G_OTHER),
    )

    private const val SANAHI = "cda223b82086a47bc53f4833ff5b312ac1f08665"
    private val BULK = mapOf(
        "bulk:sanahi" to listOf(
            "https://cdn.jsdelivr.net/gh/azadlinavay/tefsira-sanahi-api@$SANAHI/database/data/tafsir_ku.json",
            "https://raw.githubusercontent.com/azadlinavay/tefsira-sanahi-api/$SANAHI/database/data/tafsir_ku.json",
        )
    )

    private val bulkLock = Mutex()

    fun find(key: String): Src = SOURCES.firstOrNull { it.key == key } ?: SOURCES[0]

    private const val VERSION = "v1.2.3"
    private val BASES = listOf(
        "https://cdn.jsdelivr.net/gh/spa5k/tafsir_api@$VERSION/tafsir",
        "https://fastly.jsdelivr.net/gh/spa5k/tafsir_api@$VERSION/tafsir",
        "https://gcore.jsdelivr.net/gh/spa5k/tafsir_api@$VERSION/tafsir",
        "https://raw.githubusercontent.com/spa5k/tafsir_api/$VERSION/tafsir",
    )

    private fun cacheFile(ctx: Context, key: String, i: Int) =
        File(File(ctx.filesDir, "tafsir/$key"), "$i.txt")

    fun isCached(ctx: Context, key: String, i: Int) = find(key).offline || cacheFile(ctx, key.replace(':', '_'), i).exists()

    /** Text of tafsir [key] for global ayah index [i]. Throws IOException when offline and not cached. */
    suspend fun get(ctx: Context, key: String, i: Int): String = withContext(Dispatchers.IO) {
        val src = find(key)
        if (src.offline) {
            val arr = if (key == "tafsir_muyassar") Quran.tafsir(ctx) else Quran.load(ctx, key)
            return@withContext arr[i]
        }
        val f = cacheFile(ctx, key.replace(':', '_'), i)
        if (f.exists()) return@withContext f.readText()
        val s = Quran.surahOf(i); val a = Quran.ayahOf(i)
        if (key.startsWith("bulk:")) bulkLock.withLock {
            if (f.exists()) return@withContext f.readText()
            // a whole tafsir in one file: download once, then split into the per-ayah cache
            val url = BULK[key] ?: throw IOException("unknown")
            var body: String? = null; var last: Exception? = null
            for (u in url) {
                try {
                    val c = (URL(u).openConnection() as HttpURLConnection).apply { connectTimeout = 10000; readTimeout = 60000 }
                    if (c.responseCode != 200) { c.disconnect(); last = IOException("HTTP ${c.responseCode}"); continue }
                    body = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }; c.disconnect(); break
                } catch (e: Exception) { last = e }
            }
            if (body == null) throw IOException(last?.message ?: "network")
            val root = JSONObject(body)
            for (su in 1..114) {
                val arr = root.optJSONArray(su.toString()) ?: continue
                for (k in 0 until arr.length()) {
                    if (k >= Quran.versesIn(su)) break
                    val cf = cacheFile(ctx, key.replace(':', '_'), Quran.index(su, k + 1))
                    cf.parentFile?.mkdirs(); cf.writeText(clean(arr.optString(k)))
                }
            }
            if (f.exists()) return@withContext f.readText()
            throw IOException("missing")
        }
        if (key.startsWith("qe:")) {
            // QuranEnc.com (Rowwad Translation Center): translation + footnotes
            val c = (URL("https://quranenc.com/api/v1/translation/aya/${key.removePrefix("qe:")}/$s/$a").openConnection() as HttpURLConnection)
                .apply { connectTimeout = 8000; readTimeout = 15000 }
            if (c.responseCode != 200) { c.disconnect(); throw IOException("HTTP ${c.responseCode}") }
            val body = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            c.disconnect()
            val r = JSONObject(body).getJSONObject("result")
            val tr = r.optString("translation").trim()
            val notes = r.optString("footnotes").trim().takeIf { it.isNotEmpty() && it != "null" }
            val text = clean(if (notes != null) "$tr\n\n📝 پەراوێز:\n$notes" else tr)
            f.parentFile?.mkdirs(); f.writeText(text)
            return@withContext text
        }
        var last: Exception? = null
        for (base in BASES) {
            try {
                val c = (URL("$base/$key/$s/$a.json").openConnection() as HttpURLConnection).apply {
                    connectTimeout = 8000; readTimeout = 15000
                }
                if (c.responseCode != 200) { c.disconnect(); last = IOException("HTTP ${c.responseCode}"); continue }
                val body = c.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                c.disconnect()
                val text = clean(JSONObject(body).optString("text"))
                f.parentFile?.mkdirs()
                f.writeText(text)
                return@withContext text
            } catch (e: Exception) { last = e }
        }
        throw IOException(last?.message ?: "network")
    }

    private fun clean(t: String): String = t
        .replace(Regex("\\[\\[.*?]]", RegexOption.DOT_MATCHES_ALL), "")   // editors' footnotes
        .replace(Regex("<[^>]+>"), "")
        .replace("\r", "")
        .replace(Regex("\n{3,}"), "\n\n")
        .trim()
}
