package com.mhmdalau.mushaf.wird;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONException;
import org.json.JSONObject;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/**
 * Local daily-wird (Quran reading) progress. Single source of truth shared by
 * the alarm, the home-screen widget and the WebView UI (via WirdBridge).
 * Storage: SharedPreferences "wird_prefs" — no server, no account.
 */
public final class WirdStore {

    public static final String PREFS = "wird_prefs";
    public static final int TOTAL_PAGES = 604;
    public static final int DEFAULT_TARGET = 5;
    public static final int DEFAULT_HOUR = 20;
    public static final int DEFAULT_MINUTE = 0;

    private static final String KEY_TARGET = "wird_target_pages";
    private static final String KEY_LAST_PAGE = "last_page";
    private static final String KEY_TODAY_PAGES = "today_pages";
    private static final String KEY_TODAY_DATE = "today_date";
    private static final String KEY_STREAK = "streak";
    private static final String KEY_LAST_DONE_DATE = "last_done_date";
    private static final String KEY_REMINDER_HOUR = "reminder_hour";
    private static final String KEY_REMINDER_MINUTE = "reminder_minute";

    private final SharedPreferences p;

    public WirdStore(Context c) {
        p = c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static String fmt(Date d) {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.US).format(d);
    }

    private static String today() {
        return fmt(new Date());
    }

    private static String yesterday() {
        Calendar c = Calendar.getInstance();
        c.add(Calendar.DAY_OF_YEAR, -1);
        return fmt(c.getTime());
    }

    private void rollover() {
        if (!today().equals(p.getString(KEY_TODAY_DATE, ""))) {
            p.edit().putString(KEY_TODAY_DATE, today()).putInt(KEY_TODAY_PAGES, 0).apply();
        }
    }

    public int target() {
        return Math.max(1, p.getInt(KEY_TARGET, DEFAULT_TARGET));
    }

    public void setTarget(int pages) {
        p.edit().putInt(KEY_TARGET, Math.max(1, Math.min(pages, TOTAL_PAGES))).apply();
    }

    public int lastPage() {
        return Math.max(1, Math.min(p.getInt(KEY_LAST_PAGE, 1), TOTAL_PAGES));
    }

    public void setLastPage(int page) {
        p.edit().putInt(KEY_LAST_PAGE, Math.max(1, Math.min(page, TOTAL_PAGES))).apply();
    }

    public int todayPages() {
        rollover();
        return p.getInt(KEY_TODAY_PAGES, 0);
    }

    public boolean doneToday() {
        return todayPages() >= target();
    }

    public int streak() {
        return p.getInt(KEY_STREAK, 0);
    }

    public int reminderHour() {
        return p.getInt(KEY_REMINDER_HOUR, DEFAULT_HOUR);
    }

    public int reminderMinute() {
        return p.getInt(KEY_REMINDER_MINUTE, DEFAULT_MINUTE);
    }

    public void setReminderTime(int hour, int minute) {
        p.edit().putInt(KEY_REMINDER_HOUR, Math.max(0, Math.min(hour, 23)))
                .putInt(KEY_REMINDER_MINUTE, Math.max(0, Math.min(minute, 59)))
                .apply();
    }

    /**
     * Call on every page turn from the WebView. Counts forward progress only
     * (jumping back and re-reading the same pages does not double-count).
     */
    public void onPageRead(int page) {
        rollover();
        int previous = lastPage();
        setLastPage(page);
        if (page > previous) {
            p.edit().putInt(KEY_TODAY_PAGES, todayPages() + (page - previous)).apply();
        }
        if (doneToday()) {
            markDone();
        }
    }

    private void markDone() {
        String t = today();
        if (t.equals(p.getString(KEY_LAST_DONE_DATE, ""))) {
            return;
        }
        int s = yesterday().equals(p.getString(KEY_LAST_DONE_DATE, "")) ? streak() + 1 : 1;
        p.edit().putString(KEY_LAST_DONE_DATE, t).putInt(KEY_STREAK, s).apply();
    }

    /** Progress snapshot for the WebView UI (JSON string). */
    public String toJson() {
        try {
            JSONObject o = new JSONObject();
            o.put("target", target());
            o.put("todayPages", todayPages());
            o.put("done", doneToday());
            o.put("lastPage", lastPage());
            o.put("streak", streak());
            o.put("reminderHour", reminderHour());
            o.put("reminderMinute", reminderMinute());
            o.put("totalPages", TOTAL_PAGES);
            return o.toString();
        } catch (JSONException e) {
            return "{}";
        }
    }
}
