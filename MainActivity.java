package com.glassfy.funk;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.*;
import androidx.webkit.WebViewAssetLoader;

public class MainActivity extends Activity {
    static MainActivity inst;
    WebView wv;
    ValueCallback<Uri[]> fcb;

    /** Kirim perintah dari notifikasi ke halaman web (play, pause, next, prev, seek:detik). */
    static void cmd(String c) {
        final MainActivity m = inst;
        if (m == null || m.wv == null) return;
        m.wv.post(() -> m.wv.evaluateJavascript("window.nativeCmd&&nativeCmd('" + c + "')", null));
    }

    class Bridge {
        @JavascriptInterface
        public void update(String t, String a, String art, boolean playing, double pos, double dur) {
            Intent i = new Intent(MainActivity.this, MusicService.class).setAction("UPDATE")
                    .putExtra("t", t).putExtra("a", a).putExtra("p", playing)
                    .putExtra("pos", (long) pos).putExtra("d", (long) dur);
            if (art != null && !art.isEmpty()) i.putExtra("art", Base64.decode(art, Base64.DEFAULT));
            try { startForegroundService(i); } catch (Exception e) { try { startService(i); } catch (Exception ignored) {} }
        }
    }

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        inst = this;
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
        wv = new WebView(this);
        setContentView(wv);
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setAllowFileAccess(false);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        wv.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
        });
        wv.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (fcb != null) fcb.onReceiveValue(null);
                fcb = cb;
                try { startActivityForResult(p.createIntent(), 1); } catch (Exception e) { fcb = null; return false; }
                return true;
            }
        });
        wv.addJavascriptInterface(new Bridge(), "AndroidBridge");
        wv.loadUrl("https://appassets.androidplatform.net/assets/Glassfy.html");
    }

    @Override protected void onActivityResult(int req, int res, Intent data) {
        super.onActivityResult(req, res, data);
        if (req == 1 && fcb != null) {
            fcb.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(res, data));
            fcb = null;
        }
    }

    // Sengaja TIDAK memanggil wv.onPause() agar lagu tetap jalan di layar belakang.
    @Override public void onBackPressed() { moveTaskToBack(true); }

    @Override protected void onDestroy() {
        inst = null;
        stopService(new Intent(this, MusicService.class));
        if (wv != null) wv.destroy();
        super.onDestroy();
    }
}
