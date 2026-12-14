package app.professor.khatm.ui

import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.audio.Adhan
import app.professor.khatm.audio.AdhanPlayback
import app.professor.khatm.data.*
import kotlinx.coroutines.delay
import java.time.LocalTime

/** Full-screen adhan screen: wakes the phone, shows over the lock screen while the adhan plays */
class AdhanActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        Prefs.init(this)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val prayer = intent?.getIntExtra("prayer", 0) ?: 0
        setContent { KhatmTheme(forceDark = true) { AdhanScreen(prayer) { stopAndClose() } } }
    }

    private fun stopAndClose() { AdhanPlayback.stop(this); finish() }

    // Volume buttons stop the adhan, like other adhan apps
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (keyCode == KeyEvent.KEYCODE_VOLUME_DOWN || keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (AdhanPlayback.active.value) { AdhanPlayback.stop(this); return true }
        }
        return super.onKeyDown(keyCode, event)
    }
}

@Composable
private fun AdhanScreen(prayer: Int, onClose: () -> Unit) {
    val active by AdhanPlayback.active
    val now = remember { LocalTime.now() }
    val p = prayer.coerceIn(0, 5)
    // auto close a while after the adhan ends
    LaunchedEffect(active) { if (!active) { delay(120_000); onClose() } }
    val pulse by rememberInfiniteTransition(label = "p").animateFloat(1f, 1.08f,
        infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "s")
    val spin by rememberInfiniteTransition(label = "r").animateFloat(0f, 360f,
        infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "r")

    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(K.Emerald, K.EmeraldDeep, K.EmeraldNight)))
            .islamicPattern(K.Gold.copy(alpha = 0.07f), 60.dp)
    ) {
        Column(
            Modifier.fillMaxSize().systemBarsPadding().padding(24.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(24.dp))
            Text(Dates.hijriText() + " · " + Dates.weekday(java.time.LocalDate.now()), color = K.Gold, fontSize = 14.sp)
            Text(Prefs.city, color = Color.White.copy(alpha = 0.7f), fontSize = 13.sp)
            Spacer(Modifier.height(30.dp))
            Box(Modifier.size(230.dp).scale(if (active) pulse else 1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.matchParentSize().graphicsLayer { rotationZ = spin }) {
                    val r = size.minDimension / 2
                    drawPath(starPath(size.width / 2, size.height / 2, r, 0.8f), K.Gold.copy(alpha = 0.18f))
                    drawPath(starPath(size.width / 2, size.height / 2, r, 0.8f), K.Gold, style = Stroke(2.dp.toPx()))
                    drawPath(starPath(size.width / 2, size.height / 2, r * 0.78f, 0.8f), K.Gold.copy(alpha = 0.5f), style = Stroke(1.dp.toPx()))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("اللَّهُ أَكْبَرُ", fontFamily = QuranFont, color = Color.White, fontSize = 30.sp)
                    Text(Ku.time(now.hour * 60 + now.minute), color = K.Gold, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(Modifier.height(26.dp))
            Text("کاتی نوێژی ${PrayerTimes.NAMES[p]}", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
            Text(if (active) "🔊 ${Adhan.VOICES[Adhan.voiceFor(p)] ?: ""}" else "بانگ تەواو بوو", color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp)
            Spacer(Modifier.height(26.dp))
            if (active) {
                Button(onClick = { AdhanPlayback.stop(onCloseContext = true) }, Modifier.fillMaxWidth().height(58.dp), shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
                    Icon(Icons.Rounded.VolumeOff, null); Spacer(Modifier.width(8.dp)); Text("وەستاندنی بانگ", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                Text("دەتوانیت دوگمەی دەنگ (ڤۆلیوم)یش دابگریت", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(20.dp))
            // dua after adhan
            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Color.White.copy(alpha = 0.07f))
                .border(1.dp, K.Gold.copy(alpha = 0.3f), RoundedCornerShape(22.dp)).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text("دوعای دوای بانگ", color = K.Gold, fontWeight = FontWeight.Bold)
                Text("اللَّهُمَّ رَبَّ هَٰذِهِ الدَّعْوَةِ التَّامَّةِ، وَالصَّلَاةِ الْقَائِمَةِ، آتِ مُحَمَّدًا الْوَسِيلَةَ وَالْفَضِيلَةَ، وَابْعَثْهُ مَقَامًا مَحْمُودًا الَّذِي وَعَدْتَهُ",
                    fontFamily = QuranFont, color = Color.White, fontSize = 20.sp, lineHeight = 38.sp, textAlign = TextAlign.Center)
                Text("هەرکەس دوای بانگ ئەمە بڵێت، شەفاعەتی پێغەمبەری ﷺ بۆ حەڵاڵ دەبێت. (بوخاری)", color = Color.White.copy(alpha = 0.7f),
                    fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp))
            }
            Spacer(Modifier.height(16.dp))
            OutlinedButton(onClick = onClose, Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))) {
                Text("داخستن", color = Color.White)
            }
        }
    }
}
