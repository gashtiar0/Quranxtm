package app.professor.khatm.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*
import kotlinx.coroutines.launch

/** One word on a mushaf page */
private class MWord(val ayah: Int, val text: String, val key: String)

private object Skel {
    private val drop = Regex("[اوىيءئؤأإآٱ]")
    /** consonant skeleton: tolerant of Uthmani vs. standard spelling (الصلوة/الصلاة, الكتب/الكتاب, يايها/يا أيها) */
    fun of(w: String) = drop.replace(Words.norm(w), "")
    fun match(heard: String, exp: String): Boolean {
        if (heard.isEmpty() || exp.isEmpty()) return heard == exp && heard.isNotEmpty()
        if (heard == exp) return true
        val tol = when { exp.length >= 8 -> 2; exp.length >= 4 -> 1; else -> 0 }
        return Words.lev(heard, exp) <= tol
    }
}

fun pageRange(p: Int): IntRange {
    val a = QuranMeta.PAGE_START[p - 1]
    val b = if (p < 604) QuranMeta.PAGE_START[p] - 1 else Quran.TOTAL - 1
    return a..b
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MushafScreen(startPage: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val scope = rememberCoroutineScope()
    val pager = rememberPagerState(initialPage = (startPage - 1).coerceIn(0, 603)) { 604 }
    var hidden by remember { mutableStateOf(false) }
    var legend by remember { mutableStateOf(false) }
    val page = pager.currentPage + 1
    LaunchedEffect(page) { Prefs.mushafPage = page; Prefs.lastReadSurah = Quran.surahOf(pageRange(page).first) }

    // word status per page: 0 hidden, 1 recited correctly, 2 mistake, 3 revealed by tap
    val status = remember { mutableStateMapOf<String, Int>() }
    val mistakes = status.values.count { it == 2 }

    DisposableEffect(Unit) {
        val w = (ctx as? Activity)?.window
        w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }

    // ---- voice recitation on the current page ----
    val ar = remember { Quran.ar(ctx) }
    fun pageWords(p: Int): List<MWord> = pageRange(p).flatMap { i ->
        ar[i].split(' ').filter { it.isNotBlank() }.mapIndexed { k, w -> MWord(i, w, "$i:$k") }
    }
    var committedBase by remember(page) { mutableIntStateOf(-1) }
    var lastFinal by remember(page) { mutableStateOf(mapOf<String, Int>()) }
    val voice = rememberVoiceCounter { t, final ->
        val ws = pageWords(page)
        val exp = ws.map { Skel.of(it.text) }
        val start = if (committedBase >= 0) committedBase else ws.indexOfFirst { (status[it.key] ?: 0) == 0 }.let { if (it < 0) ws.size else it }
        val heard = Words.split(t).map { Skel.of(it) }.filter { it.isNotEmpty() }
        val st = HashMap<String, Int>(lastFinal)
        var i = start; var h = 0
        while (h < heard.size && i < ws.size) {
            val w = heard[h]
            val two = if (h + 1 < heard.size) w + heard[h + 1] else null
            when {
                Skel.match(w, exp[i]) -> { st[ws[i].key] = 1; i++; h++ }
                two != null && Skel.match(two, exp[i]) -> { st[ws[i].key] = 1; i++; h += 2 }
                i + 1 < ws.size && Skel.match(w, exp[i + 1]) -> { st[ws[i].key] = 2; st[ws[i + 1].key] = 1; i += 2; h++ }
                final -> { st[ws[i].key] = 2; i++; h++ }
                else -> h++
            }
        }
        st.forEach { (k, v) -> status[k] = v }
        if (final) { lastFinal = st; committedBase = i }
        if (i >= ws.size && page < 604) {
            vibrate(ctx, 80)
            scope.launch { kotlinx.coroutines.delay(900); pager.animateScrollToPage(page) }
        }
    }
    LaunchedEffect(page) { committedBase = -1; lastFinal = emptyMap() }

    val playing by AyahPlayer.playing
    val current by AyahPlayer.current
    LaunchedEffect(current) {
        if (current >= 0 && playing) {
            val p = Quran.pageOf(current)
            if (p != page) pager.animateScrollToPage(p - 1)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // header
        val first = pageRange(page).first
        Row(
            Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(ex.headerTop, K.EmeraldDeep))).statusBarsPadding()
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, null, tint = Color.White) }
            Column(Modifier.weight(1f)) {
                Text("سورەتی ${Quran.name(Quran.surahOf(first))}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                Text("لاپەڕە ${Ku.num(page)} · جوزئی ${Ku.num(Quran.juzOf(first))} · حیزبی ${Ku.num(Quran.hizbOf(first))}", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
            }
            IconButton(onClick = { Prefs.tajweed = !Prefs.tajweed }) { Icon(Icons.Rounded.Palette, "تەجوید", tint = if (Prefs.tajweed) K.Gold else Color.White) }
            if (Prefs.tajweed) IconButton(onClick = { legend = true }) { Icon(Icons.Rounded.Info, null, tint = Color.White) }
            IconButton(onClick = { Prefs.mushafSize = (Prefs.mushafSize - 2).coerceAtLeast(16) }) { Icon(Icons.Rounded.TextDecrease, null, tint = Color.White) }
            IconButton(onClick = { Prefs.mushafSize = (Prefs.mushafSize + 2).coerceAtMost(40) }) { Icon(Icons.Rounded.TextIncrease, null, tint = Color.White) }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f), beyondViewportPageCount = 1) { idx ->
            MushafPage(idx + 1, hidden, status, highlight = if (playing) current else -1)
        }

        // bottom bar (like Tarteel)
        Row(
            Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface).navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("هەڵە: ${Ku.num(mistakes)}", fontWeight = FontWeight.Bold, fontSize = 13.sp,
                color = if (mistakes > 0) BadRed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.clip(RoundedCornerShape(50)).background(ex.soft).clickable { status.clear() }.padding(horizontal = 12.dp, vertical = 10.dp))
            Spacer(Modifier.width(6.dp))
            CircleIcon(if (hidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, hidden) {
                hidden = !hidden; status.clear()
                android.widget.Toast.makeText(ctx, if (hidden) "شاردنەوەی ئایەتەکان: چالاک" else "شاردنەوەی ئایەتەکان: کوژاوە", android.widget.Toast.LENGTH_SHORT).show()
            }
            CircleIcon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, playing) {
                if (playing) AyahPlayer.pause() else { val r = pageRange(page); AyahPlayer.play(ctx, r.first, r.last) }
            }
            CircleIcon(Icons.Rounded.ChevronRight, false) { scope.launch { pager.animateScrollToPage((page - 2).coerceAtLeast(0)) } }
            CircleIcon(Icons.Rounded.ChevronLeft, false) { scope.launch { pager.animateScrollToPage(page.coerceAtMost(603)) } }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(62.dp).clip(CircleShape)
                    .background(if (voice.listening.value) BadRed else Color(0xFF3CC88A))
                    .clickable {
                        if (!voice.listening.value && !hidden) { hidden = true; status.clear() }
                        voice.toggle()
                    },
                contentAlignment = Alignment.Center
            ) { Icon(if (voice.listening.value) Icons.Rounded.Stop else Icons.Rounded.Mic, "خوێندن بە دەنگ", tint = Color.White, modifier = Modifier.size(32.dp)) }
        }
        voice.msg.value?.let { Text(it, color = BadRed, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surface), textAlign = TextAlign.Center) }
    }
    if (legend) TajweedLegend { legend = false }
}

@Composable
private fun CircleIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.padding(horizontal = 3.dp).size(44.dp).clip(CircleShape)
            .background(if (on) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else Color.Transparent)
            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = MaterialTheme.colorScheme.onSurface) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MushafPage(page: Int, hidden: Boolean, status: MutableMap<String, Int>, highlight: Int) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val ar = remember { Quran.ar(ctx) }
    val range = pageRange(page)
    val size = Prefs.mushafSize
    val ink = MaterialTheme.colorScheme.onBackground
    val line = ink.copy(alpha = 0.18f)
    // split the page into surah segments
    val segments = remember(page) { range.groupBy { Quran.surahOf(it) }.toList() }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 14.dp, vertical = 10.dp)) {
        segments.forEach { (surah, ayat) ->
            if (Quran.ayahOf(ayat.first()) == 1) {
                Box(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(RoundedCornerShape(14.dp))
                        .background(Brush.horizontalGradient(listOf(K.EmeraldDeep, K.Emerald, K.EmeraldDeep)))
                        .border(1.dp, K.Gold.copy(alpha = 0.7f), RoundedCornerShape(14.dp)).padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) { Text("سُورَةُ ${Quran.name(surah)}", fontFamily = QuranFont, color = K.Gold, fontSize = (size + 2).sp) }
                if (surah != 1 && surah != 9) Text("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", fontFamily = QuranFont, color = ink,
                    fontSize = size.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ayat.forEach { i ->
                    val words = ar[i].split(' ').filter { it.isNotBlank() }
                    val tw = if (Prefs.tajweed) remember(i, ex.dark) { Tajweed.words(ctx, i, ex.dark) } else null
                    words.forEachIndexed { k, w ->
                        val key = "$i:$k"
                        val st = status[key] ?: 0
                        val show = !hidden || st != 0
                        val color = when (st) { 1 -> if (hidden) OkGreen else ink; 2 -> BadRed; else -> ink }
                        val styled = tw?.getOrNull(k)
                        Text(
                            if (styled != null && show && st != 2 && !(hidden && st == 1)) styled else androidx.compose.ui.text.AnnotatedString(w),
                            fontFamily = QuranFont, fontSize = size.sp, lineHeight = (size * 1.9f).sp,
                            color = if (show) color else Color.Transparent,
                            modifier = Modifier
                                .background(if (i == highlight) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent)
                                .then(if (hidden) Modifier.drawBehind {
                                    drawLine(line, Offset(-4f, size.toFloat() * 2.2f), Offset(this.size.width + 4f, size.toFloat() * 2.2f), 1.5f)
                                } else Modifier)
                                .pointerInput(key, hidden) {
                                    detectTapGestures(
                                        onTap = { if (hidden && st == 0) status[key] = 3 },
                                        onLongPress = { if (hidden) words.indices.forEach { kk -> if ((status["$i:$kk"] ?: 0) == 0) status["$i:$kk"] = 3 } }
                                    )
                                }
                                .padding(horizontal = 3.dp)
                        )
                    }
                    // ayah marker always visible
                    Box(Modifier.padding(horizontal = 2.dp).align(Alignment.CenterVertically)) {
                        StarBadge(Quran.ayahOf(i), (size * 1.35f).dp, ex.gold, ink)
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(Ku.num(page), color = ex.gold, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        if (hidden) Text("کرتە لەسەر شوێنی وشە بکە بۆ پیشاندانی · دەستت ڕابگرە بۆ هەموو ئایەتەکە · یان 🎙 دابگرە و بخوێنە",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth().padding(top = 6.dp), textAlign = TextAlign.Center)
    }
}
