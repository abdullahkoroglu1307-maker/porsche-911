package com.garaj.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.view.View
import android.widget.RemoteViews
import java.io.File

/**
 * Kontrol düğmeli widget. Uygulama her durum için hazır kareler üretir
 * (filesDir/widget/<durum>_<kare>.webp). Motor çalışırken 4 kare (egzoz dumanı akar),
 * yalnızca dörtlüler açıkken 2 kare (yanıp söner) ViewFlipper ile oynatılır.
 */
class CarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) update(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE) {
            val what = intent.getStringExtra(EXTRA_WHAT) ?: return
            WidgetState.toggle(context, what)
            refreshAll(context)
        }
    }

    companion object {
        const val ACTION_TOGGLE = "com.garaj.widget.TOGGLE"
        const val EXTRA_WHAT = "what"
        private val FRAME_IDS = intArrayOf(R.id.f0, R.id.f1, R.id.f2, R.id.f3)

        /** Hem kontrol widget'ını hem mini widget'ı yeniler. */
        fun refreshAll(ctx: Context) {
            val mgr = AppWidgetManager.getInstance(ctx)
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, CarWidgetProvider::class.java))) update(ctx, mgr, id)
            for (id in mgr.getAppWidgetIds(ComponentName(ctx, MiniWidgetProvider::class.java))) MiniWidgetProvider.update(ctx, mgr, id)
        }

        private fun frame(ctx: Context, name: String): Bitmap? {
            val f = File(File(ctx.filesDir, "widget"), "$name.webp")
            return if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
        }

        /** Durum anahtarına göre arabanın karelerini layout'a yerleştirir (her iki widget da kullanır). */
        fun fillFrames(ctx: Context, rv: RemoteViews, key: String) {
            val engine = key[2] == '1'
            val hazards = key[3] == '1'
            val count = if (engine) 4 else if (hazards) 2 else 1
            val frames = (0 until count).map { frame(ctx, "${key}_$it") }
            when {
                frames.any { it == null } -> {
                    rv.setViewVisibility(R.id.still, View.GONE)
                    rv.setViewVisibility(R.id.flipper, View.GONE)
                    rv.setViewVisibility(R.id.empty, View.VISIBLE)
                }
                count == 1 -> {
                    rv.setViewVisibility(R.id.empty, View.GONE)
                    rv.setViewVisibility(R.id.flipper, View.GONE)
                    rv.setViewVisibility(R.id.still, View.VISIBLE)
                    rv.setImageViewBitmap(R.id.still, frames[0])
                }
                else -> {
                    rv.setViewVisibility(R.id.empty, View.GONE)
                    rv.setViewVisibility(R.id.still, View.GONE)
                    rv.setViewVisibility(R.id.flipper, View.VISIBLE)
                    for (i in FRAME_IDS.indices) rv.setImageViewBitmap(FRAME_IDS[i], frames[i % count])
                }
            }
        }

        fun update(ctx: Context, mgr: AppWidgetManager, id: Int) {
            val rv = RemoteViews(ctx.packageName, R.layout.widget_car)
            val key = WidgetState.key(ctx)
            fillFrames(ctx, rv, key)

            fun button(viewId: Int, what: String, request: Int, on: Boolean) {
                val intent = Intent(ctx, CarWidgetProvider::class.java).setAction(ACTION_TOGGLE).putExtra(EXTRA_WHAT, what)
                val pi = PendingIntent.getBroadcast(ctx, request, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
                rv.setOnClickPendingIntent(viewId, pi)
                rv.setInt(viewId, "setBackgroundResource", if (on) R.drawable.btn_on else R.drawable.btn_off)
            }
            button(R.id.btnEngine, "engine", 1, key[2] == '1')
            button(R.id.btnLights, "lights", 2, key[0] == '1')
            button(R.id.btnHazard, "hazards", 3, key[3] == '1')
            button(R.id.btnDoors, "doors", 4, key[1] == '1')

            val open = PendingIntent.getActivity(ctx, 9, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            rv.setOnClickPendingIntent(R.id.carArea, open)
            mgr.updateAppWidget(id, rv)
        }
    }
}
