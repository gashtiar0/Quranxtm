package app.professor.khatm.ui

import app.professor.khatm.data.Quran

/** Helpers for counting dhikr said aloud */
object VoiceCount {
    private val STOP = setOf("الله", "لله", "بالله", "لا", "الا", "ان", "علي", "على", "و", "من", "في", "اللهم", "ولا", "له", "هو")

    /** The most distinctive word of a short dhikr, used to count repetitions */
    fun anchor(arabic: String): String {
        val ws = Words.split(arabic).map { Words.norm(it) }.filter { it.isNotEmpty() }
        val cand = ws.filter { it !in STOP && Quran.normalize(it).replace("ي", "ى") !in STOP }
        val w = (cand.maxByOrNull { it.length } ?: ws.firstOrNull { it == "اله" } ?: ws.maxByOrNull { it.length } ?: "")
        return w.removePrefix("و")
    }

    /** Occurrences of [anchor] in recognised [text] (spaces ignored so "و بحمده" still matches) */
    fun count(text: String, anchor: String): Int {
        if (anchor.length < 2) return 0
        val hay = Words.split(text).joinToString("") { Words.norm(it) }
        var n = 0; var i = hay.indexOf(anchor)
        while (i >= 0) { n++; i = hay.indexOf(anchor, i + anchor.length) }
        return n
    }

    /** For long duas: fraction of the dua's words heard */
    fun coverage(text: String, arabic: String): Float {
        val exp = Words.split(arabic).map { Words.norm(it) }.filter { it.length >= 2 }
        if (exp.isEmpty()) return 0f
        val heard = Words.split(text).map { Words.norm(it) }
        return exp.count { e -> heard.any { h -> Words.match(h, e) } }.toFloat() / exp.size
    }
}

/** Controller for continuous Arabic speech recognition with permission handling */
class VoiceCtl(val listening: androidx.compose.runtime.MutableState<Boolean>, val msg: androidx.compose.runtime.MutableState<String?>, val toggle: () -> Unit)

@androidx.compose.runtime.Composable
fun rememberVoiceCounter(onText: (String, Boolean) -> Unit): VoiceCtl {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val cb = androidx.compose.runtime.rememberUpdatedState(onText)
    val listening = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val msg = androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val rec = androidx.compose.runtime.remember { Rec(ctx, onText = { t, f -> cb.value(t, f) }, onState = { msg.value = it }) }
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { rec.destroy() } }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { listening.value = true; rec.start() } else msg.value = "مۆڵەتی مایکرۆفۆن پێویستە"
    }
    return androidx.compose.runtime.remember {
        VoiceCtl(listening, msg) {
            if (listening.value) { listening.value = false; rec.stop() }
            else if (!rec.available()) msg.value = "ناسینەوەی دەنگ لەم مۆبایلەدا بەردەست نییە — ئەپی Google دابمەزرێنە"
            else if (androidx.core.content.ContextCompat.checkSelfPermission(ctx, android.Manifest.permission.RECORD_AUDIO) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED) { app.professor.khatm.audio.Speaker.stop(); listening.value = true; rec.start() }
            else perm.launch(android.Manifest.permission.RECORD_AUDIO)
        }
    }
}
