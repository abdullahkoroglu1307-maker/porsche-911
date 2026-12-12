package com.garaj.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews

/**
 * Kontrol widget'ı: araba + alt şerit (döndür, farlar, dörtlüler, yakınlaştır, döndür).
 * Dörtlüler açıkken iki kare (normal / amber) ViewFlipper ile yanıp söner; telefon bunu kendi
 * oynattığı için pil harcamaz.
 */
class CarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) {
        update(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_LIGHTS -> WidgetState.toggle(context, "lights")
            ACTION_HAZARDS -> WidgetState.toggle(context, "hazards")
            ACTION_LEFT -> WidgetState.rotate(context, -1)
            ACTION_RIGHT -> WidgetState.rotate(context, 1)
            ACTION_ZOOM -> WidgetState.cycleZoom(context)
            else -> return
        }
        refreshAll(context)
    }

    companion object {
        const val ACTION_LIGHTS = "com.garaj.widget.LIGHTS"
        const val ACTION_HAZARDS = "com.garaj.widget.HAZARDS"
        const val ACTION_LEFT = "com.garaj.widget.LEFT"
        const val ACTION_RIGHT = "com.garaj.widget.RIGHT"
        const val ACTION_ZOOM = "com.garaj.widget.ZOOM"

        fun refreshAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, CarWidgetProvider::class.java))) update(ctx, mgr, id)
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, MiniWidgetProvider::class.java))) MiniWidgetProvider.update(ctx, mgr, id)
        }

        /** Arabayı (ve dörtlü açıksa yanıp sönen ikinci kareyi) yerleştirir. */
        fun fillCar(ctx: Context, rv: RemoteViews, maxWidth: Int) {
            val i = WidgetState.angle(ctx)
            val zoom = WidgetState.ZOOMS[WidgetState.zoom(ctx)]
            val a = FrameStore.load(ctx, FrameStore.widgetName(i, WidgetState.stateKey(ctx, false)), maxWidth)
            if (a == null) {
                rv.setViewVisibility(R.id.still, View.GONE); rv.setViewVisibility(R.id.flipper, View.GONE)
                rv.setViewVisibility(R.id.empty, View.VISIBLE); return
            }
            rv.setViewVisibility(R.id.empty, View.GONE)
            if (WidgetState.hazards(ctx)) {
                val b = FrameStore.load(ctx, FrameStore.widgetName(i, WidgetState.stateKey(ctx, true)), maxWidth) ?: a
                rv.setViewVisibility(R.id.still, View.GONE); rv.setViewVisibility(R.id.flipper, View.VISIBLE)
                rv.setImageViewBitmap(R.id.f0, FrameStore.zoomed(a, zoom))
                rv.setImageViewBitmap(R.id.f1, FrameStore.zoomed(b, zoom))
            } else {
                rv.setViewVisibility(R.id.flipper, View.GONE); rv.setViewVisibility(R.id.still, View.VISIBLE)
                rv.setImageViewBitmap(R.id.still, FrameStore.zoomed(a, zoom))
            }
        }

        fun pi(ctx: Context, cls: Class<*>, action: String, req: Int): PendingIntent =
            PendingIntent.getBroadcast(ctx, req, Intent(ctx, cls).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val opts = mgr.getAppWidgetOptions(id)
            val wDp = opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 300)
            val px = (wDp * ctx.resources.displayMetrics.density).toInt().coerceIn(300, 900)
            val rv = RemoteViews(ctx.packageName, R.layout.widget_car)
            fillCar(ctx, rv, px)
            rv.setTextViewText(R.id.title, FrameStore.modelName(ctx))
            val c = CarWidgetProvider::class.java
            rv.setOnClickPendingIntent(R.id.btnLeft, pi(ctx, c, ACTION_LEFT, 1))
            rv.setOnClickPendingIntent(R.id.btnRight, pi(ctx, c, ACTION_RIGHT, 2))
            rv.setOnClickPendingIntent(R.id.btnLights, pi(ctx, c, ACTION_LIGHTS, 3))
            rv.setOnClickPendingIntent(R.id.btnHazard, pi(ctx, c, ACTION_HAZARDS, 4))
            rv.setOnClickPendingIntent(R.id.btnZoom, pi(ctx, c, ACTION_ZOOM, 5))
            rv.setInt(R.id.btnLights, "setBackgroundResource", if (WidgetState.lights(ctx)) R.drawable.btn_on else R.drawable.btn_off)
            rv.setInt(R.id.btnHazard, "setBackgroundResource", if (WidgetState.hazards(ctx)) R.drawable.btn_hz else R.drawable.btn_off)
            rv.setInt(R.id.btnZoom, "setBackgroundResource", if (WidgetState.zoom(ctx) > 0) R.drawable.btn_on else R.drawable.btn_off)
            val open = PendingIntent.getActivity(ctx, 9, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.carArea, open)
            rv.setOnClickPendingIntent(R.id.title, open)
            mgr.updateAppWidget(id, rv)
        }
    }
}
