package app.professor.khatm.ui

import android.app.Activity
import android.view.WindowManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(surah: Int, startAyah: Int = 1, onBack: () -> Unit, onOpenSurah: (Int) -> Unit, onRecite: (Int, Int) -> Unit = { _, _ -> }, onMushaf: ((Int) -> Unit)? = null) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val ar = remember { Quran.ar(ctx) }
    val tr = remember(Prefs.translation) { Quran.tr(ctx) }
    val first = Quran.surahStart[surah - 1]
    val count = Quran.versesIn(surah)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = if (startAyah > 1) startAyah else 0)
    var sheetFor by remember { mutableIntStateOf(-1) }
    var tafsirFor by remember { mutableIntStateOf(-1) }
    var hideMode by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val playing by AyahPlayer.playing
    val current by AyahPlayer.current
    var bmVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(surah) { Prefs.lastReadSurah = surah }

    // Keep screen on while reading
    DisposableEffect(Unit) {
        val w = (ctx as? Activity)?.window
        w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    // Follow audio (continues into the next surah)
    LaunchedEffect(current) {
        if (current >= 0 && playing && Quran.surahOf(current) != surah) { onOpenSurah(Quran.surahOf(current)); return@LaunchedEffect }
        if (current in first until first + count) {
            val idx = current - first + 1
            val vis = listState.layoutInfo.visibleItemsInfo.map { it.index }
            if (idx !in vis.dropLast(1)) listState.animateScrollToItem(idx)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("سورەتی ${Quran.name(surah)}", onBack) {
            IconButton(onClick = {
                if (playing && current in first until first + count) AyahPlayer.pause() else AyahPlayer.play(ctx, first, first + count - 1)
            }) { Icon(if (playing && current in first until first + count) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "گوێگرتن", tint = Color.White) }
            if (onMushaf != null) IconButton(onClick = {
                val firstVis = (listState.firstVisibleItemIndex - 1).coerceIn(0, count - 1)
                onMushaf(Quran.pageOf(first + firstVis))
            }) { Icon(Icons.Rounded.AutoStories, "شێوەی موسحەف", tint = Color.White) }
            IconButton(onClick = { Prefs.showTranslation = !Prefs.showTranslation }) {
                Icon(Icons.Rounded.Translate, "وەرگێڕان", tint = if (Prefs.showTranslation) K.Gold else Color.White)
            }
            IconButton(onClick = {
                val firstVis = (listState.firstVisibleItemIndex - 1).coerceIn(0, count - 1)
                onRecite(first + firstVis, first + count - 1)
            }) { Icon(Icons.Rounded.Mic, "تاقیکردنەوەی حیفز", tint = Color.White) }
            IconButton(onClick = { hideMode = !hideMode }) {
                Icon(if (hideMode) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, "دۆخی حیفز", tint = if (hideMode) K.Gold else Color.White)
            }
            Box {
                IconButton(onClick = { menu = true }) { Icon(Icons.Rounded.MoreVert, null, tint = Color.White) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(if (Prefs.tajweed) "تەجوید: چالاکە ✓" else "ڕەنگکردنی تەجوید") }, leadingIcon = { Icon(Icons.Rounded.Palette, null) },
                        onClick = { Prefs.tajweed = !Prefs.tajweed; menu = false })
                    DropdownMenuItem(text = { Text("گەورەکردنی فۆنت") }, leadingIcon = { Icon(Icons.Rounded.Add, null) },
                        onClick = { Prefs.arabicSize = (Prefs.arabicSize + 2).coerceAtMost(48) })
                    DropdownMenuItem(text = { Text("بچووککردنی فۆنت") }, leadingIcon = { Icon(Icons.Rounded.Remove, null) },
                        onClick = { Prefs.arabicSize = (Prefs.arabicSize - 2).coerceAtLeast(18) })
                    HorizontalDivider()
                    listOf(1 to "شاردنەوە: لێڵکردن", 2 to "شاردنەوە: وشەی یەکەم دیار بێت", 3 to "شاردنەوە: هەموو وشەکان").forEach { (m, t) ->
                        DropdownMenuItem(text = { Text(t) }, leadingIcon = { RadioButton(selected = Prefs.readerHide == m, onClick = null) },
                            onClick = { Prefs.readerHide = m; hideMode = true; menu = false })
                    }
                    HorizontalDivider()
                    listOf(0.75f to "خێرایی: ٠.٧٥×", 1f to "خێرایی: ئاسایی", 1.25f to "خێرایی: ١.٢٥×", 1.5f to "خێرایی: ١.٥×").forEach { (sp, t) ->
                        DropdownMenuItem(text = { Text(t) }, leadingIcon = { RadioButton(selected = Prefs.audioSpeed == sp, onClick = null) },
                            onClick = { AyahPlayer.setSpeed(sp); menu = false })
                    }
                    HorizontalDivider()
                    listOf(0 to "تایمەری خەو: کوژاوە", 10 to "تایمەری خەو: ١٠ خولەک", 20 to "تایمەری خەو: ٢٠ خولەک", 30 to "تایمەری خەو: ٣٠ خولەک", 60 to "تایمەری خەو: ١ کاتژمێر").forEach { (m, t) ->
                        DropdownMenuItem(text = { Text(t) }, leadingIcon = { Icon(Icons.Rounded.Timer, null) }, onClick = { AyahPlayer.sleepTimer(m); menu = false })
                    }
                }
            }
        }

        Box(Modifier.weight(1f)) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 90.dp)) {
                item { SurahHeader(surah) }
                items(count) { k ->
                    val i = first + k
                    key(bmVersion) {
                        AyahRow(
                            i = i, arabic = ar[i], translation = tr[i], highlight = current == i,
                            hidden = hideMode,
                            isKhatmPos = Prefs.position == i, bookmarked = Prefs.bookmarkSet().contains(i),
                            onClick = { sheetFor = i },
                        )
                    }
                }
                item {
                    Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (surah < 114) Button(onClick = { onOpenSurah(surah + 1) }, Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                            Text("سورەتی دواتر: ${Quran.name(surah + 1)}")
                        }
                    }
                }
            }
            // Mini player
            if (playing || current >= 0) {
                Row(
                    Modifier.align(Alignment.BottomCenter).padding(12.dp).fillMaxWidth().clip(RoundedCornerShape(20.dp))
                        .background(Brush.horizontalGradient(listOf(K.Emerald, K.EmeraldDeep)))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = K.Gold)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(if (current >= 0) Quran.ref(current) else "", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(AyahPlayer.RECITERS[Prefs.reciter] ?: "", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                    }
                    IconButton(onClick = { if (playing) AyahPlayer.pause() else if (current >= 0) AyahPlayer.play(ctx, current, first + count - 1) }) {
                        Icon(if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = Color.White)
                    }
                    IconButton(onClick = { AyahPlayer.stop() }) { Icon(Icons.Rounded.Stop, null, tint = Color.White) }
                }
            }
            AyahPlayer.error.value?.let {
                Snackbar(Modifier.align(Alignment.TopCenter).padding(12.dp), action = { TextButton({ AyahPlayer.error.value = null }) { Text("باشە") } }) { Text(it) }
            }
        }
    }

    if (sheetFor >= 0) {
        val i = sheetFor
        ModalBottomSheet(onDismissRequest = { sheetFor = -1 }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 24.dp)) {
                Text(Quran.ref(i), style = MaterialTheme.typography.titleMedium, color = ex.gold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                SheetItem(Icons.Rounded.PlayArrow, "گوێگرتن لەم ئایەتەوە") { AyahPlayer.play(ctx, i, first + count - 1); sheetFor = -1 }
                SheetItem(Icons.Rounded.Repeat, "دووبارەکردنەوە ٥ جار (بۆ لەبەرکردن)") { AyahPlayer.play(ctx, i, i, 5); sheetFor = -1 }
                SheetItem(Icons.Rounded.MenuBook, "تەفسیر") { tafsirFor = i; sheetFor = -1 }
                SheetItem(Icons.Rounded.Mic, "تاقیکردنەوەی حیفز بە دەنگ لێرەوە") { sheetFor = -1; onRecite(i, first + count - 1) }
                SheetItem(Icons.Rounded.Image, "ناردنی وەک وێنەیەکی جوان") { ShareImage.share(ctx, i); sheetFor = -1 }
                val bm = Prefs.bookmarkSet().contains(i)
                SheetItem(if (bm) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, if (bm) "لابردن لە دڵخوازەکان" else "زیادکردن بۆ دڵخوازەکان") {
                    Prefs.toggleBookmark(i); bmVersion++; sheetFor = -1
                }
                SheetItem(Icons.Rounded.CheckCircle, "تا ئێرە خوێندمەوە (نوێکردنەوەی ختم)") {
                    val n = i + 1 - Prefs.position
                    if (n > 0) Khatm.read(ctx, n) else Khatm.setPos(ctx, i + 1)
                    bmVersion++; sheetFor = -1
                }
                SheetItem(Icons.Rounded.Flag, "ختم لەم ئایەتەوە دەست پێبکە") { Khatm.setPos(ctx, i); bmVersion++; sheetFor = -1 }
                SheetItem(Icons.Rounded.ContentCopy, "کۆپیکردن") { Khatm.copy(ctx, ar[i] + "\n" + tr[i] + "\n(" + Quran.ref(i) + ")"); sheetFor = -1 }
                SheetItem(Icons.Rounded.Share, "هاوبەشکردن") { Khatm.share(ctx, ar[i] + "\n\n" + tr[i] + "\n(" + Quran.ref(i) + ")"); sheetFor = -1 }
            }
        }
    }
    if (tafsirFor >= 0) TafsirSheet(tafsirFor) { tafsirFor = -1 }
}

@Composable
fun SheetItem(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(14.dp))
        Text(text, fontSize = 15.sp)
    }
}

@Composable
fun SurahHeader(surah: Int) {
    val ex = LocalExtra.current
    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(K.EmeraldDeep, K.Emerald, K.EmeraldDeep)))
                .islamicPattern(K.Gold.copy(alpha = 0.12f), 40.dp)
                .border(1.5.dp, K.Gold.copy(alpha = 0.7f), RoundedCornerShape(22.dp))
                .padding(vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("سُورَةُ ${Quran.name(surah)}", fontFamily = QuranFont, fontSize = 30.sp, color = K.Gold)
                Text("${if (Quran.isMakki(surah)) "مەککی" else "مەدەنی"} · ${Ku.num(Quran.versesIn(surah))} ئایەت · جوزئی ${Ku.num(Quran.juzOf(Quran.surahStart[surah - 1]))}",
                    color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
            }
        }
        if (surah != 1 && surah != 9) {
            Spacer(Modifier.height(14.dp))
            Text("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", fontFamily = QuranFont, fontSize = 26.sp, color = MaterialTheme.colorScheme.onBackground)
        }
        Spacer(Modifier.height(4.dp))
        GoldDivider(Modifier.padding(horizontal = 40.dp), ex.gold)
    }
}

@Composable
fun AyahRow(i: Int, arabic: String, translation: String, highlight: Boolean, hidden: Boolean, isKhatmPos: Boolean, bookmarked: Boolean, onClick: () -> Unit) {
    val ex = LocalExtra.current
    val bg = when {
        highlight -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        isKhatmPos -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        else -> Color.Transparent
    }
    val juzStart = QuranMeta.JUZ_START.indexOf(i)
    Column(Modifier.fillMaxWidth()) {
        if (juzStart > 0) {
            Text("✦ سەرەتای جوزئی ${Ku.num(juzStart + 1)} ✦", color = ex.gold, fontWeight = FontWeight.Bold, fontSize = 13.sp,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp), textAlign = TextAlign.Center)
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp).clip(RoundedCornerShape(18.dp))
                .background(bg).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StarBadge(Quran.ayahOf(i), 34.dp)
                Spacer(Modifier.width(8.dp))
                if (isKhatmPos) Pill("📍 شوێنی ختم")
                if (Quran.isSajda(i)) { Spacer(Modifier.width(6.dp)); Pill("۩ سەجدە") }
                Spacer(Modifier.weight(1f))
                if (bookmarked) Icon(Icons.Rounded.Bookmark, null, tint = ex.gold, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(8.dp))
            if (!hidden && Prefs.tajweed) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val tj = remember(i, ex.dark) { Tajweed.annotated(ctx, i, ex.dark) }
                Text(tj, fontFamily = QuranFont, fontSize = Prefs.arabicSize.sp, lineHeight = (Prefs.arabicSize * 1.9f).sp,
                    color = MaterialTheme.colorScheme.onBackground, modifier = Modifier.fillMaxWidth())
            } else HiddenAyah(arabic, if (hidden) Prefs.readerHide else 0, MaterialTheme.colorScheme.onBackground, Prefs.arabicSize.sp)
            if (Prefs.showTranslation && !hidden) {
                Spacer(Modifier.height(6.dp))
                Text(translation, fontSize = Prefs.transSize.sp, lineHeight = (Prefs.transSize * 1.7f).sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 24.dp), color = ex.gold.copy(alpha = 0.12f))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirSheet(i: Int, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val ar = remember { Quran.ar(ctx) }
    var key by remember { mutableStateOf(Prefs.tafsirKey) }
    var group by remember { mutableIntStateOf(Tafsir.find(Prefs.tafsirKey).group) }
    var text by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var retry by remember { mutableIntStateOf(0) }
    val src = Tafsir.find(key)

    LaunchedEffect(key, i, retry) {
        text = null; failed = false
        try { text = Tafsir.get(ctx, key, i) } catch (e: Exception) { failed = true }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.padding(horizontal = 18.dp).padding(bottom = 28.dp).verticalScroll(rememberScrollState())) {
            Text("تەفسیری ${Quran.ref(i)}", style = MaterialTheme.typography.titleMedium, color = ex.gold)
            Spacer(Modifier.height(8.dp))
            Text(ar[i], fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 42.sp)
            Spacer(Modifier.height(10.dp))
            // language group
            ChipRow(Tafsir.GROUPS.mapIndexed { k, g -> g to k }, group) { group = it }
            Spacer(Modifier.height(6.dp))
            // tafsirs of that group
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Tafsir.SOURCES.filter { it.group == group }.forEach { s ->
                    FilterChip(
                        selected = s.key == key,
                        onClick = { key = s.key; Prefs.tafsirKey = s.key },
                        label = { Text(s.name + if (!s.offline && !Tafsir.isCached(ctx, s.key, i)) " 🌐" else "", fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ex.gold.copy(alpha = 0.25f),
                            selectedLabelColor = MaterialTheme.colorScheme.onSurface
                        )
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(src.name, fontWeight = FontWeight.Bold, color = ex.gold, fontSize = 14.sp)
            Spacer(Modifier.height(6.dp))
            when {
                failed -> Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🌐 بۆ یەکەمجار ئەم تەفسیرە پێویستی بە ئینتەرنێتە، پاشان بێ ئینتەرنێتیش کار دەکات.",
                        textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { retry++ }) { Icon(Icons.Rounded.Refresh, null); Spacer(Modifier.width(6.dp)); Text("هەوڵدانەوە") }
                }
                text == null -> Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp)); Text("خەریکی هێنانی تەفسیرە...")
                }
                text!!.isBlank() -> Text("ئەم تەفسیرە ئەم ئایەتەی لەگەڵ ئایەتی پێش یان دوای خۆی پێکەوە لێکداوەتەوە. ئایەتی پێشوو یان دواتر ببینە.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                else -> {
                    SelectionContainer {
                        Text(text!!, fontSize = if (src.rtlArabic) 18.sp else 16.sp, lineHeight = if (src.rtlArabic) 34.sp else 28.sp,
                            fontFamily = if (src.rtlArabic) QuranFont else Vazir)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { Khatm.copy(ctx, ar[i] + "\n\n" + text + "\n(" + Quran.ref(i) + " · " + src.name + ")") }) {
                            Icon(Icons.Rounded.ContentCopy, null); Spacer(Modifier.width(6.dp)); Text("کۆپی")
                        }
                        OutlinedButton(onClick = { Khatm.share(ctx, ar[i] + "\n\n" + text + "\n(" + Quran.ref(i) + " · " + src.name + ")") }) {
                            Icon(Icons.Rounded.Share, null); Spacer(Modifier.width(6.dp)); Text("ناردن")
                        }
                    }
                }
            }
        }
    }
}
