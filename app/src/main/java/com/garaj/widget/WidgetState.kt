package com.garaj.widget

import android.content.Context

/** Widget düğmelerinin durumu: far, kapılar, motor, dörtlüler. */
object WidgetState {
    private const val PREFS = "garaj_widget"
    val ORDER = listOf("lights", "doors", "engine", "hazards")

    fun get(ctx: Context, what: String): Boolean =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(what, false)

    fun toggle(ctx: Context, what: String) {
        if (what !in ORDER) return
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        sp.edit().putBoolean(what, !sp.getBoolean(what, false)).apply()
    }

    /** Mini widget: kapalı -> motor -> motor + farlar -> kapalı */
    fun cycle(ctx: Context) {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val e = sp.getBoolean("engine", false); val l = sp.getBoolean("lights", false)
        val ed = sp.edit()
        when {
            !e -> ed.putBoolean("engine", true)
            !l -> ed.putBoolean("lights", true)
            else -> { ed.putBoolean("engine", false); ed.putBoolean("lights", false) }
        }
        ed.putBoolean("doors", false).putBoolean("hazards", false).apply()
    }

    /** Örn. "1010" = far açık, kapılar kapalı, motor çalışıyor, dörtlüler kapalı */
    fun key(ctx: Context): String = ORDER.joinToString("") { if (get(ctx, it)) "1" else "0" }
}
