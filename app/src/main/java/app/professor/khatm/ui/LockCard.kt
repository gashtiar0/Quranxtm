package app.professor.khatm.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import kotlin.math.abs

/** Gold 8-point star medallion with a number inside */
@Composable
fun Medallion(n: Int, size: Dp = 68.dp) {
    val outer = K.Gold; val inner = K.EmeraldDeep
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2
            val c = this.size.width / 2
            drawPath(starPath(c, c, r, 0.80f), Brush.radialGradient(listOf(lighter(outer), outer)))
            drawPath(starPath(c, c, r * 0.80f, 0.80f), inner)
            drawPath(starPath(c, c, r * 0.80f, 0.80f), outer, style = Stroke(1.2.dp.toPx()))
            drawCircle(outer.copy(alpha = 0.5f), r * 0.50f, style = Stroke(1.dp.toPx()))
        }
        Text(Ku.num(n), color = K.Gold, fontWeight = FontWeight.Bold, fontSize = (size.value * 0.26f).sp)
    }
}

private fun lighter(c: Color) = androidx.compose.ui.graphics.lerp(c, Color.White, 0.35f)

@Composable
fun FloatingLock(onClose: () -> Unit, open: (Any) -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val conf = LocalConfiguration.current
    val screenW = with(density) { conf.screenWidthDp.dp.toPx() }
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
    var shown by remember { mutableStateOf(false) }
    var reciterDialog by remember { mutableStateOf(false) }
    var showTr by remember(pos) { mutableStateOf(Prefs.popupHide == 0) }
    LaunchedEffect(Unit) { shown = true }

    fun markAndNext(close: Boolean) {
        val done = Khatm.read(ctx, to - pos + 1)
        AyahPlayer.stop()
        if (done) { completed = true; pos = Prefs.position; return }
        if (close) onClose() else { pos = Prefs.position; bm = Prefs.bookmarkSet().contains(pos) }
    }

    Box(
        Modifier.fillMaxSize()
            .background(Color.Black.copy(alpha = 0.40f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(shown, enter = fadeIn(tween(250)) + scaleIn(initialScale = 0.9f, animationSpec = tween(300))) {
            Box(Modifier.systemBarsPadding().padding(horizontal = 16.dp, vertical = 24.dp)) {
                // ---------- the card ----------
                Column(
                    Modifier
                        .padding(top = 34.dp)
                        .fillMaxWidth()
                        .heightIn(max = (conf.screenHeightDp * 0.80f).dp)
                        .graphicsLayer {
                            translationX = offset.value
                            rotationZ = offset.value / 70f
                            alpha = 1f - (abs(offset.value) / screenW).coerceIn(0f, 0.8f)
                        }
                        .pointerInput(pos) {
                            detectHorizontalDragGestures(
                                onDragEnd = {
                                    scope.launch {
                                        if (abs(offset.value) > screenW * 0.28f) {
                                            offset.animateTo(if (offset.value > 0) screenW * 1.3f else -screenW * 1.3f, tween(200))
                                            markAndNext(close = true)
                                            offset.snapTo(0f)
                                        } else offset.animateTo(0f, tween(200))
                                    }
                                },
                                onHorizontalDrag = { ch, d -> ch.consume(); scope.launch { offset.snapTo(offset.value + d) } }
                            )
                        }
                        .shadow(24.dp, RoundedCornerShape(30.dp), ambientColor = Color.Black, spotColor = Color.Black)
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.verticalGradient(listOf(K.Emerald, K.EmeraldDeep, K.EmeraldNight)))
                        .islamicPattern(K.Gold.copy(alpha = 0.07f), 46.dp)
                        .border(1.5.dp, Brush.verticalGradient(listOf(K.Gold, K.Gold.copy(alpha = 0.3f), K.Gold)), RoundedCornerShape(30.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .padding(horizontal = 16.dp)
                        .padding(top = 10.dp, bottom = 14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // top row: play  ……  later
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val isPlaying = playing && current in pos..to
                        CircleBtn(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, "گوێگرتن", filled = true) { AyahPlayer.toggle(ctx, pos, to) }
                        Spacer(Modifier.width(6.dp))
                        Row(
                            Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.10f))
                                .clickable { reciterDialog = true }.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, tint = K.Gold, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text((AyahPlayer.RECITERS[Prefs.reciter] ?: "").substringBefore(" ("), color = Color.White, fontSize = 11.sp, maxLines = 1)
                            Icon(Icons.Rounded.ExpandMore, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        Spacer(Modifier.weight(1f))
                        CircleBtn(Icons.Rounded.Close, "دواتر") { onClose() }
                    }
                    Text("سُورَةُ ${Quran.name(Quran.surahOf(pos))}", fontFamily = QuranFont, color = K.Gold, fontSize = 22.sp)
                    Text("ئایەتی ${Ku.num(Quran.ayahOf(pos))}${if (to > pos) "–" + Ku.num(Quran.ayahOf(to)) else ""} · جوزئی ${Ku.num(Quran.juzOf(pos))} · لاپەڕە ${Ku.num(Quran.pageOf(pos))}",
                        color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))

                    // scrolling ayah + translation
                    AnimatedContent(pos, label = "a", transitionSpec = { (fadeIn(tween(300)) + slideInHorizontally { -it / 5 }) togetherWith fadeOut(tween(120)) },
                        modifier = Modifier.weight(1f, fill = false)) { p ->
                        val t = (p + n - 1).coerceAtMost(Quran.TOTAL - 1)
                        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                            if (Quran.ayahOf(p) == 1 && Quran.surahOf(p) != 1 && Quran.surahOf(p) != 9)
                                Text("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", fontFamily = QuranFont, color = Color.White.copy(alpha = 0.85f), fontSize = 20.sp)
                            HiddenAyah(ayatText(ar, p, t), Prefs.popupHide, Color.White, (Prefs.arabicSize + 2).sp, center = true, key = p)
                            if (Prefs.showTranslation && !showTr) TextButton(onClick = { showTr = true }) { Text("پیشاندانی وەرگێڕان", color = K.Gold, fontSize = 12.sp) }
                            if (Prefs.showTranslation && showTr) {
                                Spacer(Modifier.height(8.dp))
                                GoldDivider(Modifier.padding(horizontal = 40.dp), K.Gold)
                                Spacer(Modifier.height(8.dp))
                                Text((p..t).joinToString("\n") { (if (t > p) "(${Ku.num(Quran.ayahOf(it))}) " else "") + tr[it] },
                                    color = Color(0xFFF1E9D2), textAlign = TextAlign.Center,
                                    fontSize = Prefs.transSize.sp, lineHeight = (Prefs.transSize * 1.7f).sp)
                            }
                        }
                    }

                    // contextual chips: prayer time, adhkar, mulk...
                    if (Prefs.showLockExtras) {
                        Spacer(Modifier.height(10.dp))
                        val (np, at) = PrayerTimes.next(now)
                        val mins = Duration.between(now, at).toMinutes().toInt().coerceAtLeast(0)
                        val today = Prefs.today(); val period = PrayerTimes.period(now)
                        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            MiniChip(Icons.Rounded.Schedule, "${PrayerTimes.NAMES[np]} ${Ku.time(at.hour * 60 + at.minute)} · ${Ku.duration(mins)}", mins <= 15) {}
                            if (period == 1 && Prefs.morningDone != today) MiniChip(Icons.Rounded.WbSunny, "زیکری بەیانیان") { open("adhkar:morning") }
                            if (period == 3 && Prefs.eveningDone != today) MiniChip(Icons.Rounded.WbTwilight, "زیکری ئێواران") { open("adhkar:evening") }
                            if (period == 0 && Prefs.mulkDone != today) MiniChip(Icons.Rounded.NightsStay, "سورەتی مولک", true) { Prefs.mulkDone = today; open(67) }
                            if (period == 0) MiniChip(Icons.Rounded.Bedtime, "زیکری خەوتن") { open("adhkar:sleep") }
                            if (now.dayOfWeek == DayOfWeek.FRIDAY && Prefs.kahfDone != today) MiniChip(Icons.AutoMirrored.Rounded.MenuBook, "سورەتی کەهف", true) { Prefs.kahfDone = today; open(18) }
                        }
                    }

                    // small actions
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                        SmallAction(Icons.AutoMirrored.Rounded.MenuBook, "تەفسیر") { tafsir = pos }
                        SmallAction(if (bm) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder, "دڵخواز") { Prefs.toggleBookmark(pos); bm = !bm }
                        SmallAction(if (Prefs.popupHide == 0) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff, "شاردنەوە") {
                            Prefs.popupHide = when (Prefs.popupHide) { 0 -> 2; 2 -> 3; 3 -> 1; else -> 0 }
                            showTr = Prefs.popupHide == 0
                        }
                        SmallAction(Icons.Rounded.Mic, "حیفز") { open("recite") }
                        SmallAction(Icons.Rounded.Repeat, "دووبارە") { AyahPlayer.play(ctx, pos, to, 3) }
                        SmallAction(Icons.Rounded.Image, "وێنە") { ShareImage.share(ctx, pos, to) }
                    }

                    // main buttons
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))) {
                            Icon(Icons.Rounded.Schedule, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Text("دواتر", color = Color.White)
                        }
                        Button(onClick = { markAndNext(close = true) }, modifier = Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
                            Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(6.dp)); Text("خوێندمەوە", fontWeight = FontWeight.Bold)
                        }
                    }
                    TextButton(onClick = { markAndNext(close = false) }) {
                        Text("خوێندمەوە و ئایەتی دواتر ‹", color = K.Gold, fontSize = 13.sp)
                    }

                    // progress
                    val pct = Prefs.position.toFloat() / Quran.TOTAL
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(Ku.str("%.1f".format(java.util.Locale.US, pct * 100)) + "٪", color = K.Gold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(8.dp))
                        LinearProgressIndicator(progress = { pct }, modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape),
                            color = K.Gold, trackColor = Color.White.copy(alpha = 0.14f))
                        Spacer(Modifier.width(8.dp))
                        Text("ئەمڕۆ ${Ku.num(Prefs.todayRead())}/${Ku.num(Prefs.dailyTarget())}", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                    }
                }
                // medallion overlapping the top edge
                Box(Modifier.align(Alignment.TopCenter)) { Medallion(Quran.ayahOf(pos), 68.dp) }
            }
        }
    }

    if (tafsir >= 0) TafsirSheet(tafsir) { tafsir = -1 }
    if (completed) KhatmCompleteDialog { completed = false; Prefs.justCompleted = false }
    if (reciterDialog) ListDialog("قورئانخوێن", AyahPlayer.RECITERS.entries.map { it.key to it.value }, Prefs.reciter, {
        Prefs.reciter = it
        AyahPlayer.play(ctx, pos, to)
    }) { reciterDialog = false }
}

@Composable
private fun CircleBtn(icon: ImageVector, desc: String, filled: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(42.dp).clip(CircleShape)
            .background(if (filled) K.Gold else Color.White.copy(alpha = 0.10f))
            .border(1.dp, K.Gold.copy(alpha = 0.5f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) { Icon(icon, desc, tint = if (filled) K.EmeraldNight else Color.White) }
}

@Composable
private fun SmallAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.clip(RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, label, tint = K.Gold, modifier = Modifier.size(22.dp))
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 10.sp)
    }
}

@Composable
private fun MiniChip(icon: ImageVector, text: String, highlight: Boolean = false, onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50))
            .background(if (highlight) K.Gold.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.09f))
            .border(1.dp, K.Gold.copy(alpha = if (highlight) 0.7f else 0.25f), RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = K.Gold, modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(text, color = Color.White, fontSize = 11.sp)
    }
}
