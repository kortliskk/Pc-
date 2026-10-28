package com.limbo.emu.main;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import org.json.JSONObject;

import java.io.File;
import java.util.Locale;

/**
 * MOBIUS PC home shell. The actual QEMU implementation and native display are
 * provided by Limbo's QEMU-backed activity; this WebView never tries to execute
 * an ELF shared object as if it were a standalone binary.
 */
public final class MobiusHomeActivity extends Activity {
    private WebView webView;

    @SuppressWarnings("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);

        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(11, 16, 32));
        webView.getSettings().setJavaScriptEnabled(true);
        webView.getSettings().setDomStorageEnabled(true);
        webView.getSettings().setAllowFileAccess(true);
        webView.getSettings().setAllowContentAccess(false);
        webView.getSettings().setAllowFileAccessFromFileURLs(false);
        webView.getSettings().setAllowUniversalAccessFromFileURLs(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                // The shell is an offline local asset. Do not navigate to remote pages.
                return !"file".equalsIgnoreCase(request.getUrl().getScheme());
            }
        });
        webView.addJavascriptInterface(new MobiusBridge(), "MobiusNative");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/mobius/index.html");
    }

    private boolean qemuEnginePresent() {
        File libDir = new File(getApplicationInfo().nativeLibraryDir);
        return new File(libDir, "libqemu-system-x86_64.so").isFile()
                && new File(libDir, "liblimbo.so").isFile();
    }

    public final class MobiusBridge {
        @JavascriptInterface
        public String appVersion() {
            return "0.5.0-qemu";
        }

        @JavascriptInterface
        public String engineStatus() {
            if (!qemuEnginePresent()) {
                return "QEMU yerel kütüphaneleri APK içinde bulunamadı. Bu APK, gerçek motor entegrasyon derlemesiyle oluşturulmalı.";
            }
            return "QEMU x86_64 motoru APK içinde bulundu. Gerçek sanal makine yöneticisini açabilirsin.";
        }

        @JavascriptInterface
        public String startVM(String ignoredProfileJson) {
            if (!qemuEnginePresent()) {
                return "QEMU motoru bu uygulama paketinde bulunamadı. Motoru içeren derleme gerekli.";
            }
            runOnUiThread(() -> {
                try {
                    Intent intent = new Intent(MobiusHomeActivity.this, LimboEmuActivity.class);
                    startActivity(intent);
                } catch (Exception error) {
                    Toast.makeText(MobiusHomeActivity.this,
                            "QEMU açılamadı: " + error.getMessage(), Toast.LENGTH_LONG).show();
                }
            });
            return "Gerçek QEMU yöneticisi açılıyor. ISO, RAM, CPU, disk ve ağ ayarlarını açılan emülatör ekranından yapılandır.";
        }

        @JavascriptInterface
        public String pickIso(String ignoredCallback) {
            runOnUiThread(() -> Toast.makeText(MobiusHomeActivity.this,
                    "ISO dosyasını gerçek QEMU ekranındaki CD-ROM/Disk ayarından seç.",
                    Toast.LENGTH_LONG).show());
            return "ISO seçimi gerçek QEMU yöneticisindeki CD-ROM/Disk bölümünden yapılır.";
        }

        @JavascriptInterface
        public String stopVM() {
            return "Önyükleme veya kurulum sırasında veri kaybını önlemek için QEMU ekranındaki kapat/shutdown seçeneğini kullan.";
        }

        @JavascriptInterface
        public String vmStatus() {
            boolean ready = qemuEnginePresent();
            JSONObject status = new JSONObject();
            try {
                status.put("state", ready ? "HAZIR" : "MOTOR_YOK");
                status.put("message", ready
                        ? "QEMU motoru yüklü. Başlat düğmesi gerçek sanal makine yöneticisini açar."
                        : "Bu paket içinde QEMU motoru yok. Otomatik motor derlemesi tamamlanmalı.");
                status.put("running", false);
                status.put("log", ready
                        ? "MOBIUS PC 0.5.0\nQEMU çekirdeği mevcut. Konuk sistemi başlatmak için QEMU yöneticisinde makine/ISO seç."
                        : "MOBIUS PC 0.5.0\nQEMU yerel kütüphaneleri bulunamadı.");
            } catch (Exception ignored) { }
            return status.toString();
        }

        @JavascriptInterface
        public void toast(String message) {
            runOnUiThread(() -> Toast.makeText(MobiusHomeActivity.this,
                    message == null ? "" : message.substring(0, Math.min(message.length(), 180)),
                    Toast.LENGTH_SHORT).show());
        }
    }

    @Override
    protected void onDestroy() {
        if (webView != null) {
            webView.removeJavascriptInterface("MobiusNative");
            webView.destroy();
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (webView != null) {
            webView.evaluateJavascript("closeTopWindow()", null);
        } else {
            super.onBackPressed();
        }
    }
}
