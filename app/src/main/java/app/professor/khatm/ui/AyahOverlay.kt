package app.professor.khatm.ui

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import app.professor.khatm.R
import app.professor.khatm.audio.AyahPlayer
import app.professor.khatm.data.*

/** Floating ayah card drawn over other apps (after the phone is unlocked). No activity launch needed. */
object AyahOverlay {
    private var view: android.view.View? = null
    private var owner: Owner? = null
    val visible get() = view != null

    private class Owner : SavedStateRegistryOwner {
        private val reg = LifecycleRegistry(this)
        private val ctl = SavedStateRegistryController.create(this)
        override val lifecycle: Lifecycle get() = reg
        override val savedStateRegistry: SavedStateRegistry get() = ctl.savedStateRegistry
        init { ctl.performRestore(null); reg.currentState = Lifecycle.State.RESUMED }
        fun destroy() { reg.currentState = Lifecycle.State.DESTROYED }
    }

    fun show(ctx: Context): Boolean {
        if (view != null) return true
        if (!android.provider.Settings.canDrawOverlays(ctx)) return false
        val app = ctx.applicationContext
        val wm = app.getSystemService(WindowManager::class.java)
        val themed = android.view.ContextThemeWrapper(app, R.style.AppTheme)
        val o = Owner()
        val v = object : android.widget.FrameLayout(themed) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) { hide(app); return true }
                return super.dispatchKeyEvent(event)
            }
        }
        v.setViewTreeLifecycleOwner(o)
        v.setViewTreeSavedStateRegistryOwner(o)
        val cv = ComposeView(themed)
        v.addView(cv, android.widget.FrameLayout.LayoutParams(-1, -1))
        cv.setContent { KhatmTheme(forceDark = true) { if (Prefs.lockMode == 1) HifzLockCard(onClose = { hide(app) }, fullScreen = false) else OverlayCard(onClose = { hide(app) }, onOpenFull = {
            hide(app)
            try { app.startActivity(Intent(app, AyahLockActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) {}
        }) } }
        val type = if (Build.VERSION.SDK_INT >= 26) WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT, type,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.CENTER; windowAnimations = android.R.style.Animation_Dialog }
        return try { wm.addView(v, lp); view = v; owner = o; true } catch (e: Exception) { o.destroy(); false }
    }

    fun hide(ctx: Context) {
        val v = view ?: return
        AyahPlayer.stop()
        try { ctx.applicationContext.getSystemService(WindowManager::class.java).removeView(v) } catch (_: Exception) {}
        owner?.destroy(); view = null; owner = null
    }
}

@Composable
private fun OverlayCard(onClose: () -> Unit, onOpenFull: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val conf = LocalConfiguration.current
    val ar = remember { Quran.ar(ctx) }
    val tr = remember { Quran.tr(ctx) }
    var pos by remember { mutableIntStateOf(Prefs.position) }
    val n = Prefs.ayahsPerShow
    val to = (pos + n - 1).coerceAtMost(Quran.TOTAL - 1)
    val playing by AyahPlayer.playing
    val current by AyahPlayer.current
    var shown by remember { mutableStateOf(false) }
    var showTr by remember(pos) { mutableStateOf(Prefs.popupHide == 0) }
    LaunchedEffect(Unit) { shown = true }

    var showTaf by remember { mutableStateOf(Prefs.lockTafsir) }
    fun go(dir: Int) { AyahPlayer.stop(); pos = lockStep(pos, dir) }

    fun read(close: Boolean) {
        val done = lockMarkRead(ctx, to)
        AyahPlayer.stop()
        if (close || done) onClose() else pos = Prefs.position
    }

    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { onClose() },
        contentAlignment = Alignment.Center
    ) {
        AnimatedVisibility(shown, enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.9f, animationSpec = tween(260))) {
            Box(Modifier.padding(horizontal = 16.dp, vertical = 40.dp)) {
                Column(
                    Modifier.padding(top = 30.dp).fillMaxWidth().heightIn(max = (conf.screenHeightDp * 0.78f).dp)
                        .shadow(24.dp, RoundedCornerShape(30.dp))
                        .clip(RoundedCornerShape(30.dp))
                        .background(Brush.verticalGradient(listOf(K.Emerald, K.EmeraldDeep, K.EmeraldNight)))
                        .islamicPattern(K.Gold.copy(alpha = 0.07f), 46.dp)
                        .border(1.5.dp, K.Gold.copy(alpha = 0.8f), RoundedCornerShape(30.dp))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                        .ayahSwipe(pos, onNext = { go(1) }, onPrev = { go(-1) })
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        val isPlaying = playing && current in pos..to
                        IconButton(onClick = { AyahPlayer.toggle(ctx, pos, to) }, Modifier.clip(CircleShape).background(K.Gold)) {
                            Icon(if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, null, tint = K.EmeraldNight)
                        }
                        Spacer(Modifier.weight(1f))
                        IconButton(onClick = onClose, Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.1f))) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White)
                        }
                    }
                    Text("سُورَةُ ${Quran.name(Quran.surahOf(pos))}", fontFamily = QuranFont, color = K.Gold, fontSize = 22.sp)
                    Text("ئایەتی ${Ku.num(Quran.ayahOf(pos))} · جوزئی ${Ku.num(Quran.juzOf(pos))} · لاپەڕە ${Ku.num(Quran.pageOf(pos))}",
                        color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                    Spacer(Modifier.height(8.dp))
                    Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (Quran.ayahOf(pos) == 1 && Quran.surahOf(pos) != 1 && Quran.surahOf(pos) != 9)
                            Text("بِسۡمِ ٱللَّهِ ٱلرَّحۡمَٰنِ ٱلرَّحِيمِ", fontFamily = QuranFont, color = Color.White.copy(alpha = 0.85f), fontSize = 20.sp)
                        HiddenAyah(ayatText(ar, pos, to), Prefs.popupHide, Color.White, (Prefs.arabicSize + 2).sp, center = true, key = pos)
                        if (Prefs.showTranslation && !showTr) TextButton(onClick = { showTr = true }) { Text("پیشاندانی وەرگێڕان", color = K.Gold, fontSize = 12.sp) }
                        if (Prefs.showTranslation && showTr) {
                            Spacer(Modifier.height(8.dp)); GoldDivider(Modifier.padding(horizontal = 40.dp), K.Gold); Spacer(Modifier.height(8.dp))
                            Text((pos..to).joinToString("\n") { tr[it] }, color = Color(0xFFF1E9D2), textAlign = TextAlign.Center,
                                fontSize = Prefs.transSize.sp, lineHeight = (Prefs.transSize * 1.7f).sp)
                        }
                        if (showTaf) InlineTafsir(pos, to)
                    }
                    Spacer(Modifier.height(6.dp))
                    AyahNavRow(pos, onNext = { go(1) }, onPrev = { go(-1) }, tafsirOn = showTaf) { showTaf = !showTaf; Prefs.lockTafsir = showTaf }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = onClose, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))) { Text("دواتر", color = Color.White) }
                        Button(onClick = { read(true) }, Modifier.weight(1f).height(48.dp), shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = K.Gold, contentColor = K.EmeraldNight)) {
                            Icon(Icons.Rounded.Check, null); Spacer(Modifier.width(6.dp)); Text("خوێندمەوە", fontWeight = FontWeight.Bold)
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { read(false) }) { Text("ئایەتی دواتر ‹", color = K.Gold, fontSize = 13.sp) }
                        TextButton(onClick = onOpenFull) { Text("تەفسیر و زیاتر", color = Color.White.copy(alpha = 0.8f), fontSize = 13.sp) }
                    }
                    val pct = Prefs.position.toFloat() / Quran.TOTAL
                    LinearProgressIndicator(progress = { pct }, Modifier.fillMaxWidth().height(5.dp).clip(CircleShape), color = K.Gold, trackColor = Color.White.copy(alpha = 0.14f))
                }
                Box(Modifier.align(Alignment.TopCenter)) { Medallion(Quran.ayahOf(pos), 64.dp) }
            }
        }
    }
}
