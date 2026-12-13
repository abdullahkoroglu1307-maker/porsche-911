package com.garaj.widget

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.webkit.WebViewAssetLoader

/**
 * Widget'taki arabaya dokununca açılan gerçek 3D katman: ana ekranın üstünde şeffaf bir pencere,
 * araba gerçek zamanlı 3D döner; parmakla çevrilir, iki parmakla yakınlaştırılır. Kapatınca ana ekrana dönülür.
 */
class FloatActivity : Activity() {
    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        web = WebView(this)
        web.setBackgroundColor(Color.TRANSPARENT)
        setContentView(web)
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/") { path ->
                try {
                    val m = mime(path)
                    WebResourceResponse(m, if (m.startsWith("text/")) "utf-8" else null, assets.open(path))
                } catch (e: Exception) { null }
            }
            .build()
        with(web.settings) { javaScriptEnabled = true; domStorageEnabled = true; mediaPlaybackRequiresUserGesture = false; allowFileAccess = false }
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)
        }
        web.addJavascriptInterface(object {
            @JavascriptInterface fun close() { runOnUiThread { finish() } }
        }, "AndroidBridge")
        val i = intent
        val hash = "float&a=${i.getIntExtra("a", 0)}&n=${i.getIntExtra("n", 12)}&l=${if (i.getBooleanExtra("l", false)) 1 else 0}&h=${if (i.getBooleanExtra("h", false)) 1 else 0}"
        web.loadUrl("https://appassets.androidplatform.net/assets/www/index.html#$hash")
    }

    override fun onPause() { web.onPause(); super.onPause() }
    override fun onResume() { super.onResume(); web.onResume() }
    override fun onDestroy() { web.destroy(); super.onDestroy() }

    companion object {
        fun mime(path: String): String = when (path.substringAfterLast('.', "").lowercase()) {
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

        fun intent(ctx: Context): Intent = Intent(ctx, FloatActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            .putExtra("a", WidgetState.angle(ctx)).putExtra("n", FrameStore.count(ctx))
            .putExtra("l", WidgetState.lights(ctx)).putExtra("h", WidgetState.hazards(ctx))
    }
}
