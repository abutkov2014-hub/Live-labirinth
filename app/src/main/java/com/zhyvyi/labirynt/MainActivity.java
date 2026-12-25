package com.zhyvyi.labirynt;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;

/** Гра повністю лежить у assets/index.html і працює без інтернету. */
public class MainActivity extends Activity {
    private WebView web;
    private FrameLayout root;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        root = new FrameLayout(this);
        root.setBackgroundColor(Color.WHITE);
        // відступи під рядок стану та навігацію
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(insets.getSystemWindowInsetLeft(), insets.getSystemWindowInsetTop(),
                    insets.getSystemWindowInsetRight(), insets.getSystemWindowInsetBottom());
            return insets.consumeSystemWindowInsets();
        });
        web = new WebView(this);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);  // запам'ятовує фігурку та колір фону
        s.setTextZoom(100);
        s.setMediaPlaybackRequiresUserGesture(false);  // музика грає одразу після запуску
        // гра повідомляє колір фону, щоб системні панелі збігалися з ним
        web.addJavascriptInterface(new Bridge(), "Android");
        root.addView(web);
        setContentView(root);
        web.loadUrl("file:///android_asset/index.html");
    }

    private class Bridge {
        @JavascriptInterface
        public void setColor(String hex, boolean dark) {
            runOnUiThread(() -> {
                int color = Color.parseColor(hex);
                root.setBackgroundColor(color);
                web.setBackgroundColor(color);
                getWindow().setStatusBarColor(color);
                getWindow().setNavigationBarColor(color);
                int light = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
                getWindow().getDecorView().setSystemUiVisibility(dark ? 0 : light);
            });
        }
    }

    // у фоні гра мовчить
    @Override protected void onPause() {
        web.evaluateJavascript("window.appPause&&appPause(true)", null);
        web.onPause();
        super.onPause();
    }
    @Override protected void onResume() {
        super.onResume();
        web.onResume();
        web.evaluateJavascript("window.appPause&&appPause(false)", null);
    }
    @Override protected void onDestroy() { web.destroy(); super.onDestroy(); }
}
