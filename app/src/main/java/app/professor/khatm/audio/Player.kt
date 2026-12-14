package app.professor.khatm.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.Quran
import org.json.JSONArray
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
object AyahPlayer {
    private var player: ExoPlayer? = null
    private var cache: SimpleCache? = null
    private var indices: List<Int> = emptyList()
    val playing = mutableStateOf(false)
    val current = mutableIntStateOf(-1)
    val loading = mutableStateOf(false)
    val error = mutableStateOf<String?>(null)
    private val handler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable { stop() }
    val sleepAt = mutableStateOf(0L)
    private var lastRange: IntRange? = null
    private var lastRepeat = 1
    private var appCtx: Context? = null

    /** Reciters served as whole-surah files from mp3quran.net with per-ayah timing. key = "mq:<folder>:<readId>" */
    private fun isMq(key: String) = key.startsWith("mq:")

    private fun ensure(ctx: Context): ExoPlayer = player ?: run {
        appCtx = ctx.applicationContext
        val c = cache ?: SimpleCache(File(ctx.cacheDir, "audio"), LeastRecentlyUsedCacheEvictor(400L * 1024 * 1024),
            StandaloneDatabaseProvider(ctx.applicationContext)).also { cache = it }
        val ds = CacheDataSource.Factory().setCache(c)
            .setUpstreamDataSourceFactory(DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true))
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
        ExoPlayer.Builder(ctx.applicationContext).setMediaSourceFactory(DefaultMediaSourceFactory(ds)).build().also { p ->
            p.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { playing.value = isPlaying }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    current.intValue = indices.getOrElse(p.currentMediaItemIndex) { -1 }
                }
                override fun onPlaybackStateChanged(state: Int) {
                    loading.value = state == Player.STATE_BUFFERING
                    if (state == Player.STATE_ENDED) {
                        playing.value = false
                        val last = indices.lastOrNull() ?: -1
                        val r = lastRange
                        if (Prefs.continuousPlay && r != null && r.last == last && last in 0 until Quran.TOTAL - 1 && lastRepeat == 1 &&
                            Quran.ayahOf(last) == Quran.versesIn(Quran.surahOf(last))) {
                            val ns = Quran.surahOf(last) + 1
                            appCtx?.let { play(it, Quran.surahStart[ns - 1], Quran.surahStart[ns] - 1) }
                        } else current.intValue = -1
                    }
                }
                override fun onPlayerError(e: PlaybackException) {
                    error.value = "دەنگ لێنەدرا — پەیوەندی ئینتەرنێت بپشکنە"
                    playing.value = false; loading.value = false
                }
            })
            player = p
        }
    }

    // ---------- mp3quran timing ----------
    private val timingMem = HashMap<String, Map<Int, Pair<Long, Long>>>()

    private fun timing(ctx: Context, read: String, surah: Int): Map<Int, Pair<Long, Long>>? {
        val key = "${read}_$surah"
        timingMem[key]?.let { return it }
        val f = File(File(ctx.filesDir, "timing").apply { mkdirs() }, "$key.json")
        val text = if (f.length() > 10) f.readText() else try {
            val c = URL("https://mp3quran.net/api/v3/ayat_timing?surah=$surah&read=$read").openConnection() as HttpURLConnection
            c.connectTimeout = 12000; c.readTimeout = 20000
            c.inputStream.bufferedReader().readText().also { f.writeText(it) }
        } catch (e: Exception) { return null }
        return try {
            val a = JSONArray(text); val m = HashMap<Int, Pair<Long, Long>>()
            for (i in 0 until a.length()) { val o = a.getJSONObject(i); m[o.getInt("ayah")] = o.getLong("start_time") to o.getLong("end_time") }
            timingMem[key] = m; m
        } catch (e: Exception) { f.delete(); null }
    }

    private fun mqItems(ctx: Context, key: String, list: List<Int>): List<MediaItem>? {
        val parts = key.split(':'); val folder = parts[1]; val read = parts[2]
        val out = ArrayList<MediaItem>()
        for (i in list) {
            val s = Quran.surahOf(i); val a = Quran.ayahOf(i)
            val t = timing(ctx, read, s) ?: return null
            val (st, en) = t[a] ?: return null
            out.add(MediaItem.Builder().setUri("https://cdn.mp3quran.net/audio/$folder/r1/%03d.mp3".format(java.util.Locale.US, s))
                .setClippingConfiguration(MediaItem.ClippingConfiguration.Builder().setStartPositionMs(st).setEndPositionMs(en).build())
                .build())
        }
        return out
    }

    /** Play ayat [from]..[to] (global indices). Each ayah repeated [repeat] times. */
    fun play(ctx: Context, from: Int, to: Int = from, repeat: Int = 1) {
        val p = ensure(ctx)
        error.value = null
        lastRange = from..to; lastRepeat = repeat
        val list = ArrayList<Int>()
        for (i in from..to.coerceAtMost(Quran.TOTAL - 1)) repeat(repeat.coerceAtLeast(1)) { list.add(i) }
        val key = Prefs.reciter
        current.intValue = list.firstOrNull() ?: -1
        if (isMq(key)) {
            loading.value = true
            Thread {
                val items = mqItems(ctx, key, list)
                handler.post {
                    if (items == null) { loading.value = false; error.value = "کاتی ئایەتەکان دانەبەزی — ئینتەرنێت بپشکنە"; return@post }
                    indices = list; p.setMediaItems(items); p.prepare(); p.setPlaybackSpeed(Prefs.audioSpeed); p.play()
                }
            }.start()
        } else {
            indices = list
            p.setMediaItems(list.map { MediaItem.fromUri(Quran.audioUrl(it)) })
            p.prepare(); p.setPlaybackSpeed(Prefs.audioSpeed); p.play()
        }
    }

    fun setSpeed(s: Float) { Prefs.audioSpeed = s; player?.setPlaybackSpeed(s) }

    fun toggle(ctx: Context, from: Int, to: Int = from) {
        val p = player
        if (p != null && p.isPlaying && current.intValue in from..to) p.pause()
        else if (p != null && !p.isPlaying && current.intValue in from..to && p.playbackState == Player.STATE_READY) p.play()
        else play(ctx, from, to)
    }

    fun pause() { player?.pause() }

    fun stop() {
        handler.removeCallbacks(stopRunnable); sleepAt.value = 0; lastRange = null
        player?.stop(); playing.value = false; current.intValue = -1; loading.value = false
    }

    fun sleepTimer(minutes: Int) {
        handler.removeCallbacks(stopRunnable)
        if (minutes <= 0) { sleepAt.value = 0; return }
        sleepAt.value = System.currentTimeMillis() + minutes * 60_000L
        handler.postDelayed(stopRunnable, minutes * 60_000L)
    }

    val RECITERS = linkedMapOf(
        "mq:peshawa-kurdi:268" to "پێشەوا قادر کوردی",
        "mq:raad-kurdi:221" to "ڕەعد محەمەد کوردی",
        "mq:shirzad-taher:38" to "شێرزاد عەبدولڕەحمان طاهیر",
        "Minshawy_Murattal_128kbps" to "محەمەد صدیق مینشاوی (مورەتتەل)",
        "Minshawy_Mujawwad_192kbps" to "محەمەد صدیق مینشاوی (موجەووەد)",
        "Minshawy_Teacher_128kbps" to "مینشاوی (فێرکاری لەگەڵ منداڵان)",
        "Alafasy_128kbps" to "مشاری ڕاشید العەفاسی",
        "Abdul_Basit_Murattal_192kbps" to "عەبدولباسط عەبدولصەمەد (مورەتتەل)",
        "Abdul_Basit_Mujawwad_128kbps" to "عەبدولباسط عەبدولصەمەد (موجەووەد)",
        "Husary_128kbps" to "مەحموود خەلیل حوصەری",
        "Husary_128kbps_Mujawwad" to "حوصەری (موجەووەد)",
        "Husary_Muallim_128kbps" to "حوصەری (فێرکاری)",
        "Mustafa_Ismail_48kbps" to "مستەفا ئیسماعیل",
        "Mohammad_al_Tablaway_128kbps" to "محەمەد طەبلاوی",
        "Mahmoud_Ali_Al_Banna_32kbps" to "مەحموود عەلی بەننا",
        "Abdurrahmaan_As-Sudais_192kbps" to "عەبدولڕەحمان سودەیس",
        "Saood_ash-Shuraym_128kbps" to "سعود شوڕەیم",
        "MaherAlMuaiqly128kbps" to "ماهیر موعەیقلی",
        "Yasser_Ad-Dussary_128kbps" to "یاسر دۆسەری",
        "Nasser_Alqatami_128kbps" to "ناصر قەطامی",
        "Ghamadi_40kbps" to "سەعد غامیدی",
        "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net" to "ئەحمەد عەجەمی",
        "Abu_Bakr_Ash-Shaatree_128kbps" to "ئەبوبەکر شاطری",
        "Hudhaify_128kbps" to "عەلی حوزەیفی",
        "Muhammad_Ayyoub_128kbps" to "محەمەد ئەییووب",
        "Muhammad_Jibreel_128kbps" to "محەمەد جیبریل",
        "Fares_Abbad_64kbps" to "فارس عەبباد",
        "Ali_Jaber_64kbps" to "عەلی جابر",
        "Abdullah_Basfar_192kbps" to "عەبدوڵا بەصفەر",
        "Salaah_AbdulRahman_Bukhatir_128kbps" to "صەلاح بوخاطر",
        "Salah_Al_Budair_128kbps" to "صەلاح بودەیر",
        "Khaalid_Abdullaah_al-Qahtaanee_192kbps" to "خالید قەحطانی",
        "Abdullaah_3awwaad_Al-Juhaynee_128kbps" to "عەبدوڵا جوهەنی",
        "Muhsin_Al_Qasim_192kbps" to "موحسین قاسم",
        "Akram_AlAlaqimy_128kbps" to "ئەکرەم عەلاقیمی",
        "Hani_Rifai_192kbps" to "هانی ڕیفاعی",
        "Nabil_Rifa3i_48kbps" to "نەبیل ڕیفاعی",
        "Ibrahim_Akhdar_32kbps" to "ئیبراهیم ئەخضەر",
        "Ayman_Sowaid_64kbps" to "ئەیمەن سوەید",
        "Karim_Mansoori_40kbps" to "کەریم مەنصووری",
        "Sahl_Yassin_128kbps" to "سەهل یاسین",
        "aziz_alili_128kbps" to "عەزیز عەلیلی",
    )
}
