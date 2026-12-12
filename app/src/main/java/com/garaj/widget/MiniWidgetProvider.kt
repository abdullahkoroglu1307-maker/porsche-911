package com.garaj.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

/**
 * Mini widget: yalnızca yakınlaştırılmış araba, arka plan yok. Ana ekranda 2x1 hücreye,
 * kilit ekranında saatin altına sığar. Arabaya dokundukça: kapalı -> motor çalışıyor -> motor + farlar -> kapalı.
 */
class MiniWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_CYCLE) {
            WidgetState.cycle(context)
            CarWidgetProvider.refreshAll(context)
        }
    }

    companion object {
        const val ACTION_CYCLE = "com.garaj.widget.CYCLE"

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_mini)
            CarWidgetProvider.fillFrames(ctx, rv, WidgetState.key(ctx))
            val intent = Intent(ctx, MiniWidgetProvider::class.java).setAction(ACTION_CYCLE)
            val pi = PendingIntent.getBroadcast(ctx, 21, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.carArea, pi)
            mgr.updateAppWidget(id, rv)
        }
    }
}
