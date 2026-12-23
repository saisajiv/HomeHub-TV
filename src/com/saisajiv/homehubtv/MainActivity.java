package com.saisajiv.homehubtv;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.WindowManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Home Hub TV — fullscreen WebView wrapper for https://saisajiv.github.io/HomeHub/
 * Built for Android TV remotes (D-pad spatial focus) and touch/mouse.
 */
public class MainActivity extends Activity {

    private static final String HOME_URL = "https://saisajiv.github.io/HomeHub/";

    private WebView webView;
    private FrameLayout splash;
    private LinearLayout errorBox;
    private boolean pageLoaded = false;
    private final Handler handler = new Handler(Looper.getMainLooper());

    // Injected after every page load: visible focus ring + spatial D-pad navigation.
    private static final String DPAD_JS =
        "(function(){"
        + "if(window.__hhInstalled){window.__hhFocusFirst&&window.__hhFocusFirst();return;}"
        + "window.__hhInstalled=true;"
        + "var st=document.createElement('style');"
        + "st.textContent='.__hh-focus{outline:4px solid #a855f7!important;outline-offset:3px!important;"
        + "box-shadow:0 0 0 6px rgba(168,85,247,.35),0 10px 30px rgba(0,0,0,.5)!important;"
        + "border-radius:14px!important;z-index:99999!important;position:relative!important}';"
        + "document.head.appendChild(st);"
        + "var SEL='a[href],button,input,select,textarea,[tabindex]:not([tabindex=\"-1\"]),[onclick],[role=\"button\"]';"
        + "function visible(el){var r=el.getBoundingClientRect();"
        + "return r.width>4&&r.height>4&&r.bottom>0&&r.right>0&&r.top<innerHeight&&r.left<innerWidth"
        + "&&getComputedStyle(el).visibility!=='hidden'&&getComputedStyle(el).display!=='none';}"
        + "function items(){return Array.prototype.filter.call(document.querySelectorAll(SEL),visible);}"
        + "function setFocus(el){document.querySelectorAll('.__hh-focus').forEach(function(e){e.classList.remove('__hh-focus')});"
        + "if(!el)return;el.classList.add('__hh-focus');try{el.focus({preventScroll:true});}catch(e){el.focus();}"
        + "el.scrollIntoView({block:'nearest',inline:'nearest',behavior:'smooth'});}"
        + "window.__hhFocusFirst=function(){var it=items();if(it.length&&!document.querySelector('.__hh-focus'))setFocus(it[0]);};"
        + "function editing(){var a=document.activeElement;"
        + "return a&&(a.tagName==='INPUT'||a.tagName==='TEXTAREA')&&a.type!=='button'&&a.type!=='checkbox';}"
        + "window.__hhKey=function(dir){"
        + "var cur=document.querySelector('.__hh-focus')||document.activeElement;"
        + "if(dir==='center'){if(editing()){document.activeElement.blur();return;}"
        + "if(cur&&cur!==document.body){cur.click();}else{window.__hhFocusFirst();}return;}"
        + "if(editing()&&(dir==='left'||dir==='right')){var a=document.activeElement;"
        + "try{var p=a.selectionStart+(dir==='left'?-1:1);a.setSelectionRange(p,p);}catch(e){}return;}"
        + "var it=items();if(!it.length)return;"
        + "if(!cur||it.indexOf(cur)<0){setFocus(it[0]);return;}"
        + "var r=cur.getBoundingClientRect(),cx=r.left+r.width/2,cy=r.top+r.height/2,best=null,bs=1e18;"
        + "it.forEach(function(el){if(el===cur)return;var q=el.getBoundingClientRect(),"
        + "x=q.left+q.width/2,y=q.top+q.height/2,dx=x-cx,dy=y-cy,ok=false,primary=0,secondary=0;"
        + "if(dir==='left'&&dx<-4){ok=true;primary=-dx;secondary=Math.abs(dy);}"
        + "if(dir==='right'&&dx>4){ok=true;primary=dx;secondary=Math.abs(dy);}"
        + "if(dir==='up'&&dy<-4){ok=true;primary=-dy;secondary=Math.abs(dx);}"
        + "if(dir==='down'&&dy>4){ok=true;primary=dy;secondary=Math.abs(dx);}"
        + "if(ok){var s=primary+secondary*2.2;if(s<bs){bs=s;best=el;}}});"
        + "if(best)setFocus(best);"
        + "else window.scrollBy(dir==='left'?-320:dir==='right'?320:0,dir==='up'?-320:dir==='down'?320:0);"
        + "};"
        + "document.addEventListener('mouseover',function(e){"
        + "var t=e.target.closest?e.target.closest(SEL):null;if(t&&visible(t))setFocus(t);},true);"
        + "setTimeout(window.__hhFocusFirst,600);"
        + "})();";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        immersive();

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#070812"));

        webView = new WebView(this);
        webView.setBackgroundColor(Color.parseColor("#070812"));
        root.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        splash = buildSplash();
        root.addView(splash);

        errorBox = buildErrorBox();
        errorBox.setVisibility(View.GONE);
        root.addView(errorBox);

        setContentView(root);
        setupWebView();
        webView.loadUrl(HOME_URL);

        // Never trap the user on the splash if a load stalls.
        handler.postDelayed(new Runnable() {
            @Override public void run() { if (!pageLoaded) splash.setVisibility(View.GONE); }
        }, 15000);
    }

    private void immersive() {
        View decor = getWindow().getDecorView();
        int flags = View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        decor.setSystemUiVisibility(flags);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) immersive();
    }

    private FrameLayout buildSplash() {
        FrameLayout box = new FrameLayout(this);
        box.setBackgroundColor(Color.parseColor("#070812"));
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);

        TextView title = new TextView(this);
        title.setText("🏠  Home Hub TV");
        title.setTextColor(Color.WHITE);
        title.setTextSize(40);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Loading your hub…");
        sub.setTextColor(Color.parseColor("#c4b5fd"));
        sub.setTextSize(18);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 16, 0, 28);
        col.addView(sub);

        ProgressBar bar = new ProgressBar(this);
        col.addView(bar, new LinearLayout.LayoutParams(90, 90));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp.gravity = Gravity.CENTER;
        box.addView(col, lp);
        return box;
    }

    private LinearLayout buildErrorBox() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setBackgroundColor(Color.parseColor("#070812"));
        col.setPadding(60, 60, 60, 60);

        TextView title = new TextView(this);
        title.setText("📡  No connection");
        title.setTextColor(Color.WHITE);
        title.setTextSize(34);
        title.setGravity(Gravity.CENTER);
        col.addView(title);

        TextView sub = new TextView(this);
        sub.setText("Home Hub needs internet. Check the TV Wi-Fi, then try again.");
        sub.setTextColor(Color.parseColor("#c4b5fd"));
        sub.setTextSize(18);
        sub.setGravity(Gravity.CENTER);
        sub.setPadding(0, 16, 0, 32);
        col.addView(sub);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER);

        Button retry = makeButton("↻  Retry");
        retry.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                errorBox.setVisibility(View.GONE);
                splash.setVisibility(View.VISIBLE);
                pageLoaded = false;
                webView.loadUrl(HOME_URL);
            }
        });
        row.addView(retry);

        Button home = makeButton("🏠  Home Hub");
        home.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                errorBox.setVisibility(View.GONE);
                splash.setVisibility(View.VISIBLE);
                pageLoaded = false;
                webView.loadUrl(HOME_URL);
            }
        });
        LinearLayout.LayoutParams hp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        hp.leftMargin = 24;
        row.addView(home, hp);
        col.addView(row);
        return col;
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(20);
        b.setTextColor(Color.WHITE);
        b.setBackgroundColor(Color.parseColor("#7c3aed"));
        b.setPadding(48, 24, 48, 24);
        b.setFocusable(true);
        return b;
    }

    private void setupWebView() {
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setBuiltInZoomControls(false);
        s.setDisplayZoomControls(false);
        s.setSupportZoom(false);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        }
        s.setUserAgentString(s.getUserAgentString() + " HomeHubTV/1.0 (Android TV)");

        webView.setFocusable(true);
        webView.setFocusableInTouchMode(true);
        webView.requestFocus();

        webView.setWebChromeClient(new WebChromeClient());

        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                return handleUrl(request.getUrl().toString());
            }

            @SuppressWarnings("deprecation")
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(url);
            }

            private boolean handleUrl(String url) {
                if (url == null) return false;
                if (url.startsWith("http://") || url.startsWith("https://")) {
                    return false; // keep web links inside the TV app
                }
                // intent:, market:, tel:, mailto: etc. -> hand to the system if possible
                try {
                    Intent intent = url.startsWith("intent:")
                            ? Intent.parseUri(url, Intent.URI_INTENT_SCHEME)
                            : new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(intent);
                } catch (Exception e) {
                    Toast.makeText(MainActivity.this,
                            "That link can't open on this TV", Toast.LENGTH_SHORT).show();
                }
                return true;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                pageLoaded = true;
                splash.setVisibility(View.GONE);
                errorBox.setVisibility(View.GONE);
                view.evaluateJavascript(DPAD_JS, null);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request,
                                        WebResourceError error) {
                if (request.isForMainFrame()) showError();
            }

            @SuppressWarnings("deprecation")
            @Override
            public void onReceivedError(WebView view, int errorCode,
                                        String description, String failingUrl) {
                showError();
            }

            private void showError() {
                splash.setVisibility(View.GONE);
                errorBox.setVisibility(View.VISIBLE);
                // Focus Retry so the remote works immediately.
                View retry = ((LinearLayout) errorBox.getChildAt(2)).getChildAt(0);
                retry.requestFocus();
            }
        });
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN
                && errorBox.getVisibility() != View.VISIBLE) {
            switch (event.getKeyCode()) {
                case KeyEvent.KEYCODE_DPAD_LEFT:  return jsKey("left");
                case KeyEvent.KEYCODE_DPAD_RIGHT: return jsKey("right");
                case KeyEvent.KEYCODE_DPAD_UP:    return jsKey("up");
                case KeyEvent.KEYCODE_DPAD_DOWN:  return jsKey("down");
                case KeyEvent.KEYCODE_DPAD_CENTER:
                case KeyEvent.KEYCODE_ENTER:
                case KeyEvent.KEYCODE_NUMPAD_ENTER:
                    return jsKey("center");
                case KeyEvent.KEYCODE_MENU:
                    Toast.makeText(this, "Reloading Home Hub…", Toast.LENGTH_SHORT).show();
                    webView.loadUrl(HOME_URL);
                    return true;
                case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
                case KeyEvent.KEYCODE_MEDIA_PLAY:
                case KeyEvent.KEYCODE_MEDIA_PAUSE:
                    webView.evaluateJavascript(
                        "(function(){var v=document.querySelector('video,audio');"
                        + "if(v){if(v.paused)v.play();else v.pause();}})();", null);
                    return true;
                default:
                    break;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private boolean jsKey(String dir) {
        webView.evaluateJavascript(
                "window.__hhKey&&window.__hhKey('" + dir + "')", null);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (errorBox.getVisibility() == View.VISIBLE) {
            finish();
            return;
        }
        if (webView.canGoBack()) {
            webView.goBack();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Close Home Hub TV?")
                .setMessage("Go back to the TV home screen?")
                .setPositiveButton("Close", new android.content.DialogInterface.OnClickListener() {
                    @Override public void onClick(android.content.DialogInterface d, int w) { finish(); }
                })
                .setNegativeButton("Stay", null)
                .show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        webView.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        webView.onResume();
        immersive();
    }

    @Override
    protected void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        if (webView != null) {
            webView.destroy();
        }
        super.onDestroy();
    }
}
