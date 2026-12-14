package app.professor.khatm.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.PrayerTimes
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object Scheduler {
    const val T_PRAYER = "prayer"
    const val T_MULK = "mulk"
    const val T_MORNING = "morning"
    const val T_EVENING = "evening"
    const val T_KAHF = "kahf"
    const val T_SLEEP = "sleep"
    const val T_FAST = "fast"
    const val T_AYAH = "ayah"

    private fun pi(ctx: Context, req: Int, type: String, extra: Int = 0): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java).putExtra("type", type).putExtra("extra", extra)
        return PendingIntent.getBroadcast(ctx, req, i, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    }

    private fun setClock(ctx: Context, at: LocalDateTime, p: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()) {
                am.setAlarmClock(AlarmManager.AlarmClockInfo(ms, Notifs.openApp(ctx, "prayer", 90)), p); return
            }
        } catch (_: SecurityException) {}
        set(ctx, at, p)
    }

    /** Fires a test adhan in [seconds] */
    fun test(ctx: Context, seconds: Int = 60) {
        setClock(ctx, LocalDateTime.now().plusSeconds(seconds.toLong()), pi(ctx, 120, T_PRAYER, PrayerTimes.PRAYER_IDX[1]))
    }

    private fun set(ctx: Context, at: LocalDateTime, p: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val ms = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms())
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, p)
        }
    }

    private fun cancel(ctx: Context, p: PendingIntent) = ctx.getSystemService(AlarmManager::class.java).cancel(p)

    private fun nextDaily(minOfDay: Int, now: LocalDateTime = LocalDateTime.now()): LocalDateTime {
        var t = now.toLocalDate().atStartOfDay().plusMinutes(minOfDay.toLong())
        if (!t.isAfter(now.plusSeconds(20))) t = t.plusDays(1)
        return t
    }

    fun scheduleAll(ctx: Context) {
        Prefs.init(ctx)
        val now = LocalDateTime.now()
        // Prayers: one alarm per prayer
        for ((k, idx) in PrayerTimes.PRAYER_IDX.withIndex()) {
            val p = pi(ctx, 100 + k, T_PRAYER, idx)
            if (!Prefs.notifPrayer) { cancel(ctx, p); continue }
            var date = now.toLocalDate()
            var t = date.atStartOfDay().plusMinutes(PrayerTimes.todayMinutes(date)[idx].toLong())
            if (!t.isAfter(now.plusSeconds(20))) {
                date = date.plusDays(1)
                t = date.atStartOfDay().plusMinutes(PrayerTimes.todayMinutes(date)[idx].toLong())
            }
            setClock(ctx, t, p)
        }
        pi(ctx, 200, T_MULK).let { if (Prefs.notifMulk) set(ctx, nextDaily(Prefs.mulkTime), it) else cancel(ctx, it) }
        pi(ctx, 201, T_MORNING).let { if (Prefs.notifMorning) set(ctx, nextDaily(Prefs.morningTime), it) else cancel(ctx, it) }
        pi(ctx, 202, T_EVENING).let { if (Prefs.notifEvening) set(ctx, nextDaily(Prefs.eveningTime), it) else cancel(ctx, it) }
        pi(ctx, 204, T_SLEEP).let { if (Prefs.notifSleep) set(ctx, nextDaily(Prefs.mulkTime + 30), it) else cancel(ctx, it) }
        pi(ctx, 205, T_FAST).let { if (Prefs.notifFast) set(ctx, nextDaily(21 * 60), it) else cancel(ctx, it) }
        pi(ctx, 206, T_AYAH).let { if (Prefs.notifAyah) set(ctx, nextDaily(Prefs.ayahTime), it) else cancel(ctx, it) }
        pi(ctx, 203, T_KAHF).let {
            if (Prefs.notifKahf) {
                var d: LocalDate = now.toLocalDate()
                while (d.dayOfWeek != DayOfWeek.FRIDAY) d = d.plusDays(1)
                var t = d.atTime(10, 0)
                if (!t.isAfter(now)) t = t.plusWeeks(1)
                set(ctx, t, it)
            } else cancel(ctx, it)
        }
    }
}
