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
 * Kontrol widget'ı: araba + alt şerit (döndür, farlar, dörtlüler, kendi kendine dönme, yakınlaştır, döndür).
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
            ACTION_SPIN -> WidgetState.toggle(context, "spin")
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
        const val ACTION_SPIN = "com.garaj.widget.SPIN"

        fun refreshAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, CarWidgetProvider::class.java))) update(ctx, mgr, id)
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, MiniWidgetProvider::class.java))) MiniWidgetProvider.update(ctx, mgr, id)
        }

        private val SPIN_IDS = intArrayOf(R.id.s0, R.id.s1, R.id.s2, R.id.s3, R.id.s4, R.id.s5, R.id.s6, R.id.s7, R.id.s8, R.id.s9, R.id.s10, R.id.s11, R.id.s12, R.id.s13, R.id.s14, R.id.s15, R.id.s16, R.id.s17, R.id.s18, R.id.s19, R.id.s20, R.id.s21, R.id.s22, R.id.s23)

        /**
         * Arabayı yerleştirir. Görüntüler dosya adresiyle verilir (FrameProvider), bitmap gönderilmez.
         * Dönme açıkken 24 açı ViewFlipper ile sırayla gösterilir: araba widget'ta kendi kendine döner.
         * Dörtlü açıkken amber kare ile normal kare dönüşümlü gösterilir.
         */
        fun fillCar(ctx: Context, rv: RemoteViews) {
            val n = FrameStore.count(ctx)
            val i = WidgetState.angle(ctx)
            val z = WidgetState.zoom(ctx)
            val hz = WidgetState.hazards(ctx)
            val base = WidgetState.stateKey(ctx, false)
            val blink = WidgetState.stateKey(ctx, true)
            val first = FrameStore.widgetName(i, base)
            for (v in intArrayOf(R.id.still, R.id.flipper, R.id.spin, R.id.empty)) rv.setViewVisibility(v, View.GONE)
            if (FrameStore.file(ctx, first) == null) { rv.setViewVisibility(R.id.empty, View.VISIBLE); return }
            fun u(name: String) = FrameProvider.uri(ctx, name, z)
            when {
                WidgetState.spin(ctx) -> {
                    rv.setViewVisibility(R.id.spin, View.VISIBLE)
                    for (k in SPIN_IDS.indices) {
                        val idx = (i + k) % n
                        val st = if (hz && k % 2 == 1) blink else base
                        rv.setImageViewUri(SPIN_IDS[k], u(FrameStore.widgetName(idx, st)))
                    }
                }
                hz -> {
                    rv.setViewVisibility(R.id.flipper, View.VISIBLE)
                    rv.setImageViewUri(R.id.f0, u(first))
                    rv.setImageViewUri(R.id.f1, u(FrameStore.widgetName(i, blink)))
                }
                else -> {
                    rv.setViewVisibility(R.id.still, View.VISIBLE)
                    rv.setImageViewUri(R.id.still, u(first))
                }
            }
        }

        fun statusText(ctx: Context): String {
            val parts = mutableListOf<String>()
            if (WidgetState.lights(ctx)) parts += "Farlar açık"
            if (WidgetState.hazards(ctx)) parts += "Dörtlüler"
            if (WidgetState.spin(ctx)) parts += "Dönüyor"
            return if (parts.isEmpty()) "Park halinde" else parts.joinToString("  ·  ")
        }

        fun pi(ctx: Context, cls: Class<*>, action: String, req: Int): PendingIntent =
            PendingIntent.getBroadcast(ctx, req, Intent(ctx, cls).setAction(action), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_car)
            fillCar(ctx, rv)
            rv.setTextViewText(R.id.title, FrameStore.modelName(ctx))
            rv.setTextViewText(R.id.status, statusText(ctx))
            val c = CarWidgetProvider::class.java
            rv.setOnClickPendingIntent(R.id.btnLeft, pi(ctx, c, ACTION_LEFT, 1))
            rv.setOnClickPendingIntent(R.id.btnRight, pi(ctx, c, ACTION_RIGHT, 2))
            rv.setOnClickPendingIntent(R.id.btnLights, pi(ctx, c, ACTION_LIGHTS, 3))
            rv.setOnClickPendingIntent(R.id.btnHazard, pi(ctx, c, ACTION_HAZARDS, 4))
            rv.setOnClickPendingIntent(R.id.btnZoom, pi(ctx, c, ACTION_ZOOM, 5))
            rv.setOnClickPendingIntent(R.id.btnSpin, pi(ctx, c, ACTION_SPIN, 6))
            rv.setInt(R.id.btnSpin, "setBackgroundResource", if (WidgetState.spin(ctx)) R.drawable.btn_on else R.drawable.btn_off)
            rv.setInt(R.id.btnLights, "setBackgroundResource", if (WidgetState.lights(ctx)) R.drawable.btn_on else R.drawable.btn_off)
            rv.setInt(R.id.btnHazard, "setBackgroundResource", if (WidgetState.hazards(ctx)) R.drawable.btn_hz else R.drawable.btn_off)
            rv.setInt(R.id.btnZoom, "setBackgroundResource", if (WidgetState.zoom(ctx) > 0) R.drawable.btn_on else R.drawable.btn_off)
            val open = PendingIntent.getActivity(ctx, 9, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val float3d = PendingIntent.getActivity(ctx, 10, FloatActivity.intent(ctx), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.carArea, float3d)
            rv.setOnClickPendingIntent(R.id.title, open)
            mgr.updateAppWidget(id, rv)
        }
    }
}
