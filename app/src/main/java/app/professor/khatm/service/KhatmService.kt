package app.professor.khatm.service

import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import app.professor.khatm.R
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.Quran
import app.professor.khatm.ui.AyahLockActivity
import java.time.LocalTime

class KhatmService : Service() {

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val km = c.getSystemService(android.app.KeyguardManager::class.java)
            val t = Prefs.lockTrigger
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> {
                    if (t == 0 || t == 2) maybeShow(c)
                    if (t == 1 || t == 2) watchUnlock(c, km)
                }
                Intent.ACTION_SCREEN_OFF -> handler.removeCallbacksAndMessages(null)
                Intent.ACTION_USER_PRESENT -> if (t == 1 || t == 2) { handler.removeCallbacksAndMessages(null); unlocked(c) }
            }
        }
    }

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    /** Called once per unlock (from USER_PRESENT or from polling the keyguard) */
    private fun unlocked(c: Context) {
        val t = Prefs.lockTrigger
        if (t == 2 && (AyahLockActivity.visible || System.currentTimeMillis() - Prefs.lastShown < 60_000)) return
        handler.postDelayed({ maybeShow(c, afterUnlock = true) }, 400)
    }

    /** Some phones (e.g. Samsung) don't reliably deliver USER_PRESENT: poll until the lock screen is gone */
    private fun watchUnlock(c: Context, km: android.app.KeyguardManager) {
        handler.removeCallbacksAndMessages(null)
        val start = System.currentTimeMillis()
        val r = object : Runnable {
            override fun run() {
                if (!km.isKeyguardLocked) { unlocked(c); return }
                if (System.currentTimeMillis() - start < 120_000) handler.postDelayed(this, 500)
            }
        }
        handler.postDelayed(r, 700)
    }
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        Notifs.createChannels(this)
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        try {
            ServiceCompat.startForeground(this, NOTIF_ID, buildNotif(this), type)
        } catch (e: Exception) { stopSelf(); return }
        val f = IntentFilter().apply { addAction(Intent.ACTION_SCREEN_ON); addAction(Intent.ACTION_SCREEN_OFF); addAction(Intent.ACTION_USER_PRESENT) }
        // these are protected system broadcasts (only the OS can send them); EXPORTED so SystemUI's USER_PRESENT is delivered
        ContextCompat.registerReceiver(this, receiver, f, ContextCompat.RECEIVER_EXPORTED)
        running = true
        PostListener.start(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_ADHAN) {
            app.professor.khatm.audio.AdhanPlayback.start(this, intent.getIntExtra("prayer", 0), null)
            if (!Prefs.serviceNeeded) return START_NOT_STICKY
        }
        if (intent?.action == ACTION_ADHAN_STOP) { app.professor.khatm.audio.AdhanPlayback.stop(this); return START_STICKY }
        if (!Prefs.serviceNeeded) { stopSelf(); return START_NOT_STICKY }
        if (Prefs.postsEnabled) PostListener.start(this) else PostListener.stop()
        refresh(this)
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        PostListener.stop()
        try { unregisterReceiver(receiver) } catch (_: Exception) {}
        super.onDestroy()
    }

    companion object {
        const val ACTION_ADHAN = "app.professor.khatm.ADHAN"
        const val ACTION_ADHAN_STOP = "app.professor.khatm.ADHAN_STOP"
        @Volatile var running = false
        const val NOTIF_ID = 7
        const val LOCK_NOTIF_ID = 8

        fun start(ctx: Context) {
            try { ContextCompat.startForegroundService(ctx, Intent(ctx, KhatmService::class.java)) } catch (_: Exception) {}
        }
        fun stop(ctx: Context) { ctx.stopService(Intent(ctx, KhatmService::class.java)) }

        fun buildNotif(ctx: Context): android.app.Notification {
            val p = Prefs.position
            val pct = p * 100 / Quran.TOTAL
            return NotificationCompat.Builder(ctx, Notifs.CH_SERVICE)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFF0F5C46.toInt())
                .setContentTitle("ختمی ئاسان · ${app.professor.khatm.data.Ku.num(pct)}٪")
                .setContentText("ئایەتی داهاتوو: " + Quran.ref(p))
                .setContentIntent(Notifs.openApp(ctx, null, 1))
                .setOngoing(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .build()
        }

        fun refresh(ctx: Context) {
            if (!Notifs.canPost(ctx)) return
            try { NotificationManagerCompat.from(ctx).notify(NOTIF_ID, buildNotif(ctx)) } catch (_: SecurityException) {}
        }

        fun inQuiet(): Boolean {
            if (!Prefs.quietEnabled) return false
            val now = LocalTime.now().let { it.hour * 60 + it.minute }
            val f = Prefs.quietFrom; val t = Prefs.quietTo
            return if (f <= t) now in f until t else (now >= f || now < t)
        }

        fun maybeShow(ctx: Context, force: Boolean = false, afterUnlock: Boolean = false) {
            Prefs.init(ctx)
            if (!force) {
                if (!Prefs.lockEnabled || inQuiet()) return
                val am = ctx.getSystemService(AudioManager::class.java)
                if (am.mode == AudioManager.MODE_IN_CALL || am.mode == AudioManager.MODE_IN_COMMUNICATION || am.mode == AudioManager.MODE_RINGTONE) return
                val gap = maxOf(4_000L, Prefs.minGapMin * 60_000L)
                if (System.currentTimeMillis() - Prefs.lastShown < gap) return
                if (AyahLockActivity.visible || app.professor.khatm.ui.AyahOverlay.visible) return
            }
            Prefs.lastShown = System.currentTimeMillis()
            // After unlock: draw a floating card over the current app (no background activity launch needed)
            if (afterUnlock && Prefs.popupStyle == 0 && app.professor.khatm.ui.AyahOverlay.show(ctx)) return
            val i = Intent(ctx, AyahLockActivity::class.java).addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            val canOverlay = Settings.canDrawOverlays(ctx)
            if (canOverlay || Build.VERSION.SDK_INT < 29) {
                try { ctx.startActivity(i); return } catch (_: Exception) {}
            }
            // Fallback: full-screen intent notification
            if (!Notifs.canPost(ctx)) return
            val pi = PendingIntent.getActivity(ctx, 99, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(ctx, Notifs.CH_LOCK)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFF0F5C46.toInt())
                .setContentTitle("ئایەتی ئەمجارەت")
                .setContentText(Quran.ref(Prefs.position))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setFullScreenIntent(pi, true)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setTimeoutAfter(60_000)
                .build()
            try { NotificationManagerCompat.from(ctx).notify(LOCK_NOTIF_ID, n) } catch (_: SecurityException) {}
        }
    }
}
