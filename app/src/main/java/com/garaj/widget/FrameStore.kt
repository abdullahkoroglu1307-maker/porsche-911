package com.garaj.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import java.io.File

/**
 * Hazır araba kareleri. Uygulama, seçilen model ve renkle kareleri filesDir/widget içine yazar;
 * henüz yazmadıysa APK içindeki varsayılan kareler (assets/widget_default) kullanılır,
 * böylece widget ilk eklendiği anda araba görünür.
 *   a00_o.webp … a11_lh.webp : widget (12 açı x 4 ışık durumu)
 *   w00.webp … w47.webp      : kilit ekranı canlı duvar kâğıdı (48 açı)
 */
object FrameStore {
    private const val PREFS = "garaj_frames"
    private const val ASSET_DIR = "widget_default"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun dir(ctx: Context) = File(ctx.filesDir, "widget").apply { mkdirs() }

    fun count(ctx: Context) = sp(ctx).getInt("n", 12).coerceAtLeast(1)
    fun wallCount(ctx: Context) = sp(ctx).getInt("wn", 48).coerceAtLeast(1)
    fun sig(ctx: Context): String = sp(ctx).getString("sig", "") ?: ""
    fun modelName(ctx: Context): String = sp(ctx).getString("name", "911 GT3 RS Weissach") ?: ""

    fun saveMeta(ctx: Context, sig: String, n: Int, wn: Int, name: String) {
        sp(ctx).edit().putString("sig", sig).putInt("n", n).putInt("wn", wn).putString("name", name).apply()
    }

    fun write(ctx: Context, name: String, bytes: ByteArray) {
        val tmp = File(dir(ctx), "$name.tmp")
        tmp.writeBytes(bytes)
        tmp.renameTo(File(dir(ctx), "$name.webp"))
    }

    /** Ölçeklenmiş kare; maxWidth piksele kadar küçültür (widget bellek sınırı için). */
    fun load(ctx: Context, name: String, maxWidth: Int = 900): Bitmap? {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val f = File(dir(ctx), "$name.webp")
        val bmp = try {
            if (f.exists()) BitmapFactory.decodeFile(f.absolutePath, opts)
            else ctx.assets.open("$ASSET_DIR/$name.webp").use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: Exception) { null } ?: return null
        if (bmp.width <= maxWidth) return bmp
        val h = (bmp.height.toFloat() * maxWidth / bmp.width).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bmp, maxWidth, h, true).also { if (it != bmp) bmp.recycle() }
    }

    /** Yakınlaştırma: arabanın ortasından kırpar (biraz aşağıya, tekerlerin olduğu yere doğru). */
    fun zoomed(src: Bitmap, zoom: Float): Bitmap {
        if (zoom <= 1.01f) return src
        val w = (src.width / zoom).toInt(); val h = (src.height / zoom).toInt()
        val x = ((src.width - w) / 2).coerceAtLeast(0)
        val y = ((src.height - h) * 0.55f).toInt().coerceIn(0, src.height - h)
        return Bitmap.createBitmap(src, x, y, w, h)
    }

    fun widgetName(i: Int, state: String) = "a%02d_%s".format(i, state)
    fun wallName(i: Int) = "w%02d".format(i)
}
