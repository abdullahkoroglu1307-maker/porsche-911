package com.garaj.widget

import android.app.KeyguardManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES11Ext
import android.opengl.GLES20
import android.opengl.GLUtils
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.Surface
import android.view.SurfaceHolder
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.Calendar

/**
 * Sahne videosunu (wall.mp4) donanım çözücüsüyle döngüde oynatır ve üstüne canlı saati çizer.
 * Tüm çizim kendi iş parçacığında, OpenGL ES 2 ile yapılır; duvar kâğıdı görünmezken video durur.
 */
class VideoWallEngine(private val svc: android.service.wallpaper.WallpaperService, private val engine: android.service.wallpaper.WallpaperService.Engine) {
    private val ctx: Context = svc.applicationContext
    private var thread: HandlerThread? = null
    private var h: Handler? = null
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var config: EGLConfig? = null
    private var oesTex = 0; private var clockTex = 0
    private var progVideo = 0; private var progClock = 0; private var progClockD = 0
    private var st: SurfaceTexture? = null
    private var player: MediaPlayer? = null
    private var vw = 0; private var vh = 0
    private var sw = 1; private var sh = 1
    private var visible = false
    private var loadedVer = -1; private var loadedTime = 0L
    private var clockKey = ""; private var clockH = 0; private var clockShown = true; private var lastLockCheck = 0L
    private val tex = FloatArray(16)
    private val quad: FloatBuffer = ByteBuffer.allocateDirect(16 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(floatArrayOf(-1f, -1f, 0f, 0f, 1f, -1f, 1f, 0f, -1f, 1f, 0f, 1f, 1f, 1f, 1f, 1f)); position(0) }

    fun surfaceCreated(holder: SurfaceHolder) {
        val t = HandlerThread("garaj-wall").apply { start() }
        thread = t; h = Handler(t.looper)
        h?.post { glInit(holder.surface); openVideo() }
    }

    fun surfaceChanged(w: Int, hgt: Int) { h?.post { sw = w; sh = hgt; clockKey = ""; draw() } }

    fun visibility(v: Boolean) {
        visible = v
        h?.post {
            if (v) {
                val f = WallStore.video(ctx)
                if (WallStore.version(ctx) != loadedVer || f.lastModified() != loadedTime) openVideo() else player?.start()
                clockKey = ""
            } else player?.pause()
        }
    }

    fun destroy() {
        val hh = h ?: return
        hh.post {
            try { player?.release() } catch (e: Exception) { }
            player = null; st?.release(); st = null
            if (display != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
                EGL14.eglDestroySurface(display, eglSurface); EGL14.eglDestroyContext(display, context); EGL14.eglTerminate(display)
            }
            display = EGL14.EGL_NO_DISPLAY
            thread?.quitSafely()
        }
        h = null
    }

    // ---------------------------------------------------------------- GL
    private fun glInit(surface: Surface) {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        val ver = IntArray(2); EGL14.eglInitialize(display, ver, 0, ver, 1)
        val attrs = intArrayOf(EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_NONE)
        val cfgs = arrayOfNulls<EGLConfig>(1); val n = IntArray(1)
        EGL14.eglChooseConfig(display, attrs, 0, cfgs, 0, 1, n, 0); config = cfgs[0]
        context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0)
        eglSurface = EGL14.eglCreateWindowSurface(display, config, surface, intArrayOf(EGL14.EGL_NONE), 0)
        EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)
        val ids = IntArray(2); GLES20.glGenTextures(2, ids, 0); oesTex = ids[0]; clockTex = ids[1]
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, clockTex)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        progVideo = program(
            "attribute vec2 aPos; attribute vec2 aUv; uniform mat4 uTex; uniform vec4 uCrop; varying vec2 vUv;" +
                "void main(){ gl_Position = vec4(aPos, 0.0, 1.0); vUv = (uTex * vec4(aUv * uCrop.xy + uCrop.zw, 0.0, 1.0)).xy; }",
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float; uniform samplerExternalOES uT; varying vec2 vUv;" +
                "void main(){ gl_FragColor = texture2D(uT, vUv); }")
        progClock = program(
            "attribute vec2 aPos; attribute vec2 aUv; uniform vec4 uRect; varying vec2 vUv;" +
                "void main(){ vec2 p = uRect.xy + (aPos * 0.5 + 0.5) * uRect.zw; gl_Position = vec4(p, 0.0, 1.0); vUv = vec2(aUv.x, 1.0 - aUv.y); }",
            "precision mediump float; uniform sampler2D uT; varying vec2 vUv; void main(){ gl_FragColor = texture2D(uT, vUv); }")
        // derinlik: saat, videonun sağ üstündeki araba siluetinin olduğu yerde kesilir (saat arabanın arkasında kalır)
        progClockD = program(
            "attribute vec2 aPos; attribute vec2 aUv; uniform vec4 uRect; uniform vec4 uCrop; uniform mat4 uTex; varying vec2 vUv; varying vec2 vM;" +
                "void main(){ vec2 p = uRect.xy + (aPos * 0.5 + 0.5) * uRect.zw; gl_Position = vec4(p, 0.0, 1.0); vUv = vec2(aUv.x, 1.0 - aUv.y);" +
                " vec2 s = (p * 0.5 + 0.5) * uCrop.xy + uCrop.zw; vM = (uTex * vec4(2.0 / 3.0 + s.x / 3.0, 0.5 + s.y * 0.5, 0.0, 1.0)).xy; }",
            "#extension GL_OES_EGL_image_external : require\nprecision mediump float; uniform sampler2D uT; uniform samplerExternalOES uM; varying vec2 vUv; varying vec2 vM;" +
                "void main(){ float m = smoothstep(0.25, 0.75, texture2D(uM, vM).r); gl_FragColor = texture2D(uT, vUv) * (1.0 - m); }")
        val s = SurfaceTexture(oesTex)
        s.setOnFrameAvailableListener({ h?.post { draw() } }, h)
        st = s
    }

    private fun shader(type: Int, src: String): Int {
        val s = GLES20.glCreateShader(type); GLES20.glShaderSource(s, src); GLES20.glCompileShader(s); return s
    }
    private fun program(vs: String, fs: String): Int {
        val p = GLES20.glCreateProgram()
        GLES20.glAttachShader(p, shader(GLES20.GL_VERTEX_SHADER, vs)); GLES20.glAttachShader(p, shader(GLES20.GL_FRAGMENT_SHADER, fs))
        GLES20.glBindAttribLocation(p, 0, "aPos"); GLES20.glBindAttribLocation(p, 1, "aUv")
        GLES20.glLinkProgram(p); return p
    }

    // ---------------------------------------------------------------- video
    private fun openVideo() {
        val f = WallStore.video(ctx); val s = st ?: return
        try { player?.release() } catch (e: Exception) { }
        player = null
        loadedVer = WallStore.version(ctx); loadedTime = f.lastModified()
        if (!f.exists()) { draw(); return }
        try {
            val mp = MediaPlayer()
            mp.setDataSource(f.absolutePath)
            val surf = Surface(s); mp.setSurface(surf); surf.release()
            mp.isLooping = true; mp.setVolume(0f, 0f)
            mp.setOnVideoSizeChangedListener { _, w, hh -> vw = w; vh = hh }
            mp.prepare(); vw = mp.videoWidth; vh = mp.videoHeight
            if (visible) mp.start()
            player = mp
        } catch (e: Exception) { player = null; draw() }
    }

    private fun clockVisibleHere(c: WallStore.Clock): Boolean {
        if (c.where == "both") return true
        val now = SystemClock.uptimeMillis()
        if (now - lastLockCheck > 700) {
            lastLockCheck = now
            val km = ctx.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            val locked = km.isKeyguardLocked
            clockShown = if (c.where == "lock") locked else !locked
        }
        return clockShown
    }

    private fun updateClock(c: WallStore.Clock) {
        val cal = Calendar.getInstance()
        val key = "${cal.get(Calendar.HOUR_OF_DAY)}:${cal.get(Calendar.MINUTE)}|${WallStore.version(ctx)}|$sw"
        if (key == clockKey) return
        clockKey = key
        val bh = if (c.style == "tall") (sw * 1.45f).toInt().coerceAtMost(sh) else (sw * 0.62f).toInt()
        val bmp: Bitmap = ClockPainter.paint(sw, bh, c) ?: run { clockH = 0; return }
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, clockTex)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        clockH = bh; bmp.recycle()
    }

    private fun draw() {
        if (display == EGL14.EGL_NO_DISPLAY) return
        try { st?.updateTexImage(); st?.getTransformMatrix(tex) } catch (e: Exception) { }
        GLES20.glViewport(0, 0, sw, sh)
        GLES20.glClearColor(0.03f, 0.035f, 0.045f, 1f); GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT)
        quad.position(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 16, quad); GLES20.glEnableVertexAttribArray(0)
        quad.position(2)
        GLES20.glVertexAttribPointer(1, 2, GLES20.GL_FLOAT, false, 16, quad); GLES20.glEnableVertexAttribArray(1)
        val depthVid = WallStore.depth(ctx) && vw * 10 > vh * 6  // renk + sağ üstte siluet
        var cx = 1f; var cy = 1f; var ox = 0f; var oy = 0f
        if (player != null && vw > 0) {
            // centre-crop the video to the screen (only the colour part when the silhouette rides along)
            val cw = if (depthVid) vw * 2f / 3f else vw.toFloat()
            val va = cw / vh; val sa = sw.toFloat() / sh
            var sx = 1f; var sy = 1f
            if (va > sa) sx = sa / va else sy = va / sa
            cx = sx; cy = sy; ox = (1 - sx) / 2; oy = (1 - sy) / 2
            val k = if (depthVid) 2f / 3f else 1f
            GLES20.glUseProgram(progVideo)
            GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(progVideo, "uTex"), 1, false, tex, 0)
            GLES20.glUniform4f(GLES20.glGetUniformLocation(progVideo, "uCrop"), sx * k, sy, ox * k, oy)
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex)
            GLES20.glUniform1i(GLES20.glGetUniformLocation(progVideo, "uT"), 0)
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        }
        val c = WallStore.clock(ctx)
        if (c.style != "none" && clockVisibleHere(c)) {
            updateClock(c)
            if (clockH > 0) {
                val top = ClockPainter.topFrac(c)
                val hN = clockH.toFloat() / sh * 2f
                val y0 = 1f - top * 2f - hN
                GLES20.glEnable(GLES20.GL_BLEND); GLES20.glBlendFunc(GLES20.GL_ONE, GLES20.GL_ONE_MINUS_SRC_ALPHA)
                val useD = depthVid && c.style == "tall" && player != null
                val pr = if (useD) progClockD else progClock
                GLES20.glUseProgram(pr)
                GLES20.glUniform4f(GLES20.glGetUniformLocation(pr, "uRect"), -1f, y0, 2f, hN)
                GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, clockTex)
                GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uT"), 0)
                if (useD) {
                    GLES20.glUniform4f(GLES20.glGetUniformLocation(pr, "uCrop"), cx, cy, ox, oy)
                    GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(pr, "uTex"), 1, false, tex, 0)
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE1)
                    GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, oesTex)
                    GLES20.glUniform1i(GLES20.glGetUniformLocation(pr, "uM"), 1)
                    GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
                }
                GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
                GLES20.glDisable(GLES20.GL_BLEND)
            }
        }
        EGL14.eglSwapBuffers(display, eglSurface)
        // no new video frame while paused: still refresh the clock once a minute
        if (player == null || player?.isPlaying != true) h?.postDelayed({ if (visible) draw() }, 30_000)
    }
}
