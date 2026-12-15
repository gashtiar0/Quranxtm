package app.professor.khatm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import app.professor.khatm.data.Prefs

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        Prefs.init(ctx)
        app.professor.khatm.data.KurdTables.init(ctx)
        Notifs.createChannels(ctx)
        if (Prefs.serviceNeeded) KhatmService.start(ctx)
        Scheduler.scheduleAll(ctx)
    }
}
