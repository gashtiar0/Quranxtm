package app.professor.khatm.ui

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.*
import java.time.LocalDate

// ===================== Hifz planner (spaced repetition) =====================

class HifzItem(val start: Int, val end: Int, val stage: Int, val due: Long)
object Hifz {
    val INTERVALS = intArrayOf(1, 2, 4, 7, 14, 30, 60, 120)
    fun items(): List<HifzItem> = Prefs.hifzItems.split(';').filter { it.count { c -> c == ':' } == 2 }.mapNotNull {
        try { val (r, st, d) = it.split(':'); val (a, b) = r.split('-'); HifzItem(a.toInt(), b.toInt(), st.toInt(), d.toLong()) } catch (e: Exception) { null }
    }
    fun save(l: List<HifzItem>) { Prefs.hifzItems = l.joinToString(";") { "${it.start}-${it.end}:${it.stage}:${it.due}" } }
    fun todayNew(): IntRange? {
        if (Prefs.hifzPos < 0 || Prefs.hifzPos > Prefs.hifzTo) return null
        return Prefs.hifzPos..(Prefs.hifzPos + Prefs.hifzPerDay - 1).coerceAtMost(Prefs.hifzTo)
    }
    fun learned(r: IntRange) {
        save(items() + HifzItem(r.first, r.last, 0, Prefs.today() + 1))
        Prefs.hifzPos = r.last + 1
    }
    fun review(it: HifzItem, good: Boolean) {
        val st = if (good) (it.stage + 1).coerceAtMost(INTERVALS.size - 1) else 0
        save(items().map { x -> if (x.start == it.start && x.end == it.end) HifzItem(x.start, x.end, st, Prefs.today() + INTERVALS[st]) else x })
    }
    fun due() = items().filter { it.due <= Prefs.today() }
    fun learnedCount() = items().sumOf { it.end - it.start + 1 }
}

@Composable
fun HifzScreen(nav: Nav, onBack: () -> Unit) {
    val ex = LocalExtra.current
    var ver by remember { mutableIntStateOf(0) }
    var fromS by remember { mutableIntStateOf(if (Prefs.hifzFrom >= 0) Quran.surahOf(Prefs.hifzFrom) else 78) }
    var toS by remember { mutableIntStateOf(if (Prefs.hifzTo >= 0) Quran.surahOf(Prefs.hifzTo) else 114) }
    var setup by remember { mutableStateOf(Prefs.hifzFrom < 0) }
    var pickFrom by remember { mutableStateOf(false) }
    var pickTo by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("پلانی لەبەرکردن", onBack) {
            IconButton(onClick = { setup = !setup }) { Icon(Icons.Rounded.Tune, null, tint = Color.White) }
        }
        key(ver) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            if (setup) {
                KCard {
                    Text("پلانێکی لەبەرکردن دابنێ", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text("ئەپەکە ڕۆژانە بەشێکی نوێت پێدەدات و ئەوەی لەبەرت کردووە لە کاتی گونجاودا بۆ پێداچوونەوە دەهێنێتەوە (Spaced Repetition).",
                        fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Label("لە سورەتی")
                    OutlinedButton(onClick = { pickFrom = true }, Modifier.fillMaxWidth()) { Text("${Ku.num(fromS)}. ${Quran.name(fromS)}") }
                    Label("تا سورەتی")
                    OutlinedButton(onClick = { pickTo = true }, Modifier.fillMaxWidth()) { Text("${Ku.num(toS)}. ${Quran.name(toS)}") }
                    Label("ڕۆژانە چەند ئایەت؟")
                    ChipRow(listOf("٣" to 3, "٥" to 5, "٧" to 7, "١٠" to 10, "١٥" to 15, "٢٠" to 20), Prefs.hifzPerDay) { Prefs.hifzPerDay = it }
                    Spacer(Modifier.height(10.dp))
                    Button(onClick = {
                        val a = minOf(fromS, toS); val b = maxOf(fromS, toS)
                        Prefs.hifzFrom = Quran.surahStart[a - 1]; Prefs.hifzTo = Quran.surahStart[b] - 1
                        Prefs.hifzPos = Prefs.hifzFrom; Prefs.hifzItems = ""; setup = false; ver++
                    }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) { Text("دەستپێکردن") }
                }
            } else {
                val total = Prefs.hifzTo - Prefs.hifzFrom + 1
                val learned = Hifz.learnedCount()
                KCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(learned.toFloat() / total, Modifier.size(90.dp), 9.dp, ex.soft, ex.gold) {
                            Text("${Ku.num(learned * 100 / total.coerceAtLeast(1))}٪", fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text("${Quran.name(Quran.surahOf(Prefs.hifzFrom))} ← ${Quran.name(Quran.surahOf(Prefs.hifzTo))}", fontWeight = FontWeight.Bold)
                            Text("${Ku.num(learned)} لە ${Ku.num(total)} ئایەت لەبەرکراوە", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("پێداچوونەوەی ئەمڕۆ: ${Ku.num(Hifz.due().size)}", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                SectionTitle("بەشی نوێی ئەمڕۆ")
                val r = Hifz.todayNew()
                if (r == null) KCard { Text("🎉 هەموو بەشەکەت لەبەر کرد! ماشاءاللە", fontWeight = FontWeight.Bold) }
                else KCard {
                    Text("${Quran.ref(r.first)} — ${Ku.num(Quran.ayahOf(r.last))}", fontWeight = FontWeight.Bold, color = ex.gold)
                    Text(Quran.load(LocalContext.current, "ar_simple")[r.first], fontFamily = QuranFont, fontSize = 20.sp, maxLines = 2)
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { nav.openReaderAt(r.first) }, Modifier.weight(1f)) { Text("خوێندن و گوێگرتن") }
                        OutlinedButton(onClick = { nav.push(Screen.Recite(r.first, r.last)) }, Modifier.weight(1f)) { Text("🎙 تاقیکردنەوە") }
                    }
                    Button(onClick = { Hifz.learned(r); ver++ }, Modifier.fillMaxWidth()) { Text("✓ لەبەرم کرد") }
                }
                SectionTitle("پێداچوونەوە")
                val due = Hifz.due()
                if (due.isEmpty()) CenterText("ئەمڕۆ هیچ پێداچوونەوەیەکت نییە 👌")
                due.forEach { item ->
                    KCard(Modifier.padding(bottom = 8.dp)) {
                        Text("${Quran.ref(item.start)} — ${Ku.num(Quran.ayahOf(item.end))}", fontWeight = FontWeight.Bold)
                        Text("قۆناغی ${Ku.num(item.stage + 1)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(onClick = { nav.push(Screen.Recite(item.start, item.end)) }) { Text("🎙") }
                            Button(onClick = { Hifz.review(item, true); ver++ }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = OkGreen)) { Text("باش بوو") }
                            Button(onClick = { Hifz.review(item, false); ver++ }, Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = BadRed)) { Text("لەبیرم چوو") }
                        }
                    }
                }
                val upcoming = Hifz.items().filter { it.due > Prefs.today() }.sortedBy { it.due }.take(5)
                if (upcoming.isNotEmpty()) {
                    SectionTitle("داهاتوو")
                    upcoming.forEach { Text("• ${Quran.ref(it.start)} — دوای ${Ku.num((it.due - Prefs.today()).toInt())} ڕۆژ", fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)) }
                }
            }
        }
        }
    }
    if (pickFrom) SurahPicker({ fromS = it }) { pickFrom = false }
    if (pickTo) SurahPicker({ toS = it }) { pickTo = false }
}

@Composable
fun SurahPicker(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    ListDialog("سورەت", (1..114).map { it.toString() to "${Ku.num(it)}. ${Quran.name(it)}" }, "", { onPick(it.toInt()) }, onDismiss)
}

// ===================== Zakat =====================

@Composable
fun ZakatScreen(onBack: () -> Unit) {
    val ex = LocalExtra.current
    var cash by remember { mutableStateOf("") }
    var gold by remember { mutableStateOf("") }
    var silver by remember { mutableStateOf("") }
    var trade by remember { mutableStateOf("") }
    var debts by remember { mutableStateOf("") }
    var goldPrice by remember { mutableStateOf("") }
    var silverPrice by remember { mutableStateOf("") }
    fun n(s: String) = (Ku.parse(s.replace(",", "")) ?: s.replace(",", "").toDoubleOrNull()?.toInt() ?: 0).toDouble()
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("ژمێرەری زەکات", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            KCard {
                Text("نرخی ئێستای ئاڵتوون و زیو بنووسە (بۆ هەر گرامێک)، پاشان سامانەکەت.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Num("نرخی ١ گرام ئاڵتوون", goldPrice) { goldPrice = it }
                Num("نرخی ١ گرام زیو", silverPrice) { silverPrice = it }
            }
            Spacer(Modifier.height(10.dp))
            KCard {
                Num("پارەی نەختینە و بانک", cash) { cash = it }
                Num("ئاڵتوون (گرام)", gold) { gold = it }
                Num("زیو (گرام)", silver) { silver = it }
                Num("کاڵای بازرگانی (بەها)", trade) { trade = it }
                Num("قەرزی سەرت (کەم دەکرێتەوە)", debts) { debts = it }
            }
            val gp = n(goldPrice); val sp = n(silverPrice)
            val total = n(cash) + n(gold) * gp + n(silver) * sp + n(trade) - n(debts)
            val nisab = if (gp > 0) 85 * gp else 595 * sp
            Spacer(Modifier.height(10.dp))
            KCard {
                Text("کۆی سامان: ${Ku.num(total.toInt())}", fontWeight = FontWeight.Bold)
                Text("نیساب (٨٥ گرام ئاڵتوون): ${Ku.num(nisab.toInt())}", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (nisab <= 0) Text("نرخی ئاڵتوون بنووسە بۆ ژماردنی نیساب", color = MaterialTheme.colorScheme.onSurfaceVariant)
                else if (total >= nisab) {
                    Text("زەکاتی پێویست (٢.٥٪)", color = ex.gold)
                    Text(Ku.num((total * 0.025).toInt()), fontSize = 34.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                } else Text("سامانەکەت نەگەیشتووەتە نیساب، زەکاتت لەسەر نییە.", color = MaterialTheme.colorScheme.primary)
                Text("تێبینی: زەکات کاتێک واجبە کە سامانەکە ساڵێکی کۆچی تەواو بەسەریدا تێپەڕیبێت. بۆ دڵنیایی پرسیار لە زانایەک بکە.",
                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Composable
private fun Num(label: String, v: String, on: (String) -> Unit) {
    OutlinedTextField(value = v, onValueChange = on, label = { Text(label) }, singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
}

// ===================== Stats =====================

@Composable
fun StatsScreen(onBack: () -> Unit) {
    val ex = LocalExtra.current
    val log = Prefs.logMap()
    val today = Prefs.today()
    val days = (29 downTo 0).map { today - it }
    val vals = days.map { log[it] ?: 0 }
    val max = (vals.maxOrNull() ?: 1).coerceAtLeast(1)
    val total = log.values.sum()
    val active = log.values.count { it > 0 }
    val primary = MaterialTheme.colorScheme.primary
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("ئامارەکانم", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("ختم", Ku.num(Prefs.khatmCount), Modifier.weight(1f))
                StatBox("ئایەتی خوێندراو", Ku.num(total), Modifier.weight(1f))
                StatBox("زنجیرە", "🔥" + Ku.num(Prefs.streak()), Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatBox("ڕۆژی چالاک", Ku.num(active), Modifier.weight(1f))
                StatBox("تەسبیح", Ku.num(Prefs.tasbihTotal), Modifier.weight(1f))
                StatBox("لەبەرکراو", Ku.num(Hifz.learnedCount()), Modifier.weight(1f))
            }
            SectionTitle("خوێندنی ٣٠ ڕۆژی ڕابردوو")
            KCard {
                Canvas(Modifier.fillMaxWidth().height(160.dp)) {
                    val bw = size.width / vals.size
                    vals.forEachIndexed { i, v ->
                        val h = (v.toFloat() / max) * (size.height - 8f)
                        // RTL: newest on the left side
                        val x = size.width - (i + 1) * bw
                        drawRoundRect(if (i == vals.lastIndex) ex.gold else primary, Offset(x + bw * 0.18f, size.height - h),
                            Size(bw * 0.64f, h.coerceAtLeast(2f)), CornerRadius(6f, 6f))
                    }
                }
                Row(Modifier.fillMaxWidth()) {
                    Text("ئەمڕۆ", fontSize = 10.sp); Spacer(Modifier.weight(1f)); Text("٣٠ ڕۆژ پێش ئێستا", fontSize = 10.sp)
                }
                Text("زۆرترین: ${Ku.num(max)} ئایەت لە ڕۆژێکدا · تێکڕا: ${Ku.num(if (active == 0) 0 else total / active)}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
            }
            SectionTitle("نوێژەکانی ٣٠ ڕۆژ")
            KCard {
                val prayed = days.sumOf { Integer.bitCount(Prefs.prayedBits(it) and 31) }
                LinearProgressIndicator(progress = { prayed / 150f }, Modifier.fillMaxWidth().height(10.dp).clip(CircleShape), color = OkGreen, trackColor = ex.soft)
                Text("${Ku.num(prayed)} لە ${Ku.num(150)} نوێژ تۆمار کراوە", fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun StatBox(label: String, value: String, modifier: Modifier) {
    val ex = LocalExtra.current
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(ex.card).border(1.dp, ex.gold.copy(alpha = 0.2f), RoundedCornerShape(18.dp)).padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

// ===================== Quiz =====================

@Composable
fun QuizScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val ar = remember { Quran.ar(ctx) }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var answered by remember { mutableIntStateOf(-1) }
    var level by remember { mutableIntStateOf(0) } // 0 juz amma, 1 whole quran
    val q = remember(round, level) {
        val rnd = java.util.Random()
        val pool = if (level == 0) Quran.surahStart[77] until Quran.TOTAL else 0 until Quran.TOTAL
        var i: Int
        do { i = pool.first + rnd.nextInt(pool.last - pool.first + 1) } while (ar[i].length < 25)
        val correct = Quran.surahOf(i)
        val opts = mutableSetOf(correct)
        val sPool = if (level == 0) 78..114 else 1..114
        while (opts.size < 4) opts.add(sPool.first + rnd.nextInt(sPool.last - sPool.first + 1))
        Triple(i, correct, opts.shuffled())
    }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("پێشبڕکێی قورئان", onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            ChipRow(listOf("جوزئی عەم" to 0, "هەموو قورئان" to 1), level) { level = it; round++; answered = -1 }
            Spacer(Modifier.height(8.dp))
            Text("خاڵ: ${Ku.num(score)} / ${Ku.num(round)} · باشترین: ${Ku.num(Prefs.quizBest)}", color = ex.gold, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(12.dp))
            KCard {
                Text("ئەم ئایەتە لە کام سورەتە؟", fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                Text(ar[q.first], fontFamily = QuranFont, fontSize = 24.sp, lineHeight = 46.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            Spacer(Modifier.height(12.dp))
            q.third.forEach { s ->
                val bg = when {
                    answered < 0 -> ex.card
                    s == q.second -> OkGreen.copy(alpha = 0.25f)
                    s == answered -> BadRed.copy(alpha = 0.25f)
                    else -> ex.card
                }
                Text("سورەتی ${Quran.name(s)}", fontSize = 17.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(RoundedCornerShape(16.dp)).background(bg)
                        .border(1.dp, ex.gold.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .clickable(enabled = answered < 0) {
                            answered = s
                            if (s == q.second) { score++; if (score > Prefs.quizBest) Prefs.quizBest = score; vibrate(ctx, 40) } else vibrate(ctx, 200)
                        }.padding(14.dp))
            }
            if (answered >= 0) {
                Text(if (answered == q.second) "✅ ڕاستە! ${Quran.ref(q.first)}" else "❌ وەڵامی ڕاست: ${Quran.ref(q.first)}",
                    modifier = Modifier.padding(10.dp), fontWeight = FontWeight.Bold)
                Button(onClick = { round++; answered = -1 }, Modifier.fillMaxWidth()) { Text("پرسیاری دواتر") }
            }
        }
    }
}

// ===================== Islamic events countdown =====================

object Events {
    /** (title, date) of upcoming occasions within a year */
    fun upcoming(from: LocalDate = LocalDate.now()): List<Pair<String, LocalDate>> {
        val out = ArrayList<Pair<String, LocalDate>>()
        val want = linkedMapOf(
            (8 to 1) to "سەرەتای ڕەمەزان 🌙", (9 to 1) to "جەژنی ڕەمەزان 🎉", (11 to 9) to "ڕۆژی عەرەفە",
            (11 to 10) to "جەژنی قوربان 🐑", (0 to 1) to "سەری ساڵی کۆچی", (0 to 10) to "ڕۆژی عاشووڕا",
            (6 to 27) to "شەوی ئیسرا و میعراج", (7 to 15) to "نیوەی شەعبان",
        )
        val found = HashSet<Pair<Int, Int>>()
        var d = from
        repeat(400) {
            val (day, m, _) = Dates.hijri(d)
            val k = m to day
            if (k in want && k !in found) { found.add(k); out.add(want[k]!! to d) }
            d = d.plusDays(1)
        }
        return out.sortedBy { it.second }
    }
}

@Composable
fun EventsCard() {
    val list = remember { Events.upcoming().take(4) }
    val today = LocalDate.now()
    KCard {
        list.forEach { (t, d) ->
            val days = (d.toEpochDay() - today.toEpochDay()).toInt()
            Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Event, null, tint = LocalExtra.current.gold, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(t, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                Text(if (days == 0) "ئەمڕۆ" else "${Ku.num(days)} ڕۆژی ماوە", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        Text("بەرواری کۆچی بە ڕۆژژمێری ئوم القرایە و لەوانەیە ڕۆژێک جیاوازی هەبێت بەپێی بینینی مانگ.", fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
