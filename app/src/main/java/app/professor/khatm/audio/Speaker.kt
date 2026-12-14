package app.professor.khatm.audio

import android.content.Context
import android.content.Intent
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.compose.runtime.mutableStateOf
import java.util.Locale

/** Arabic text-to-speech for duas that have no recording */
object Speaker {
    private var tts: TextToSpeech? = null
    private var ready = false
    private var pending: Pair<String, String>? = null
    val speaking = mutableStateOf<String?>(null)
    val error = mutableStateOf<String?>(null)

    private fun ensure(ctx: Context) {
        if (tts != null) return
        val app = ctx.applicationContext
        tts = TextToSpeech(app) { status ->
            if (status != TextToSpeech.SUCCESS) { error.value = "دەنگی خوێندنەوە (TTS) لەم مۆبایلەدا نییە"; return@TextToSpeech }
            val r = tts?.setLanguage(Locale("ar")) ?: TextToSpeech.LANG_NOT_SUPPORTED
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) {
                error.value = "دەنگی عەرەبی دانەمەزراوە — لە ڕێکخستنی Text-to-speech ی مۆبایلەکە زمانی عەرەبی دابەزێنە"
                try { app.startActivity(Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
                return@TextToSpeech
            }
            tts?.setSpeechRate(0.85f)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) { speaking.value = id }
                override fun onDone(id: String?) { if (speaking.value == id) speaking.value = null }
                @Deprecated("Deprecated in Java") override fun onError(id: String?) { speaking.value = null }
            })
            ready = true
            pending?.let { (t, id) -> speakNow(t, id) }; pending = null
        }
    }

    private fun speakNow(text: String, id: String) {
        tts?.speak(text.replace("ﷺ", "صلى الله عليه وسلم"), TextToSpeech.QUEUE_FLUSH, null, id)
        speaking.value = id
    }

    fun speak(ctx: Context, text: String, id: String) {
        AyahPlayer.stop()
        error.value = null
        if (speaking.value == id) { stop(); return }
        ensure(ctx)
        if (ready) speakNow(text, id) else pending = text to id
    }

    fun stop() { tts?.stop(); speaking.value = null }
}
