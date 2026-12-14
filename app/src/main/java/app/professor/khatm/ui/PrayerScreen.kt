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

@Composable
fun PrayerScreen(nav: Nav) {
    val now by rememberNow()
    val ex = LocalExtra.current
    val times = PrayerTimes.todayMinutes(now.toLocalDate())
    val (np, at) = PrayerTimes.next(now)
    var cityDialog by remember { mutableStateOf(false) }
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
                }
            }
            Text("ڕێگای هەژمارکردن: ${PrayerTimes.METHODS.getOrElse(Prefs.method) { PrayerTimes.METHODS[0] }.name}" +
                    "\nدەتوانیت لە ڕێکخستنەکاندا کاتەکان بە خولەک ڕێک بخەیت بۆ ئەوەی لەگەڵ مزگەوتی ناوچەکەت یەک بگرێتەوە.",
                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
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
    val qibla = PrayerTimes.qibla().toFloat()
    val dialRot by animateFloatAsState(-heading, label = "d")
    var rel = (qibla - heading + 360) % 360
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
