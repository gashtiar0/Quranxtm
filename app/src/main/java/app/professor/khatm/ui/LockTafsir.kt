package app.professor.khatm.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*
import kotlin.math.abs

/** Ayah index n steps from [pos] (n ayahs per screen), clamped to the Quran. */
fun lockStep(pos: Int, dir: Int): Int = (pos + dir * Prefs.ayahsPerShow).coerceIn(0, Quran.TOTAL - 1)

/**
 * Marks as read everything from the khatm position up to [to] (the end of what is on screen).
 * If the user browsed backwards to an ayah already read, nothing is counted.
 */
fun lockMarkRead(ctx: Context, to: Int): Boolean {
    val count = to - Prefs.position + 1
    return if (count > 0) Khatm.read(ctx, count) else false
}

/** Swipe left / right to move between ayahs (does not mark anything as read). */
fun Modifier.ayahSwipe(key: Any, onNext: () -> Unit, onPrev: () -> Unit): Modifier = pointerInput(key) {
    var total = 0f
    detectHorizontalDragGestures(
        onDragStart = { total = 0f },
        onDragEnd = {
            val limit = 70.dp.toPx()
            // Arabic/Kurdish read right-to-left: pulling the page to the right brings the next ayah
            if (total > limit) onNext() else if (total < -limit) onPrev()
        },
        onHorizontalDrag = { ch, d -> ch.consume(); total += d }
    )
}

/** Row with ‹ next · previous › buttons shown on the screen-on cards. */
@Composable
fun AyahNavRow(pos: Int, onNext: () -> Unit, onPrev: () -> Unit, tafsirOn: Boolean, onTafsir: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        NavPill("› پێشوو", enabled = pos > 0, onClick = onPrev)
        Spacer(Modifier.weight(1f))
        Row(
            Modifier.clip(RoundedCornerShape(50)).background(if (tafsirOn) K.Gold else Color.White.copy(alpha = 0.10f))
                .clickable(onClick = onTafsir).padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.AutoMirrored.Rounded.MenuBook, null, tint = if (tafsirOn) K.EmeraldNight else K.Gold, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(5.dp))
            Text("تەفسیر", color = if (tafsirOn) K.EmeraldNight else Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.weight(1f))
        NavPill("دواتر ‹", enabled = pos < Quran.TOTAL - 1, onClick = onNext)
    }
}

@Composable
private fun NavPill(text: String, enabled: Boolean, onClick: () -> Unit) {
    Text(text, color = if (enabled) K.Gold else Color.White.copy(alpha = 0.25f), fontSize = 14.sp, fontWeight = FontWeight.Bold,
        modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.White.copy(alpha = 0.08f))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp))
}

/** Tafsir shown right on the card, with chips to switch between all tafsirs (Kurdish first). */
@Composable
fun InlineTafsir(from: Int, to: Int) {
    val ctx = LocalContext.current
    var key by remember { mutableStateOf(Prefs.tafsirKey) }
    val src = Tafsir.find(key)
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Tafsir.SOURCES.sortedBy { it.group }.forEach { s ->
                val sel = s.key == key
                Text(s.name, color = if (sel) K.EmeraldNight else Color.White, fontSize = 12.sp, fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(if (sel) K.Gold else Color.White.copy(alpha = 0.10f))
                        .clickable { key = s.key; Prefs.tafsirKey = s.key }.padding(horizontal = 11.dp, vertical = 6.dp))
            }
        }
        for (i in from..to) {
            var text by remember(key, i) { mutableStateOf<String?>(null) }
            var failed by remember(key, i) { mutableStateOf(false) }
            var retry by remember(key, i) { mutableIntStateOf(0) }
            LaunchedEffect(key, i, retry) {
                text = null; failed = false
                try { text = Tafsir.get(ctx, key, i) } catch (_: Exception) { failed = true }
            }
            Spacer(Modifier.height(8.dp))
            if (to > from) Text("ئایەتی ${Ku.num(Quran.ayahOf(i))}", color = K.Gold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            when {
                failed -> Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("🌐 ئینتەرنێت پێویستە بۆ یەکەمجار", color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
                    TextButton(onClick = { retry++ }) { Text("هەوڵدانەوە", color = K.Gold) }
                }
                text == null -> Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(16.dp), color = K.Gold, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp)); Text("خەریکی هێنانی تەفسیرە…", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
                text!!.isBlank() -> Text("ئەم ئایەتە لەگەڵ ئایەتی پێش یان دوای خۆیدا تەفسیر کراوە.", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                else -> Text(text!!, color = Color(0xFFF1E9D2), fontSize = if (src.rtlArabic) 17.sp else 15.sp,
                    lineHeight = if (src.rtlArabic) 32.sp else 27.sp, fontFamily = if (src.rtlArabic) QuranFont else Vazir,
                    textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
            }
        }
    }
}
