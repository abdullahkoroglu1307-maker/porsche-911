package com.garaj.widget

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder

/**
 * Kilit ekranı / ana ekran canlı duvar kâğıdı. Araba saatin altında, koyu stüdyo zemininde yavaşça döner.
 * Ekran kapalıyken ya da duvar kâğıdı görünmüyorken hiç çizim yapmaz; görünürken saniyede 12 kare.
 */
class CarWallpaperService : WallpaperService() {
    override fun onCreateEngine(): Engine =
        if (WallStore.mode(applicationContext) == "video" && WallStore.video(applicationContext).exists()) VideoEngine() else CarEngine()

    /** Sahne videosu + canlı saat (VideoWallEngine). */
    inner class VideoEngine : Engine() {
        private val v = VideoWallEngine(this@CarWallpaperService, this)
        override fun onSurfaceCreated(holder: SurfaceHolder) { super.onSurfaceCreated(holder); v.surfaceCreated(holder) }
        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { super.onSurfaceChanged(holder, format, width, height); v.surfaceChanged(width, height) }
        override fun onVisibilityChanged(visible: Boolean) { v.visibility(visible) }
        override fun onSurfaceDestroyed(holder: SurfaceHolder) { v.destroy(); super.onSurfaceDestroyed(holder) }
        override fun onDestroy() { v.destroy(); super.onDestroy() }
    }

    inner class CarEngine : Engine() {
        private val handler = Handler(Looper.getMainLooper())
        private var visible = false
        private var start = 0L
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        private var cacheIdx = -1
        private var cacheA: android.graphics.Bitmap? = null
        private var cacheB: android.graphics.Bitmap? = null
        private val tick = object : Runnable { override fun run() { draw(); if (visible) handler.postDelayed(this, 83) } }

        override fun onVisibilityChanged(v: Boolean) {
            visible = v
            handler.removeCallbacks(tick)
            if (v) { if (start == 0L) start = SystemClock.uptimeMillis(); handler.post(tick) }
        }

        override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) { draw() }
        override fun onSurfaceDestroyed(holder: SurfaceHolder) { visible = false; handler.removeCallbacks(tick) }
        override fun onDestroy() { handler.removeCallbacks(tick); cacheA?.recycle(); cacheB?.recycle() }

        private fun frames(i: Int, n: Int, w: Int) {
            if (i == cacheIdx) return
            val nextA = if (i == (cacheIdx + 1) % n && cacheB != null) cacheB else FrameStore.load(applicationContext, FrameStore.wallName(i), w)
            cacheB = FrameStore.load(applicationContext, FrameStore.wallName((i + 1) % n), w)
            cacheA = nextA
            cacheIdx = i
        }

        private var clockBmp: android.graphics.Bitmap? = null
        private var clockKey = ""
        private fun drawClock(c: Canvas, w: Int, h: Int) {
            val ck = WallStore.clock(applicationContext)
            if (ck.style == "none") return
            if (ck.where != "both") {
                val km = getSystemService(KEYGUARD_SERVICE) as android.app.KeyguardManager
                if ((ck.where == "lock") != km.isKeyguardLocked) return
            }
            val cal = java.util.Calendar.getInstance()
            val key = "${cal.get(java.util.Calendar.HOUR_OF_DAY)}:${cal.get(java.util.Calendar.MINUTE)}|${WallStore.version(applicationContext)}|$w"
            if (key != clockKey) { clockBmp?.recycle(); clockBmp = ClockPainter.paint(w, (w * 0.62f).toInt(), ck); clockKey = key }
            clockBmp?.let { c.drawBitmap(it, 0f, h * ClockPainter.topFrac(ck), null) }
        }

        private fun draw() {
            val holder = surfaceHolder
            val c: Canvas = try { holder.lockCanvas() } catch (e: Exception) { null } ?: return
            try {
                val w = c.width.toFloat(); val h = c.height.toFloat()
                // matte studio: dark gradient wall, soft floor light under the car
                paint.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(0xFF0E1013.toInt(), 0xFF07080A.toInt(), 0xFF141619.toInt()), floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w, h, paint)
                val cy = h * 0.6f
                paint.shader = RadialGradient(w / 2, cy + w * 0.12f, w * 0.6f, 0x332C3036, 0x00000000, Shader.TileMode.CLAMP)
                c.drawRect(0f, 0f, w, h, paint)
                paint.shader = null

                val n = FrameStore.wallCount(applicationContext)
                val t = (SystemClock.uptimeMillis() - start) / 1000.0
                val pos = (t / 1.1) % n                  // ~26 s for a full turn
                val i = pos.toInt(); val f = (pos - i).toFloat()
                frames(i, n, (w * 0.95f).toInt())
                val a = cacheA ?: return
                val bw = w * 0.92f; val bh = bw * a.height / a.width
                val dst = RectF((w - bw) / 2, cy - bh / 2, (w + bw) / 2, cy + bh / 2)
                paint.alpha = 255; c.drawBitmap(a, null as Rect?, dst, paint)
                cacheB?.let { paint.alpha = (f * 255).toInt(); c.drawBitmap(it, null as Rect?, dst, paint); paint.alpha = 255 }
                drawClock(c, w.toInt(), h.toInt())
            } finally {
                try { holder.unlockCanvasAndPost(c) } catch (e: Exception) { }
            }
        }
    }
}
