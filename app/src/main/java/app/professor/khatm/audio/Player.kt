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
        "Alafasy_128kbps" to "مشاری ڕاشید العەفاسی",
        "Abdul_Basit_Murattal_64kbps" to "عەبدولباسط عەبدولصەمەد",
        "Abdul_Basit_Mujawwad_128kbps" to "عەبدولباسط (موجەووەد)",
        "Husary_64kbps" to "مەحموود خەلیل حوصەری",
        "Minshawy_Murattal_128kbps" to "محەمەد صدیق مینشاوی",
        "Abdurrahmaan_As-Sudais_192kbps" to "عەبدولڕەحمان سودەیس",
        "Saood_ash-Shuraym_128kbps" to "سعود شوڕەیم",
        "Abu_Bakr_Ash-Shaatree_128kbps" to "ئەبوبەکر شاطری",
        "Hani_Rifai_192kbps" to "هانی ڕیفاعی",
        "Mohammad_al_Tablaway_128kbps" to "محەمەد طەبلاوی",
    )
}
