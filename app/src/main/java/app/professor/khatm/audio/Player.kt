package app.professor.khatm.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import app.professor.khatm.data.Quran

object AyahPlayer {
    private var player: ExoPlayer? = null
    private var indices: List<Int> = emptyList()
    val playing = mutableStateOf(false)
    val current = mutableIntStateOf(-1)
    val error = mutableStateOf<String?>(null)
    private val handler = Handler(Looper.getMainLooper())
    private val stopRunnable = Runnable { stop() }
    val sleepAt = mutableStateOf(0L)

    private fun ensure(ctx: Context): ExoPlayer = player ?: ExoPlayer.Builder(ctx.applicationContext).build().also { p ->
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing.value = isPlaying }
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                current.intValue = indices.getOrElse(p.currentMediaItemIndex) { -1 }
            }
            override fun onPlaybackStateChanged(state: Int) {
                if (state == Player.STATE_ENDED) { playing.value = false; current.intValue = -1 }
            }
            override fun onPlayerError(e: PlaybackException) {
                error.value = "دەنگ لێنەدرا — پەیوەندی ئینتەرنێت بپشکنە"
                playing.value = false
            }
        })
        player = p
    }

    /** Play ayat [from]..[to] (global indices). Each ayah repeated [repeat] times. */
    fun play(ctx: Context, from: Int, to: Int = from, repeat: Int = 1) {
        val p = ensure(ctx)
        error.value = null
        val list = ArrayList<Int>()
        for (i in from..to.coerceAtMost(Quran.TOTAL - 1)) repeat(repeat.coerceAtLeast(1)) { list.add(i) }
        indices = list
        p.setMediaItems(list.map { MediaItem.fromUri(Quran.audioUrl(it)) })
        p.prepare()
        p.play()
        current.intValue = list.firstOrNull() ?: -1
    }

    fun toggle(ctx: Context, from: Int, to: Int = from) {
        val p = player
        if (p != null && p.isPlaying && current.intValue in from..to) p.pause()
        else if (p != null && !p.isPlaying && current.intValue in from..to && p.playbackState == Player.STATE_READY) p.play()
        else play(ctx, from, to)
    }

    fun pause() { player?.pause() }

    fun stop() {
        handler.removeCallbacks(stopRunnable); sleepAt.value = 0
        player?.stop(); playing.value = false; current.intValue = -1
    }

    fun sleepTimer(minutes: Int) {
        handler.removeCallbacks(stopRunnable)
        if (minutes <= 0) { sleepAt.value = 0; return }
        sleepAt.value = System.currentTimeMillis() + minutes * 60_000L
        handler.postDelayed(stopRunnable, minutes * 60_000L)
    }

    val RECITERS = linkedMapOf(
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
        "Ghamadi_40kbps" to "سەعد غامیدی",
        "Ahmed_ibn_Ali_al-Ajamy_128kbps_ketaballah.net" to "ئەحمەد عەجەمی",
        "Nasser_Alqatami_128kbps" to "ناصر قەطامی",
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
