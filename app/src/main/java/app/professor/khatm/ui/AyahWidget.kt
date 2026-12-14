package app.professor.khatm.ui

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.widget.RemoteViews
import app.professor.khatm.R
import app.professor.khatm.data.Prefs
import app.professor.khatm.data.Quran
import app.professor.khatm.service.Notifs

class AyahWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) { update(ctx, mgr, ids) }

    companion object {
        fun updateAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, AyahWidget::class.java))
            if (ids.isNotEmpty()) update(ctx, mgr, ids)
        }

        private fun update(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            Prefs.init(ctx)
            val p = Prefs.position
            val text = try { Quran.ar(ctx)[p] } catch (e: Exception) { "" }
            val pct = p * 100 / Quran.TOTAL
            for (id in ids) {
                val v = RemoteViews(ctx.packageName, R.layout.widget_ayah)
                v.setTextViewText(R.id.w_ayah, text)
                v.setTextViewText(R.id.w_ref, Quran.ref(p) + "  ·  ختم " + app.professor.khatm.data.Ku.num(pct) + "٪")
                v.setOnClickPendingIntent(R.id.widget_root, Notifs.openApp(ctx, "read", 50))
                mgr.updateAppWidget(id, v)
            }
        }
    }
}
