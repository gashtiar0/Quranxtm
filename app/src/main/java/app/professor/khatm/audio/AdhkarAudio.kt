package app.professor.khatm.audio

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/** Full adhkar recordings by well-known reciters (archive.org, MakkahLive collection) */
object AdhkarAudio {
    class Rec(val reciter: String, val url: String)
    private const val B = "https://archive.org/download/makkah-live.-net-athkar-01/MakkahLive.Net_athkar_"

    val BY_CATEGORY: Map<String, List<Rec>> = mapOf(
        "morning" to listOf(Rec("مشاری عەفاسی", B + "03.mp3"), Rec("فارس عەبباد", B + "05.mp3"), Rec("محەمەد جیبریل", B + "07.mp3"),
            Rec("ناصر قەطامی (زیکری شەو و ڕۆژ)", B + "02.mp3")),
        "evening" to listOf(Rec("مشاری عەفاسی", B + "04.mp3"), Rec("فارس عەبباد", B + "06.mp3"), Rec("محەمەد جیبریل", B + "08.mp3"),
            Rec("ناصر قەطامی (زیکری شەو و ڕۆژ)", B + "02.mp3")),
        "sleep" to listOf(Rec("مشاری عەفاسی", B + "11.mp3")),
        "wake" to listOf(Rec("مشاری عەفاسی", B + "01.mp3")),
    )

    private var player: ExoPlayer? = null
    val url = mutableStateOf<String?>(null)
    val playing = mutableStateOf(false)
    val loading = mutableStateOf(false)
    val pos = mutableLongStateOf(0L)
    val dur = mutableLongStateOf(0L)
    val error = mutableStateOf<String?>(null)
    private val h = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            player?.let { pos.longValue = it.currentPosition; dur.longValue = it.duration.coerceAtLeast(0) }
            if (playing.value) h.postDelayed(this, 500)
        }
    }

    private fun ensure(ctx: Context): ExoPlayer = player ?: ExoPlayer.Builder(ctx.applicationContext).build().also { p ->
        p.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) { playing.value = isPlaying; if (isPlaying) { h.removeCallbacks(tick); h.post(tick) } }
            override fun onPlaybackStateChanged(state: Int) {
                loading.value = state == Player.STATE_BUFFERING
                if (state == Player.STATE_ENDED) { playing.value = false; url.value = null }
            }
            override fun onPlayerError(e: PlaybackException) { error.value = "دەنگ لێنەدرا — ئینتەرنێت بپشکنە"; playing.value = false; loading.value = false }
        })
        player = p
    }

    fun toggle(ctx: Context, u: String) {
        AyahPlayer.stop(); Speaker.stop()
        val p = ensure(ctx)
        error.value = null
        if (url.value == u) { if (p.isPlaying) p.pause() else p.play(); return }
        url.value = u
        p.setMediaItem(MediaItem.fromUri(u)); p.prepare(); p.play()
    }

    fun seekBy(ms: Long) { player?.let { it.seekTo((it.currentPosition + ms).coerceAtLeast(0)) } }
    fun seekTo(f: Float) { player?.let { if (it.duration > 0) it.seekTo((it.duration * f).toLong()) } }
    fun stop() { player?.stop(); playing.value = false; url.value = null; h.removeCallbacks(tick) }
}
