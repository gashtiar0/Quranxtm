package app.professor.khatm.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.*
import app.professor.khatm.service.Scheduler
import java.time.Duration
import kotlinx.coroutines.launch

@Composable
fun PrayerScreen(nav: Nav) {
    val now by rememberNow()
    val ex = LocalExtra.current
    val times = PrayerTimes.todayMinutes(now.toLocalDate())
    val (np, at) = PrayerTimes.next(now)
    var cityDialog by remember { mutableStateOf(false) }
    var tableDialog by remember { mutableStateOf(false) }
    val icons = listOf(Icons.Rounded.NightsStay, Icons.Rounded.WbTwilight, Icons.Rounded.WbSunny, Icons.Rounded.LightMode, Icons.Rounded.WbTwilight, Icons.Rounded.Bedtime)

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        HeaderBox {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("کاتەکانی بانگ", color = K.Gold, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.clickable { cityDialog = true }, verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text(" ${Prefs.city}", color = Color.White, fontSize = 14.sp)
                        Icon(Icons.Rounded.ExpandMore, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(Dates.hijriText(now.toLocalDate()), color = Color.White, fontSize = 13.sp)
                    Text(Dates.gregText(now.toLocalDate()), color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                }
            }
            Spacer(Modifier.height(18.dp))
            val mins = Duration.between(now, at).toMinutes().toInt().coerceAtLeast(0)
            Text("نوێژی ${PrayerTimes.NAMES[np]}", color = Color.White, fontSize = 18.sp, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text(Ku.time(at.hour * 60 + at.minute), color = K.Gold, fontSize = 40.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Text("ماوە: ${Ku.duration(mins)}", color = Color.White.copy(alpha = 0.8f), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            Spacer(Modifier.height(8.dp))
        }
        Column(Modifier.padding(16.dp)) {
            times.forEachIndexed { i, m ->
                val isNext = i == np
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp))
                        .background(if (isNext) Brush.horizontalGradient(listOf(K.Emerald, K.EmeraldDeep)) else Brush.horizontalGradient(listOf(ex.card, ex.card)))
                        .border(1.dp, if (isNext) K.Gold else ex.gold.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(icons[i], null, tint = if (isNext) K.Gold else ex.gold)
                    Spacer(Modifier.width(12.dp))
                    Text(PrayerTimes.NAMES[i], Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 16.sp,
                        color = if (isNext) Color.White else MaterialTheme.colorScheme.onSurface)
                    Text(Ku.time(m), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = if (isNext) K.Gold else MaterialTheme.colorScheme.onSurface)
                    val k = PrayerTimes.PRAYER_IDX.indexOf(i)
                    if (k >= 0) {
                        val done = (Prefs.prayedBits() shr k) and 1 == 1
                        val passed = now.hour * 60 + now.minute >= m
                        Spacer(Modifier.width(10.dp))
                        Icon(if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked, "کردم",
                            tint = if (done) OkGreen else (if (isNext) Color.White else MaterialTheme.colorScheme.onSurfaceVariant).copy(alpha = if (passed) 1f else 0.35f),
                            modifier = Modifier.size(28.dp).clip(CircleShape).clickable { Prefs.togglePrayed(k) })
                    }
                }
            }
            Text("سەرچاوە: ${PrayerTimes.officialSource() ?: PrayerTimes.METHODS.getOrElse(Prefs.method) { PrayerTimes.METHODS[0] }.name}" +
                    "\nدەتوانیت لە ڕێکخستنەکاندا کاتەکان بە خولەک ڕێک بخەیت بۆ ئەوەی لەگەڵ مزگەوتی ناوچەکەت یەک بگرێتەوە.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            run {
                val f2 = PrayerTimes.todayMinutes(now.toLocalDate().plusDays(1))[0] + 1440
                val night = f2 - times[4]
                val extra = listOf(
                    Triple("چێشتەنگاو (ضحى)", (times[1] + 20) % 1440, Icons.Rounded.WbSunny),
                    Triple("نیوەی شەو", (times[4] + night / 2) % 1440, Icons.Rounded.NightsStay),
                    Triple("سێیەکی کۆتایی شەو (قیام)", (times[4] + night * 2 / 3) % 1440, Icons.Rounded.Bedtime),
                )
                Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    extra.forEach { (t, m, ic) ->
                        Column(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(ex.soft).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(ic, null, tint = ex.gold, modifier = Modifier.size(18.dp))
                            Text(t, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 2)
                            Text(Ku.time(m), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { tableDialog = true }, Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.CalendarMonth, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("خشتەی مانگ")
                }
                OutlinedButton(onClick = { cityDialog = true }, Modifier.weight(1f), shape = RoundedCornerShape(14.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, Modifier.size(18.dp)); Spacer(Modifier.width(6.dp)); Text("گۆڕینی شار")
                }
            }

            // ---- weekly tracker ----
            SectionTitle("بەدواداچوونی نوێژەکانم")
            KCard {
                val today = Prefs.today()
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    (6 downTo 0).forEach { back ->
                        val d = today - back
                        val bits = Prefs.prayedBits(d)
                        val cnt = Integer.bitCount(bits and 31)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            ProgressRing(cnt / 5f, Modifier.size(38.dp), 4.dp, ex.soft, if (cnt == 5) OkGreen else ex.gold) {
                                Text(Ku.num(cnt), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            Text(Dates.weekday(java.time.LocalDate.ofEpochDay(d)).take(4), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Text("کرتە لەسەر ✓ ی تەنیشت هەر نوێژێک بکە کاتێک کردت", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
            }

            // ---- qada ----
            SectionTitle("نوێژە قەزاکان")
            KCard {
                val q = Prefs.qadaArr()
                PrayerTimes.PRAYER_IDX.forEachIndexed { k, idx ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(PrayerTimes.NAMES[idx], Modifier.weight(1f))
                        IconButton(onClick = { Prefs.setQada(k, q[k] - 1) }) { Icon(Icons.Rounded.Remove, null) }
                        Text(Ku.num(q[k]), Modifier.width(44.dp), textAlign = TextAlign.Center, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        IconButton(onClick = { Prefs.setQada(k, q[k] + 1) }) { Icon(Icons.Rounded.Add, null) }
                    }
                }
                Text("کۆی قەزا: ${Ku.num(q.sum())} نوێژ — هەر کاتێک قەزایەکت کردەوە یەکێکی کەم بکەرەوە", fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

            // ---- adhan ----
            SectionTitle("بانگ")
            AdhanCard()

            SectionTitle("ئاراستەی قیبلە")
            KCard(onClick = { nav.push(Screen.Qibla) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    RoundIcon(Icons.Rounded.Explore, MaterialTheme.colorScheme.primary, Color.White)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("قیبلەنما", fontWeight = FontWeight.Bold)
                        Text("${Ku.num(PrayerTimes.qibla().toInt())}° لە باکوورەوە · ${Ku.num(PrayerTimes.distanceToKaabaKm())} کم بۆ مەککە",
                            fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Rounded.ChevronLeft, null)
                }
            }
            Spacer(Modifier.height(20.dp))
        }
    }
    if (cityDialog) CityDialog { cityDialog = false }
    if (tableDialog) TimetableDialog { tableDialog = false }
}

@Composable
fun TimetableDialog(onDismiss: () -> Unit) {
    val start = java.time.LocalDate.now()
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("داخستن") } },
        title = { Text("کاتەکانی بانگ — ${Prefs.city}") },
        text = {
            LazyColumn(Modifier.heightIn(max = 480.dp)) {
                item {
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("ڕۆژ", Modifier.weight(1.3f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        PrayerTimes.PRAYER_IDX.forEach { Text(PrayerTimes.NAMES[it], Modifier.weight(1f), fontSize = 10.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center) }
                    }
                }
                items((0 until 30).toList()) { k ->
                    val d = start.plusDays(k.toLong())
                    val t = PrayerTimes.todayMinutes(d)
                    Row(Modifier.fillMaxWidth().background(if (k % 2 == 0) LocalExtra.current.soft else Color.Transparent).padding(vertical = 6.dp)) {
                        Text("${Ku.num(d.dayOfMonth)}/${Ku.num(d.monthValue)}", Modifier.weight(1.3f), fontSize = 11.sp)
                        PrayerTimes.PRAYER_IDX.forEach { i ->
                            Text(Ku.str("%d:%02d".format(java.util.Locale.US, (t[i] / 60).let { h -> if (h % 12 == 0) 12 else h % 12 }, t[i] % 60)),
                                Modifier.weight(1f), fontSize = 11.sp, textAlign = TextAlign.Center)
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun AdhanCard() {
    val ctx = LocalContext.current
    var voiceDialog by remember { mutableStateOf(false) }
    var fajrDialog by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.takePersistableUriPermission(uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            Prefs.customAdhan = uri.toString()
            Prefs.adhanVoice = app.professor.khatm.audio.Adhan.CUSTOM
        }
    }
    fun select(name: String, fajr: Boolean) {
        if (fajr) Prefs.fajrVoice = name else Prefs.adhanVoice = name
        if (name == app.professor.khatm.audio.Adhan.CUSTOM) {
            if (Prefs.customAdhan.isEmpty()) pick.launch(arrayOf("audio/*"))
            return
        }
        status = "دابەزاندنی دەنگی بانگ..."
        scope.launch {
            val ok = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.professor.khatm.audio.Adhan.download(ctx, name) }
            status = if (ok) "✓ دەنگەکە ئامادەیە (بێ ئینتەرنێتیش کار دەکات)" else "دابەزاندن سەرنەکەوت — ئینتەرنێت بپشکنە"
        }
    }
    KCard {
        SwitchRow(Icons.Rounded.Campaign, "لێدانی بانگ لە کاتی نوێژدا", Prefs.adhanEnabled) {
            Prefs.adhanEnabled = it
            if (it) { select(Prefs.adhanVoice, false); select(Prefs.fajrVoice, true) }
            Scheduler.scheduleAll(ctx)
        }
        ActionRow(Icons.Rounded.RecordVoiceOver, "بانگبێژ", app.professor.khatm.audio.Adhan.VOICES[Prefs.adhanVoice] ?: "") { voiceDialog = true }
        ActionRow(Icons.Rounded.WbTwilight, "بانگی بەیانی", app.professor.khatm.audio.Adhan.VOICES[Prefs.fajrVoice] ?: "") { fajrDialog = true }
        Label("بانگ بۆ کام نوێژانە؟")
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            PrayerTimes.PRAYER_IDX.forEachIndexed { k, idx ->
                FilterChip(selected = Prefs.adhanOn(k), onClick = { Prefs.setAdhanOn(k, !Prefs.adhanOn(k)) }, label = { Text(PrayerTimes.NAMES[idx]) })
            }
        }
        Label("قەبارەی دەنگ: ${Ku.num(Prefs.adhanVolume)}٪")
        Slider(value = Prefs.adhanVolume.toFloat(), onValueChange = { Prefs.adhanVolume = it.toInt() }, valueRange = 10f..100f)
        SwitchRow(Icons.Rounded.VolumeUp, "بەهێزکردنی دەنگ (بۆ بانگە نزمەکان)", Prefs.adhanBoost) { Prefs.adhanBoost = it }
        Text("بانگ بە دەنگی ئالارمی مۆبایلەکە لێدەدرێت؛ لە کاتی بانگدا بەرز دەکرێتەوە و دواتر دەگەڕێتەوە.", fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { app.professor.khatm.audio.Adhan.preview(ctx, Prefs.adhanVoice) }, Modifier.weight(1f)) {
                Icon(Icons.Rounded.PlayArrow, null); Text("گوێگرتن")
            }
            OutlinedButton(onClick = { app.professor.khatm.audio.Adhan.stop(ctx) }, Modifier.weight(1f)) {
                Icon(Icons.Rounded.Stop, null); Text("وەستاندن")
            }
        }
        Button(onClick = { app.professor.khatm.audio.AdhanPlayback.start(ctx, PrayerTimes.next().first, null) },
            Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
            Icon(Icons.Rounded.Campaign, null); Spacer(Modifier.width(6.dp)); Text("تاقیکردنەوەی بانگ ئێستا (لەگەڵ شاشەی بانگ)", fontWeight = FontWeight.Bold)
        }
        Button(onClick = {
            Scheduler.test(ctx, 60)
            android.widget.Toast.makeText(ctx, "دوای ١ خولەک بانگ لێدەدرێت — مۆبایلەکە قفڵ بکە و چاوەڕێ بکە", android.widget.Toast.LENGTH_LONG).show()
        }, Modifier.fillMaxWidth()) { Icon(Icons.Rounded.Alarm, null); Spacer(Modifier.width(6.dp)); Text("تاقیکردنەوەی بانگ دوای ١ خولەک") }
        TextButton(onClick = { pick.launch(arrayOf("audio/*")) }, Modifier.fillMaxWidth()) { Text("📁 هەڵبژاردنی دەنگی بانگ لە مۆبایلەکەت") }
        status?.let { Text(it, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary) }
    }
    if (voiceDialog) ListDialog("بانگبێژ", app.professor.khatm.audio.Adhan.VOICES.entries.map { it.key to it.value }, Prefs.adhanVoice, { select(it, false) }) { voiceDialog = false }
    if (fajrDialog) ListDialog("بانگی بەیانی", app.professor.khatm.audio.Adhan.VOICES.entries.map { it.key to it.value }, Prefs.fajrVoice, { select(it, true) }) { fajrDialog = false }
}

@SuppressLint("MissingPermission")
fun fetchLocation(ctx: Context, onDone: (Boolean) -> Unit) {
    val lm = ctx.getSystemService(LocationManager::class.java)
    fun apply(l: Location?) : Boolean {
        if (l == null) return false
        Prefs.lat = l.latitude.toFloat(); Prefs.lng = l.longitude.toFloat(); Prefs.city = "شوێنی من"
        Scheduler.scheduleAll(ctx); return true
    }
    try {
        val best = lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
        if (apply(best)) { onDone(true); return }
        if (Build.VERSION.SDK_INT >= 30) {
            val prov = if (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) LocationManager.NETWORK_PROVIDER else LocationManager.GPS_PROVIDER
            lm.getCurrentLocation(prov, null, ctx.mainExecutor) { onDone(apply(it)) }
        } else {
            @Suppress("DEPRECATION")
            lm.requestSingleUpdate(LocationManager.NETWORK_PROVIDER, { onDone(apply(it)) }, ctx.mainLooper)
        }
    } catch (e: Exception) { onDone(false) }
}

@Composable
fun CityDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    var loading by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
        if (res.values.any { it }) {
            loading = true
            fetchLocation(ctx) { ok ->
                loading = false
                Toast.makeText(ctx, if (ok) "شوێنەکەت دیاری کرا" else "نەتوانرا شوێن بدۆزرێتەوە، GPS هەڵبکە", Toast.LENGTH_SHORT).show()
                if (ok) onDismiss()
            }
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("داخستن") } },
        title = { Text("هەڵبژاردنی شار") },
        text = {
            Column {
                Button(onClick = { launcher.launch(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    if (loading) CircularProgressIndicator(Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    else Icon(Icons.Rounded.MyLocation, null)
                    Spacer(Modifier.width(8.dp)); Text("دۆزینەوەی شوێنم بە GPS")
                }
                Spacer(Modifier.height(8.dp))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(PrayerTimes.CITIES) { c ->
                        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                            Prefs.lat = c.lat; Prefs.lng = c.lng; Prefs.city = c.name; Scheduler.scheduleAll(ctx); onDismiss()
                        }.padding(vertical = 12.dp, horizontal = 8.dp)) {
                            Text(c.name, Modifier.weight(1f))
                            if (Prefs.city == c.name) Icon(Icons.Rounded.Check, null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    )
}

@Composable
fun QiblaScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val ex = LocalExtra.current
    var heading by remember { mutableFloatStateOf(0f) }
    var hasSensor by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        val sm = ctx.getSystemService(SensorManager::class.java)
        val sensor = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val rot = FloatArray(9); val ori = FloatArray(3)
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(rot, e.values)
                SensorManager.getOrientation(rot, ori)
                val deg = ((Math.toDegrees(ori[0].toDouble()) + 360) % 360).toFloat()
                // low-pass
                var diff = deg - heading
                if (diff > 180) diff -= 360; if (diff < -180) diff += 360
                heading = (heading + diff * 0.15f + 360) % 360
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        if (sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI) else hasSensor = false
        onDispose { sm.unregisterListener(l) }
    }
    val decl = remember {
        android.hardware.GeomagneticField(Prefs.lat, Prefs.lng, 800f, System.currentTimeMillis()).declination
    }
    val trueHeading = (heading + decl + 360) % 360
    val qibla = PrayerTimes.qibla().toFloat()
    // unwrap so the dial never spins the long way round
    var unwrapped by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(trueHeading) {
        val target = -trueHeading
        var diff = (target - unwrapped) % 360f
        if (diff > 180f) diff -= 360f; if (diff < -180f) diff += 360f
        unwrapped += diff
    }
    val dialRot by animateFloatAsState(unwrapped, label = "d")
    var rel = (qibla - trueHeading + 360) % 360
    if (rel > 180) rel -= 360
    val aligned = kotlin.math.abs(rel) < 4f
    LaunchedEffect(aligned) { if (aligned) vibrate(ctx, 60) }

    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("قیبلەنما", onBack)
        Column(Modifier.fillMaxSize().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(if (aligned) "✓ ڕووت لە قیبلەیە" else "مۆبایلەکە بسوڕێنە تا تیرەکە دەکەوێتە سەرەوە",
                color = if (aligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Spacer(Modifier.height(24.dp))
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().rotate(dialRot)) {
                    val r = size.minDimension / 2
                    val c = Offset(size.width / 2, size.height / 2)
                    drawCircle(Brush.radialGradient(listOf(Color(0xFF13775A), K.EmeraldDeep)), r)
                    drawCircle(K.Gold, r - 4f, style = Stroke(3f))
                    for (d in 0 until 360 step 15) {
                        rotate(d.toFloat(), c) {
                            val len = if (d % 90 == 0) 26f else 12f
                            drawLine(K.Gold.copy(alpha = if (d % 90 == 0) 1f else 0.5f), Offset(c.x, 10f), Offset(c.x, 10f + len), strokeWidth = if (d % 90 == 0) 4f else 2f)
                        }
                    }
                    // North marker
                    drawPath(Path().apply { moveTo(c.x, 44f); lineTo(c.x - 10f, 64f); lineTo(c.x + 10f, 64f); close() }, Color(0xFFE5484D))
                    // Qibla needle
                    rotate(qibla, c) {
                        val p = Path().apply {
                            moveTo(c.x, 40f); lineTo(c.x - 22f, c.y); lineTo(c.x + 22f, c.y); close()
                        }
                        drawPath(p, K.Gold)
                        drawCircle(K.Gold, 18f, Offset(c.x, 34f))
                        drawCircle(Color(0xFF111111), 10f, Offset(c.x, 34f))
                    }
                    drawCircle(Color.White, 10f, c)
                }
            }
            Spacer(Modifier.height(24.dp))
            Text("ئاراستەی قیبلە: ${Ku.num(qibla.toInt())}° لە باکوورەوە", fontWeight = FontWeight.Bold)
            Text("دووری بۆ کەعبە: ${Ku.num(PrayerTimes.distanceToKaabaKm())} کیلۆمەتر · ${Prefs.city}", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
            if (!hasSensor) Text("ئەم مۆبایلە قیبلەنمای تێدا نییە", color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
            Text("بۆ ووردی زیاتر، مۆبایلەکە بە شێوەی هەشت (8) بجووڵێنە و دووری بخەرەوە لە ئاسن.", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
