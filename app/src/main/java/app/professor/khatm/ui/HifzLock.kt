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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import kotlinx.coroutines.launch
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

/**
 * Screen-on card in Hifz mode: shows the whole surah the user chose (no plan, no amounts).
 * Used by the floating card, the full-screen lock page and the overlay drawn over other apps.
 */
@Composable
fun HifzLockCard(onClose: () -> Unit, fullScreen: Boolean) {
    val ctx = LocalContext.current
    val conf = LocalConfiguration.current
    val ar = remember { Quran.ar(ctx) }
    val tr = remember(Prefs.translation) { Quran.tr(ctx) }
    var surah by remember { mutableIntStateOf(Prefs.hifzSurah) }
    var picking by remember { mutableStateOf(surah == 0) }
    var hide by remember { mutableIntStateOf(Prefs.hifzLockHide) }
    var showTr by remember { mutableStateOf(false) }
    val playing by AyahPlayer.playing
    val current by AyahPlayer.current
    val scope = rememberCoroutineScope()

    Box(
        Modifier.fillMaxSize()
            .background(if (fullScreen) Brush.verticalGradient(listOf(Color(0xFF0C3B2E), Color(0xFF061A15), Color(0xFF030B08)))
                        else Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.45f), Color.Black.copy(alpha = 0.45f))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { if (!fullScreen) onClose() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            Modifier.systemBarsPadding().padding(horizontal = 14.dp, vertical = 18.dp)
                .fillMaxWidth()
                .heightIn(max = (conf.screenHeightDp * if (fullScreen) 0.96f else 0.86f).dp)
                .clip(RoundedCornerShape(30.dp))
                .background(Brush.verticalGradient(listOf(K.Emerald, K.EmeraldDeep, K.EmeraldNight)))
                .border(1.5.dp, Brush.verticalGradient(listOf(K.Gold, K.Gold.copy(alpha = 0.3f), K.Gold)), RoundedCornerShape(30.dp))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---- header ----
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.School, null, tint = K.Gold)
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    if (surah > 0 && !picking) {
                        Text("سُورَةُ ${Quran.name(surah)}", fontFamily = QuranFont, color = K.Gold, fontSize = 21.sp)
                        Text("${Ku.num(Quran.versesIn(surah))} ئایەت · ${if (Quran.isMakki(surah)) "مەککی" else "مەدەنی"}",
                            color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                    } else Text("هەڵبژاردنی سورەت بۆ حفز", color = K.Gold, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
                if (surah > 0) TextButton(onClick = { picking = !picking }) {
                    Text(if (picking) "گەڕانەوە" else "گۆڕینی سورەت", color = K.Gold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                IconButton(onClick = { AyahPlayer.stop(); onClose() }, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.1f))) {
                    Icon(Icons.Rounded.Close, "داخستن", tint = Color.White)
                }
            }
            Spacer(Modifier.height(8.dp))

            if (picking || surah == 0) {
                SurahGrid(selected = surah, modifier = Modifier.weight(1f, fill = false)) { s ->
                    AyahPlayer.stop()
                    surah = s; Prefs.hifzSurah = s; Prefs.hifzSurahPos = 0; picking = false
                }
            } else {
                val first = Quran.surahStart[surah - 1]
                val count = Quran.versesIn(surah)
                // hide modes
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("دیار" to 0, "لێڵ" to 1, "وشەی یەکەم" to 2, "هەمووی شاراوە" to 3).forEach { (l, v) ->
                        val sel = hide == v
                        Text(l, color = if (sel) K.EmeraldNight else Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                            modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) K.Gold else Color.White.copy(alpha = 0.1f))
                                .clickable { hide = v; Prefs.hifzLockHide = v }.padding(horizontal = 12.dp, vertical = 6.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                val list = rememberLazyListState(initialFirstVisibleItemIndex = Prefs.hifzSurahPos.coerceIn(0, count - 1))
                LaunchedEffect(surah) { snapshotFlow { list.firstVisibleItemIndex }.collect { Prefs.hifzSurahPos = it } }
                LaunchedEffect(current, playing) {
                    if (playing && current in first until first + count) list.animateScrollToItem(current - first)
                }
                LazyColumn(Modifier.weight(1f, fill = false).fillMaxWidth(), state = list) {
                    items(count, key = { "$surah-$it" }) { k ->
                        val i = first + k
                        val active = playing && current == i
                        Column(
                            Modifier.fillMaxWidth().padding(vertical = 3.dp).clip(RoundedCornerShape(16.dp))
                                .background(if (active) K.Gold.copy(alpha = 0.16f) else Color.Transparent)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            HiddenAyah(ayatText(ar, i, i), hide, Color.White, (Prefs.arabicSize + 2).sp, center = true, key = "$i-$hide")
                            if (showTr) Text(tr[i], color = Color(0xFFE9E2CC), fontSize = Prefs.transSize.sp,
                                lineHeight = (Prefs.transSize * 1.7f).sp, textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                        }
                        if (k < count - 1) HorizontalDivider(color = K.Gold.copy(alpha = 0.12f))
                    }
                }
                Spacer(Modifier.height(8.dp))
                // ---- listen · translation ----
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    val isPlaying = playing && current in first until first + count
                    HifzBtn(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.VolumeUp, if (isPlaying) "وەستان" else "گوێگرتن") {
                        val from = (first + list.firstVisibleItemIndex).coerceIn(first, first + count - 1)
                        AyahPlayer.toggle(ctx, from, first + count - 1)
                    }
                    HifzBtn(Icons.Rounded.Translate, if (showTr) "شاردنەوەی واتا" else "واتا") { showTr = !showTr }
                    HifzBtn(Icons.Rounded.VerticalAlignTop, "سەرەتای سورەت") {
                        AyahPlayer.stop(); Prefs.hifzSurahPos = 0
                        scope.launch { list.scrollToItem(0) }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("دۆخی «حفز» · لە ڕێکخستن دەتوانیت بیگۆڕیت بۆ «ختم»",
                color = Color.White.copy(alpha = 0.4f), fontSize = 10.sp, textAlign = TextAlign.Center)
        }
    }
}

/** Grid of the 114 surahs to pick from (no keyboard needed, so it works on the lock screen too). */
@Composable
fun SurahGrid(selected: Int, modifier: Modifier = Modifier, dark: Boolean = true, onPick: (Int) -> Unit) {
    val fg = if (dark) Color.White else MaterialTheme.colorScheme.onSurface
    val bg = if (dark) Color.White.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant
    LazyVerticalGrid(GridCells.Adaptive(96.dp), modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        items(114) { k ->
            val s = k + 1
            val sel = s == selected
            Column(
                Modifier.clip(RoundedCornerShape(14.dp)).background(if (sel) K.Gold else bg)
                    .clickable { onPick(s) }.padding(vertical = 8.dp, horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(Ku.num(s), fontSize = 10.sp, color = if (sel) K.EmeraldNight else fg.copy(alpha = 0.6f))
                Text(Quran.name(s), fontFamily = QuranFont, fontSize = 17.sp, color = if (sel) K.EmeraldNight else fg, maxLines = 1)
            }
        }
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

/** The two buttons: Khatm (show where you stopped) / Hifz (show a surah you choose) when the screen turns on */
@Composable
fun LockModeButtons() {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    var pick by remember { mutableStateOf(false) }
    var mode by remember { mutableIntStateOf(Prefs.lockMode) }
    var surah by remember { mutableIntStateOf(Prefs.hifzSurah) }
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            Triple(0, "ختم", "ئەو شوێنەی لێی وەستاویت"),
            Triple(1, "حفز", if (surah > 0) "سورەتی ${Quran.name(surah)}" else "سورەتێک هەڵبژێرە")
        ).forEach { (m, title, sub) ->
            val sel = mode == m
            Column(
                Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                    .background(if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                    .border(1.5.dp, if (sel) ex.gold else Color.Transparent, RoundedCornerShape(18.dp))
                    .clickable {
                        mode = m; Prefs.lockMode = m
                        if (!Prefs.lockEnabled) { Prefs.lockEnabled = true; app.professor.khatm.service.KhatmService.start(ctx) }
                        if (m == 1) pick = true
                    }
                    .padding(vertical = 12.dp, horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(if (m == 0) Icons.AutoMirrored.Rounded.MenuBook else Icons.Rounded.School, null,
                    tint = if (sel) ex.gold else MaterialTheme.colorScheme.onSurfaceVariant)
                Text((if (sel) "✓ " else "") + title, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    color = if (sel) Color.White else MaterialTheme.colorScheme.onSurface)
                Text(sub, fontSize = 11.sp, textAlign = TextAlign.Center, maxLines = 1,
                    color = if (sel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
    if (pick) AlertDialog(
        onDismissRequest = { pick = false },
        confirmButton = { TextButton(onClick = { pick = false }) { Text("داخستن") } },
        title = { Text("کام سورەت پیشان بدرێت کاتێک شاشە دەکەیتەوە؟", fontSize = 16.sp) },
        text = {
            SurahGrid(selected = surah, modifier = Modifier.heightIn(max = 420.dp), dark = false) { s ->
                surah = s; Prefs.hifzSurah = s; Prefs.hifzSurahPos = 0; pick = false
            }
        }
    )
}
