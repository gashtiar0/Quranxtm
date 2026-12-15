package app.professor.khatm.ui

import android.content.Context
import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*

/** What the hifz card shows now: a due review first, otherwise today's new portion. */
private class HifzTask(val range: IntRange, val review: HifzItem?)

private fun currentTask(): HifzTask? {
    Hifz.due().minByOrNull { it.due }?.let { return HifzTask(it.start..it.end, it) }
    return Hifz.todayNew()?.let { HifzTask(it, null) }
}

/** Opens the app on the memorisation plan */
fun openHifzPlan(ctx: Context) {
    try {
        ctx.startActivity(Intent(ctx, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP).putExtra("open", "hifz"))
    } catch (_: Exception) {}
}

/**
 * Screen-on card in Hifz mode (memorisation). Used by the floating card, the full-screen
 * lock page and the overlay drawn over other apps.
 */
@Composable
fun HifzLockCard(onClose: () -> Unit, fullScreen: Boolean) {
    val ctx = LocalContext.current
    val conf = LocalConfiguration.current
    val ar = remember { Quran.ar(ctx) }
    val tr = remember(Prefs.translation) { Quran.tr(ctx) }
    var task by remember { mutableStateOf(currentTask()) }
    var finishedToday by remember { mutableStateOf(false) }
    val playing by AyahPlayer.playing
    val current by AyahPlayer.current

    Box(
        Modifier.fillMaxSize()
            .background(if (fullScreen) Brush.verticalGradient(listOf(Color(0xFF0C3B2E), Color(0xFF061A15), Color(0xFF030B08)))
                        else Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.45f))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (!fullScreen) onClose() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.systemBarsPadding().padding(horizontal = 16.dp, vertical = 20.dp)
                .fillMaxWidth()
                .heightIn(max = (conf.screenHeightDp * if (fullScreen) 0.95f else 0.82f).dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(K.Emerald, K.EmeraldDeep, K.EmeraldNight)))
                .border(1.5.dp, Brush.verticalGradient(listOf(K.Gold, K.Gold.copy(alpha = 0.3f), K.Gold)), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- header ----
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.School, null, tint = K.Gold)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text("لەبەرکردنی قورئان", color = K.Gold, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    val due = Hifz.due().size
                    Text(when {
                        task?.review != null -> "پێداچوونەوە" + if (due > 1) " · ${Ku.num(due - 1)}ی تر ماوە" else ""
                        task != null -> "بەشی نوێی ئەمڕۆ"
                        else -> "پلانی لەبەرکردن"
                    }, color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
                IconButton(onClick = onClose, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.1f))) {
                    Icon(Icons.Rounded.Close, "داخستن", tint = Color.White)
                }
            }
            Spacer(Modifier.height(8.dp))

            val t = task
            when {
                // ---- no plan yet ----
                t == null && Prefs.hifzFrom < 0 -> EmptyState(
                    "📖 هێشتا پلانی لەبەرکردنت دانەناوە",
                    "دیاری بکە لە کوێوە تا کوێ دەتەوێت لەبەر بکەیت و ڕۆژانە چەند ئایەت، ئینجا هەر جارێک شاشە دەکەیتەوە بەشی ئەمڕۆت پیشان دەدرێت.",
                    "دانانی پلانی لەبەرکردن"
                ) { onClose(); openHifzPlan(ctx) }
                // ---- everything done for today ----
                t == null -> EmptyState(
                    if (finishedToday) "🎉 ئافەرین! بەشی ئەمڕۆت تەواو کرد" else "✅ ئەمڕۆ هیچ پێداچوونەوەیەکت نییە",
                    "سبەینێ بەشی نوێ و پێداچوونەوەکانت لێرە دەردەکەون. لەبەرکراو: ${Ku.num(Hifz.learnedCount())} ئایەت.",
                    "کردنەوەی پلانی لەبەرکردن"
                ) { onClose(); openHifzPlan(ctx) }
                else -> {
                    val tt = t!!
                    val r = tt.range
                    val isReview = tt.review != null
                    var hide by remember(r, isReview) { mutableIntStateOf(if (isReview) Prefs.hifzLockHide else 0) }
                    var reps by remember(r) { mutableIntStateOf(0) }
                    var showTr by remember(r) { mutableStateOf(false) }

                    Text("سُورَةُ ${Quran.name(Quran.surahOf(r.first))}", fontFamily = QuranFont, color = K.Gold, fontSize = 22.sp)
                    Text("ئایەتی ${Ku.num(Quran.ayahOf(r.first))}${if (r.last > r.first) "–" + Ku.num(Quran.ayahOf(r.last)) else ""} · لاپەڕە ${Ku.num(Quran.pageOf(r.first))}",
                        color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                    Spacer(Modifier.height(6.dp))
                    // hide modes
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("دیار" to 0, "لێڵ" to 1, "وشەی یەکەم" to 2, "هەمووی شاراوە" to 3).forEach { (l, v) ->
                            val sel = hide == v
                            Text(l, color = if (sel) K.EmeraldNight else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) K.Gold else Color.White.copy(alpha = 0.1f))
                                    .clickable { hide = v; if (isReview) Prefs.hifzLockHide = v }.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    AnimatedContent(targetState = Triple(r, hide, showTr), transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "hifz",
                        modifier = Modifier.weight(1f, fill = false)) { (rr, h, st) ->
                        Column(Modifier.verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                            HiddenAyah(ayatText(ar, rr.first, rr.last), h, Color.White, (Prefs.arabicSize + 2).sp, center = true, key = "$rr$h")
                            if (st) {
                                Spacer(Modifier.height(8.dp))
                                Text((rr.first..rr.last).joinToString("\n") { tr[it] }, color = Color(0xFFE9E2CC),
                                    fontSize = Prefs.transSize.sp, lineHeight = (Prefs.transSize * 1.7f).sp, textAlign = TextAlign.Center)
                            }
                        }
                    }
                    if (hide != 0) Text("👆 کرتە بکە بۆ دەرخستنی وشەکان · دەستی لێ ڕابگرە بۆ هەمووی",
                        color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    Spacer(Modifier.height(10.dp))

                    // ---- listen · repeat counter · translation ----
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        val isPlaying = playing && current in r
                        HifzBtn(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.VolumeUp, if (isPlaying) "وەستان" else "گوێگرتن") { AyahPlayer.toggle(ctx, r.first, r.last) }
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clip(RoundedCornerShape(18.dp)).clickable { reps++ }.padding(6.dp)) {
                            Box(Modifier.size(58.dp).clip(CircleShape).background(K.Gold.copy(alpha = 0.18f)).border(2.dp, K.Gold, CircleShape),
                                contentAlignment = Alignment.Center) {
                                Text(Ku.num(reps), color = K.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            }
                            Text("دووبارەکردنەوە", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
                        }
                        HifzBtn(Icons.Rounded.Translate, if (showTr) "شاردنەوەی واتا" else "واتا") { showTr = !showTr }
                    }
                    Spacer(Modifier.height(10.dp))

                    // ---- result ----
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                AyahPlayer.stop()
                                if (isReview) { Hifz.review(tt.review!!, good = false); task = currentTask() } else onClose()
                            },
                            modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                        ) { Text(if (isReview) "↺ هێشتا نا" else "دواتر", color = Color.White) }
                        Button(
                            onClick = {
                                AyahPlayer.stop()
                                if (isReview) Hifz.review(tt.review!!, good = true) else Hifz.learned(r)
                                task = currentTask()
                                if (task == null) finishedToday = true
                            },
                            modifier = Modifier.weight(1f).height(50.dp), shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)
                        ) {
                            Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(6.dp))
                            Text(if (isReview) "لەبەرمە" else "لەبەرم کرد", fontWeight = FontWeight.Bold)
                        }
                    }
                    // progress of the whole plan
                    if (Prefs.hifzFrom >= 0 && Prefs.hifzTo >= Prefs.hifzFrom) {
                        val total = Prefs.hifzTo - Prefs.hifzFrom + 1
                        val done = Hifz.learnedCount().coerceAtMost(total)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("لەبەرکراو ${Ku.num(done)}/${Ku.num(total)}", color = K.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(10.dp))
                            LinearProgressIndicator(progress = { done.toFloat() / total }, modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape),
                                color = K.Gold, trackColor = Color.White.copy(alpha = 0.12f))
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text("ئەم شاشەیە بۆ دۆخی «حفز»ە · لە ڕێکخستن دەتوانیت بیگۆڕیت بۆ «ختم»",
                color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun EmptyState(title: String, body: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(body, color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 22.sp)
        Spacer(Modifier.height(14.dp))
        Button(onClick = onAction, shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
            Icon(Icons.Rounded.School, null); Spacer(Modifier.width(6.dp)); Text(action, fontWeight = FontWeight.Bold)
        }
        TextButton(onClick = { Prefs.lockMode = 0 }) { Text("گۆڕین بۆ دۆخی ختم", color = Color.White.copy(alpha = 0.7f)) }
    }
}

@Composable
private fun HifzBtn(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.clip(RoundedCornerShape(16.dp)).clickable(onClick = onClick).padding(6.dp)) {
        Box(Modifier.size(46.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.09f)).border(1.dp, K.Gold.copy(alpha = 0.3f), CircleShape),
            contentAlignment = Alignment.Center) { Icon(icon, label, tint = K.Gold) }
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

/** The two buttons: Khatm (show where you stopped) / Hifz (memorisation) when the screen turns on */
@Composable
fun LockModeButtons(onHifzWithoutPlan: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            Triple(0, "ختم", "ئەو شوێنەی لێی وەستاویت"),
            Triple(1, "حفز", "بەشی لەبەرکردنی ئەمڕۆ")
        ).forEach { (mode, title, sub) ->
            val sel = Prefs.lockMode == mode
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, if (sel) ex.gold else Color.Transparent, RoundedCornerShape(18.dp))
                    .clickable {
                        Prefs.lockMode = mode
                        if (!Prefs.lockEnabled) { Prefs.lockEnabled = true; app.professor.khatm.service.KhatmService.start(ctx) }
                        if (mode == 1 && Prefs.hifzFrom < 0) {
                            android.widget.Toast.makeText(ctx, "سەرەتا پلانی لەبەرکردن دابنێ", android.widget.Toast.LENGTH_LONG).show()
                            onHifzWithoutPlan?.invoke()
                        }
                    }
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(if (mode == 0) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.School, null,
                    tint = if (sel) ex.gold else MaterialTheme.colorScheme.onSurfaceVariant)
                Text((if (sel) "✓ " else "") + title, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                Text(sub, fontSize = 11.sp, textAlign = TextAlign.Center,
                    color = if (sel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
