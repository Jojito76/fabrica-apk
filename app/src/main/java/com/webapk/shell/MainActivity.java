package com.webapk.shell;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

public class MainActivity extends Activity {

    private static final String DESKTOP_UA =
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) "
                    + "Chrome/124.0.0.0 Safari/537.36";

    private FrameLayout root;
    private WebView web;
    private CursorView cursor;
    private View fullscreenView;
    private WebChromeClient.CustomViewCallback fullscreenCallback;
    private float density;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        density = getResources().getDisplayMetrics().density;

        root = new FrameLayout(this);
        web = new WebView(this);
        root.addView(web, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        if (BuildConfig.USE_CURSOR) {
            cursor = new CursorView(this);
            root.addView(cursor, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        setContentView(root);
        hideSystemUi();

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setBuiltInZoomControls(false);

        // Quitamos la marca "; wv" para que las webs no nos traten como app de segunda
        String ua = s.getUserAgentString().replace("; wv", "");
        if (BuildConfig.DESKTOP_MODE) ua = DESKTOP_UA;
        s.setUserAgentString(ua);

        CookieManager cm = CookieManager.getInstance();
        cm.setAcceptCookie(true);
        cm.setAcceptThirdPartyCookies(web, true);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(url);
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return handleUrl(req.getUrl().toString());
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onShowCustomView(View view, CustomViewCallback callback) {
                if (fullscreenView != null) {
                    callback.onCustomViewHidden();
                    return;
                }
                fullscreenView = view;
                fullscreenCallback = callback;
                root.addView(view, new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
                web.setVisibility(View.GONE);
                if (cursor != null) cursor.bringToFront();
                hideSystemUi();
            }

            @Override
            public void onHideCustomView() {
                exitFullscreen();
            }
        });

        if (saved != null) {
            web.restoreState(saved);
        } else {
            web.loadUrl(BuildConfig.START_URL);
        }
        web.requestFocus();
    }

    /** http/https se queda dentro; otros esquemas (intent:, mailto:...) se abren fuera. */
    private boolean handleUrl(String url) {
        if (url.startsWith("http://") || url.startsWith("https://")) return false;
        try {
            Intent i = url.startsWith("intent:")
                    ? Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                    : new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "No se puede abrir este enlace", Toast.LENGTH_SHORT).show();
        }
        return true;
    }

    private void exitFullscreen() {
        if (fullscreenView == null) return;
        root.removeView(fullscreenView);
        fullscreenView = null;
        if (fullscreenCallback != null) fullscreenCallback.onCustomViewHidden();
        fullscreenCallback = null;
        web.setVisibility(View.VISIBLE);
        if (cursor != null) cursor.bringToFront();
        hideSystemUi();
    }

    private void hideSystemUi() {
        root.setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemUi();
    }

    // ===================== Mando de la tele =====================

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        int code = e.getKeyCode();

        // Botón Menú: enciende/apaga el cursor
        if (cursor != null && code == KeyEvent.KEYCODE_MENU) {
            if (e.getAction() == KeyEvent.ACTION_UP) {
                boolean show = cursor.getVisibility() != View.VISIBLE;
                cursor.setVisibility(show ? View.VISIBLE : View.GONE);
                Toast.makeText(this, show ? "Cursor activado" : "Cursor desactivado",
                        Toast.LENGTH_SHORT).show();
            }
            return true;
        }

        if (cursor != null && cursor.getVisibility() == View.VISIBLE) {
            float step = 10 * density * Math.min(1 + e.getRepeatCount() / 2f, 6f);
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_UP:
                    if (e.getAction() == KeyEvent.ACTION_DOWN) moveCursor(0, -step);
                    return true;
                case KeyEvent.KEYCODE_DPAD_DOWN:
                    if (e.getAction() == KeyEvent.ACTION_DOWN) moveCursor(0, step);
                    return true;
                case KeyEvent.KEYCODE_DPAD_LEFT:
                    if (e.getAction() == KeyEvent.ACTION_DOWN) moveCursor(-step, 0);
                    return true;
                case KeyEvent.KEYCODE_DPAD_RIGHT:
                    if (e.getAction() == KeyEvent.ACTION_DOWN) moveCursor(step, 0);
                    return true;
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_NUMPAD_ENTER:
                case KeyEvent.KEYCODE_BUTTON_A:
                    if (e.getAction() == KeyEvent.ACTION_DOWN && e.getRepeatCount() == 0) {
                        clickAtCursor();
                    }
                    return true;
                default:
                    break;
            }
        }
        return super.dispatchKeyEvent(e);
    }

    private void moveCursor(float dx, float dy) {
        float[] over = cursor.move(dx, dy);
        if (over[0] != 0 || over[1] != 0) {
            // El cursor toca el borde: hacemos scroll de la web
            int sx = Math.round(Math.signum(over[0]) * Math.abs(dx) * 3 / density);
            int sy = Math.round(Math.signum(over[1]) * Math.abs(dy) * 3 / density);
            scrollAt(sx, sy);
        }
    }

    /** Scroll del elemento que hay bajo el cursor (o de la página entera). */
    private void scrollAt(int dx, int dy) {
        View target = fullscreenView != null ? fullscreenView : web;
        if (target != web) return;
        int cx = Math.round(cursor.getCursorX() / density);
        int cy = Math.round(cursor.getCursorY() / density);
        String js = "(function(x,y,dx,dy){var el=document.elementFromPoint(x,y);"
                + "while(el&&el!==document.body&&el!==document.documentElement){"
                + "var s=getComputedStyle(el);"
                + "if((dy&&el.scrollHeight>el.clientHeight&&/(auto|scroll)/.test(s.overflowY))||"
                + "(dx&&el.scrollWidth>el.clientWidth&&/(auto|scroll)/.test(s.overflowX)))"
                + "{el.scrollBy(dx,dy);return;}el=el.parentElement;}"
                + "window.scrollBy(dx,dy);})(" + cx + "," + cy + "," + dx + "," + dy + ");";
        web.evaluateJavascript(js, null);
    }

    /** Simula un toque de dedo donde está el cursor. */
    private void clickAtCursor() {
        View target = fullscreenView != null ? fullscreenView : web;
        float x = cursor.getCursorX();
        float y = cursor.getCursorY();
        long t = SystemClock.uptimeMillis();
        MotionEvent down = MotionEvent.obtain(t, t, MotionEvent.ACTION_DOWN, x, y, 0);
        down.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        MotionEvent up = MotionEvent.obtain(t, t + 60, MotionEvent.ACTION_UP, x, y, 0);
        up.setSource(InputDevice.SOURCE_TOUCHSCREEN);
        target.dispatchTouchEvent(down);
        target.dispatchTouchEvent(up);
        down.recycle();
        up.recycle();
        if (target == web) web.requestFocus();
    }

    // ===================== Botón Atrás y ciclo de vida =====================

    @Override
    public void onBackPressed() {
        if (fullscreenView != null) {
            exitFullscreen();
        } else if (web.canGoBack()) {
            web.goBack();
        } else {
            super.onBackPressed();
        }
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
        CookieManager.getInstance().flush();
    }

    @Override
    protected void onResume() {
        super.onResume();
        web.onResume();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
