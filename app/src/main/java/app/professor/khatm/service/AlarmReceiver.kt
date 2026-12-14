package app.professor.khatm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.PrayerTimes

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Prefs.init(ctx)
        Notifs.createChannels(ctx)
        val today = Prefs.today()
        when (intent.getStringExtra("type")) {
            Scheduler.T_PRAYER -> {
                val idx = intent.getIntExtra("extra", 0)
                val k = PrayerTimes.PRAYER_IDX.indexOf(idx)
                if (Prefs.adhanEnabled && k >= 0 && Prefs.adhanOn(k)) { app.professor.khatm.audio.Adhan.play(ctx, idx) }
                else Notifs.show(ctx, 300 + idx, Notifs.CH_PRAYER, "کاتی نوێژی ${PrayerTimes.NAMES[idx]} 🕌",
                    "ئێستا کاتی بانگی ${PrayerTimes.NAMES[idx]}ە لە ${Prefs.city}. حَيَّ عَلَى الصَّلَاةِ", "prayer")
            }
            Scheduler.T_MULK -> if (Prefs.mulkDone != today)
                Notifs.show(ctx, 310, Notifs.CH_REMIND, "سورەتی مولک 🌙",
                    "پێش خەوتن سورەتی مولک بخوێنە، پارێزەرە لە سزای گۆڕ.", "mulk")
            Scheduler.T_MORNING -> if (Prefs.morningDone != today)
                Notifs.show(ctx, 311, Notifs.CH_REMIND, "زیکری بەیانیان ☀️", "ڕۆژەکەت بە یادی خوا دەست پێبکە.", "adhkar:morning")
            Scheduler.T_EVENING -> if (Prefs.eveningDone != today)
                Notifs.show(ctx, 312, Notifs.CH_REMIND, "زیکری ئێواران 🌆", "کاتی زیکری ئێوارانە.", "adhkar:evening")
            Scheduler.T_SLEEP -> Notifs.show(ctx, 314, Notifs.CH_REMIND, "زیکری خەوتن 😴", "پێش خەوتن زیکرەکانت لەبیر نەچێت.", "adhkar:sleep")
            Scheduler.T_KAHF -> if (Prefs.kahfDone != today)
                Notifs.show(ctx, 313, Notifs.CH_REMIND, "هەینییەکی پیرۆز 🕌", "سورەتی کەهف بخوێنە و صەلەوات زۆر بنێرە.", "kahf")
        }
        Scheduler.scheduleAll(ctx)
    }
}
