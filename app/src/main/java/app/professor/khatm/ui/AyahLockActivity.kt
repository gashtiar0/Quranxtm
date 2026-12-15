package app.professor.khatm.ui

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*
import app.professor.khatm.service.KhatmService
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.DayOfWeek
import kotlin.math.abs

class AyahLockActivity : ComponentActivity() {
    companion object { @Volatile var visible = false }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        if (Build.VERSION.SDK_INT >= 27) setShowWhenLocked(true)
        else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        NotificationManagerCompat.from(this).cancel(KhatmService.LOCK_NOTIF_ID)
        setContent { KhatmTheme(forceDark = true) { LockRoot(onClose = { finishSmooth() }) } }
    }

    private fun finishSmooth() {
        AyahPlayer.stop()
        finish()
        @Suppress("DEPRECATION") overridePendingTransition(0, android.R.anim.fade_out)
    }

    override fun onResume() { super.onResume(); visible = true }
    override fun onPause() { super.onPause(); visible = false }
    override fun onDestroy() { super.onDestroy(); if (isFinishing) AyahPlayer.stop() }
}

private sealed class LockPage {
    data object Main : LockPage()
    data class Adhkar(val key: String) : LockPage()
    data class Surah(val s: Int) : LockPage()
    data object Recite : LockPage()
}

@Composable
private fun LockRoot(onClose: () -> Unit) {
    var page by remember { mutableStateOf<LockPage>(LockPage.Main) }
    BackHandler { if (page != LockPage.Main) page = LockPage.Main else onClose() }
    when (val p = page) {
        LockPage.Main -> if (Prefs.lockMode == 1) HifzLockCard(onClose, fullScreen = Prefs.popupStyle == 1)
        else if (Prefs.popupStyle == 0) FloatingLock(onClose) { target ->
            page = when (target) {
                is Int -> LockPage.Surah(target)
                "recite" -> LockPage.Recite
                is String -> LockPage.Adhkar(target.removePrefix("adhkar:"))
                else -> LockPage.Main
            }
        } else LockScreen(onClose) { page = it }
        is LockPage.Adhkar -> AdhkarListScreen(p.key) { page = LockPage.Main }
        is LockPage.Surah -> ReaderScreen(p.s, 1, onBack = { page = LockPage.Main }, onOpenSurah = { page = LockPage.Surah(it) })
        LockPage.Recite -> {
            val from = Prefs.position
            ReciteScreen(from, (from + Prefs.ayahsPerShow - 1).coerceAtMost(Quran.TOTAL - 1)) { page = LockPage.Main }
        }
    }
}

@Composable
private fun LockScreen(onClose: () -> Unit, open: (LockPage) -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val screenW = with(density) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val ar = remember { Quran.ar(ctx) }
    val tr = remember(Prefs.translation) { Quran.tr(ctx) }
    var pos by remember { mutableIntStateOf(Prefs.position) }
    val n = Prefs.ayahsPerShow
    val to = (pos + n - 1).coerceAtMost(Quran.TOTAL - 1)
    val offset = remember { Animatable(0f) }
    var tafsir by remember { mutableIntStateOf(-1) }
    var completed by remember { mutableStateOf(Prefs.justCompleted) }
    val playing by AyahPlayer.playing
    val current by AyahPlayer.current
    var bm by remember { mutableStateOf(Prefs.bookmarkSet().contains(pos)) }

    fun markAndNext(close: Boolean) {
        val count = to - pos + 1
        val done = Khatm.read(ctx, count)
        AyahPlayer.stop()
        if (done) { completed = true; pos = Prefs.position; return }
        if (close) onClose() else { pos = Prefs.position; bm = Prefs.bookmarkSet().contains(pos) }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF0C3B2E), Color(0xFF061A15), Color(0xFF030B08))))
            .islamicPattern(K.Gold.copy(alpha = 0.06f), 64.dp)
    ) {
        Column(Modifier.fillMaxSize().systemBarsPadding().padding(horizontal = 18.dp)) {
            // ----- Top: clock & dates -----
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(Ku.str("%d:%02d".format(java.util.Locale.US, if (now.hour % 12 == 0) 12 else now.hour % 12, now.minute)),
                        color = Color.White, fontSize = 42.sp, fontWeight = FontWeight.Bold)
                    Text(Dates.hijriText(now.toLocalDate()) + " · " + Dates.weekday(now.toLocalDate()), color = K.Gold, fontSize = 13.sp)
                }
                IconButton(onClick = onClose, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.08f))) {
                    Icon(Icons.Rounded.Close, "داخستن", tint = Color.White)
                }
            }

            if (Prefs.showLockExtras) {
                Spacer(Modifier.height(10.dp))
                val (np, at) = PrayerTimes.next(now)
                val mins = Duration.between(now, at).toMinutes().toInt().coerceAtLeast(0)
                val today = Prefs.today()
                val period = PrayerTimes.period(now)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockChip(Icons.Rounded.Schedule, "${PrayerTimes.NAMES[np]} ${Ku.time(at.hour * 60 + at.minute)} · ${Ku.duration(mins)}", highlight = mins <= 15) {}
                    if (period == 1 && Prefs.morningDone != today) LockChip(Icons.Rounded.WbSunny, "زیکری بەیانیان") { open(LockPage.Adhkar("morning")) }
                    if (period == 3 && Prefs.eveningDone != today) LockChip(Icons.Rounded.WbTwilight, "زیکری ئێواران") { open(LockPage.Adhkar("evening")) }
                    if (period == 0 && Prefs.mulkDone != today) LockChip(Icons.Rounded.NightsStay, "سورەتی مولک", highlight = true) { Prefs.mulkDone = today; open(LockPage.Surah(67)) }
                    if (period == 0) LockChip(Icons.Rounded.Bedtime, "زیکری خەوتن") { open(LockPage.Adhkar("sleep")) }
                    if (now.dayOfWeek == DayOfWeek.FRIDAY && Prefs.kahfDone != today) LockChip(Icons.AutoMirrored.Rounded.MenuBook, "سورەتی کەهف", highlight = true) { Prefs.kahfDone = today; open(LockPage.Surah(18)) }
                    if (period != 0) LockChip(Icons.Rounded.Spa, "زیکری دوای نوێژ") { open(LockPage.Adhkar("prayer")) }
                }
            }

            // ----- Ayah card (swipe to mark read) -----
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                AnimatedContent(targetState = pos, transitionSpec = {
                    (fadeIn(tween(350)) + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(150))
                }, label = "ayah") { p ->
                    val t = (p + n - 1).coerceAtMost(Quran.TOTAL - 1)
                    Column(
                        Modifier.fillMaxWidth()
                            .graphicsLayer {
                                translationX = offset.value
                                rotationZ = offset.value / 60f
                                alpha = 1f - (abs(offset.value) / screenW).coerceIn(0f, 0.8f)
                            }
                            .pointerInput(p) {
                                detectHorizontalDragGestures(
                                    onDragEnd = {
                                        scope.launch {
                                            if (abs(offset.value) > screenW * 0.28f) {
                                                offset.animateTo(if (offset.value > 0) screenW * 1.3f else -screenW * 1.3f, tween(220))
                                                markAndNext(close = true)
                                                offset.snapTo(0f)
                                            } else offset.animateTo(0f, tween(220))
                                        }
                                    },
                                    onHorizontalDrag = { ch, d -> ch.consume(); scope.launch { offset.snapTo(offset.value + d) } }
                                )
                            }
                            .clip(RoundedCornerShape(28.dp))
                            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.04f))))
                            .border(1.dp, K.Gold.copy(alpha = 0.45f), RoundedCornerShape(28.dp))
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("سُورَةُ ${Quran.name(Quran.surahOf(p))}", fontFamily = QuranFont, color = K.Gold, fontSize = 22.sp)
                        Text("جوزئی ${Ku.num(Quran.juzOf(p))} · حیزبی ${Ku.num(Quran.hizbOf(p))} · لاپەڕە ${Ku.num(Quran.pageOf(p))}",
                            color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp)
                        Spacer(Modifier.height(8.dp))
                        GoldDivider(Modifier.padding(horizontal = 30.dp), K.Gold)
                        Spacer(Modifier.height(10.dp))
                        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (Quran.ayahOf(p) == 1 && Quran.surahOf(p) != 1 && Quran.surahOf(p) != 9)
                                Text("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", fontFamily = QuranFont, color = Color.White.copy(alpha = 0.85f), fontSize = 20.sp)
                            Text(ayatText(ar, p, t), fontFamily = QuranFont, color = Color.White,
                                fontSize = (Prefs.arabicSize + 2).sp, lineHeight = ((Prefs.arabicSize + 2) * 1.9f).sp, textAlign = TextAlign.Center)
                            if (Prefs.showTranslation) {
                                Spacer(Modifier.height(10.dp))
                                Text((p..t).joinToString("\n") { (if (t > p) "(${Ku.num(Quran.ayahOf(it))}) " else "") + tr[it] },
                                    color = Color(0xFFE9E2CC), fontSize = Prefs.transSize.sp, lineHeight = (Prefs.transSize * 1.7f).sp, textAlign = TextAlign.Center)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(if (t > p) "${Quran.name(Quran.surahOf(p))} ${Ku.num(Quran.ayahOf(p))}–${Ku.num(Quran.ayahOf(t))}" else Quran.ref(p),
                            color = K.Gold.copy(alpha = 0.9f), fontSize = 12.sp)
                    }
                }
            }

            // ----- Actions -----
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                val isPlaying = playing && current in pos..to
                LockAction(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.VolumeUp, if (isPlaying) "وەستان" else "گوێگرتن") { AyahPlayer.toggle(ctx, pos, to) }
                LockAction(Icons.AutoMirrored.Rounded.MenuBook, "تەفسیر") { tafsir = pos }
                LockAction(if (bm) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "دڵخواز") { Prefs.toggleBookmark(pos); bm = !bm }
                LockAction(Icons.Rounded.Share, "ناردن") { Khatm.share(ctx, ayatText(ar, pos, to) + "\n\n" + (pos..to).joinToString("\n") { tr[it] } + "\n(" + Quran.ref(pos) + ")") }
            }
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))) {
                    Text("دواتر دەیخوێنم", color = Color.White)
                }
                Button(onClick = { markAndNext(close = false) }, modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
                    Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(6.dp)); Text("خوێندمەوە", fontWeight = FontWeight.Bold)
                }
            }
            Text("👆 ئەگەر خوێندتەوە بە لادا ڕایبکێشە، ئایەتی دواتر جاری داهاتوو دێت",
                color = Color.White.copy(alpha = 0.45f), fontSize = 11.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)

            // ----- Progress -----
            Spacer(Modifier.height(10.dp))
            val pct = Prefs.position.toFloat() / Quran.TOTAL
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("ختم ${Ku.str("%.1f".format(java.util.Locale.US, pct * 100))}٪", color = K.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(10.dp))
                LinearProgressIndicator(progress = { pct }, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                    color = K.Gold, trackColor = Color.White.copy(alpha = 0.12f))
                Spacer(Modifier.width(10.dp))
                Text("ئەمڕۆ ${Ku.num(Prefs.todayRead())}/${Ku.num(Prefs.dailyTarget())}", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
            }
            Spacer(Modifier.height(12.dp))
        }
    }

    if (tafsir >= 0) TafsirSheet(tafsir) { tafsir = -1 }
    if (completed) KhatmCompleteDialog { completed = false; Prefs.justCompleted = false }
}

@Composable
private fun LockChip(icon: ImageVector, text: String, highlight: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (highlight) K.Gold.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.08f))
            .border(1.dp, K.Gold.copy(alpha = if (highlight) 0.7f else 0.25f), RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = K.Gold, modifier = Modifier.size(16.dp))
        Spacer(Modifier.width(6.dp))
        Text(text, color = Color.White, fontSize = 12.sp)
    }
}

@Composable
private fun LockAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(8.dp)) {
        Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.09f)).border(1.dp, K.Gold.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center) { Icon(icon, label, tint = K.Gold) }
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun KhatmCompleteDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val ar = remember { Quran.ar(ctx) }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = onDismiss) { Text("ئامین 🤲") } },
        title = { Text("🎉 پیرۆزە! ختمێکی تەواوت کرد", textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("ئەمە ختمی ژمارە ${Ku.num(Prefs.khatmCount)}ـتە. خوای گەورە لێت قبوڵ بکات. ختمی داهاتوو لە سورەتی فاتیحەوە دەست پێدەکات.",
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(10.dp))
                GoldDivider()
                Adhkar.KHATM_DUAS.forEach { r ->
                    Text(ayatText(ar, r.first, r.last), fontFamily = QuranFont, fontSize = 19.sp, lineHeight = 36.sp,
                        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
                }
            }
        }
    )
}
