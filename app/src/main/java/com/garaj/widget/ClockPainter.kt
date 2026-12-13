package com.garaj.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import java.util.Calendar

/** Saati şeffaf bir bitmap'e çizer (uygulamadaki önizlemeyle aynı stiller). */
object ClockPainter {
    private val DAYS = arrayOf("Pazar", "Pazartesi", "Salı", "Çarşamba", "Perşembe", "Cuma", "Cumartesi")
    private val MONTHS = arrayOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")

    /** Saat bloğunun ekrandaki dikey yeri (0..1, bloğun üst kenarı). */
    fun topFrac(c: WallStore.Clock) = if (c.style == "tall") when (c.pos) { "mid" -> 0.18f; "bot" -> 0.5f; else -> 0.06f }
        else when (c.pos) { "mid" -> 0.34f; "bot" -> 0.66f; else -> 0.09f }

    fun paint(w: Int, h: Int, c: WallStore.Clock): Bitmap? {
        if (c.style == "none") return null
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val cal = Calendar.getInstance()
        val hh = "%02d".format(cal.get(Calendar.HOUR_OF_DAY)); val mm = "%02d".format(cal.get(Calendar.MINUTE))
        val date = "${cal.get(Calendar.DAY_OF_MONTH)} ${MONTHS[cal.get(Calendar.MONTH)]} ${DAYS[cal.get(Calendar.DAY_OF_WEEK) - 1]}"
        val sz = when (c.size) { "s" -> 0.13f; "l" -> 0.25f; else -> 0.19f } * w
        val p = Paint(Paint.ANTI_ALIAS_FLAG or Paint.SUBPIXEL_TEXT_FLAG).apply {
            color = c.color; textAlign = Paint.Align.CENTER; setShadowLayer(w * 0.03f, 0f, w * 0.004f, 0x73000000)
        }
        var y = 0f
        if (c.date) {
            p.typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); p.textSize = w * 0.038f; p.letterSpacing = 0.03f
            y += p.textSize * 1.05f; cv.drawText(date, w / 2f, y, p); y += w * 0.012f
        }
        p.letterSpacing = 0f; p.textSize = sz
        when (c.style) {
            "bold" -> { p.typeface = Typeface.create("sans-serif-black", Typeface.NORMAL); p.letterSpacing = -0.03f }
            "race" -> { p.typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD_ITALIC); p.letterSpacing = -0.03f }
            "stack" -> p.typeface = Typeface.create("sans-serif", Typeface.BOLD)
            "mono" -> p.typeface = Typeface.create("monospace", Typeface.NORMAL)
            else -> { p.typeface = Typeface.create("sans-serif-thin", Typeface.NORMAL); p.letterSpacing = -0.02f }
        }
        val fm = p.fontMetrics
        if (c.style == "tall") {
            // One UI derinlik saati: üst üste, ince, dar ve uzun rakamlar
            p.typeface = Typeface.create("sans-serif-condensed-light", Typeface.NORMAL)
            p.textSize = when (c.size) { "s" -> 0.30f; "l" -> 0.50f; else -> 0.40f } * w; p.letterSpacing = -0.035f
            val asc = -p.fontMetrics.ascent; val sy = 1.5f
            cv.save(); cv.scale(1f, sy, w / 2f, y)
            var yy = y + asc * 0.9f; cv.drawText(hh, w / 2f, yy, p)
            yy += asc * 0.86f; cv.drawText(mm, w / 2f, yy, p)
            cv.restore()
            return bmp
        }
        if (c.style == "stack") {
            y += -fm.ascent * 0.92f; cv.drawText(hh, w / 2f, y, p)
            y += (-fm.ascent) * 0.86f; cv.drawText(mm, w / 2f, y, p)
        } else {
            y += -fm.ascent * 0.95f
            if (c.style == "mono") {
                val ghost = Paint(p).apply { alpha = 26; clearShadowLayer() }
                cv.drawText("88:88", w / 2f, y, ghost)
            }
            cv.drawText("$hh:$mm", w / 2f, y, p)
            if (c.style == "race") {
                val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(213, 0, 28) }
                val bw = w * 0.26f; val top = y + w * 0.02f
                cv.drawRoundRect(RectF((w - bw) / 2, top, (w + bw) / 2, top + w * 0.012f), w * 0.006f, w * 0.006f, bar)
            }
        }
        return bmp
    }
}
