package app.professor.khatm.ui

import android.Manifest
import android.app.TimePickerDialog
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*
import app.professor.khatm.service.KhatmService
import app.professor.khatm.service.Scheduler

@Composable
fun SettingsScreen(nav: Nav, perms: Perms) {
    val ctx = LocalContext.current
    var posDialog by remember { mutableStateOf(false) }
    var resetDialog by remember { mutableStateOf(false) }
    var reciterDialog by remember { mutableStateOf(false) }
    var methodDialog by remember { mutableStateOf(false) }
    var cityDialog by remember { mutableStateOf(false) }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) try {
            ctx.contentResolver.openOutputStream(uri)?.use { it.write(Prefs.exportJson().toByteArray()) }
            android.widget.Toast.makeText(ctx, "پاشەکەوت کرا ✓", android.widget.Toast.LENGTH_SHORT).show()
        } catch (e: Exception) { android.widget.Toast.makeText(ctx, "هەڵە ڕوویدا", android.widget.Toast.LENGTH_SHORT).show() }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val ok = try { ctx.contentResolver.openInputStream(uri)?.use { Prefs.importJson(it.bufferedReader().readText()) } ?: false } catch (e: Exception) { false }
            android.widget.Toast.makeText(ctx, if (ok) "گەڕێندرایەوە ✓" else "فایلەکە دروست نییە", android.widget.Toast.LENGTH_SHORT).show()
            if (ok) { Scheduler.scheduleAll(ctx); KhatmService.refresh(ctx) }
        }
    }

    fun pickTime(cur: Int, set: (Int) -> Unit) {
        TimePickerDialog(ctx, { _, h, m -> set(h * 60 + m); Scheduler.scheduleAll(ctx) }, cur / 60, cur % 60, false).show()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        HeaderBox {
            Text("ڕێکخستنەکان", color = K.Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text("ئەپەکە بەو شێوەیە ڕێکبخە کە بۆ تۆ گونجاوە", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp)
        }
        Column(Modifier.padding(horizontal = 16.dp)) {

            // ---------- Lock screen ayah ----------
            SectionTitle("ئایەتی سەر شاشە")
            KCard {
                SwitchRow(Icons.Rounded.PhoneAndroid, "نیشاندانی ئایەت لە کاتی کردنەوەی مۆبایل", Prefs.lockEnabled) {
                    Prefs.lockEnabled = it
                    if (it) KhatmService.start(ctx) else KhatmService.stop(ctx)
                }
                if (Prefs.lockEnabled) {
                    Label("کاتێک شاشە دەکەیتەوە چی پیشان بدات؟")
                    LockModeButtons(onHifzWithoutPlan = { nav.push(Screen.Hifz) })
                    Label("کەی نیشان بدرێت؟")
                    ChipRow(listOf("دوای کردنەوەی قفڵ" to 1, "لەسەر شاشەی قفڵ" to 0, "هەردووکیان" to 2), Prefs.lockTrigger) { Prefs.lockTrigger = it }
                    Label("شێوەی نیشاندان")
                    ChipRow(listOf("کارتی سەر شاشە" to 0, "پڕ بە شاشە" to 1), Prefs.popupStyle) { Prefs.popupStyle = it }
                    Label("شاردنەوەی ئایەت (بۆ لەبەرکردن)")
                    ChipRow(listOf("دیار بێت" to 0, "لێڵ" to 1, "وشەی یەکەم" to 2, "هەموو وشەکان" to 3), Prefs.popupHide) { Prefs.popupHide = it }
                    Label("چەند ئایەت لە هەر جارێکدا؟")
                    ChipRow(listOf("١" to 1, "٢" to 2, "٣" to 3, "٥" to 5, "١٠" to 10), Prefs.ayahsPerShow) { Prefs.ayahsPerShow = it }
                    Label("ماوەی نێوان دوو نیشاندان")
                    ChipRow(listOf("هەموو جارێک" to 0, "٥ خولەک" to 5, "١٥ خولەک" to 15, "٣٠ خولەک" to 30, "١ کاتژمێر" to 60), Prefs.minGapMin) { Prefs.minGapMin = it }
                    SwitchRow(Icons.Rounded.Schedule, "کاتی بانگ و زیکر و مولک لەسەر شاشە", Prefs.showLockExtras) { Prefs.showLockExtras = it }
                    SwitchRow(Icons.Rounded.DoNotDisturbOn, "کاتی بێدەنگی (نیشان نەدات)", Prefs.quietEnabled) { Prefs.quietEnabled = it }
                    if (Prefs.quietEnabled) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { pickTime(Prefs.quietFrom) { Prefs.quietFrom = it } }, Modifier.weight(1f)) { Text("لە ${Ku.time(Prefs.quietFrom)}") }
                        OutlinedButton(onClick = { pickTime(Prefs.quietTo) { Prefs.quietTo = it } }, Modifier.weight(1f)) { Text("تا ${Ku.time(Prefs.quietTo)}") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { KhatmService.maybeShow(ctx, force = true) }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                        Icon(Icons.Rounded.Visibility, null); Spacer(Modifier.width(8.dp)); Text("تاقیکردنەوەی شاشەی ئایەت")
                    }
                }
            }

            // ---------- Permissions ----------
            SectionTitle("مۆڵەتەکان")
            KCard {
                PermRow("ئاگادارکردنەوە", perms.notif) { if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                PermRow("پیشاندان لەسەر ئەپەکانی تر", perms.overlay) { PermActions.overlay(ctx) }
                PermRow("لابردنی سنووری پاتری", perms.battery) { PermActions.battery(ctx) }
                PermRow("ئاگادارکردنەوەی کاتی ورد", perms.exact) { PermActions.exact(ctx) }
                PermRow("ئاگادارکردنەوەی پڕ بە شاشە (بۆ شاشەی بانگ)", perms.fullScreen) { PermActions.fullScreen(ctx) }
                TextButton(onClick = { PermActions.details(ctx) }, Modifier.fillMaxWidth()) {
                    Text("شاومی/ڕیدمی: «پیشاندان لەسەر شاشەی قفڵ» چالاک بکە", textAlign = TextAlign.Center)
                }
            }

            // ---------- Adhan test ----------
            SectionTitle("بانگ")
            KCard {
                Text("بانگبێژ: ${app.professor.khatm.audio.Adhan.VOICES[Prefs.adhanVoice] ?: ""} · ${if (Prefs.adhanEnabled) "چالاکە ✓" else "کوژاوەیە"}",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Button(onClick = { app.professor.khatm.audio.AdhanPlayback.start(ctx, PrayerTimes.next().first, null) },
                    Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
                    Icon(Icons.Rounded.Campaign, null); Spacer(Modifier.width(6.dp)); Text("تاقیکردنەوەی بانگ ئێستا", fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = {
                    Prefs.adhanEnabled = true
                    Scheduler.test(ctx, 60)
                    android.widget.Toast.makeText(ctx, "دوای ١ خولەک بانگ لێدەدرێت — مۆبایلەکە قفڵ بکە و چاوەڕێ بکە", android.widget.Toast.LENGTH_LONG).show()
                }, Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.Alarm, null); Spacer(Modifier.width(6.dp)); Text("تاقیکردنەوە دوای ١ خولەک (مۆبایل قفڵ بکە)")
                }
                Text("بۆ گۆڕینی بانگبێژ و ڕێکخستنی زیاتر: «کاتەکان» ← بەشی «بانگ»", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // ---------- Khatm ----------
            SectionTitle("ختم")
            KCard {
                Label("ئامانج: ختم بە چەند ڕۆژ؟")
                ChipRow(listOf("٧" to 7, "١٠" to 10, "١٥" to 15, "٢٠" to 20, "٣٠" to 30, "٤٠" to 40, "٦٠" to 60, "٩٠" to 90, "١٢٠" to 120), Prefs.goalDays) { Prefs.goalDays = it }
                Text("ڕۆژانە نزیکەی ${Ku.num(Prefs.dailyTarget())} ئایەت", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                Spacer(Modifier.height(8.dp))
                ActionRow(Icons.Rounded.Flag, "گۆڕینی شوێنی ختم", Quran.ref(Prefs.position)) { posDialog = true }
                ActionRow(Icons.Rounded.RestartAlt, "دەستپێکردنەوەی ختم لە سەرەتاوە", "ژمارەی ختمەکان: ${Ku.num(Prefs.khatmCount)}") { resetDialog = true }
            }

            // ---------- Reading ----------
            SectionTitle("خوێندنەوە و دەنگ")
            KCard {
                Label("وەرگێڕانی کوردی")
                Quran.TRANSLATIONS.forEach { (k, name) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { Prefs.translation = k }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = Prefs.translation == k, onClick = { Prefs.translation = k })
                        Text(name)
                    }
                }
                SwitchRow(Icons.Rounded.Translate, "پیشاندانی وەرگێڕان", Prefs.showTranslation) { Prefs.showTranslation = it }
                Label("قەبارەی فۆنتی قورئان: ${Ku.num(Prefs.arabicSize)}")
                Slider(value = Prefs.arabicSize.toFloat(), onValueChange = { Prefs.arabicSize = it.toInt() }, valueRange = 18f..48f)
                Text("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", fontFamily = QuranFont, fontSize = Prefs.arabicSize.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Label("قەبارەی فۆنتی وەرگێڕان: ${Ku.num(Prefs.transSize)}")
                Slider(value = Prefs.transSize.toFloat(), onValueChange = { Prefs.transSize = it.toInt() }, valueRange = 12f..26f)
                ActionRow(Icons.Rounded.RecordVoiceOver, "قورئانخوێن", AyahPlayer.RECITERS[Prefs.reciter] ?: "") { reciterDialog = true }
                Label("خێرایی خوێندنەوە")
                ChipRow(listOf("٠.٧٥×" to 75, "ئاسایی" to 100, "١.٢٥×" to 125, "١.٥×" to 150), (Prefs.audioSpeed * 100).toInt()) { AyahPlayer.setSpeed(it / 100f) }
                SwitchRow(Icons.Rounded.Repeat, "بەردەوامبوون بۆ سورەتی دواتر", Prefs.continuousPlay) { Prefs.continuousPlay = it }
                Text("دەنگە گوێلێگیراوەکان پاشەکەوت دەبن و جاری دواتر بێ ئینتەرنێت کار دەکەن.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // ---------- Prayer ----------
            SectionTitle("کاتەکانی بانگ")
            KCard {
                ActionRow(Icons.Rounded.LocationOn, "شار / شوێن", Prefs.city) { cityDialog = true }
                SwitchRow(Icons.Rounded.Verified, "خشتەی فەرمیی کوردستان (وەک مزگەوتەکان)", Prefs.useOfficial) { Prefs.useOfficial = it; Scheduler.scheduleAll(ctx) }
                Text(PrayerTimes.officialSource() ?: "شوێنەکەت دوورە لە کوردستان — کاتەکان هەژمار دەکرێن", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                ActionRow(Icons.Rounded.Calculate, "ڕێگای هەژمارکردن (بۆ دەرەوەی کوردستان)", PrayerTimes.METHODS.getOrElse(Prefs.method) { PrayerTimes.METHODS[0] }.name) { methodDialog = true }
                SwitchRow(Icons.Rounded.WbSunny, "عەسری حەنەفی (سێبەر دوو هێندە)", Prefs.asrHanafi) { Prefs.asrHanafi = it; Scheduler.scheduleAll(ctx) }
                Label("ڕێکخستنی کاتەکان بە خولەک")
                val adj = Prefs.adjustArr()
                PrayerTimes.NAMES.forEachIndexed { i, n ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(n, Modifier.weight(1f))
                        IconButton(onClick = { Prefs.setAdjust(i, adj[i] - 1); Scheduler.scheduleAll(ctx) }) { Icon(Icons.Rounded.Remove, null) }
                        Text((if (adj[i] > 0) "+" else "") + Ku.num(adj[i]), Modifier.width(36.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                        IconButton(onClick = { Prefs.setAdjust(i, adj[i] + 1); Scheduler.scheduleAll(ctx) }) { Icon(Icons.Rounded.Add, null) }
                    }
                }
            }

            // ---------- Reminders ----------
            SectionTitle("بیرخستنەوەکان")
            KCard {
                SwitchRow(Icons.Rounded.Notifications, "ئاگادارکردنەوەی کاتی بانگ", Prefs.notifPrayer) { Prefs.notifPrayer = it; Scheduler.scheduleAll(ctx) }
                TimeSwitchRow(Icons.Rounded.WbSunny, "زیکری بەیانیان", Prefs.notifMorning, Prefs.morningTime, { Prefs.notifMorning = it; Scheduler.scheduleAll(ctx) }) { pickTime(Prefs.morningTime) { Prefs.morningTime = it } }
                TimeSwitchRow(Icons.Rounded.WbTwilight, "زیکری ئێواران", Prefs.notifEvening, Prefs.eveningTime, { Prefs.notifEvening = it; Scheduler.scheduleAll(ctx) }) { pickTime(Prefs.eveningTime) { Prefs.eveningTime = it } }
                TimeSwitchRow(Icons.Rounded.NightsStay, "سورەتی مولک شەوان", Prefs.notifMulk, Prefs.mulkTime, { Prefs.notifMulk = it; Scheduler.scheduleAll(ctx) }) { pickTime(Prefs.mulkTime) { Prefs.mulkTime = it } }
                SwitchRow(Icons.Rounded.Bedtime, "زیکری خەوتن (نیو کاتژمێر دوای مولک)", Prefs.notifSleep) { Prefs.notifSleep = it; Scheduler.scheduleAll(ctx) }
                SwitchRow(Icons.Rounded.AutoAwesome, "سورەتی کەهف ڕۆژانی هەینی", Prefs.notifKahf) { Prefs.notifKahf = it; Scheduler.scheduleAll(ctx) }
                SwitchRow(Icons.Rounded.Restaurant, "ڕۆژووی سوننەت (دووشەممە، پێنجشەممە، بیض، عەرەفە...)", Prefs.notifFast) { Prefs.notifFast = it; Scheduler.scheduleAll(ctx) }
                TimeSwitchRow(Icons.AutoMirrored.Rounded.Send, "ئایەتی ڕۆژ", Prefs.notifAyah, Prefs.ayahTime, { Prefs.notifAyah = it; Scheduler.scheduleAll(ctx) }) { pickTime(Prefs.ayahTime) { Prefs.ayahTime = it } }
            }

            // ---------- Appearance ----------
            SectionTitle("ڕووکار")
            KCard {
                Label("ڕەنگی ڕووکار")
                Palettes.ALL.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { pal ->
                            val i = Palettes.ALL.indexOf(pal)
                            val sel = Prefs.palette == i
                            Column(
                                Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                    .border(if (sel) 2.dp else 1.dp, if (sel) pal.gold else MaterialTheme.colorScheme.outline, RoundedCornerShape(16.dp))
                                    .clickable { Prefs.palette = i }.padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(Modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(10.dp))
                                    .background(androidx.compose.ui.graphics.Brush.linearGradient(listOf(pal.primary, pal.deep, pal.night))),
                                    contentAlignment = Alignment.Center) {
                                    if (sel) Icon(Icons.Rounded.Check, null, tint = pal.gold)
                                    else Box(Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(pal.gold))
                                }
                                Text(pal.name, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp), maxLines = 1)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                Label("ڕووناکی")
                ChipRow(listOf("وەک سیستەم" to 0, "ڕووناک ☀️" to 1, "تاریک 🌙" to 2), Prefs.theme) { Prefs.theme = it }
            }

            // ---------- Backup ----------
            SectionTitle("پاشەکەوتکردن و گەڕاندنەوە")
            KCard {
                Text("هەموو زانیارییەکانت (شوێنی ختم، دڵخوازەکان، ڕێکخستن، حیفز...) وەک فایلێک پاشەکەوت بکە تا لە مۆبایلی نوێدا بیگەڕێنیتەوە.",
                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                    Button(onClick = { exportLauncher.launch("khatmi-asan-backup.json") }, Modifier.weight(1f)) { Text("پاشەکەوتکردن") }
                    OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/*", "*/*")) }, Modifier.weight(1f)) { Text("گەڕاندنەوە") }
                }
            }

            // ---------- About ----------
            SectionTitle("دەربارە")
            KCard {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("ختمی ئاسان", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = LocalExtra.current.gold)
                    val ver = remember { try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName } catch (e: Exception) { "" } }
                    Text("وەشانی ${Ku.str(ver ?: "")}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    Text("دروستکراوە لەلایەن گەشتیار یوسف و تیمی پرۆفیسۆر", textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { PermActions.tryStart(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/professorkurdish"))) }, shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF229ED9))) {
                        Icon(Icons.AutoMirrored.Rounded.Send, null); Spacer(Modifier.width(8.dp)); Text("کەناڵی تێلیگرام")
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("دەقی قورئان: مەجمەعی مەلیک فەهد (ڕیوایەتی حەفص) · وەرگێڕانەکان: بامۆکی و بورهان محەمەد ئەمین · دەنگ: everyayah.com",
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }

    if (posDialog) PositionDialog { posDialog = false }
    if (resetDialog) AlertDialog(
        onDismissRequest = { resetDialog = false },
        title = { Text("دەستپێکردنەوەی ختم") },
        text = { Text("شوێنی ختم دەگەڕێتەوە بۆ سورەتی فاتیحە. ژمارەی ختمە تەواوبووەکان دەمێنێتەوە.") },
        confirmButton = { TextButton(onClick = { Khatm.setPos(ctx, 0); Prefs.khatmStartDay = Prefs.today(); resetDialog = false }) { Text("بەڵێ") } },
        dismissButton = { TextButton(onClick = { resetDialog = false }) { Text("نەخێر") } }
    )
    if (reciterDialog) ListDialog("قورئانخوێن", AyahPlayer.RECITERS.entries.map { it.key to it.value }, Prefs.reciter, { Prefs.reciter = it }) { reciterDialog = false }
    if (methodDialog) ListDialog("ڕێگای هەژمارکردن", PrayerTimes.METHODS.mapIndexed { i, m -> i.toString() to m.name }, Prefs.method.toString(),
        { Prefs.method = it.toInt(); Scheduler.scheduleAll(ctx) }) { methodDialog = false }
    if (cityDialog) CityDialog { cityDialog = false }
}

@Composable
fun Label(t: String) {
    Text(t, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
}

@Composable
fun SwitchRow(icon: ImageVector, text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = LocalExtra.current.gold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Text(text, Modifier.weight(1f), fontSize = 15.sp)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun TimeSwitchRow(icon: ImageVector, text: String, checked: Boolean, time: Int, onChange: (Boolean) -> Unit, onTime: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = LocalExtra.current.gold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text, fontSize = 15.sp)
            Text("کات: ${Ku.time(time)} ✎", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, modifier = Modifier.clickable { onTime() })
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun ActionRow(icon: ImageVector, title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = LocalExtra.current.gold, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp)
            if (sub.isNotEmpty()) Text(sub, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(Icons.Rounded.ChevronLeft, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun PermRow(title: String, ok: Boolean, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(enabled = !ok, onClick = onClick).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline, null,
            tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
        Spacer(Modifier.width(12.dp))
        Text(title, Modifier.weight(1f))
        if (!ok) Text("چالاککردن", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
fun ListDialog(title: String, options: List<Pair<String, String>>, selected: String, onSelect: (String) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("داخستن") } },
        title = { Text(title) },
        text = {
            LazyColumn(Modifier.heightIn(max = 420.dp)) {
                items(options) { (k, v) ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { onSelect(k); onDismiss() }.padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        RadioButton(selected = k == selected, onClick = { onSelect(k); onDismiss() })
                        Text(v)
                    }
                }
            }
        }
    )
}

@Composable
fun PositionDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var surah by remember { mutableIntStateOf(Quran.surahOf(Prefs.position)) }
    var ayahText by remember { mutableStateOf(Quran.ayahOf(Prefs.position).toString()) }
    var pick by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("گۆڕینی شوێنی ختم") },
        text = {
            Column {
                OutlinedButton(onClick = { pick = !pick }, Modifier.fillMaxWidth()) { Text("${Ku.num(surah)}. سورەتی ${Quran.name(surah)}") }
                if (pick) LazyColumn(Modifier.heightIn(max = 260.dp)) {
                    items((1..114).toList()) { s ->
                        Text("${Ku.num(s)}. ${Quran.name(s)}", Modifier.fillMaxWidth().clickable { surah = s; ayahText = "1"; pick = false }.padding(10.dp))
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = ayahText, onValueChange = { ayahText = it.filter { c -> c.isDigit() }.take(3) },
                    label = { Text("ژمارەی ئایەت (١ - ${Ku.num(Quran.versesIn(surah))})") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val a = (Ku.parse(ayahText) ?: 1).coerceIn(1, Quran.versesIn(surah))
                Khatm.setPos(ctx, Quran.index(surah, a)); onDismiss()
            }) { Text("پاشەکەوت") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("پاشگەزبوونەوە") } }
    )
}
