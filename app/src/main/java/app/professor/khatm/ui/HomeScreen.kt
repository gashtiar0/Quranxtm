package app.professor.khatm.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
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
import androidx.compose.ui.draw.scale
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.*
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

@Composable
fun rememberNow(): State<LocalDateTime> {
    val now = remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); now.value = LocalDateTime.now() } }
    return now
}

@Composable
fun HomeScreen(nav: Nav, perms: Perms) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val ex = LocalExtra.current
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    var voiceQuery by remember { mutableStateOf<String?>(null) }
    val voice = rememberVoiceInput { voiceQuery = it }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        // ---------- Header ----------
        HeaderBox {
            val greet = when (now.hour) { in 4..11 -> "بەیانیت باش ☀️"; in 12..16 -> "ڕۆژت باش 🌤"; in 17..19 -> "ئێوارەت باش 🌆"; else -> "شەوت شاد 🌙" }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ختمی ئاسان", color = K.Gold, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                    Text(greet, color = Color.White.copy(alpha = 0.85f), fontSize = 14.sp)
                }
                // 🔔 posts bell with unread badge
                Box(Modifier.padding(horizontal = 8.dp)) {
                    val unread = remember(Prefs.postsList, Prefs.postsRead) { app.professor.khatm.data.Posts.unreadCount() }
                    IconButton(onClick = { nav.push(Screen.Posts) }, modifier = Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.10f))) {
                        Icon(if (unread > 0) Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications, "پۆستەکان", tint = K.Gold)
                    }
                    if (unread > 0) Text(Ku.num(unread), color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.TopEnd).clip(CircleShape).background(Color(0xFFE53935)).padding(horizontal = 5.dp, vertical = 1.dp))
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(Dates.hijriText(now.toLocalDate()), color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                    Text(Dates.gregText(now.toLocalDate()), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(14.dp))
            val (np, at) = PrayerTimes.next(now)
            val mins = Duration.between(now, at).toMinutes().toInt().coerceAtLeast(0)
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, K.Gold.copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                    .clickable { nav.tab.intValue = 3 }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundIcon(Icons.Rounded.Schedule, K.Gold.copy(alpha = 0.25f), K.Gold, 44.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("نوێژی داهاتوو: ${PrayerTimes.NAMES[np]}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("ماوە: ${Ku.duration(mins)}", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                }
                Text(Ku.time(at.hour * 60 + at.minute), color = K.Gold, fontWeight = FontWeight.Bold, fontSize = 18.sp)
            }
            Dates.occasion(now.toLocalDate())?.let {
                Spacer(Modifier.height(10.dp))
                Text("✦ $it", color = K.Gold, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            Spacer(Modifier.height(6.dp))
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            // ---------- Setup card ----------
            if (!perms.allCore && Prefs.lockEnabled) {
                Spacer(Modifier.height(14.dp))
                KCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        RoundIcon(Icons.Rounded.TouchApp, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer, 40.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("ڕێکخستنی ئایەتی سەر شاشە", style = MaterialTheme.typography.titleMedium)
                    }
                    Text("بۆ ئەوەی هەر کاتێک مۆبایلەکەت کردەوە ئایەتەکەت بێتە سەر شاشە، ئەم مۆڵەتانە پێویستن:",
                        style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
                    if (!perms.notif && Build.VERSION.SDK_INT >= 33)
                        PermButton("١. ڕێگەدان بە ئاگادارکردنەوە") { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                    if (!perms.overlay) PermButton("٢. پیشاندان لەسەر ئەپەکانی تر") { PermActions.overlay(ctx) }
                    if (!perms.battery) PermButton("٣. لابردنی سنووری پاتری (پێشنیار دەکرێت)") { PermActions.battery(ctx) }
                    if (!perms.fullScreen) PermButton("٤. ئاگادارکردنەوەی پڕ بە شاشە (بۆ بانگ)") { PermActions.fullScreen(ctx) }
                }
            }

            // ---------- Khatm card ----------
            Spacer(Modifier.height(14.dp))
            KhatmCard(nav)
            Spacer(Modifier.height(14.dp))
            KCard(onClick = { nav.push(Screen.Posts) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("📨", fontSize = 24.sp)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text("پۆستەکان", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(app.professor.khatm.data.Posts.all().firstOrNull()?.let { it.title.ifBlank { it.body }.take(60) } ?: "پۆستە نوێیەکان لێرە دەردەکەون",
                            fontSize = 12.sp, maxLines = 1, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    if (app.professor.khatm.data.Posts.unreadCount() > 0) Text(app.professor.khatm.data.Ku.num(app.professor.khatm.data.Posts.unreadCount()), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp,
                        modifier = Modifier.clip(CircleShape).background(MaterialTheme.colorScheme.error).padding(horizontal = 8.dp, vertical = 2.dp))
                }
            }
            Spacer(Modifier.height(14.dp))
            SectionTitle("کاتێک شاشە دەکەیتەوە")
            LockModeButtons()

            // ---------- Contextual reminders ----------
            val period = PrayerTimes.period(now)
            val today = Prefs.today()
            val reminders = buildList<QuickItem> {
                if (period == 1 && Prefs.morningDone != today) add(QuickItem("زیکری بەیانیانت ماوە", Icons.Rounded.WbSunny, Color.Unspecified) { nav.push(Screen.AdhkarList("morning")) })
                if (period == 3 && Prefs.eveningDone != today) add(QuickItem("زیکری ئێوارانت ماوە", Icons.Rounded.WbTwilight, Color.Unspecified) { nav.push(Screen.AdhkarList("evening")) })
                if (period == 0 && Prefs.mulkDone != today) add(QuickItem("سورەتی مولک پێش خەوتن", Icons.Rounded.NightsStay, Color.Unspecified) { Prefs.mulkDone = today; nav.push(Screen.Reader(67)) })
                if (now.dayOfWeek == java.time.DayOfWeek.FRIDAY && Prefs.kahfDone != today) add(QuickItem("ئەمڕۆ هەینییە — سورەتی کەهف", Icons.AutoMirrored.Rounded.MenuBook, Color.Unspecified) { Prefs.kahfDone = today; nav.push(Screen.Reader(18)) })
            }
            reminders.forEach { r -> val t = r.title; val ic = r.icon; val act = r.action
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                        .background(Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.surfaceVariant)))
                        .clickable { act() }.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(ic, null, tint = ex.gold)
                    Spacer(Modifier.width(10.dp))
                    Text(t, Modifier.weight(1f), fontWeight = FontWeight.Medium)
                    Text("بیخوێنە ‹", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                }
            }

            // ---------- Quick grid ----------
            SectionTitle("دەستڕاگەیشتنی خێرا")
            val items = listOf(
                QuickItem("زیکری بەیانی", Icons.Rounded.WbSunny, Color(0xFFE0A526)) { nav.push(Screen.AdhkarList("morning")) },
                QuickItem("زیکری ئێوارە", Icons.Rounded.WbTwilight, Color(0xFFD9733A)) { nav.push(Screen.AdhkarList("evening")) },
                QuickItem("سورەتی مولک", Icons.Rounded.NightsStay, Color(0xFF3E5BA9)) { Prefs.mulkDone = Prefs.today(); nav.push(Screen.Reader(67)) },
                QuickItem("سورەتی کەهف", Icons.AutoMirrored.Rounded.MenuBook, Color(0xFF0F7A5C)) { Prefs.kahfDone = Prefs.today(); nav.push(Screen.Reader(18)) },
                QuickItem("تەسبیح", Icons.Rounded.Fingerprint, Color(0xFF8A4FBF)) { nav.push(Screen.Tasbih) },
                QuickItem("قیبلە", Icons.Rounded.Explore, Color(0xFF1E8FA8)) { nav.push(Screen.Qibla) },
                QuickItem("زیکری خەوتن", Icons.Rounded.Bedtime, Color(0xFF4B4F8F)) { nav.push(Screen.AdhkarList("sleep")) },
                QuickItem("دوای نوێژ", Icons.Rounded.Spa, Color(0xFF2F8F6A)) { nav.push(Screen.AdhkarList("prayer")) },
                QuickItem("سورەتی یاسین", Icons.Rounded.AutoAwesome, Color(0xFFB8892E)) { nav.push(Screen.Reader(36)) },
                QuickItem("حیفز بە دەنگ", Icons.Rounded.Mic, Color(0xFFD0453F)) {
                    val p = Prefs.position; nav.push(Screen.Recite(p, (p + 9).coerceAtMost(Quran.TOTAL - 1)))
                },
                QuickItem("ناوە جوانەکان", Icons.Rounded.Stars, Color(0xFFC79A2E)) { nav.push(Screen.Names) },
                QuickItem("کاتی بانگ", Icons.Rounded.Campaign, Color(0xFF1F7A8C)) { nav.tab.intValue = 3 },
            )
            items.chunked(3).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { q ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(20.dp)).background(ex.card)
                                .border(1.dp, ex.gold.copy(alpha = 0.15f), RoundedCornerShape(20.dp))
                                .clickable { q.action() }.padding(vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            RoundIcon(q.icon, q.color.copy(alpha = 0.15f), q.color, 46.dp)
                            Spacer(Modifier.height(8.dp))
                            Text(q.title, fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                        }
                    }
                }
            }

            // ---------- Tools ----------
            SectionTitle("ئامرازەکان")
            val tools = listOf(
                QuickItem("پلانی لەبەرکردن", Icons.Rounded.School, Color(0xFF0F7A5C)) { nav.push(Screen.Hifz) },
                QuickItem("پێشبڕکێی قورئان", Icons.Rounded.Quiz, Color(0xFF8A4FBF)) { nav.push(Screen.Quiz) },
                QuickItem("ئامارەکانم", Icons.Rounded.BarChart, Color(0xFF2F6FD0)) { nav.push(Screen.Stats) },
                QuickItem("ژمێرەری زەکات", Icons.Rounded.Calculate, Color(0xFFB8892E)) { nav.push(Screen.Zakat) },
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                tools.forEach { q ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(18.dp)).background(ex.card)
                            .border(1.dp, ex.gold.copy(alpha = 0.15f), RoundedCornerShape(18.dp))
                            .clickable { q.action() }.padding(vertical = 12.dp, horizontal = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RoundIcon(q.icon, q.color.copy(alpha = 0.15f), q.color, 40.dp)
                        Spacer(Modifier.height(6.dp))
                        Text(q.title, fontSize = 11.sp, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center, maxLines = 2, lineHeight = 15.sp)
                    }
                }
            }

            // ---------- Events ----------
            SectionTitle("بۆنە ئاینییەکانی داهاتوو")
            EventsCard()

            // ---------- Ayah of the day ----------
            SectionTitle("ئایەتی ڕۆژ")
            val dayIdx = remember(now.toLocalDate()) { ((now.toLocalDate().toEpochDay() * 2654435761L) % Quran.TOTAL).toInt().let { if (it < 0) it + Quran.TOTAL else it } }
            val ar = remember { Quran.ar(ctx) }
            val tr = remember(Prefs.translation) { Quran.tr(ctx) }
            KCard(onClick = { nav.openReaderAt(dayIdx) }) {
                Text(ar[dayIdx], fontFamily = QuranFont, fontSize = 24.sp, lineHeight = 46.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                GoldDivider()
                Spacer(Modifier.height(8.dp))
                Text(tr[dayIdx], style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                Text(Quran.ref(dayIdx), color = ex.gold, fontSize = 12.sp, modifier = Modifier.fillMaxWidth().padding(top = 8.dp), textAlign = TextAlign.Center)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(onClick = { Khatm.share(ctx, ar[dayIdx] + "\n\n" + tr[dayIdx] + "\n(" + Quran.ref(dayIdx) + ")") }) {
                        Icon(Icons.Rounded.Share, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("هاوبەشکردن")
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("دروستکراوە لەلایەن گەشتیار یوسف و تیمی پرۆفیسۆر", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().clickable {
                    PermActions.tryStart(ctx, Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/professorkurdish")))
                }, textAlign = TextAlign.Center)
            Spacer(Modifier.height(96.dp))
        }
    }
    // floating voice-search mic
    Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "m").animateFloat(1f, 1.07f,
            androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(1300), androidx.compose.animation.core.RepeatMode.Reverse), label = "s")
        Box(
            Modifier.size(64.dp).scale(pulse).shadow(12.dp, CircleShape).clip(CircleShape)
                .background(Brush.linearGradient(listOf(K.Gold, K.GoldDeep)))
                .border(2.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                .clickable { voice() },
            contentAlignment = Alignment.Center
        ) { Icon(Icons.Rounded.Mic, "گەڕان بە دەنگ", tint = K.EmeraldNight, modifier = Modifier.size(32.dp)) }
        Text("گەڕان بە دەنگ", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
    }
    }
    voiceQuery?.let { q -> VoiceResultsSheet(q, onDismiss = { voiceQuery = null }, onOpen = { voiceQuery = null; nav.openReaderAt(it) }, onAgain = { voice() }) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceResultsSheet(query: String, onDismiss: () -> Unit, onOpen: (Int) -> Unit, onAgain: () -> Unit) {
    val ctx = LocalContext.current
    val ar = remember { Quran.ar(ctx) }
    var results by remember(query) { mutableStateOf<List<Int>?>(null) }
    LaunchedEffect(query) {
        results = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { (Quran.phraseSearch(ctx, query) + Quran.search(ctx, query)).distinct().take(40) }
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Mic, null, tint = LocalExtra.current.gold)
                Spacer(Modifier.width(8.dp))
                Text("🎙 «$query»", fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f), maxLines = 2)
                TextButton(onClick = onAgain) { Text("دووبارە") }
            }
            Spacer(Modifier.height(8.dp))
            when {
                results == null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                results!!.isEmpty() -> CenterText("هیچ ئایەتێک نەدۆزرایەوە، دووبارە هەوڵ بدەرەوە")
                else -> {
                    Text("${Ku.num(results!!.size)} ئەنجام", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    androidx.compose.foundation.lazy.LazyColumn(Modifier.heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(results!!.size) { k -> val i = results!![k]; AyahSnippet(i, ar[i], query) { onOpen(i) } }
                    }
                }
            }
        }
    }
}

private class QuickItem(val title: String, val icon: ImageVector, val color: Color, val action: () -> Unit)

@Composable
fun PermButton(text: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), shape = RoundedCornerShape(14.dp)) {
        Text(text, Modifier.weight(1f)); Icon(Icons.Rounded.ChevronLeft, null)
    }
}

@Composable
fun KhatmCard(nav: Nav) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    val pos = Prefs.position
    val pct = pos.toFloat() / Quran.TOTAL
    val todayRead = Prefs.todayRead()
    val target = Prefs.dailyTarget()
    KCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(pct, Modifier.size(112.dp), 11.dp, ex.soft, ex.gold) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(Ku.str("%.1f".format(java.util.Locale.US, pct * 100)) + "٪", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
                    Text("ختمی ${Ku.num(Prefs.khatmCount + 1)}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("شوێنی ئێستات", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("سورەتی ${Quran.name(Quran.surahOf(pos))}", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text("ئایەتی ${Ku.num(Quran.ayahOf(pos))} · جوزئی ${Ku.num(Quran.juzOf(pos))} · لاپەڕە ${Ku.num(Quran.pageOf(pos))}",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("🔥 ${Ku.num(Prefs.streak())} ڕۆژ")
                    Pill("🏆 ${Ku.num(Prefs.khatmCount)} ختم")
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            Text("ئامانجی ئەمڕۆ", fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text("${Ku.num(todayRead)} / ${Ku.num(target)} ئایەت", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (todayRead.toFloat() / target).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
            color = MaterialTheme.colorScheme.primary, trackColor = ex.soft,
        )
        Text("بە ${Ku.num(Prefs.goalDays)} ڕۆژ ختم دەکەیت ئەگەر ڕۆژانە ${Ku.num(target)} ئایەت بخوێنیت",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { nav.openReaderAt(Prefs.position) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.AutoMirrored.Rounded.MenuBook, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("بەردەوامبە")
            }
            OutlinedButton(onClick = { app.professor.khatm.service.KhatmService.maybeShow(ctx, force = true) }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                Icon(Icons.Rounded.PhoneAndroid, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("شاشەی ئایەت")
            }
        }
    }
}

@Composable
fun Pill(text: String) {
    Text(text, fontSize = 11.sp, modifier = Modifier.clip(CircleShape).background(LocalExtra.current.soft).padding(horizontal = 10.dp, vertical = 4.dp))
}
