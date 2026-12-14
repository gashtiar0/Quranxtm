package app.professor.khatm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.PrayerTimes

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Prefs.init(ctx)
        app.professor.khatm.data.KurdTables.init(ctx)
        Notifs.createChannels(ctx)
        val today = Prefs.today()
        when (intent.getStringExtra("type")) {
            Scheduler.T_PRAYER -> {
                val idx = intent.getIntExtra("extra", 0)
                val k = PrayerTimes.PRAYER_IDX.indexOf(idx)
                val played = Prefs.adhanEnabled && k >= 0 && Prefs.adhanOn(k) && app.professor.khatm.audio.Adhan.play(ctx, idx)
                if (!played) Notifs.show(ctx, 300 + idx, Notifs.CH_PRAYER, "کاتی نوێژی ${PrayerTimes.NAMES[idx]} 🕌",
                    "ئێستا کاتی بانگی ${PrayerTimes.NAMES[idx]}ە لە ${Prefs.city}. حَيَّ عَلَى الصَّلَاةِ", "prayer")
            }
            Scheduler.T_MULK -> if (Prefs.mulkDone != today)
                Notifs.show(ctx, 310, Notifs.CH_REMIND, "سورەتی مولک 🌙",
                    "پێش خەوتن سورەتی مولک بخوێنە، پارێزەرە لە سزای گۆڕ.", "mulk")
            Scheduler.T_MORNING -> if (Prefs.morningDone != today)
                Notifs.show(ctx, 311, Notifs.CH_REMIND, "زیکری بەیانیان ☀️", "ڕۆژەکەت بە یادی خوا دەست پێبکە.", "adhkar:morning")
            Scheduler.T_EVENING -> if (Prefs.eveningDone != today)
                Notifs.show(ctx, 312, Notifs.CH_REMIND, "زیکری ئێواران 🌆", "کاتی زیکری ئێوارانە.", "adhkar:evening")
            Scheduler.T_FAST -> {
                val tomorrow = java.time.LocalDate.now().plusDays(1)
                val (d, m, _) = app.professor.khatm.data.Dates.hijri(tomorrow)
                val why = when {
                    m == 8 -> null
                    m == 11 && d == 9 -> "سبەینێ ڕۆژی عەرەفەیە — ڕۆژووی گوناهی دوو ساڵ دەسڕێتەوە"
                    m == 0 && (d == 9 || d == 10) -> "سبەینێ ڕۆژی تاسووعا/عاشووڕایە — ڕۆژووی سوننەتە"
                    m == 9 && d == 2 -> "شەش ڕۆژەکەی شەوواڵ دەستی پێکرد"
                    d in 13..15 -> "سبەینێ لە ڕۆژانی بیضە — ڕۆژووی سوننەتە"
                    tomorrow.dayOfWeek == java.time.DayOfWeek.MONDAY -> "سبەینێ دووشەممەیە — ڕۆژووی سوننەتە"
                    tomorrow.dayOfWeek == java.time.DayOfWeek.THURSDAY -> "سبەینێ پێنجشەممەیە — ڕۆژووی سوننەتە"
                    else -> null
                }
                if (why != null) Notifs.show(ctx, 315, Notifs.CH_REMIND, "ڕۆژووی سوننەت 🌙", "$why. پارشێو لەبیر مەکە.", "prayer")
            }
            Scheduler.T_AYAH -> {
                val ar = app.professor.khatm.data.Quran.ar(ctx); val tr = app.professor.khatm.data.Quran.tr(ctx)
                val i = ((Prefs.today() * 2654435761L) % app.professor.khatm.data.Quran.TOTAL).toInt().let { if (it < 0) it + app.professor.khatm.data.Quran.TOTAL else it }
                Notifs.show(ctx, 316, Notifs.CH_REMIND, "ئایەتی ئەمڕۆ · " + app.professor.khatm.data.Quran.ref(i), ar[i] + "\n\n" + tr[i], "read")
            }
            Scheduler.T_SLEEP -> Notifs.show(ctx, 314, Notifs.CH_REMIND, "زیکری خەوتن 😴", "پێش خەوتن زیکرەکانت لەبیر نەچێت.", "adhkar:sleep")
            Scheduler.T_KAHF -> if (Prefs.kahfDone != today)
                Notifs.show(ctx, 313, Notifs.CH_REMIND, "هەینییەکی پیرۆز 🕌", "سورەتی کەهف بخوێنە و صەلەوات زۆر بنێرە.", "kahf")
        }
        Scheduler.scheduleAll(ctx)
    }
}
