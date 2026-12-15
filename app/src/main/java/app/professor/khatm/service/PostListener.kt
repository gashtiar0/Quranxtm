package app.professor.khatm.service

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import app.professor.khatm.R
import app.professor.khatm.data.Post
import app.professor.khatm.data.Posts
import app.professor.khatm.data.Prefs
import app.professor.khatm.ui.PostActivity
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Keeps one live connection to the posts topic (inside the app's foreground service) and puts every
 * genuine admin post on the screen the moment it arrives.
 */
object PostListener {
    @Volatile private var thread: Thread? = null
    @Volatile private var conn: HttpURLConnection? = null

    @Synchronized fun start(ctx: Context) {
        if (!Prefs.postsEnabled || thread?.isAlive == true) return
        val app = ctx.applicationContext
        thread = Thread({ loop(app) }, "posts").apply { isDaemon = true; start() }
    }

    @Synchronized fun stop() {
        val t = thread; thread = null
        try { conn?.disconnect() } catch (_: Exception) {}
        t?.interrupt()
    }

    private fun loop(ctx: Context) {
        val me = Thread.currentThread()
        var wait = 3000L
        while (thread === me) {
            try {
                val last = Prefs.postsLastId
                val q = if (last.isNotEmpty()) "?since=$last" else "?since=10m"
                val c = URL("${Posts.SERVER}/${Posts.TOPIC}/json$q").openConnection() as HttpURLConnection
                c.connectTimeout = 15000; c.readTimeout = 120000   // ntfy sends a keepalive about every 45 s
                conn = c
                c.inputStream.bufferedReader(Charsets.UTF_8).useLines { lines ->
                    for (line in lines) {
                        if (thread !== me) break
                        wait = 3000L
                        val o = try { JSONObject(line) } catch (_: Exception) { continue }
                        if (o.optString("event") != "message") continue
                        val id = o.optString("id")
                        Prefs.postsLastId = id
                        val p = Posts.parse(id, o.optString("message")) ?: continue
                        if (Posts.add(p)) show(ctx, p)
                    }
                }
            } catch (_: Exception) {}
            try { conn?.disconnect() } catch (_: Exception) {}
            if (thread !== me) break
            try { Thread.sleep(wait) } catch (_: InterruptedException) { break }
            wait = (wait * 2).coerceAtMost(60_000L)
        }
    }

    /** Full-screen page right away (allowed thanks to "display over other apps") + a heads-up notification. */
    fun show(ctx: Context, p: Post) {
        val open = Intent(ctx, PostActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            .putExtra("id", p.id)
        val pi = PendingIntent.getActivity(ctx, p.id.hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        if (Notifs.canPost(ctx)) {
            val n = NotificationCompat.Builder(ctx, Notifs.CH_POST)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFF0F5C46.toInt())
                .setContentTitle(p.title.ifBlank { "📨 پۆستی نوێ" })
                .setContentText(p.body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(p.body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setFullScreenIntent(pi, true)
                .build()
            try { NotificationManagerCompat.from(ctx).notify(p.id.hashCode(), n) } catch (_: SecurityException) {}
        }
        if (Settings.canDrawOverlays(ctx)) try { ctx.startActivity(open) } catch (_: Exception) {}
    }
}
