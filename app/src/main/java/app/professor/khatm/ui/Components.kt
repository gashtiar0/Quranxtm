package app.professor.khatm.ui

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.Ku
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.Quran
import app.professor.khatm.service.KhatmService
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

fun starPath(cx: Float, cy: Float, r: Float, inner: Float = 0.80f, points: Int = 8): Path {
    val p = Path()
    for (i in 0 until points * 2) {
        val a = -PI / 2 + i * PI / points
        val rr = if (i % 2 == 0) r else r * inner
        val x = cx + (rr * cos(a)).toFloat(); val y = cy + (rr * sin(a)).toFloat()
        if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
    }
    p.close(); return p
}

fun DrawScope.drawPattern(color: Color, cell: Float) {
    val stroke = Stroke(width = 1.2f)
    var y = 0f; var row = 0
    while (y < size.height + cell) {
        var x = if (row % 2 == 0) 0f else cell / 2
        while (x < size.width + cell) {
            drawPath(starPath(x, y, cell * 0.34f, 0.72f), color, style = stroke)
            drawCircle(color, radius = cell * 0.08f, center = Offset(x, y), style = stroke)
            x += cell
        }
        y += cell * 0.86f; row++
    }
}

fun Modifier.islamicPattern(color: Color, cell: Dp = 54.dp) = this.drawBehind { drawPattern(color, cell.toPx()) }

@Composable
fun StarBadge(n: Int, size: Dp = 36.dp, color: Color = LocalExtra.current.gold, textColor: Color = MaterialTheme.colorScheme.onSurface, filled: Boolean = false) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val r = this.size.minDimension / 2 * 0.96f
            val path = starPath(this.size.width / 2, this.size.height / 2, r, 0.82f)
            if (filled) drawPath(path, color) else drawPath(path, color, style = Stroke(width = 1.6.dp.toPx()))
        }
        Text(Ku.num(n), fontSize = (size.value * 0.32f).sp, fontWeight = FontWeight.Bold, color = textColor, maxLines = 1)
    }
}

@Composable
fun GoldDivider(modifier: Modifier = Modifier, color: Color = LocalExtra.current.gold) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, color))))
        Canvas(Modifier.padding(horizontal = 8.dp).size(10.dp)) { drawPath(starPath(size.width / 2, size.height / 2, size.width / 2, 0.55f), color) }
        Box(Modifier.weight(1f).height(1.dp).background(Brush.horizontalGradient(listOf(color, Color.Transparent))))
    }
}

@Composable
fun HeaderBox(modifier: Modifier = Modifier, bottomRadius: Dp = 32.dp, content: @Composable ColumnScope.() -> Unit) {
    val ex = LocalExtra.current
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = bottomRadius, bottomEnd = bottomRadius))
            .background(Brush.verticalGradient(listOf(ex.headerTop, K.EmeraldDeep, Color(0xFF072920))))
            .islamicPattern(K.Gold.copy(alpha = 0.10f))
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        content = content
    )
}

@Composable
fun TopBar(title: String, onBack: (() -> Unit)?, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth()
            .background(Brush.verticalGradient(listOf(LocalExtra.current.headerTop, K.EmeraldDeep)))
            .statusBarsPadding().padding(horizontal = 4.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "گەڕانەوە", tint = Color.White) }
        else Spacer(Modifier.width(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, color = Color.White, modifier = Modifier.weight(1f), maxLines = 1)
        actions()
    }
}

@Composable
fun KCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val ex = LocalExtra.current
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier
            .fillMaxWidth()
            .shadow(elevation = if (ex.dark) 0.dp else 6.dp, shape = shape, clip = false, ambientColor = K.Emerald.copy(alpha = 0.18f), spotColor = K.Emerald.copy(alpha = 0.18f))
            .clip(shape)
            .background(ex.card)
            .border(1.dp, ex.gold.copy(alpha = if (ex.dark) 0.22f else 0.18f), shape)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(16.dp),
        content = content
    )
}


@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(top = 18.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(12.dp)) { drawPath(starPath(size.width / 2, size.height / 2, size.width / 2, 0.55f), K.Gold) }
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onBackground)
    }
}

@Composable
fun RoundIcon(icon: ImageVector, bg: Color, tint: Color = Color.White, size: Dp = 46.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

@Composable
fun ProgressRing(progress: Float, modifier: Modifier = Modifier, stroke: Dp = 10.dp, track: Color, color: Color, content: @Composable BoxScope.() -> Unit) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.matchParentSize()) {
            val sw = stroke.toPx()
            val inset = sw / 2
            val sz = androidx.compose.ui.geometry.Size(size.width - sw, size.height - sw)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(sw))
            drawArc(Brush.sweepGradient(listOf(color.copy(alpha = 0.6f), color, color)), -90f, 360f * progress.coerceIn(0f, 1f), false,
                Offset(inset, inset), sz, style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

/** Arabic ayat joined with ornate ayah numbers */
fun ayatText(ar: Array<String>, from: Int, to: Int): String = buildString {
    for (i in from..to) {
        if (i > from) append(' ')
        append(ar[i]); append(" ﴿"); append(Ku.num(Quran.ayahOf(i))); append("﴾")
    }
}

object Khatm {
    fun read(ctx: Context, n: Int): Boolean {
        val done = Prefs.markRead(n)
        KhatmService.refresh(ctx)
        AyahWidget.updateAll(ctx)
        return done
    }
    fun setPos(ctx: Context, i: Int) {
        Prefs.setPosition(i)
        KhatmService.refresh(ctx); AyahWidget.updateAll(ctx)
    }
    fun share(ctx: Context, text: String) {
        val i = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text + "\n\n— ختمی ئاسان")
        ctx.startActivity(Intent.createChooser(i, "هاوبەشکردن").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
    fun copy(ctx: Context, text: String) {
        val cm = ctx.getSystemService(android.content.ClipboardManager::class.java)
        cm.setPrimaryClip(android.content.ClipData.newPlainText("ayah", text))
        android.widget.Toast.makeText(ctx, "کۆپی کرا", android.widget.Toast.LENGTH_SHORT).show()
    }
}

@Composable
fun ChipRow(options: List<Pair<String, Int>>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (label, v) ->
            FilterChip(selected = v == selected, onClick = { onSelect(v) }, label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                ))
        }
    }
}

@Composable
fun CenterText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.fillMaxWidth().padding(24.dp), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
