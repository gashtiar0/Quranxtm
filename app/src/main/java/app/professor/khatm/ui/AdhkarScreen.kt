package app.professor.khatm.ui

import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.*

private class Cat(val key: String, val icon: ImageVector, val color: Color)

@Composable
fun AdhkarScreen(nav: Nav) {
    val ex = LocalExtra.current
    val style = mapOf(
        "morning" to Cat("morning", Icons.Rounded.WbSunny, Color(0xFFE0A526)),
        "evening" to Cat("evening", Icons.Rounded.WbTwilight, Color(0xFFD9733A)),
        "prayer" to Cat("prayer", Icons.Rounded.Spa, Color(0xFF2F8F6A)),
        "sleep" to Cat("sleep", Icons.Rounded.Bedtime, Color(0xFF6B4FA8)),
        "wake" to Cat("wake", Icons.Rounded.LightMode, Color(0xFFCC8B2C)),
        "daily" to Cat("daily", Icons.Rounded.VolunteerActivism, Color(0xFF8A4FBF)),
        "fadl" to Cat("fadl", Icons.Rounded.Star, Color(0xFFC79A2E)),
        "adab" to Cat("adab", Icons.Rounded.Favorite, Color(0xFFD0453F)),
        "times" to Cat("times", Icons.Rounded.AccessTime, Color(0xFF1F7A8C)),
        "dress" to Cat("dress", Icons.Rounded.Checkroom, Color(0xFF2F6FD0)),
        "toilet" to Cat("toilet", Icons.Rounded.Opacity, Color(0xFF2AA3C9)),
        "home" to Cat("home", Icons.Rounded.Home, Color(0xFF7A5C3A)),
        "adhan" to Cat("adhan", Icons.Rounded.Campaign, Color(0xFF0F7A5C)),
        "istikhara" to Cat("istikhara", Icons.Rounded.Explore, Color(0xFF5B6BC0)),
        "distress" to Cat("distress", Icons.Rounded.SentimentDissatisfied, Color(0xFF9C5B2E)),
        "sick" to Cat("sick", Icons.Rounded.LocalHospital, Color(0xFFD0453F)),
        "food" to Cat("food", Icons.Rounded.Restaurant, Color(0xFFE0782E)),
        "travel" to Cat("travel", Icons.Rounded.FlightTakeoff, Color(0xFF2F8FD0)),
        "nature" to Cat("nature", Icons.Rounded.Cloud, Color(0xFF4F9FC0)),
        "social" to Cat("social", Icons.Rounded.People, Color(0xFF8A5BB5)),
        "ruqya" to Cat("ruqya", Icons.Rounded.Shield, Color(0xFF2F8F6A)),
        "quranic" to Cat("quranic", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF0F5C46)),
        "special" to Cat("special", Icons.Rounded.EmojiEvents, Color(0xFFB8892E)),
    )
    val today = Prefs.today()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        HeaderBox {
            Text("وێردەکان", color = K.Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", fontFamily = QuranFont, color = Color.White, fontSize = 22.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Center)
        }
        Column(Modifier.padding(14.dp)) {
            KCard(onClick = { nav.push(Screen.Tasbih) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Rounded.Fingerprint, MaterialTheme.colorScheme.primary, Color.White, 48.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تەسبیحی ژمێردار", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("کۆی گشتی: ${Ku.num(Prefs.tasbihTotal)} جار", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronLeft, null)
                }
            }
            Spacer(Modifier.height(12.dp))
            Adhkar.CATEGORIES.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { cat ->
                        val c = style[cat.key] ?: Cat(cat.key, Icons.Rounded.Spa, K.Emerald)
                        val done = (cat.key == "morning" && Prefs.morningDone == today) || (cat.key == "evening" && Prefs.eveningDone == today)
                        Column(
                            Modifier.weight(1f).height(128.dp).clip(RoundedCornerShape(20.dp)).background(ex.card)
                                .border(1.dp, ex.gold.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                                .clickable { nav.push(Screen.AdhkarList(cat.key)) }.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                        ) {
                            Box {
                                RoundIcon(c.icon, c.color.copy(alpha = 0.14f), c.color, 52.dp)
                                if (done) Icon(Icons.Rounded.CheckCircle, null, tint = OkGreen, modifier = Modifier.size(18.dp).align(Alignment.TopEnd))
                            }
                            Spacer(Modifier.height(8.dp))
                            Text(cat.title, fontWeight = FontWeight.Bold, fontSize = 12.sp, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 17.sp)
                        }
                    }
                    repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            SectionTitle("ناوە جوانەکانی خوا")
            KCard(onClick = { nav.push(Screen.Names) }) {
                Text("٩٩ ناوی خوای گەورە لەگەڵ مانای کوردی", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
}

fun vibrate(ctx: android.content.Context, ms: Long) {
    try {
        val v = ctx.getSystemService(Vibrator::class.java) ?: return
        if (Build.VERSION.SDK_INT >= 26) v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    } catch (_: Exception) {}
}

@Composable
fun AdhkarListScreen(key: String, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val cat = remember(key) { Adhkar.byKey(key) }
    val ar = remember { Quran.ar(ctx) }
    val remaining = remember(key) { mutableStateListOf(*cat.items.map { it.count }.toTypedArray()) }
    val counted = cat.items.count { it.count > 0 }
    val doneCount = cat.items.indices.count { cat.items[it].count > 0 && remaining[it] == 0 }
    var celebrated by remember { mutableStateOf(false) }
    val simple = remember { Quran.load(ctx, "ar_simple") }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    val active = cat.items.indices.firstOrNull { cat.items[it].count > 0 && remaining[it] > 0 } ?: -1
    var lastOcc by remember { mutableIntStateOf(0) }
    var consumed by remember { mutableStateOf(false) }
    val speaking by app.professor.khatm.audio.Speaker.speaking
    val playingAyah by app.professor.khatm.audio.AyahPlayer.current

    fun plainOf(d: Dhikr): String = d.quran?.let { r -> (r.first..r.last).joinToString(" ") { simple[it] } } ?: d.arabic
    fun dec(i: Int, n: Int) {
        if (i < 0 || n <= 0) return
        val left = (remaining[i] - n).coerceAtLeast(0)
        remaining[i] = left
        vibrate(ctx, if (left == 0) 120 else 18)
    }
    val voice = rememberVoiceCounter { t, final ->
        val i = cat.items.indices.firstOrNull { cat.items[it].count > 0 && remaining[it] > 0 } ?: return@rememberVoiceCounter
        val d = cat.items[i]
        val plain = plainOf(d)
        val short = Words.split(plain).size <= 5
        if (short) {
            val occ = VoiceCount.count(t, VoiceCount.anchor(plain))
            if (occ > lastOcc) { dec(i, occ - lastOcc); lastOcc = occ }
        } else if (!consumed && VoiceCount.coverage(t, plain) >= (if (final) 0.55f else 0.8f)) { dec(i, 1); consumed = true }
        if (final) { lastOcc = 0; consumed = false }
    }
    LaunchedEffect(active, voice.listening.value) {
        if (voice.listening.value && active >= 0) { lastOcc = 0; consumed = false; listState.animateScrollToItem(active + 1 + if (celebrated) 1 else 0) }
    }
    DisposableEffect(Unit) { onDispose { app.professor.khatm.audio.Speaker.stop(); app.professor.khatm.audio.AdhkarAudio.stop() } }

    LaunchedEffect(doneCount) {
        if (counted > 0 && doneCount == counted && !celebrated) {
            celebrated = true
            when (key) { "morning" -> Prefs.morningDone = Prefs.today(); "evening" -> Prefs.eveningDone = Prefs.today() }
            vibrate(ctx, 250)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar(cat.title, onBack) {
            if (counted > 0) IconButton(onClick = voice.toggle) {
                Icon(if (voice.listening.value) Icons.Rounded.MicOff else Icons.Rounded.Mic, "ژماردن بە دەنگ", tint = if (voice.listening.value) K.Gold else Color.White)
            }
            IconButton(onClick = { cat.items.forEachIndexed { i, d -> remaining[i] = d.count }; celebrated = false }) {
                Icon(Icons.Rounded.Refresh, "سەرلەنوێ", tint = Color.White)
            }
        }
        LinearProgressIndicator(progress = { if (counted == 0) 1f else doneCount.toFloat() / counted }, modifier = Modifier.fillMaxWidth().height(4.dp),
            color = K.Gold, trackColor = ex.soft)
        if (voice.listening.value || voice.msg.value != null) Row(
            Modifier.fillMaxWidth().background(if (voice.listening.value) BadRed.copy(alpha = 0.15f) else ex.soft).padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Mic, null, tint = BadRed)
            Spacer(Modifier.width(8.dp))
            Text(voice.msg.value ?: "گوێ دەگرێت... زیکرەکە بە دەنگ بڵێ، خۆی دەیژمێرێت", fontSize = 13.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = voice.toggle) { Text(if (voice.listening.value) "وەستان" else "دەستپێکردن") }
        }
        LazyColumn(Modifier.fillMaxSize(), state = listState, contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text(if (counted == 0) cat.subtitle else "${cat.subtitle} · ${Ku.num(doneCount)} لە ${Ku.num(counted)} تەواوبوو", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            app.professor.khatm.audio.AdhkarAudio.BY_CATEGORY[key]?.let { recs -> item { FullAudioCard(recs) } }
            if (celebrated) item {
                KCard {
                    Text("🤲 قبوڵ بێت", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text("هەموو زیکرەکانت تەواو کرد، خوا پاداشتت بداتەوە", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            itemsIndexed(cat.items) { idx, d ->
                val left = remaining[idx]
                val info = d.count == 0
                val done = left == 0 && !info
                val scale by animateFloatAsState(if (done) 0.97f else 1f, label = "s")
                val text = remember(d) {
                    d.quran?.let { r ->
                        val bism = if (Quran.ayahOf(r.first) == 1 && Quran.surahOf(r.first) != 9) "بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ\n" else ""
                        bism + ayatText(ar, r.first, r.last)
                    } ?: d.arabic
                }
                Column(
                    Modifier.fillMaxWidth().scale(scale).clip(RoundedCornerShape(22.dp))
                        .background(if (done) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else ex.card)
                        .border(if (voice.listening.value && idx == active) 2.dp else 1.dp,
                            if (voice.listening.value && idx == active) BadRed else ex.gold.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (left > 0) { remaining[idx] = left - 1; vibrate(ctx, if (left == 1) 120 else 18) }
                        }
                        .padding(16.dp)
                ) {
                    if (d.title.isNotEmpty()) Text(d.title, color = ex.gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    if (text.isNotEmpty()) Text(text, fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 42.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                    if (d.kurdish.isNotEmpty()) Text(d.kurdish, fontSize = 14.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (d.quran != null) {
                            val sid = "d-$key-$idx"
                            val isOn = speaking == sid || (d.quran != null && playingAyah in (d.quran ?: IntRange.EMPTY))
                            Row(
                                Modifier.clip(CircleShape).background(if (isOn) MaterialTheme.colorScheme.primary else ex.soft)
                                    .clickable {
                                        val r = d.quran
                                        if (r != null) { app.professor.khatm.audio.Speaker.stop(); if (isOn) app.professor.khatm.audio.AyahPlayer.stop() else app.professor.khatm.audio.AyahPlayer.play(ctx, r.first, r.last) }
                                        else app.professor.khatm.audio.Speaker.speak(ctx, d.arabic, sid)
                                    }.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(if (isOn) Icons.Rounded.Stop else Icons.Rounded.VolumeUp, null, Modifier.size(18.dp),
                                    tint = if (isOn) Color.White else MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.width(4.dp))
                                Text(if (isOn) "وەستان" else "خوێندنەوە", fontSize = 12.sp, color = if (isOn) Color.White else MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(8.dp))
                        }
                        if (d.note.isNotEmpty()) Text("📚 ${d.note}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
                        if (!info) Box(
                            Modifier.clip(CircleShape)
                                .background(Brush.linearGradient(if (done) listOf(K.Emerald, K.Emerald) else listOf(K.Gold, K.GoldDeep)))
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(if (done) "✓ تەواو" else "${Ku.num(left)} / ${Ku.num(d.count)}", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item {
                app.professor.khatm.audio.Speaker.error.value?.let { Text(it, color = BadRed, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
                Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
fun TasbihScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    var sel by remember { mutableIntStateOf(0) }
    var target by remember { mutableIntStateOf(33) }
    var count by remember { mutableIntStateOf(0) }
    var rounds by remember { mutableIntStateOf(0) }
    val press = remember { MutableInteractionSource() }
    var lastOcc by remember { mutableIntStateOf(0) }
    fun inc() {
        count++; Prefs.tasbihTotal = Prefs.tasbihTotal + 1
        if (target > 0 && count >= target) { rounds++; count = 0; vibrate(ctx, 300) } else vibrate(ctx, 15)
    }
    val voice = rememberVoiceCounter { t, final ->
        val occ = VoiceCount.count(t, VoiceCount.anchor(Adhkar.TASBIH[sel].first))
        if (occ > lastOcc) { repeat(occ - lastOcc) { inc() }; lastOcc = occ }
        if (final) lastOcc = 0
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("تەسبیح", onBack) {
            IconButton(onClick = { count = 0; rounds = 0 }) { Icon(Icons.Rounded.Refresh, "سفرکردنەوە", tint = Color.White) }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Adhkar.TASBIH.forEachIndexed { i, (a, _) ->
                    FilterChip(selected = sel == i, onClick = { sel = i; count = 0; rounds = 0 }, label = { Text(a, fontFamily = QuranFont, fontSize = 16.sp) })
                }
            }
            Spacer(Modifier.height(18.dp))
            Text(Adhkar.TASBIH[sel].first, fontFamily = QuranFont, fontSize = 34.sp, textAlign = TextAlign.Center)
            Text(Adhkar.TASBIH[sel].second, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
            Spacer(Modifier.height(24.dp))
            val prog = if (target == 0) 0f else count.toFloat() / target
            ProgressRing(prog, Modifier.size(260.dp), 14.dp, ex.soft, ex.gold) {
                Box(
                    Modifier.size(210.dp).clip(CircleShape)
                        .background(Brush.radialGradient(listOf(K.Emerald, K.EmeraldDeep)))
                        .islamicPattern(K.Gold.copy(alpha = 0.12f), 36.dp)
                        .clickable(interactionSource = press, indication = null) { inc() },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        AnimatedContent(count, label = "c", transitionSpec = { (slideInVertically { it / 2 } + fadeIn()) togetherWith fadeOut() }) {
                            Text(Ku.num(it), color = Color.White, fontSize = 64.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(if (target > 0) "لە ${Ku.num(target)}" else "بێ سنوور", color = K.Gold)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text("خولی تەواوبوو: ${Ku.num(rounds)} · کۆی گشتی: ${Ku.num(Prefs.tasbihTotal)}", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            ChipRow(listOf("٣٣" to 33, "٣٤" to 34, "١٠٠" to 100, "١٠٠٠" to 1000, "بێ سنوور" to 0), target) { target = it; count = 0 }
            Spacer(Modifier.height(10.dp))
            Text("کرتە لەسەر بازنەکە بکە بۆ ژماردن، یان بە دەنگ بیڵێ", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = { lastOcc = 0; voice.toggle() }, shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = if (voice.listening.value) BadRed else MaterialTheme.colorScheme.primary)) {
                    Icon(if (voice.listening.value) Icons.Rounded.MicOff else Icons.Rounded.Mic, null); Spacer(Modifier.width(6.dp))
                    Text(if (voice.listening.value) "وەستانی ژماردن بە دەنگ" else "ژماردن بە دەنگ")
                }
            }
            if (voice.listening.value) Text("🎙 گوێ دەگرێت — «${Adhkar.TASBIH[sel].first}» بڵێ، هەر جارێک دەژمێردرێت", fontSize = 12.sp,
                color = BadRed, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            voice.msg.value?.let { Text(it, fontSize = 12.sp, color = BadRed, textAlign = TextAlign.Center) }
        }
    }
}


@Composable
fun FullAudioCard(recs: List<app.professor.khatm.audio.AdhkarAudio.Rec>) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val A = app.professor.khatm.audio.AdhkarAudio
    val url by A.url
    val playing by A.playing
    val loading by A.loading
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
            .background(Brush.linearGradient(listOf(K.Emerald, K.EmeraldDeep)))
            .islamicPattern(K.Gold.copy(alpha = 0.08f), 40.dp)
            .border(1.dp, K.Gold.copy(alpha = 0.5f), RoundedCornerShape(22.dp)).padding(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Rounded.Headphones, null, tint = K.Gold)
            Spacer(Modifier.width(8.dp))
            Text("گوێگرتن لە هەموو زیکرەکان بە دەنگی قورئانخوێنان", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.height(10.dp))
        recs.forEach { r ->
            val on = url == r.url
            Row(
                Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(14.dp))
                    .background(if (on) K.Gold.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f))
                    .clickable { A.toggle(ctx, r.url) }.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (on && loading) CircularProgressIndicator(Modifier.size(22.dp), color = K.Gold, strokeWidth = 2.dp)
                else Icon(if (on && playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = K.Gold)
                Spacer(Modifier.width(10.dp))
                Text(r.reciter, color = Color.White, modifier = Modifier.weight(1f))
            }
        }
        if (url != null && recs.any { it.url == url }) {
            val pos by A.pos; val dur by A.dur
            Spacer(Modifier.height(6.dp))
            Slider(value = if (dur > 0) pos.toFloat() / dur else 0f, onValueChange = { A.seekTo(it) },
                colors = SliderDefaults.colors(thumbColor = K.Gold, activeTrackColor = K.Gold, inactiveTrackColor = Color.White.copy(alpha = 0.2f)))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                fun t(ms: Long) = Ku.str("%d:%02d".format(java.util.Locale.US, ms / 60000, (ms / 1000) % 60))
                Text(t(pos), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { A.seekBy(-15000) }) { Icon(Icons.Rounded.Replay10, null, tint = Color.White) }
                IconButton(onClick = { A.stop() }) { Icon(Icons.Rounded.Stop, null, tint = Color.White) }
                IconButton(onClick = { A.seekBy(15000) }) { Icon(Icons.Rounded.Forward10, null, tint = Color.White) }
                Spacer(Modifier.weight(1f))
                Text(t(dur), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
        A.error.value?.let { Text(it, color = Color(0xFFFFB4B4), fontSize = 12.sp) }
    }
}
