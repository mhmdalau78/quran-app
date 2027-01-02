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
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.JavascriptInterface;
import com.mhmdalau.mushaf.wird.WirdBridge;
import com.mhmdalau.mushaf.wird.WirdNotifier;
import com.mhmdalau.mushaf.wird.WirdScheduler;
import com.mhmdalau.mushaf.wird.AdhkarNotifier;
import com.mhmdalau.mushaf.wird.AdhkarScheduler;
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

    private static final String APP_VERSION = "1.2.2";
    private static final int BUILD_CODE = 16;
    // التطبيق بيقرا من ملفاته هو: المصحف كله جوه الـAPK، مفيش أي حاجة بتيجي من النت
    private static final String ASSET_HOST = "appassets.androidplatform.net";
    private static final String START_URL =
            "https://" + ASSET_HOST + "/index.html?appv=" + APP_VERSION + "&b=" + BUILD_CODE;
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

        // جسر بين صفحة الإعدادات وبين أندرويد (إشعارات الصلاة)
        web.addJavascriptInterface(new Bridge(), "MushafNative");

        // تنبيهات الورد والأذكار: قنوات + جدولة يومية
        try { WirdNotifier.ensureChannel(this); } catch (Throwable ignored) {}
        try { WirdScheduler.scheduleDaily(this); } catch (Throwable ignored) {}
        try { AdhkarNotifier.ensureChannel(this); } catch (Throwable ignored) {}
        try { AdhkarScheduler.scheduleAll(this); } catch (Throwable ignored) {}

        web.setWebChromeClient(new WebChromeClient());
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (u == null || !ASSET_HOST.equals(u.getHost())) return null;
                String path = u.getPath();
                if (path == null || path.length() == 0 || "/".equals(path)) path = "/index.html";
                String asset = "web" + path;
                try {
                    java.io.InputStream in = getAssets().open(asset);
                    return new WebResourceResponse(mimeOf(asset), null, 200, "OK", null, in);
                } catch (Exception e) {
                    try {
                        return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null,
                                new java.io.ByteArrayInputStream(new byte[0]));
                    } catch (Exception ignored) {
                        return null;
                    }
                }
            }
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
                // لو الصفحة نفسها مافيهاش صفحة الإعدادات، بنحقنها من ملفات التطبيق
                String inject = readAsset("settings_inject.js");
                if (inject != null && inject.length() > 0) view.evaluateJavascript(inject, null);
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
        if (("http".equals(scheme) || "https".equals(scheme)) && ASSET_HOST.equalsIgnoreCase(host)) {
            return false; // ملفات التطبيق نفسه
        }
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

    private String readAsset(String name) {
        try (java.io.InputStream in = getAssets().open(name)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            return new String(out.toByteArray(), "UTF-8");
        } catch (Exception e) {
            return null;
        }
    }

    /** نوع الملف عشان الويب فيو يعرف يقراه صح (خطوط، JSON، صفحات). */
    private static String mimeOf(String name) {
        String n = name.toLowerCase();
        if (n.endsWith(".html")) return "text/html";
        if (n.endsWith(".js")) return "application/javascript";
        if (n.endsWith(".json") || n.endsWith(".webmanifest")) return "application/json";
        if (n.endsWith(".css")) return "text/css";
        if (n.endsWith(".woff2")) return "font/woff2";
        if (n.endsWith(".woff")) return "font/woff";
        if (n.endsWith(".otf")) return "font/otf";
        if (n.endsWith(".ttf")) return "font/ttf";
        if (n.endsWith(".png")) return "image/png";
        if (n.endsWith(".svg")) return "image/svg+xml";
        if (n.endsWith(".mp3")) return "audio/mpeg";
        return "application/octet-stream";
    }

    // ===== جسر إعدادات إشعارات الصلاة =====
    public class Bridge {

        // ===== الورد اليومي والأذكار (موديول جافا في حزمة wird) =====
        private final WirdBridge wird = new WirdBridge(MainActivity.this);

        @JavascriptInterface
        public void setLastPage(int page) { try { wird.setLastPage(page); } catch (Throwable ignored) {} }

        @JavascriptInterface
        public void setWirdTarget(int pages) { try { wird.setWirdTarget(pages); } catch (Throwable ignored) {} }

        @JavascriptInterface
        public void setReminderTime(int hour, int minute) { try { wird.setReminderTime(hour, minute); } catch (Throwable ignored) {} }

        @JavascriptInterface
        public String getWirdJson() { try { return wird.getWirdJson(); } catch (Throwable t) { return "{}"; } }

        @JavascriptInterface
        public void setAdhkarEnabled(boolean on) { try { wird.setAdhkarEnabled(on); } catch (Throwable ignored) {} }

        @JavascriptInterface
        public void setAdhkarTimes(int mh, int mm, int eh, int em) { try { wird.setAdhkarTimes(mh, mm, eh, em); } catch (Throwable ignored) {} }

        @JavascriptInterface
        public String getAdhkarJson() { try { return wird.getAdhkarJson(); } catch (Throwable t) { return "{}"; } }

        @JavascriptInterface
        public String settings() {
            try {
                org.json.JSONObject o = new org.json.JSONObject();
                o.put("enabled", Prefs.enabled(MainActivity.this));
                o.put("adhan", Prefs.adhan(MainActivity.this));
                o.put("city", Prefs.city(MainActivity.this));
                o.put("method", Prefs.method(MainActivity.this));
                org.json.JSONArray pr = new org.json.JSONArray();
                for (int i = 0; i < Prefs.N; i++) pr.put(Prefs.prayerOn(MainActivity.this, i));
                o.put("prayers", pr);
                org.json.JSONArray names = new org.json.JSONArray();
                for (int i = 0; i < Prefs.N; i++) names.put(Prefs.NAMES_AR[i]);
                o.put("names", names);
                org.json.JSONArray times = new org.json.JSONArray();
                for (String t : PrayerScheduler.todayTimesText(MainActivity.this)) times.put(t);
                o.put("times", times);
                org.json.JSONArray cities = new org.json.JSONArray();
                for (String[] c : Prefs.CITIES) {
                    org.json.JSONObject co = new org.json.JSONObject();
                    co.put("id", c[0]); co.put("name", c[1]);
                    cities.put(co);
                }
                o.put("cities", cities);
                org.json.JSONArray methods = new org.json.JSONArray();
                for (String[] m : Prefs.METHODS) {
                    org.json.JSONObject mo = new org.json.JSONObject();
                    mo.put("id", m[0]); mo.put("name", m[1]);
                    methods.put(mo);
                }
                o.put("methods", methods);
                o.put("muezzin", Prefs.muezzin(MainActivity.this));
                org.json.JSONArray muezzins = new org.json.JSONArray();
                for (String[] z : Prefs.MUEZZINS) {
                    org.json.JSONObject zo = new org.json.JSONObject();
                    zo.put("id", z[0]); zo.put("name", z[1]);
                    muezzins.put(zo);
                }
                o.put("muezzins", muezzins);
                o.put("nextIndex", PrayerScheduler.nextIndex(MainActivity.this));
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public String status() {
            try {
                org.json.JSONObject o = new org.json.JSONObject();
                boolean notif = true;
                if (Build.VERSION.SDK_INT >= 33) {
                    notif = checkSelfPermission("android.permission.POST_NOTIFICATIONS")
                            == android.content.pm.PackageManager.PERMISSION_GRANTED;
                }
                o.put("notif", notif);
                android.app.AlarmManager am = (android.app.AlarmManager) getSystemService(Context.ALARM_SERVICE);
                o.put("exact", am != null && PrayerScheduler.canExact(am));
                android.os.PowerManager pm = (android.os.PowerManager) getSystemService(Context.POWER_SERVICE);
                o.put("battery", pm != null && pm.isIgnoringBatteryOptimizations(getPackageName()));
                o.put("playing", AdhanService.isPlaying());
                return o.toString();
            } catch (Exception e) {
                return "{}";
            }
        }

        @JavascriptInterface
        public void save(String json) {
            try {
                org.json.JSONObject o = new org.json.JSONObject(json);
                Prefs.setEnabled(MainActivity.this, o.optBoolean("enabled", false));
                Prefs.setAdhan(MainActivity.this, o.optBoolean("adhan", true));
                if (o.has("city")) Prefs.setCity(MainActivity.this, o.getString("city"));
                if (o.has("method")) Prefs.setMethod(MainActivity.this, o.getString("method"));
                if (o.has("muezzin")) Prefs.setMuezzin(MainActivity.this, o.getString("muezzin"));
                org.json.JSONArray pr = o.optJSONArray("prayers");
                if (pr != null) {
                    for (int i = 0; i < Prefs.N && i < pr.length(); i++) {
                        Prefs.setPrayerOn(MainActivity.this, i, pr.getBoolean(i));
                    }
                }
                Prefs.applyMethod(MainActivity.this);
                PrayerScheduler.reschedule(MainActivity.this);
                runOnUiThread(() -> {
                    try {
                        web.evaluateJavascript("window.mushafSettingsChanged&&window.mushafSettingsChanged()", null);
                    } catch (Exception ignored) { }
                });
            } catch (Exception ignored) { }
        }

        @JavascriptInterface
        public void askNotifications() {
            runOnUiThread(() -> {
                if (Build.VERSION.SDK_INT >= 33) {
                    requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 11);
                }
            });
        }

        @JavascriptInterface
        public void openBattery() {
            runOnUiThread(() -> {
                try {
                    Intent i = new Intent(android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS);
                    i.setData(Uri.parse("package:" + getPackageName()));
                    startActivity(i);
                } catch (Exception e) {
                    try {
                        startActivity(new Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS));
                    } catch (Exception ignored) { }
                }
            });
        }

        @JavascriptInterface
        public void openExactAlarm() {
            runOnUiThread(() -> {
                try {
                    if (Build.VERSION.SDK_INT >= 31) {
                        Intent i = new Intent(android.provider.Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                        i.setData(Uri.parse("package:" + getPackageName()));
                        startActivity(i);
                    }
                } catch (Exception ignored) { }
            });
        }

        @JavascriptInterface
        public void testAdhan() {
            runOnUiThread(() -> {
                try {
                    Notifications.ensureChannels(MainActivity.this);
                    Intent svc = new Intent(MainActivity.this, AdhanService.class);
                    int idx = PrayerScheduler.nextIndex(MainActivity.this);
                    svc.putExtra("index", idx < 0 ? 0 : idx);
                    if (Build.VERSION.SDK_INT >= 26) startForegroundService(svc);
                    else startService(svc);
                } catch (Exception e) {
                    AdhanService.playDirect(MainActivity.this);
                }
            });
        }

        @JavascriptInterface
        public void stopAdhan() {
            runOnUiThread(() -> {
                try {
                    Intent svc = new Intent(MainActivity.this, AdhanService.class);
                    svc.setAction(AdhanService.ACTION_STOP);
                    startService(svc);
                } catch (Exception ignored) { }
            });
        }
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] perms, int[] res) {
        super.onRequestPermissionsResult(code, perms, res);
        try {
            web.evaluateJavascript("window.mushafSettingsChanged&&window.mushafSettingsChanged()", null);
        } catch (Exception ignored) { }
    }

}
