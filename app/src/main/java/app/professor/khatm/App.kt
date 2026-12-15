package app.professor.khatm

import android.app.Application
import app.professor.khatm.data.Prefs
import app.professor.khatm.service.KhatmService
import app.professor.khatm.service.Notifs
import app.professor.khatm.service.Scheduler

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Prefs.init(this)
        app.professor.khatm.data.KurdTables.init(this)
        Notifs.createChannels(this)
        if (Prefs.serviceNeeded) KhatmService.start(this)
        Scheduler.scheduleAll(this)
        if (Prefs.adhanEnabled) Thread {
            app.professor.khatm.audio.Adhan.download(this, Prefs.adhanVoice)
            app.professor.khatm.audio.Adhan.download(this, Prefs.fajrVoice)
        }.start()
    }
}
