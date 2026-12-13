package com.garaj.widget

import android.content.Context

/** Widget durumu: açı, yakınlaştırma, farlar, dörtlüler. Tüm widget'lar aynı durumu paylaşır. */
object WidgetState {
    private const val PREFS = "garaj_widget"
    val ZOOMS = floatArrayOf(1f, 1.35f, 1.8f)

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun lights(ctx: Context) = sp(ctx).getBoolean("lights", false)
    fun hazards(ctx: Context) = sp(ctx).getBoolean("hazards", false)
    fun angle(ctx: Context) = sp(ctx).getInt("angle", 0).mod(FrameStore.count(ctx))
    fun zoom(ctx: Context) = sp(ctx).getInt("zoom", 0).coerceIn(0, ZOOMS.size - 1)

    fun toggle(ctx: Context, what: String) {
        val p = sp(ctx); p.edit().putBoolean(what, !p.getBoolean(what, false)).apply()
    }

    fun rotate(ctx: Context, step: Int) {
        val n = FrameStore.count(ctx)
        sp(ctx).edit().putInt("angle", (angle(ctx) + step).mod(n)).apply()
    }

    fun spin(ctx: Context) = sp(ctx).getBoolean("spin", false)

    fun cycleZoom(ctx: Context) {
        sp(ctx).edit().putInt("zoom", (zoom(ctx) + 1) % ZOOMS.size).apply()
    }

    /** Kare adındaki durum: o, l, h, lh */
    fun stateKey(ctx: Context, blinkPhase: Boolean): String {
        val l = lights(ctx)
        return if (blinkPhase) (if (l) "lh" else "h") else (if (l) "l" else "o")
    }
}
