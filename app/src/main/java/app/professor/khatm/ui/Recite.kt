package app.professor.khatm.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import app.professor.khatm.data.*

val OkGreen = Color(0xFF2FB36A)
val BadRed = Color(0xFFE5484D)

object Words {
    fun split(s: String): List<String> = s.split(' ').filter { Quran.normalize(it).isNotBlank() }
    fun norm(w: String): String = Quran.normalize(w).replace("[^\\u0621-\\u064A]".toRegex(), "")
        .replace('ي', 'ی').replace('ی', 'ي')
    fun lev(a: String, b: String): Int {
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]; d[0] = i
            for (j in 1..b.length) {
                val t = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = t
            }
        }
        return d[b.length]
    }
    fun match(heard: String, expected: String): Boolean {
        if (heard.isEmpty() || expected.isEmpty()) return false
        if (heard == expected) return true
        val h = heard.removePrefix("ال"); val e = expected.removePrefix("ال")
        if (h == e && h.length >= 2) return true
        val tol = when { expected.length >= 7 -> 2; expected.length >= 4 -> 1; else -> 0 }
        return lev(heard, expected) <= tol
    }
}

/** Search ayat by Arabic phrase (typed or spoken). Exact phrase first, then word overlap. */
fun Quran.phraseSearch(ctx: Context, query: String, limit: Int = 30): List<Int> {
    val q = Words.split(query).map { Words.norm(it) }.filter { it.isNotEmpty() }
    if (q.isEmpty()) return emptyList()
    val simple = load(ctx, "ar_simple")
    val normed = simpleNorm ?: simple.map { a -> a.split(' ').map { Words.norm(it) }.filter { it.isNotEmpty() } }.also { simpleNorm = it }
    val phrase = q.joinToString(" ")
    val exact = normed.indices.filter { normed[it].joinToString(" ").contains(phrase) }
    if (exact.isNotEmpty()) return exact.take(limit)
    val scored = normed.indices.map { i ->
        val ws = normed[i]
        i to q.count { qw -> qw.length >= 2 && ws.any { Words.match(qw, it) } }
    }.filter { it.second >= maxOf(2, (q.size * 0.6).toInt()) }.sortedByDescending { it.second }
    return scored.take(limit).map { it.first }
}
private var simpleNorm: List<List<String>>? = null

// ---------- spelling correction for search ----------
private var arVocab: HashMap<String, Int>? = null
private val kuVocabs = HashMap<String, HashMap<String, Int>>()
private const val KURDISH_LETTERS = "ڕڵێۆەڤپچگژیک"

private fun kuNorm(w: String) = Quran.normalize(w).filter { it.isLetter() }

private fun Quran.arVocab(ctx: Context): HashMap<String, Int> = arVocab ?: HashMap<String, Int>().also { m ->
    load(ctx, "ar_simple").forEach { a -> a.split(' ').forEach { w -> val n = Words.norm(w); if (n.length >= 2) m[n] = (m[n] ?: 0) + 1 } }
    arVocab = m
}

private fun Quran.kuVocab(ctx: Context): HashMap<String, Int> = kuVocabs.getOrPut(Prefs.translation) {
    HashMap<String, Int>().also { m -> tr(ctx).forEach { a -> a.split(' ', '،', '.', '(', ')', ':').forEach { w -> val n = kuNorm(w); if (n.length >= 2) m[n] = (m[n] ?: 0) + 1 } } }
}

/** Closest real word: smallest edit distance, then the most common one. */
private fun closest(word: String, vocab: Map<String, Int>): String? {
    if (word.length < 2 || vocab.containsKey(word)) return null
    val tol = when { word.length >= 7 -> 2; word.length >= 3 -> 1; else -> 0 }
    if (tol == 0) return null
    var best: String? = null; var bestD = tol + 1; var bestF = -1
    for ((w, f) in vocab) {
        if (kotlin.math.abs(w.length - word.length) > tol) continue
        val d = Words.lev(word, w)
        if (d < bestD || (d == bestD && f > bestF)) { best = w; bestD = d; bestF = f }
    }
    return if (bestD <= tol) best else null
}

/**
 * Fixes spelling mistakes in a search (Arabic ayah words or Kurdish translation words).
 * Returns the corrected query, or null when nothing needed fixing.
 */
fun Quran.correctQuery(ctx: Context, query: String): String? {
    val raw = query.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
    if (raw.isEmpty() || raw.all { it.any(Char::isDigit) }) return null
    val kurdish = query.any { it in KURDISH_LETTERS }
    val vocab = if (kurdish) kuVocab(ctx) else arVocab(ctx)
    var changed = false
    val out = raw.map { w ->
        val n = if (kurdish) kuNorm(w) else Words.norm(w)
        val fix = closest(n, vocab)
        if (fix != null && fix != n) { changed = true; fix } else w
    }
    return if (changed) out.joinToString(" ") else null
}

/** Launcher for one-shot speech input in Arabic */
@Composable
fun rememberVoiceInput(onText: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let(onText)
    }
    return {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "ئایەتەکە بخوێنە...")
        try { launcher.launch(i) } catch (e: Exception) {
            android.widget.Toast.makeText(ctx, "ناسینەوەی دەنگ لەم مۆبایلەدا نییە (Google app پێویستە)", android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

/** Words of an ayah that reveal one by one (memorisation). mode: 0 shown, 1 blurred, 2 first word hint, 3 all hidden */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HiddenAyah(text: String, mode: Int, color: Color, size: TextUnit, center: Boolean = false, key: Any = text) {
    if (mode == 0) {
        Text(text, fontFamily = QuranFont, color = color, fontSize = size, lineHeight = size * 1.85f,
            textAlign = if (center) TextAlign.Center else TextAlign.Start, modifier = Modifier.fillMaxWidth())
        return
    }
    val words = remember(text) { text.split(' ').filter { it.isNotBlank() } }
    var revealed by remember(key, mode) { mutableIntStateOf(if (mode == 2) 1 else 0) }
    val all = revealed >= words.size
    val tapMod = Modifier.pointerInput(key, mode) {
        detectTapGestures(onTap = { revealed = if (mode == 1) words.size else revealed + 1 }, onLongPress = { revealed = words.size })
    }
    if (mode == 1) {
        Text(text, fontFamily = QuranFont, color = color, fontSize = size, lineHeight = size * 1.85f,
            textAlign = if (center) TextAlign.Center else TextAlign.Start,
            modifier = Modifier.fillMaxWidth().then(tapMod).then(if (all) Modifier else Modifier.blur(16.dp)))
    } else {
        FlowRow(Modifier.fillMaxWidth().then(tapMod), horizontalArrangement = if (center) Arrangement.Center else Arrangement.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)) {
            words.forEachIndexed { i, w ->
                if (i < revealed) Text("$w ", fontFamily = QuranFont, color = color, fontSize = size, lineHeight = size * 1.7f)
                else Box(Modifier.padding(horizontal = 3.dp, vertical = 8.dp)
                    .width((Words.norm(w).length.coerceIn(2, 9) * size.value * 0.42f).dp).height((size.value * 0.9f).dp)
                    .clip(RoundedCornerShape(8.dp)).background(K.Gold.copy(alpha = 0.14f))
                    .border(1.dp, K.Gold.copy(alpha = 0.45f), RoundedCornerShape(8.dp)))
            }
        }
    }
    if (!all) Text("کرتە بکە بۆ وشەی دواتر · دەستت ڕابگرە بۆ هەمووی", fontSize = 10.sp, color = K.Gold.copy(alpha = 0.85f),
        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

class Rec(ctx: Context, val onText: (String, Boolean) -> Unit, val onState: (String?) -> Unit) {
    private val app = ctx.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    var active = false
    private var sr: SpeechRecognizer? = null
    private val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        .putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ar-SA")
        .putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2500L)
        .putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 2000L)

    fun available() = SpeechRecognizer.isRecognitionAvailable(app)

    private fun ensure(): SpeechRecognizer = sr ?: SpeechRecognizer.createSpeechRecognizer(app).also { r ->
        r.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(p: Bundle?) { onState(null) }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(e: Int) {
                when (e) {
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> { active = false; onState("مۆڵەتی مایکرۆفۆن پێویستە") }
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> onState("ئینتەرنێت پێویستە بۆ ناسینەوەی دەنگ")
                    else -> {}
                }
                if (active) handler.postDelayed({ restart() }, if (e == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 600 else 250)
            }
            override fun onResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { onText(it, true) }
                if (active) handler.postDelayed({ restart() }, 120)
            }
            override fun onPartialResults(b: Bundle?) {
                b?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()?.let { if (it.isNotBlank()) onText(it, false) }
            }
            override fun onEvent(t: Int, p: Bundle?) {}
        })
        sr = r
    }

    fun start() { active = true; restart() }
    fun restart() { if (!active) return; try { ensure().cancel(); ensure().startListening(intent) } catch (_: Exception) {} }
    fun stop() { active = false; handler.removeCallbacksAndMessages(null); try { sr?.cancel() } catch (_: Exception) {} }
    fun destroy() { stop(); try { sr?.destroy() } catch (_: Exception) {}; sr = null }
}

/**
 * Memorisation test by voice: ayat are hidden; as the user recites, each word turns
 * green when correct or red when wrong.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReciteScreen(from: Int, to: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val simple = remember { Quran.load(ctx, "ar_simple") }
    var idx by remember { mutableIntStateOf(from) }
    val words = remember(idx) { Words.split(simple[idx]) }
    val expected = remember(idx) { words.map { Words.norm(it) } }
    val status = remember(idx) { mutableStateListOf(*Array(words.size) { 0 }) }   // 0 hidden, 1 ok, 2 wrong
    var committed by remember(idx) { mutableStateOf(IntArray(words.size)) }
    var base by remember(idx) { mutableIntStateOf(0) }
    var listening by remember { mutableStateOf(false) }
    var showText by remember { mutableStateOf(false) }
    var heard by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf<String?>(null) }
    var totalOk by remember { mutableIntStateOf(0) }
    var totalBad by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    var advancing by remember { mutableStateOf(false) }
    val handler = remember { Handler(Looper.getMainLooper()) }

    fun nextAyah() {
        if (idx < to) { idx++; advancing = false } else { finished = true; advancing = false }
    }

    fun align(h: List<String>, final: Boolean) {
        if (advancing) return
        val st = committed.copyOf()
        var i = base
        for (w in h) {
            if (i >= expected.size) break
            when {
                Words.match(w, expected[i]) -> { st[i] = 1; i++ }
                i + 1 < expected.size && Words.match(w, expected[i + 1]) -> { st[i] = 2; st[i + 1] = 1; i += 2 }
                i + 2 < expected.size && Words.match(w, expected[i + 2]) -> { st[i] = 2; st[i + 1] = 2; st[i + 2] = 1; i += 3 }
                final -> { st[i] = 2; i++ }
                else -> {}
            }
        }
        for (k in st.indices) status[k] = st[k]
        if (final) { committed = st; base = i }
        if (i >= expected.size) {
            advancing = true
            committed = st; base = i
            totalOk += st.count { it == 1 }; totalBad += st.count { it == 2 }
            app.professor.khatm.ui.vibrate(ctx, 60)
            handler.postDelayed({ nextAyah() }, 1100)
        }
    }

    val cb = rememberUpdatedState<(String, Boolean) -> Unit> { t, final -> heard = t; align(Words.split(t).map { Words.norm(it) }, final) }
    val rec = remember { Rec(ctx, onText = { t, final -> cb.value(t, final) }, onState = { msg = it }) }
    DisposableEffect(Unit) { onDispose { rec.destroy(); handler.removeCallbacksAndMessages(null) } }
    LaunchedEffect(idx) { if (listening) rec.restart() }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) { listening = true; rec.start() } else msg = "مۆڵەتی مایکرۆفۆن پێویستە"
    }
    fun toggleMic() {
        if (listening) { listening = false; rec.stop(); return }
        if (!rec.available()) { msg = "ناسینەوەی دەنگ لەم مۆبایلەدا بەردەست نییە — ئەپی Google دابمەزرێنە"; return }
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) { listening = true; rec.start() }
        else permLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("تاقیکردنەوەی حیفز بە دەنگ", onBack) {
            IconButton(onClick = { showText = !showText }) {
                Icon(if (showText) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, "پیشاندان", tint = if (showText) K.Gold else Color.White)
            }
        }
        LinearProgressIndicator(progress = { (idx - from + if (finished) 1 else 0).toFloat() / (to - from + 1) },
            modifier = Modifier.fillMaxWidth().height(4.dp), color = K.Gold, trackColor = ex.soft)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Pill("✅ ${Ku.num(totalOk)} ڕاست")
                Pill("❌ ${Ku.num(totalBad)} هەڵە")
                Pill("ئایەتی ${Ku.num(idx - from + 1)} لە ${Ku.num(to - from + 1)}")
            }
            Spacer(Modifier.height(14.dp))
            if (finished) {
                val pct = if (totalOk + totalBad == 0) 0 else totalOk * 100 / (totalOk + totalBad)
                KCard {
                    Text("🎉 تەواو بوو!", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text("ڕێژەی ڕاستی: ${Ku.num(pct)}٪", fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text(when { pct >= 95 -> "ماشاءاللە، زۆر نایاب!"; pct >= 80 -> "زۆر باشە، بەردەوام بە"; else -> "پێویستی بە دووبارەکردنەوەی زیاترە" },
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = { idx = from; finished = false; totalOk = 0; totalBad = 0 }, Modifier.fillMaxWidth()) { Text("دووبارە دەستپێکردنەوە") }
                }
            } else {
                KCard {
                    Text(Quran.ref(idx), color = ex.gold, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        words.forEachIndexed { i, w ->
                            val s = status.getOrElse(i) { 0 }
                            val scale by animateFloatAsState(if (s != 0) 1f else 0.96f, label = "w")
                            when {
                                s == 1 -> Text("$w ", fontFamily = QuranFont, fontSize = 27.sp, color = OkGreen, modifier = Modifier.scale(scale))
                                s == 2 -> Text(w, fontFamily = QuranFont, fontSize = 27.sp, color = BadRed,
                                    modifier = Modifier.padding(horizontal = 2.dp).clip(RoundedCornerShape(8.dp)).background(BadRed.copy(alpha = 0.12f)).padding(horizontal = 4.dp))
                                showText -> Text("$w ", fontFamily = QuranFont, fontSize = 27.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f))
                                else -> Box(Modifier.padding(horizontal = 3.dp, vertical = 10.dp)
                                    .width((expected[i].length.coerceIn(2, 9) * 11).dp).height(24.dp)
                                    .clip(RoundedCornerShape(8.dp)).background(ex.gold.copy(alpha = 0.12f))
                                    .border(1.dp, ex.gold.copy(alpha = 0.4f), RoundedCornerShape(8.dp)))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (heard.isNotBlank()) Text("🎙 $heard", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                msg?.let { Text(it, color = BadRed, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp)) }
            }
        }
        // controls
        Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
            OutlinedButton(onClick = {
                for (k in status.indices) status[k] = 0; committed = IntArray(words.size); base = 0; heard = ""; advancing = false; if (listening) rec.restart()
            }) { Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(4.dp)); Text("دووبارە") }
            val pulse by animateFloatAsState(if (listening) 1.12f else 1f, label = "p")
            Box(
                Modifier.size(76.dp).scale(pulse).clip(CircleShape)
                    .background(if (listening) BadRed else MaterialTheme.colorScheme.primary)
                    .clickable { toggleMic() },
                contentAlignment = Alignment.Center
            ) { Icon(if (listening) Icons.Rounded.Stop else Icons.Rounded.Mic, "مایک", tint = Color.White, modifier = Modifier.size(36.dp)) }
            OutlinedButton(onClick = {
                for (k in status.indices) if (status[k] == 0) status[k] = 2
                totalBad += status.count { it == 2 }; totalOk += status.count { it == 1 }
                advancing = true; handler.postDelayed({ nextAyah() }, 900)
            }, enabled = !finished) { Text("پەڕینەوە"); Spacer(Modifier.width(4.dp)); Icon(Icons.Rounded.SkipPrevious, null) }
        }
        Text(if (listening) "گوێ دەگرێت... ئایەتەکە بخوێنە" else "دوگمەی مایک دابگرە و لە یادی خۆتەوە بخوێنە",
            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), textAlign = TextAlign.Center)
    }
}
