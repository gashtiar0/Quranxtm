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

    fun play(ctx: Context, prayer: Int) {
        val i = Intent(ctx, AdhanService::class.java).putExtra("prayer", prayer)
        try { ContextCompat.startForegroundService(ctx, i) } catch (_: Exception) {}
    }

    fun preview(ctx: Context, name: String) {
        val i = Intent(ctx, AdhanService::class.java).putExtra("prayer", -1).putExtra("voice", name)
        try { ContextCompat.startForegroundService(ctx, i) } catch (_: Exception) {}
    }

    fun stop(ctx: Context) { ctx.stopService(Intent(ctx, AdhanService::class.java)) }
}

class AdhanService : Service() {
    private var mp: MediaPlayer? = null
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Prefs.init(this); Notifs.createChannels(this)
        val prayer = intent?.getIntExtra("prayer", 0) ?: 0
        val voice = intent?.getStringExtra("voice") ?: Adhan.voiceFor(prayer.coerceAtLeast(0))
        val title = if (prayer >= 0) "کاتی نوێژی ${PrayerTimes.NAMES[prayer]} 🕌" else "گوێگرتن لە بانگ"
        val stopPi = PendingIntent.getBroadcast(this, 77, Intent(this, AdhanStopReceiver::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(this, Notifs.CH_PRAYER)
            .setSmallIcon(R.drawable.ic_notif).setColor(0xFF0F5C46.toInt())
            .setContentTitle(title)
            .setContentText("${Adhan.VOICES[voice] ?: ""} · ${Prefs.city}")
            .setContentIntent(Notifs.openApp(this, "prayer", 78))
            .addAction(0, "وەستاندنی بانگ", stopPi)
            .setDeleteIntent(stopPi)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        try { ServiceCompat.startForeground(this, 79, n, type) } catch (e: Exception) { stopSelf(); return START_NOT_STICKY }

        mp?.release()
        val src = Adhan.source(this, voice)
        if (src == null) { stopSelf(); return START_NOT_STICKY }
        mp = MediaPlayer().apply {
            setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
            try {
                setDataSource(this@AdhanService, src)
                val v = Prefs.adhanVolume / 100f; setVolume(v, v)
                setOnPreparedListener { it.start() }
                setOnCompletionListener { stopSelf() }
                setOnErrorListener { _, _, _ -> stopSelf(); true }
                prepareAsync()
            } catch (e: Exception) { stopSelf() }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        try { mp?.stop() } catch (_: Exception) {}
        mp?.release(); mp = null
        super.onDestroy()
    }
}

class AdhanStopReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { Adhan.stop(ctx) }
}
