package com.varunrocks93.swasthrasoi;

import android.app.Activity;
import android.content.pm.ActivityInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

/**
 * Swasth Rasoi: a locked-down window onto the Swasth Rasoi web app.
 * Only the Swasth Rasoi site may load in the main frame; links that try to open
 * youtube.com (logo, "Watch on YouTube", end screens) are blocked.
 */
public class MainActivity extends Activity {

    private static final String HOME = "https://varunrocks93.github.io/swasth-rasoi/";
    private static final String HOST = "varunrocks93.github.io";
    private static final String PATH = "/swasth-rasoi";

    private WebView web;
    private FrameLayout root;
    private View fullView;
    private WebChromeClient.CustomViewCallback fullCallback;
    private long lastToast;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Window w = getWindow();
        w.setStatusBarColor(Color.parseColor("#1f3a2a"));
        w.setNavigationBarColor(Color.parseColor("#0f1712"));

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0f1712"));
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        setContentView(root);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setSupportMultipleWindows(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " SwasthRasoiApp/1.0");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                if (!req.isForMainFrame()) return false;
                return !allowed(req.getUrl());
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest req, WebResourceError err) {
                if (req.isForMainFrame()) showOffline();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View v, CustomViewCallback cb) {
                if (fullView != null) { cb.onCustomViewHidden(); return; }
                fullView = v;
                fullCallback = cb;
                root.addView(v, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
                setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });

        if (state != null) web.restoreState(state);
        else web.loadUrl(HOME);
    }

    private boolean allowed(Uri u) {
        String host = u.getHost();
        String path = u.getPath() == null ? "" : u.getPath();
        boolean ok = "https".equals(u.getScheme()) && HOST.equals(host) && path.startsWith(PATH);
        if (!ok) {
            long now = System.currentTimeMillis();
            if (now - lastToast > 3000) {
                lastToast = now;
                Toast.makeText(this, "Swasth Rasoi mein sirf chuni hui videos chalti hain 🌿", Toast.LENGTH_SHORT).show();
            }
        }
        return ok;
    }

    private void exitFullscreen() {
        if (fullView == null) return;
        root.removeView(fullView);
        fullView = null;
        if (fullCallback != null) fullCallback.onCustomViewHidden();
        fullCallback = null;
        web.setVisibility(View.VISIBLE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
    }

    private void showOffline() {
        String html = "<html><body style='margin:0;display:grid;place-items:center;height:100vh;"
                + "background:#0f1712;color:#eef0f6;font-family:sans-serif;text-align:center'>"
                + "<div><h2>Internet nahi mil raha</h2><p>Connection check karke dobara try karein.</p>"
                + "<a href='" + HOME + "' style='display:inline-block;padding:12px 22px;border-radius:12px;"
                + "background:#e8890c;color:#1b1206;text-decoration:none;font-weight:600'>Dobara try karein</a>"
                + "</div></body></html>";
        web.loadDataWithBaseURL(HOME, html, "text/html", "utf-8", HOME);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (fullView != null) { exitFullscreen(); return; }
        if (web.canGoBack()) { web.goBack(); return; }
        super.onBackPressed();
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            root.removeAllViews();
            web.destroy();
        }
        super.onDestroy();
    }
}
