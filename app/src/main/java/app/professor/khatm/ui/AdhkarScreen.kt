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
    val cats = listOf(
        Cat("morning", Icons.Rounded.WbSunny, Color(0xFFE0A526)),
        Cat("evening", Icons.Rounded.WbTwilight, Color(0xFFD9733A)),
        Cat("prayer", Icons.Rounded.Spa, Color(0xFF2F8F6A)),
        Cat("sleep", Icons.Rounded.Bedtime, Color(0xFF4B4F8F)),
        Cat("wake", Icons.Rounded.LightMode, Color(0xFFCC8B2C)),
        Cat("daily", Icons.Rounded.VolunteerActivism, Color(0xFF8A4FBF)),
    )
    val today = Prefs.today()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        HeaderBox {
            Text("زیکر و دوعا", color = K.Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("أَلَا بِذِكْرِ اللَّهِ تَطْمَئِنُّ الْقُلُوبُ", fontFamily = QuranFont, color = Color.White, fontSize = 22.sp,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), textAlign = TextAlign.Center)
        }
        Column(Modifier.padding(16.dp)) {
            cats.chunked(2).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    row.forEach { c ->
                        val cat = Adhkar.byKey(c.key)
                        val done = (c.key == "morning" && Prefs.morningDone == today) || (c.key == "evening" && Prefs.eveningDone == today)
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).background(ex.card)
                                .border(1.dp, ex.gold.copy(alpha = 0.18f), RoundedCornerShape(22.dp))
                                .clickable { nav.push(Screen.AdhkarList(c.key)) }.padding(16.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RoundIcon(c.icon, c.color.copy(alpha = 0.15f), c.color, 44.dp)
                                Spacer(Modifier.weight(1f))
                                if (done) Icon(Icons.Rounded.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(cat.title, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("${Ku.num(cat.items.size)} زیکر", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
            KCard(onClick = { nav.push(Screen.Tasbih) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Rounded.Fingerprint, MaterialTheme.colorScheme.primary, Color.White, 52.dp)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("تەسبیحی ژمێردار", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("کۆی گشتی: ${Ku.num(Prefs.tasbihTotal)} جار", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronLeft, null)
                }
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
    val doneCount = remaining.count { it == 0 }
    var celebrated by remember { mutableStateOf(false) }

    LaunchedEffect(doneCount) {
        if (doneCount == cat.items.size && !celebrated) {
            celebrated = true
            when (key) { "morning" -> Prefs.morningDone = Prefs.today(); "evening" -> Prefs.eveningDone = Prefs.today() }
            vibrate(ctx, 250)
        }
    }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar(cat.title, onBack) {
            IconButton(onClick = { cat.items.forEachIndexed { i, d -> remaining[i] = d.count }; celebrated = false }) {
                Icon(Icons.Rounded.Refresh, "سەرلەنوێ", tint = Color.White)
            }
        }
        LinearProgressIndicator(progress = { doneCount.toFloat() / cat.items.size }, modifier = Modifier.fillMaxWidth().height(4.dp),
            color = K.Gold, trackColor = ex.soft)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Text("${cat.subtitle} · ${Ku.num(doneCount)} لە ${Ku.num(cat.items.size)} تەواوبوو", fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            if (celebrated) item {
                KCard {
                    Text("🤲 قبوڵ بێت", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                    Text("هەموو زیکرەکانت تەواو کرد، خوا پاداشتت بداتەوە", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                }
            }
            itemsIndexed(cat.items) { idx, d ->
                val left = remaining[idx]
                val done = left == 0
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
                        .border(1.dp, ex.gold.copy(alpha = 0.2f), RoundedCornerShape(22.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            if (left > 0) { remaining[idx] = left - 1; vibrate(ctx, if (left == 1) 120 else 18) }
                        }
                        .padding(16.dp)
                ) {
                    if (d.title.isNotEmpty()) Text(d.title, color = ex.gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Text(text, fontFamily = QuranFont, fontSize = 22.sp, lineHeight = 42.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp))
                    if (d.kurdish.isNotEmpty()) Text(d.kurdish, fontSize = 14.sp, lineHeight = 24.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (d.note.isNotEmpty()) Text("📚 ${d.note}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
                        else Spacer(Modifier.weight(1f))
                        Box(
                            Modifier.clip(CircleShape)
                                .background(Brush.linearGradient(if (done) listOf(K.Emerald, K.Emerald) else listOf(K.Gold, K.GoldDeep)))
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(if (done) "✓ تەواو" else "${Ku.num(left)} / ${Ku.num(d.count)}", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(30.dp)) }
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
                        .clickable(interactionSource = press, indication = null) {
                            count++; Prefs.tasbihTotal = Prefs.tasbihTotal + 1
                            if (target > 0 && count >= target) { rounds++; count = 0; vibrate(ctx, 300) } else vibrate(ctx, 15)
                        },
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
            Text("کرتە لەسەر بازنەکە بکە بۆ ژماردن", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
