package com.garaj.widget

import android.content.Context
import org.json.JSONObject
import java.io.File

/** Canlı duvar kâğıdı ayarları: sahne videosu (wall.mp4) ve saat görünümü. */
object WallStore {
    private const val PREFS = "garaj_wall"
    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun video(ctx: Context) = File(ctx.filesDir, "wall.mp4")
    fun mode(ctx: Context): String = sp(ctx).getString("mode", "frames") ?: "frames"   // frames | video
    fun scene(ctx: Context): String = sp(ctx).getString("scene", "") ?: ""
    fun version(ctx: Context) = sp(ctx).getInt("ver", 0)
    /** Video sağ üstünde arabanın siluetini taşıyor mu (saat arabanın arkasına geçer). */
    fun depth(ctx: Context) = sp(ctx).getBoolean("depth", false)
    fun setDepth(ctx: Context, d: Boolean) { sp(ctx).edit().putBoolean("depth", d).apply() }

    fun clock(ctx: Context): Clock = try { Clock.from(JSONObject(sp(ctx).getString("clock", "{}") ?: "{}")) } catch (e: Exception) { Clock() }

    fun setClock(ctx: Context, json: String) { sp(ctx).edit().putString("clock", json).putInt("ver", version(ctx) + 1).apply() }
    fun setMode(ctx: Context, mode: String, scene: String = scene(ctx)) {
        sp(ctx).edit().putString("mode", mode).putString("scene", scene).putInt("ver", version(ctx) + 1).apply()
    }

    private var partFile: File? = null
    /** Video parça parça gelir (JS köprüsünün dize sınırı yüzünden); son parçada yerine konur. */
    @Synchronized fun writeChunk(ctx: Context, index: Int, total: Int, bytes: ByteArray) {
        val part = File(ctx.filesDir, "wall.part")
        if (index == 0) part.delete()
        part.appendBytes(bytes)
        partFile = part
        if (index == total - 1) { part.renameTo(video(ctx)) }
    }

    data class Clock(
        val style: String = "thin", val color: Int = 0xFFFFFFFF.toInt(), val pos: String = "top",
        val size: String = "m", val date: Boolean = true, val where: String = "home"
    ) {
        companion object {
            fun from(j: JSONObject) = Clock(
                j.optString("style", "thin"),
                try { android.graphics.Color.parseColor(j.optString("color", "#ffffff")) } catch (e: Exception) { 0xFFFFFFFF.toInt() },
                j.optString("pos", "top"), j.optString("size", "m"), j.optBoolean("date", true), j.optString("where", "home")
            )
        }
    }
}
