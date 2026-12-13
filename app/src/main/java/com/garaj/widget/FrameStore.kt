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
 *   w00.webp … w23.webp      : kilit ekranı canlı duvar kâğıdı (24 açı)
 */
object FrameStore {
    private const val PREFS = "garaj_frames"
    private const val ASSET_DIR = "widget_default"

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    fun dir(ctx: Context) = File(ctx.filesDir, "widget").apply { mkdirs() }

    fun count(ctx: Context) = sp(ctx).getInt("n", 12).coerceAtLeast(1)
    fun wallCount(ctx: Context) = sp(ctx).getInt("wn", 24).coerceAtLeast(1)
    fun sig(ctx: Context): String = sp(ctx).getString("sig", "") ?: ""
    fun modelName(ctx: Context): String = sp(ctx).getString("name", "911 GT3 RS Weissach") ?: ""

    fun version(ctx: Context) = sp(ctx).getInt("ver", 1)
    fun zoomDir(ctx: Context) = File(ctx.cacheDir, "widget_zoom").apply { mkdirs() }

    /** Uygulama yeni kareleri yazdı: sürümü artır, eski yakınlaştırma kırpımlarını sil. */
    fun saveMeta(ctx: Context, sig: String, n: Int, wn: Int, name: String) {
        zoomDir(ctx).listFiles()?.forEach { it.delete() }
        sp(ctx).edit().putString("sig", sig).putInt("n", n).putInt("wn", wn).putString("name", name).putInt("ver", version(ctx) + 1).commit()
    }

    /** Uygulama henüz kare üretmediyse APK'daki varsayılan görünümün imzası (gereksiz yeniden üretimi önler). */
    fun sigOrDefault(ctx: Context): String {
        val s = sig(ctx); if (s.isNotEmpty()) return s
        return try { ctx.assets.open("$ASSET_DIR/sig.txt").bufferedReader().use { it.readText().trim() } } catch (e: Exception) { "" }
    }

    /** Karenin dosyası: uygulamanın ürettiği ya da APK'dan bir kez çıkarılan varsayılan. */
    fun file(ctx: Context, name: String): File? {
        val f = File(dir(ctx), "$name.webp"); if (f.exists()) return f
        val d = File(ctx.filesDir, "widget_default").apply { mkdirs() }
        val g = File(d, "$name.webp"); if (g.exists()) return g
        return try {
            val tmp = File(d, "$name.tmp")
            ctx.assets.open("$ASSET_DIR/$name.webp").use { inp -> tmp.outputStream().use { inp.copyTo(it) } }
            tmp.renameTo(g); g
        } catch (e: Exception) { null }
    }

    fun write(ctx: Context, name: String, bytes: ByteArray) {
        val tmp = File(dir(ctx), "$name.tmp")
        tmp.writeBytes(bytes)
        tmp.renameTo(File(dir(ctx), "$name.webp"))
    }

    /** Ölçeklenmiş kare; maxWidth piksele kadar küçültür (widget bellek sınırı için). */
    fun load(ctx: Context, name: String, maxWidth: Int = 900): Bitmap? {
        val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
        val f = file(ctx, name) ?: return null
        val bmp = try { BitmapFactory.decodeFile(f.absolutePath, opts) } catch (e: Exception) { null } ?: return null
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
