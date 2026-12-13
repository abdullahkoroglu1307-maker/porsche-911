package com.garaj.widget

import android.annotation.SuppressLint
import android.app.Activity
import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.webkit.WebViewAssetLoader

/** 3D uygulamayı (assets/www/index.html) tam ekran WebView içinde açar. */
class MainActivity : Activity() {

    private lateinit var web: WebView
    private var fileCallback: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        setContentView(web)
        web.setBackgroundColor(0xFF0B0C0E.toInt())

        // APK içindeki dosyalar; türü açıkça verilir (modül betikleri doğru tür olmadan çalışmaz)
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/") { path ->
                try {
                    WebResourceResponse(mimeOf(path), if (mimeOf(path).startsWith("text/")) "utf-8" else null, assets.open(path))
                } catch (e: Exception) { null }
            }
            .build()

        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            allowFileAccess = false
        }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                val pick = Intent(Intent.ACTION_GET_CONTENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("*/*")
                return try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(Intent.createChooser(pick, getString(R.string.pick_model)), REQ_FILE)
                    true
                } catch (e: Exception) {
                    fileCallback = null
                    false
                }
            }
        }
        web.addJavascriptInterface(Bridge(), "AndroidBridge")
        web.loadUrl("https://appassets.androidplatform.net/assets/www/index.html")
    }

    @Deprecated("Activity API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_FILE) {
            fileCallback?.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data))
            fileCallback = null
        }
    }

    override fun onPause() { web.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }

    /** Sayfa ile Android arasındaki köprü: widget / kilit ekranı karelerini kaydeder. */
    inner class Bridge {
        private val nameRx = Regex("(a[0-9]{2}_(o|l|h|lh))|(w[0-9]{2})")

        @JavascriptInterface
        fun saveFrame(name: String, base64: String) {
            if (!name.matches(nameRx)) return
            FrameStore.write(applicationContext, name, Base64.decode(base64, Base64.DEFAULT))
        }

        @JavascriptInterface
        fun framesDone(count: Int, sig: String, n: Int, wn: Int, name: String) {
            FrameStore.saveMeta(applicationContext, sig, n, wn, name)
            CarWidgetProvider.refreshAll(applicationContext)
        }

        @JavascriptInterface
        fun frameSig(): String = FrameStore.sigOrDefault(applicationContext)

        // ---- canlı duvar kâğıdı: sahne videosu parça parça gelir, saat ayarı ayrı saklanır
        @JavascriptInterface
        fun saveWallChunk(index: Int, total: Int, base64: String) {
            WallStore.writeChunk(applicationContext, index, total, Base64.decode(base64, Base64.DEFAULT))
        }

        @JavascriptInterface
        fun wallDone(scene: String, clockJson: String, depth: Boolean) {
            WallStore.setDepth(applicationContext, depth)
            WallStore.setClock(applicationContext, clockJson)
            WallStore.setMode(applicationContext, "video", scene)
        }

        @JavascriptInterface
        fun wallClock(clockJson: String) { WallStore.setClock(applicationContext, clockJson) }

        @JavascriptInterface
        fun wallMode(mode: String, clockJson: String) {
            WallStore.setClock(applicationContext, clockJson)
            WallStore.setMode(applicationContext, if (mode == "video") "video" else "frames")
        }

        @JavascriptInterface
        fun setWallpaper() {
            runOnUiThread {
                val live = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                    .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(this@MainActivity, CarWallpaperService::class.java))
                try { startActivity(live) } catch (e: Exception) {
                    try { startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) } catch (e2: Exception) {
                        Toast.makeText(this@MainActivity, getString(R.string.wallpaper_name), Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }
    }

    private fun mimeOf(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
        "html", "htm" -> "text/html"
        "js", "mjs" -> "text/javascript"
        "css" -> "text/css"
        "json" -> "application/json"
        "wasm" -> "application/wasm"
        "glb" -> "model/gltf-binary"
        "webp" -> "image/webp"
        "png" -> "image/png"
        "jpg", "jpeg" -> "image/jpeg"
        "svg" -> "image/svg+xml"
        else -> "application/octet-stream"
    }

    companion object { private const val REQ_FILE = 42 }
}
