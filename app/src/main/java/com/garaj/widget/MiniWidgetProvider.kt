package com.garaj.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews

/**
 * Mini widget: yalnızca araba, arka plan yok; istediğin kadar büyütülüp küçültülebilir.
 * Sol kenara dokununca araba sola, sağ kenara dokununca sağa döner; ortaya dokununca kendi kendine döner / durur.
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
            ACTION_SPIN -> WidgetState.toggle(context, "spin")
            else -> return
        }
        CarWidgetProvider.refreshAll(context)
    }

    companion object {
        const val ACTION_L = "com.garaj.widget.MINI_L"
        const val ACTION_R = "com.garaj.widget.MINI_R"
        const val ACTION_SPIN = "com.garaj.widget.MINI_SPIN"

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_mini)
            CarWidgetProvider.fillCar(ctx, rv)
            val c = MiniWidgetProvider::class.java
            rv.setOnClickPendingIntent(R.id.tapL, CarWidgetProvider.pi(ctx, c, ACTION_L, 21))
            rv.setOnClickPendingIntent(R.id.tapR, CarWidgetProvider.pi(ctx, c, ACTION_R, 22))
            rv.setOnClickPendingIntent(R.id.tapC, CarWidgetProvider.pi(ctx, c, ACTION_SPIN, 23))
            mgr.updateAppWidget(id, rv)
        }
    }
}
