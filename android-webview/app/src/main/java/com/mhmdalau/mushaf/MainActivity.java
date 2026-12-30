package com.mhmdalau.mushaf;

import android.annotation.SuppressLint;
import android.app.DownloadManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.webkit.CookieManager;
import android.webkit.DownloadListener;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;
import android.app.Activity;
import android.app.DownloadManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class MainActivity extends Activity {

    private static final String APP_VERSION = "1.0.9";
    private static final int BUILD_CODE = 12;
    private static final String START_URL =
            "https://quran-app-mido-443e.vercel.app/?appv=" + APP_VERSION + "&b=" + BUILD_CODE;
    private static final String HOST = "quran-app-mido-443e.vercel.app";

    private WebView web;
    private FrameLayout splash;
    private LinearLayout updateBar;
    private SharedPreferences prefs;
    private long pendingDownloadId = -1;
    private static final String VERSION_URL =
            "https://raw.githubusercontent.com/mhmdalau78/quran-app/main/public/version.json";
    private static final long CHECK_EVERY_MS = 3L * 60L * 60L * 1000L;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.parseColor("#0B1C16"));

        web = new WebView(this);
        web.setLayoutParams(new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        web.setBackgroundColor(Color.parseColor("#0B1C16"));

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setSupportZoom(false);
        s.setBuiltInZoomControls(false);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            s.setSafeBrowsingEnabled(true);
        }
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true);

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest req) {
                return handleUrl(req.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                return handleUrl(Uri.parse(url));
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                hideSplash();
                // علامة النسخة بتتكتب من التطبيق نفسه، مش محتاجة أي تحديث للموقع
                view.evaluateJavascript(
                    "(function(){try{var e=document.getElementById('appver');" +
                    "if(e)e.textContent='الإصدار " + APP_VERSION + " · تطبيق';}catch(x){}})()", null);
            }
        });

        web.setDownloadListener(new DownloadListener() {
            @Override
            public void onDownloadStart(String url, String userAgent, String disposition,
                                        String mime, long size) {
                try {
                    DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
                    r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    String name = android.webkit.URLUtil.guessFileName(url, disposition, mime);
                    r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, name);
                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    if (dm != null) dm.enqueue(r);
                    Toast.makeText(MainActivity.this, "بيتم تحميل الملف", Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    openOutside(Uri.parse(url));
                }
            }
        });

        splash = new FrameLayout(this);
        splash.setBackgroundColor(Color.parseColor("#0B1C16"));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(260, 260);
        lp.gravity = android.view.Gravity.CENTER;
        splash.addView(logo, lp);

        root.addView(web);
        root.addView(splash, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        prefs = getSharedPreferences("app", MODE_PRIVATE);
        updateBar = buildUpdateBar();
        root.addView(updateBar, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
                android.view.Gravity.BOTTOM));

        setContentView(root);

        // المحتوى ما ينزلش تحت شريط الحالة ولا تحت أزرار التنقل
        final FrameLayout contentRoot = root;
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                int top, bottom, left, right;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    android.graphics.Insets bars = insets.getInsets(
                            WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                    top = bars.top; bottom = bars.bottom; left = bars.left; right = bars.right;
                } else {
                    top = insets.getSystemWindowInsetTop();
                    bottom = insets.getSystemWindowInsetBottom();
                    left = insets.getSystemWindowInsetLeft();
                    right = insets.getSystemWindowInsetRight();
                }
                contentRoot.setPadding(left, top, right, bottom);
                return insets;
            }
        });

        if (Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                    android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT,
                    new android.window.OnBackInvokedCallback() {
                        @Override
                        public void onBackInvoked() {
                            handleBack();
                        }
                    });
        }

        getWindow().setStatusBarColor(Color.parseColor("#0B1C16"));
        getWindow().setNavigationBarColor(Color.parseColor("#0B1C16"));
        getWindow().getDecorView().setSystemUiVisibility(0); // أيقونات فاتحة على الخلفية الغامقة
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            getWindow().setNavigationBarDividerColor(Color.parseColor("#0B1C16"));
        }

        // نسخة جديدة من التطبيق: نمسح كاش المستند مرة واحدة عشان ما يفتحش نسخة قديمة
        int lastBuild = prefs.getInt("lastBuild", -1);
        if (lastBuild != BUILD_CODE) {
            web.clearCache(true);
            prefs.edit().putInt("lastBuild", BUILD_CODE).apply();
        }

        if (saved != null) {
            web.restoreState(saved);
            hideSplash();
        } else {
            web.loadUrl(START_URL);
        }
        checkForUpdate(true);
    }

    private boolean handleUrl(Uri uri) {
        String scheme = uri.getScheme() == null ? "" : uri.getScheme();
        String host = uri.getHost() == null ? "" : uri.getHost();
        if (("http".equals(scheme) || "https".equals(scheme)) && HOST.equalsIgnoreCase(host)) {
            return false; // keep it inside the app
        }
        if ("http".equals(scheme) || "https".equals(scheme)) {
            return false; // still inside the app: no hand-off to any browser
        }
        openOutside(uri); // mailto:, tel:, intent: and the like
        return true;
    }

    private void openOutside(Uri uri) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (ActivityNotFoundException ignored) {
        }
    }

    private void hideSplash() {
        if (splash != null && splash.getVisibility() == View.VISIBLE) {
            splash.animate().alpha(0f).setDuration(220).withEndAction(new Runnable() {
                @Override
                public void run() {
                    splash.setVisibility(View.GONE);
                }
            }).start();
        }
    }

    private boolean backPending = false;

    // الرجوع: لو إحنا جوه صفحة سورة نرجع لقائمة السور، ولو إحنا في القائمة نقفل التطبيق
    private static final String BACK_SCRIPT =
        "(function(){try{" +
        "var reader=document.getElementById('reader');" +
        "var inReader=!!reader && !reader.hidden;" +
        "if(inReader){var b=document.getElementById('back');" +
        "if(b){b.click();return 'handled';}" +
        "var home=document.getElementById('home');" +
        "if(home){home.hidden=false;if(reader)reader.hidden=true;return 'handled';}" +
        "}" +
        "return 'exit';" +
        "}catch(e){return 'exit';}})()";

    private void goHomeRoute() {
        if (web == null) { finish(); return; }
        web.loadUrl(START_URL);
    }

    private LinearLayout buildUpdateBar() {
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(android.view.Gravity.CENTER_VERTICAL);
        bar.setPadding(dp(14), dp(8), dp(10), dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(Color.parseColor("#123B2E"));
        bg.setCornerRadius(dp(14));
        bg.setStroke(dp(1), Color.parseColor("#C8A25B"));
        bar.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(10), 0, dp(10), dp(10));
        bar.setLayoutParams(lp);
        bar.setVisibility(View.GONE);

        TextView t = new TextView(this);
        t.setText("في تحديث جديد للتطبيق");
        t.setTextColor(Color.parseColor("#F1EAD9"));
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bar.addView(t, tp);

        Button go = new Button(this);
        go.setText("تحديث");
        go.setAllCaps(false);
        go.setTextColor(Color.parseColor("#0B1C16"));
        GradientDrawable gb = new GradientDrawable();
        gb.setColor(Color.parseColor("#C8A25B"));
        gb.setCornerRadius(dp(20));
        go.setBackground(gb);
        go.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startUpdateDownload(); }
        });
        bar.addView(go);

        Button no = new Button(this);
        no.setText("✕");
        no.setAllCaps(false);
        no.setTextColor(Color.parseColor("#C8A25B"));
        no.setBackgroundColor(Color.TRANSPARENT);
        no.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putInt("dismissed", prefs.getInt("publishedCode", 0)).apply();
                updateBar.setVisibility(View.GONE);
            }
        });
        bar.addView(no);
        return bar;
    }

    private int dp(int v) {
        return Math.round(getResources().getDisplayMetrics().density * v);
    }

    private void checkForUpdate(final boolean force) {
        long last = prefs.getLong("lastCheck", 0);
        long now = System.currentTimeMillis();
        if (!force && now - last < CHECK_EVERY_MS) return;
        prefs.edit().putLong("lastCheck", now).apply();
        new Thread(new Runnable() {
            @Override public void run() {
                HttpURLConnection con = null;
                try {
                    URL u = new URL(VERSION_URL + "?t=" + (System.currentTimeMillis() / 60000));
                    con = (HttpURLConnection) u.openConnection();
                    con.setConnectTimeout(8000);
                    con.setReadTimeout(8000);
                    con.setRequestProperty("Cache-Control", "no-cache");
                    if (con.getResponseCode() != 200) return;
                    StringBuilder sb = new StringBuilder();
                    BufferedReader br = new BufferedReader(new InputStreamReader(con.getInputStream(), "UTF-8"));
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();
                    final JSONObject o = new JSONObject(sb.toString());
                    final int code = o.optInt("versionCode", 0);
                    final String name = o.optString("versionName", "");
                    final String url = o.optString("apkUrl", "");
                    final int dismissed = prefs.getInt("dismissed", 0);
                    int running;
                    try { running = getPackageManager().getPackageInfo(getPackageName(), 0).versionCode; }
                    catch (Exception e) { running = 0; }
                    prefs.edit().putInt("publishedCode", code).apply();
                    if (code > running && code != dismissed && url.length() > 0) {
                        prefs.edit().putString("apkUrl", url).putString("apkName", name).apply();
                        new Handler(Looper.getMainLooper()).post(new Runnable() {
                            @Override public void run() { if (updateBar != null) updateBar.setVisibility(View.VISIBLE); }
                        });
                    }
                } catch (Exception ignored) {
                    // من غير نت أو الخدمة واقعة: نسكت خالص
                } finally {
                    if (con != null) con.disconnect();
                }
            }
        }).start();
    }

    private void startUpdateDownload() {
        final String url = prefs.getString("apkUrl", "");
        if (url.length() == 0) return;
        try {
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            r.setMimeType("application/vnd.android.package-archive");
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "mushaf-" + prefs.getString("apkName", "update") + ".apk");
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) return;
            pendingDownloadId = dm.enqueue(r);
            updateBar.setVisibility(View.GONE);
            Toast.makeText(this, "بيتم تحميل التحديث، وبعد ما يخلص اضغط تثبيت", Toast.LENGTH_LONG).show();
            registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context ctx, Intent intent) {
                    if (pendingDownloadId < 0) return;
                    Uri file = dm.getUriForDownloadedFile(pendingDownloadId);
                    pendingDownloadId = -1;
                    try { unregisterReceiver(this); } catch (Exception ignored) {}
                    if (file == null) return;
                    Intent i = new Intent(Intent.ACTION_VIEW);
                    i.setDataAndType(file, "application/vnd.android.package-archive");
                    i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
                    try { startActivity(i); } catch (Exception ignored) {}
                }
            }, new IntentFilter(DownloadManager.ACTION_DOWNLOAD_COMPLETE));
        } catch (Exception ignored) {
            Toast.makeText(this, "مش قادر أحمّل التحديث دلوقتي", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean inSurahRoute() {
        String u = web == null ? null : web.getUrl();
        if (u == null) return false;
        int h = u.indexOf('#');
        if (h < 0) return false;
        String frag = u.substring(h + 1);
        return frag.startsWith("p") || frag.startsWith("/p") || frag.startsWith("/page");
    }

    private void handleBack() {
        if (web == null) { finish(); return; }
        // القرار من الرابط نفسه الأول: أي حاجة غير قائمة السور معناها إننا جوه سورة
        if (inSurahRoute()) { goHomeRoute(); return; }
        if (backPending) return;
        backPending = true;
        final boolean[] answered = {false};
        try {
            web.evaluateJavascript(BACK_SCRIPT, new android.webkit.ValueCallback<String>() {
                @Override
                public void onReceiveValue(String value) {
                    answered[0] = true;
                    backPending = false;
                    boolean handled = value != null && value.contains("handled");
                    if (handled) return;
                    if (web != null && web.canGoBack()) { web.goBack(); return; }
                    if (web != null && !START_URL.equals(web.getUrl())) { goHomeRoute(); return; }
                    finish();
                }
            });
        } catch (Exception e) {
            backPending = false;
            goHomeRoute();
            return;
        }
        // لو الصفحة ما ردّتش بسرعة، نروح لقائمة السور بدل ما نقفل التطبيق
        web.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (!answered[0]) {
                    backPending = false;
                    goHomeRoute();
                }
            }
        }, 600);
    }

    @Override
    public void onBackPressed() {
        handleBack();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs != null) checkForUpdate(false);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (web != null) web.saveState(out);
    }

    @Override
    protected void onDestroy() {
        if (web != null) {
            web.loadUrl("about:blank");
            web.destroy();
        }
        super.onDestroy();
    }
}
