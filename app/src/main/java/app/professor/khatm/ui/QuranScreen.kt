package app.professor.khatm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun QuranScreen(nav: Nav) {
    val ctx = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Int>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var fixed by remember { mutableStateOf<String?>(null) }      // spelling-corrected query
    var usedFix by remember { mutableStateOf(false) }
    val ar = remember { Quran.ar(ctx) }
    val voice = rememberVoiceInput { query = it }

    LaunchedEffect(query) {
        results = emptyList(); fixed = null; usedFix = false
        if (query.trim().length >= 3 && Ku.parse(query.trim()) == null) {
            searching = true; delay(350)
            withContext(Dispatchers.Default) {
                val r = (Quran.phraseSearch(ctx, query) + Quran.search(ctx, query)).distinct().take(200)
                val c = Quran.correctQuery(ctx, query)
                if (r.isEmpty() && c != null) {
                    results = (Quran.phraseSearch(ctx, c) + Quran.search(ctx, c)).distinct().take(200); usedFix = true
                } else results = r
                fixed = c
            }
            searching = false
        }
    }

    Column(Modifier.fillMaxSize()) {
        HeaderBox(bottomRadius = 28.dp) {
            Text("قورئانی پیرۆز", color = K.Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = query, onValueChange = { query = it }, singleLine = true,
                placeholder = { Text("گەڕان بە ناوی سورەت یان وشەیەک...", color = Color.White.copy(alpha = 0.6f)) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = K.Gold) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { query = "" }) { Icon(Icons.Rounded.Close, null, tint = Color.White) }
                    else IconButton(onClick = voice) { Icon(Icons.Rounded.Mic, "گەڕان بە دەنگ", tint = K.Gold) }
                },
                shape = RoundedCornerShape(18.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White, unfocusedTextColor = Color.White,
                    focusedBorderColor = K.Gold, unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                    cursorColor = K.Gold, focusedContainerColor = Color.White.copy(alpha = 0.08f), unfocusedContainerColor = Color.White.copy(alpha = 0.08f)
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("سورەتەکان", "جوزءەکان", "دڵخوازەکان").forEachIndexed { i, t ->
                    val sel = tab == i
                    Text(t, color = if (sel) K.EmeraldDeep else Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                        modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) K.Gold else Color.White.copy(alpha = 0.1f))
                            .clickable { tab = i }.padding(horizontal = 16.dp, vertical = 7.dp))
                }
            }
        }

        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when (tab) {
                0 -> {
                    if (query.isEmpty()) item {
                        KCard(onClick = { nav.push(Screen.Mushaf(Prefs.mushafPage)) }) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoundIcon(Icons.Rounded.AutoStories, K.Gold.copy(alpha = 0.2f), LocalExtra.current.gold, 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("خوێندن بە شێوەی موسحەف", fontWeight = FontWeight.Bold)
                                    Text("لاپەڕە بە لاپەڕە، تەنها قورئان · بەردەوامبە لە لاپەڕە ${Ku.num(Prefs.mushafPage)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    val surahs = Quran.searchSurah(query)
                    items(surahs) { s -> SurahRow(s) { nav.push(Screen.Reader(s)) } }
                    if (searching) item { Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() } }
                    fixed?.let { f ->
                        item {
                            KCard(onClick = { query = f }) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Spellcheck, null, tint = LocalExtra.current.gold)
                                    Spacer(Modifier.width(10.dp))
                                    Text(if (usedFix) "هەڵەی نووسین ڕاستکرایەوە بۆ: «$f»" else "مەبەستت «$f» بوو؟ کرتەی لێ بکە",
                                        fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    if (results.isNotEmpty()) {
                        item { SectionTitle("ئایەتەکان (${Ku.num(results.size)})") }
                        items(results) { i -> AyahSnippet(i, ar[i], if (usedFix) fixed ?: query else query) { nav.openReaderAt(i) } }
                    }
                    if (surahs.isEmpty() && results.isEmpty() && !searching) item { CenterText("هیچ ئەنجامێک نەدۆزرایەوە") }
                    if (query.isEmpty()) item {
                        KCard(onClick = voice) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoundIcon(Icons.Rounded.Mic, MaterialTheme.colorScheme.primary, Color.White, 44.dp)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text("دۆزینەوەی ئایەت بە دەنگ", fontWeight = FontWeight.Bold)
                                    Text("بەشێک لە ئایەتەکە بخوێنە، ئەپەکە دەیدۆزێتەوە", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
                1 -> items((1..30).toList()) { j ->
                    val start = QuranMeta.JUZ_START[j - 1]
                    KCard(onClick = { nav.openReaderAt(start) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StarBadge(j, 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("جوزئی ${Ku.num(j)}", fontWeight = FontWeight.Bold)
                                Text("لە ${Quran.ref(start)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (Quran.juzOf(Prefs.position) == j) Pill("📍 ئێرەیت")
                        }
                    }
                }
                else -> {
                    val bm = Prefs.bookmarkSet().sorted()
                    if (bm.isEmpty()) item { CenterText("هێشتا هیچ ئایەتێکت دڵخواز نەکردووە.\nلە کاتی خوێندندا کرتە لەسەر ئایەتێک بکە و «دڵخواز» هەڵبژێرە.") }
                    items(bm) { i -> AyahSnippet(i, ar[i]) { nav.openReaderAt(i) } }
                }
            }
        }
    }
}

@Composable
fun SurahRow(s: Int, onClick: () -> Unit) {
    val ex = LocalExtra.current
    val here = Quran.surahOf(Prefs.position) == s
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(ex.card)
            .clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StarBadge(s, 42.dp)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("سورەتی ${Quran.name(s)}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                if (here) { Spacer(Modifier.width(6.dp)); Text("📍", fontSize = 12.sp) }
            }
            Text("${if (Quran.isMakki(s)) "مەککی" else "مەدەنی"} · ${Ku.num(Quran.versesIn(s))} ئایەت",
                fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(Quran.name(s), fontFamily = QuranFont, fontSize = 22.sp, color = ex.gold)
    }
}

@Composable
fun AyahSnippet(i: Int, text: String, query: String = "", onClick: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val hl = Color(0xFFFFD54F)
    val qWords = remember(query) { Words.split(query).map { Words.norm(it) }.filter { it.length >= 2 } }
    val qKu = remember(query) { query.split(' ').map { Quran.normalize(it) }.filter { it.length >= 2 } }
    fun mark(t: String, arabic: Boolean): androidx.compose.ui.text.AnnotatedString = androidx.compose.ui.text.buildAnnotatedString {
        val parts = t.split(' ')
        parts.forEachIndexed { k, w ->
            val n = if (arabic) Words.norm(w) else Quran.normalize(w.lowercase())
            val hit = if (arabic) qWords.any { q -> n.contains(q) || Words.match(q, n) } else qKu.any { q -> n.contains(q) }
            if (hit) withStyle(androidx.compose.ui.text.SpanStyle(background = hl.copy(alpha = 0.55f), color = Color(0xFF1B1B1B))) { append(w) }
            else append(w)
            if (k < parts.lastIndex) append(' ')
        }
    }
    val tr = remember { Quran.tr(ctx) }
    KCard(onClick = onClick) {
        Text(mark(text, true), fontFamily = QuranFont, fontSize = 21.sp, lineHeight = 40.sp)
        if (query.isNotBlank()) {
            val t = tr[i]
            if (qKu.any { Quran.normalize(t).contains(it) })
                Text(mark(t, false), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
        Text(Quran.ref(i), fontSize = 12.sp, color = ex.gold, modifier = Modifier.padding(top = 4.dp))
    }
}
