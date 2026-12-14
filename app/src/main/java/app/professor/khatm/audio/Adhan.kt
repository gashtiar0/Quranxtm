package app.professor.khatm.audio

import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.professor.khatm.R
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.PrayerTimes
import app.professor.khatm.service.Notifs
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object Adhan {
    const val CUSTOM = "custom"
    private const val BASE = "https://raw.githubusercontent.com/abodehq/Athan-MP3/master/Sounds/"

    /** file name -> display name */
    val VOICES = linkedMapOf(
        "Athan Makkah.mp3" to "ئەزانی حەرەمی مەککە",
        "Athan Nasser Alqatami.mp3" to "ناصر قەطامی",
        "Athan Mishary Alafasi.mp3" to "مشاری عەفاسی",
        "Athan Mohammad Almenshawy.mp3" to "محەمەد صدیق مینشاوی",
        "Athan Abed Albase6.mp3" to "عەبدولباسط عەبدولصەمەد",
        "Athan Mohammad Ref3at.mp3" to "محەمەد ڕیفعەت",
        "Athan Mansoor Az-Zahrani.mp3" to "مەنصوور زەهرانی",
        "Athan Majed Al-hamathani.mp3" to "ماجید حەمەزانی",
        "Athan Ibrahim Al-Arkani.mp3" to "ئیبراهیم ئەرکانی",
        "Athan Hamad Deghreri.mp3" to "حەمەد دەغریری",
        "Athan Hamdan Almalki.mp3" to "حەمدان مالیکی",
        "Athan Suhaib Khatba.mp3" to "صوهەیب خەطبە",
        "Athan Ahmad Nuyne3.mp3" to "ئەحمەد نوعەینەع",
        "Athan Al-fajer - Malek chebae.mp3" to "ئەزانی بەیانی — مالیک شیبە",
        CUSTOM to "دەنگی تایبەتی خۆم (فایل لە مۆبایل)",
    )

    fun file(ctx: Context, name: String) = File(File(ctx.filesDir, "adhan").apply { mkdirs() }, name)
    fun isReady(ctx: Context, name: String) = name == CUSTOM && Prefs.customAdhan.isNotEmpty() || (name != CUSTOM && file(ctx, name).length() > 10_000)
    fun url(name: String) = BASE + Uri.encode(name)

    /** Blocking download; call from a background thread */
    fun download(ctx: Context, name: String): Boolean {
        if (name == CUSTOM) return Prefs.customAdhan.isNotEmpty()
        val out = file(ctx, name)
        if (out.length() > 10_000) return true
        return try {
            val c = URL(url(name)).openConnection() as HttpURLConnection
            c.connectTimeout = 15000; c.readTimeout = 30000
            val tmp = File(out.path + ".part")
            c.inputStream.use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
            tmp.renameTo(out); out.length() > 10_000
        } catch (e: Exception) { false }
    }

    fun voiceFor(prayer: Int) = if (prayer == 0) Prefs.fajrVoice else Prefs.adhanVoice

    /** Source to play: local file, custom uri, or remote url as fallback */
    fun source(ctx: Context, name: String): Uri? = when {
        name == CUSTOM -> Prefs.customAdhan.takeIf { it.isNotEmpty() }?.let { Uri.parse(it) }
        file(ctx, name).length() > 10_000 -> Uri.fromFile(file(ctx, name))
        else -> Uri.parse(url(name))
    }

    /** Returns true if playback was started by some route */
    fun play(ctx: Context, prayer: Int): Boolean {
        // 1) the khatm foreground service is already running -> play inside it (always allowed)
        if (app.professor.khatm.service.KhatmService.running) {
            try {
                ctx.startService(Intent(ctx, app.professor.khatm.service.KhatmService::class.java)
                    .setAction(app.professor.khatm.service.KhatmService.ACTION_ADHAN).putExtra("prayer", prayer))
                return true
            } catch (_: Exception) {}
        }
        // 2) own media foreground service (allowed right after an exact alarm)
        return try {
            ContextCompat.startForegroundService(ctx, Intent(ctx, AdhanService::class.java).putExtra("prayer", prayer)); true
        } catch (_: Exception) { false }
    }

    fun preview(ctx: Context, name: String) { AdhanPlayback.start(ctx, -1, name) }

    fun stop(ctx: Context) { AdhanPlayback.stop(ctx) }
}

/** Plays the adhan with a notification that has a stop button. Usable from any running service. */
object AdhanPlayback {
    private var mp: MediaPlayer? = null
    private var appCtx: Context? = null
    private var savedAlarmVol = -1
    private var enhancer: android.media.audiofx.LoudnessEnhancer? = null

    /** Raise the alarm stream to the chosen level while the adhan plays; restored in stop() */
    private fun raiseVolume(ctx: Context) {
        try {
            val am = ctx.getSystemService(android.media.AudioManager::class.java)
            val max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_ALARM)
            val want = (max * Prefs.adhanVolume / 100f).toInt().coerceIn(1, max)
            if (savedAlarmVol < 0) savedAlarmVol = am.getStreamVolume(android.media.AudioManager.STREAM_ALARM)
            am.setStreamVolume(android.media.AudioManager.STREAM_ALARM, want, 0)
        } catch (_: Exception) {}
    }

    private fun restoreVolume(ctx: Context) {
        if (savedAlarmVol < 0) return
        try { ctx.getSystemService(android.media.AudioManager::class.java).setStreamVolume(android.media.AudioManager.STREAM_ALARM, savedAlarmVol, 0) } catch (_: Exception) {}
        savedAlarmVol = -1
    }
    const val NOTIF = 79
    val active = androidx.compose.runtime.mutableStateOf(false)

    private fun screenIntent(ctx: Context, prayer: Int) = Intent(ctx, app.professor.khatm.ui.AdhanActivity::class.java)
        .putExtra("prayer", prayer).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

    fun notification(ctx: Context, prayer: Int, voice: String): android.app.Notification {
        val title = if (prayer >= 0) "کاتی نوێژی ${PrayerTimes.NAMES[prayer]} 🕌" else "گوێگرتن لە بانگ"
        val stopPi = PendingIntent.getBroadcast(ctx, 77, Intent(ctx, AdhanStopReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(ctx, Notifs.CH_PRAYER)
            .setSmallIcon(R.drawable.ic_notif).setColor(0xFF0F5C46.toInt())
            .setContentTitle(title)
            .setContentText("${Adhan.VOICES[voice] ?: ""} · ${Prefs.city}")
            .setContentIntent(PendingIntent.getActivity(ctx, 81, screenIntent(ctx, prayer), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .setFullScreenIntent(PendingIntent.getActivity(ctx, 82, screenIntent(ctx, prayer), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT), true)
            .addAction(0, "وەستاندنی بانگ", stopPi)
            .setDeleteIntent(stopPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setSilent(true)
            .build()
    }

    /** Returns false if the audio source could not be prepared */
    fun start(ctx: Context, prayer: Int, voiceOverride: String?, postNotification: Boolean = true): Boolean {
        Prefs.init(ctx); Notifs.createChannels(ctx)
        val voice = voiceOverride ?: Adhan.voiceFor(prayer.coerceAtLeast(0))
        stopPlayer()
        if (postNotification && Notifs.canPost(ctx)) {
            try { androidx.core.app.NotificationManagerCompat.from(ctx).notify(NOTIF, notification(ctx, prayer, voice)) } catch (_: SecurityException) {}
        }
        val src = Adhan.source(ctx, voice) ?: return false
        val app = ctx.applicationContext
        appCtx = app
        active.value = true
        // show the full-screen adhan page (real prayers only, not previews)
        if (prayer >= 0) try { app.startActivity(screenIntent(app, prayer)) } catch (_: Exception) {}
        mp = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            setWakeMode(app, android.os.PowerManager.PARTIAL_WAKE_LOCK)
            try {
                setDataSource(app, src)
                setVolume(1f, 1f)
                raiseVolume(app)
                setOnPreparedListener {
                    if (Prefs.adhanBoost) try {
                        enhancer = android.media.audiofx.LoudnessEnhancer(it.audioSessionId).apply { setTargetGain(900); enabled = true }
                    } catch (_: Exception) {}
                    it.start()
                }
                setOnCompletionListener { stop(app) }
                setOnErrorListener { _, _, _ ->
                    // e.g. no internet for a voice that was never downloaded: fall back to the default notification sound
                    stop(app); Notifs.show(app, 300 + prayer.coerceAtLeast(0), Notifs.CH_PRAYER, "کاتی نوێژی ${PrayerTimes.NAMES[prayer.coerceAtLeast(0)]} 🕌",
                        "ئێستا کاتی بانگە لە ${Prefs.city}", "prayer"); true
                }
                prepareAsync()
            } catch (e: Exception) { stop(app); return false }
        }
        return true
    }

    private fun stopPlayer() {
        try { enhancer?.release() } catch (_: Exception) {}; enhancer = null
        try { mp?.stop() } catch (_: Exception) {}; mp?.release(); mp = null
    }

    /** Stop from UI without a context at hand */
    fun stop(onCloseContext: Boolean) { appCtx?.let { stop(it) } }

    fun stop(ctx: Context) {
        active.value = false
        stopPlayer()
        restoreVolume(ctx)
        androidx.core.app.NotificationManagerCompat.from(ctx).cancel(NOTIF)
        ctx.stopService(Intent(ctx, AdhanService::class.java))
    }

    fun isPlaying() = try { mp?.isPlaying == true } catch (_: Exception) { false }
}

/** Foreground service used when the khatm service is not running */
class AdhanService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Prefs.init(this); Notifs.createChannels(this)
        val prayer = intent?.getIntExtra("prayer", 0) ?: 0
        val voice = intent?.getStringExtra("voice") ?: Adhan.voiceFor(prayer.coerceAtLeast(0))
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        try { ServiceCompat.startForeground(this, AdhanPlayback.NOTIF, AdhanPlayback.notification(this, prayer, voice), type) }
        catch (e: Exception) { stopSelf(); return START_NOT_STICKY }
        if (!AdhanPlayback.start(this, prayer, voice, postNotification = false)) stopSelf()
        return START_NOT_STICKY
    }

    override fun onDestroy() { super.onDestroy() }
}

class AdhanStopReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { AdhanPlayback.stop(ctx) }
}
