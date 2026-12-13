package com.garaj.widget

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileOutputStream

/**
 * Widget görüntülerini dosya olarak verir (content://<paket>.frames/a03_l?z=1&v=7).
 * Bitmap'i widget'a doğrudan göndermek Android'in 1 MB aktarım sınırına takılır; dosya yolu ile
 * başlatıcı (One UI Home) görüntüyü kendisi okur. z: yakınlaştırma kademesi, v: kare sürümü (önbellek için).
 */
class FrameProvider : ContentProvider() {
    override fun onCreate() = true

    override fun getType(uri: Uri) = "image/webp"

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor? {
        val ctx = context ?: return null
        val name = uri.lastPathSegment?.takeIf { it.matches(Regex("(a[0-9]{2}_(o|l|h|lh))|(w[0-9]{2})")) } ?: return null
        val z = (uri.getQueryParameter("z")?.toIntOrNull() ?: 0).coerceIn(0, WidgetState.ZOOMS.size - 1)
        val file = resolve(ctx, name, z) ?: return null
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    private fun resolve(ctx: Context, name: String, z: Int): File? {
        val src = FrameStore.file(ctx, name) ?: return null
        if (z == 0) return src
        val out = File(FrameStore.zoomDir(ctx), "z${z}_$name.webp")
        if (out.exists() && out.lastModified() >= src.lastModified()) return out
        val bmp = BitmapFactory.decodeFile(src.absolutePath) ?: return src
        val crop = FrameStore.zoomed(bmp, WidgetState.ZOOMS[z])
        val tmp = File(out.parentFile, out.name + ".tmp")
        FileOutputStream(tmp).use { crop.compress(Bitmap.CompressFormat.WEBP_LOSSLESS, 100, it) }
        tmp.renameTo(out)
        if (crop != bmp) crop.recycle(); bmp.recycle()
        return out
    }

    override fun query(uri: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0

    companion object {
        fun uri(ctx: Context, name: String, z: Int): Uri =
            Uri.parse("content://${ctx.packageName}.frames/$name?z=$z&v=${FrameStore.version(ctx)}")
    }
}
