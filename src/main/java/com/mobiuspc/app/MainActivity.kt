package com.mobiuspc.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import org.json.JSONObject

/** Standalone shell preview. The real QEMU engine build is produced by the CI workflow. */
class MainActivity : Activity() {
    private lateinit var webView: WebView

    @Suppress("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                View.SYSTEM_UI_FLAG_FULLSCREEN or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
            )
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.settings.allowContentAccess = false
        webView.settings.allowFileAccessFromFileURLs = false
        webView.settings.allowUniversalAccessFromFileURLs = false
        webView.webChromeClient = WebChromeClient()
        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean =
                request?.url?.scheme != "file"
        }
        webView.addJavascriptInterface(ShellBridge(), "MobiusNative")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
    }

    inner class ShellBridge {
        @JavascriptInterface fun appVersion(): String = "0.5.0-shell"

        @JavascriptInterface fun engineStatus(): String =
            "Bu yerel kabuk APK'sında QEMU motoru yok. Gerçek emülatör APK'sı için build-apk.yml iş akışını çalıştır."

        @JavascriptInterface fun startVM(profileJson: String): String {
            val message = "Bu APK kabuk önizlemesidir ve QEMU içermez. Gerçek motorlu sürümün derlemesi gerekir."
            runOnUiThread { Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show() }
            return message
        }

        @JavascriptInterface fun pickIso(callbackName: String): String {
            val message = "ISO dosyasını gerçek QEMU yöneticisinin CD-ROM/Disk ayarından seç."
            runOnUiThread {
                Toast.makeText(this@MainActivity, message, Toast.LENGTH_LONG).show()
                if (callbackName.matches(Regex("[A-Za-z0-9_\\$]+"))) {
                    webView.evaluateJavascript("window.$callbackName && window.$callbackName(null)", null)
                }
            }
            return message
        }

        @JavascriptInterface fun stopVM(): String =
            "Bu kabuk APK'sında çalışan QEMU süreci bulunmuyor."

        @JavascriptInterface fun vmStatus(): String = JSONObject().apply {
            put("state", "KABUK")
            put("message", "Bu kaynak modülünde gerçek QEMU yok; tam QEMU derlemesi otomatik iş akışındadır.")
            put("running", false)
            put("log", "MOBIUS PC 0.5.0\nKabuk önizlemesi çalışıyor. QEMU motoru ayrı olarak derlenmelidir.")
        }.toString()

        @JavascriptInterface fun toast(message: String) {
            runOnUiThread {
                Toast.makeText(this@MainActivity, message.take(180), Toast.LENGTH_SHORT).show()
            }
        }
    }

    override fun onDestroy() {
        if (::webView.isInitialized) {
            webView.removeJavascriptInterface("MobiusNative")
            webView.destroy()
        }
        super.onDestroy()
    }

    @Deprecated("Deprecated in Android API")
    override fun onBackPressed() {
        if (::webView.isInitialized) webView.evaluateJavascript("closeTopWindow()", null)
        else super.onBackPressed()
    }
}
