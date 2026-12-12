package com.garaj.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews

/**
 * Mini widget: yalnızca araba, arka plan yok; istediğin kadar büyütülüp küçültülebilir.
 * Sol yarısına dokununca araba sola, sağ yarısına dokununca sağa döner.
 */
class MiniWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        update(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_L -> WidgetState.rotate(context, -1)
            ACTION_R -> WidgetState.rotate(context, 1)
            else -> return
        }
        CarWidgetProvider.refreshAll(context)
    }

    companion object {
        const val ACTION_L = "com.garaj.widget.MINI_L"
        const val ACTION_R = "com.garaj.widget.MINI_R"

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val wDp = mgr.getAppWidgetOptions(id).getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 200)
            val px = (wDp * ctx.resources.displayMetrics.density).toInt().coerceIn(240, 900)
            val rv = RemoteViews(ctx.packageName, R.layout.widget_mini)
            CarWidgetProvider.fillCar(ctx, rv, px)
            val c = MiniWidgetProvider::class.java
            rv.setOnClickPendingIntent(R.id.tapL, CarWidgetProvider.pi(ctx, c, ACTION_L, 21))
            rv.setOnClickPendingIntent(R.id.tapR, CarWidgetProvider.pi(ctx, c, ACTION_R, 22))
            mgr.updateAppWidget(id, rv)
        }
    }
}
