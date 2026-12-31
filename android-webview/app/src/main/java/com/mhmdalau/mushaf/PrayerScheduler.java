package com.mhmdalau.mushaf;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/** جدولة إشعارات الصلاة: منبه دقيق لكل صلاة، وإعادة الجدولة بعد كل صلاة وبعد إعادة التشغيل. */
public final class PrayerScheduler {

    public static final String ACTION_PRAYER = "com.mhmdalau.mushaf.PRAYER";
    private static final int BASE_CODE = 4100;

    private PrayerScheduler() {}

    /** مواقيت اليوم بالملي ثانية (نفس ترتيب PrayerTimes: فجر، ظهر، عصر، مغرب، عشاء). */
    public static long[] todayTimes(Context c) {
        Prefs.applyMethod(c);
        Calendar cal = Calendar.getInstance();
        int y = cal.get(Calendar.YEAR), m = cal.get(Calendar.MONTH) + 1, d = cal.get(Calendar.DAY_OF_MONTH);
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        double off = tz.getOffset(cal.getTimeInMillis()) / 3600000.0;
        double[] hours = PrayerTimes.dayTimes(Prefs.lat(c), Prefs.lon(c), off, y, m, d);
        long[] out = new long[5];
        for (int i = 0; i < 5; i++) {
            long base = cal.getTimeInMillis() - (cal.get(Calendar.HOUR_OF_DAY) * 3600000L
                    + cal.get(Calendar.MINUTE) * 60000L + cal.get(Calendar.SECOND) * 1000L
                    + cal.get(Calendar.MILLISECOND));
            out[i] = base + Math.round(hours[i] * 3600000.0);
        }
        return out;
    }

    public static String[] todayTimesText(Context c) {
        long[] t = todayTimes(c);
        String[] s = new String[5];
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("HH:mm", java.util.Locale.US);
        for (int i = 0; i < 5; i++) s[i] = f.format(new java.util.Date(t[i]));
        return s;
    }

    /** وقت الصلاة الجاية، أو 0 لو الإشعارات مقفولة. */
    public static long nextTime(Context c) {
        if (!Prefs.enabled(c)) return 0;
        long now = System.currentTimeMillis();
        long[] t = todayTimes(c);
        for (int i = 0; i < 5; i++) if (Prefs.prayerOn(c, i) && t[i] > now) return t[i];
        return 0;
    }

    public static int nextIndex(Context c) {
        long now = System.currentTimeMillis();
        long[] t = todayTimes(c);
        for (int i = 0; i < 5; i++) if (Prefs.prayerOn(c, i) && t[i] > now) return i;
        return -1;
    }

    public static void cancelAll(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        for (int i = 0; i < 5; i++) am.cancel(pending(c, i));
    }

    private static PendingIntent pending(Context c, int i) {
        Intent it = new Intent(c, PrayerReceiver.class);
        it.setAction(ACTION_PRAYER);
        it.putExtra("index", i);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, BASE_CODE + i, it, flags);
    }

    /** بتظبط منبه لكل صلاة مفعّلة على أقرب وقت جاي ليها. */
    public static void reschedule(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        cancelAll(c);
        if (!Prefs.enabled(c)) return;

        long now = System.currentTimeMillis();
        long[] today = todayTimes(c);
        long[] tomorrow = tomorrowTimes(c);
        boolean exact = canExact(am);

        for (int i = 0; i < 5; i++) {
            if (!Prefs.prayerOn(c, i)) continue;
            long at = today[i] > now ? today[i] : tomorrow[i];
            if (at <= now) continue;
            PendingIntent pi = pending(c, i);
            try {
                if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            } catch (SecurityException e) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi);
            }
        }
    }

    public static long[] tomorrowTimes(Context c) {
        Prefs.applyMethod(c);
        Calendar cal = Calendar.getInstance();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        int y = cal.get(Calendar.YEAR), m = cal.get(Calendar.MONTH) + 1, d = cal.get(Calendar.DAY_OF_MONTH);
        java.util.TimeZone tz = java.util.TimeZone.getDefault();
        double off = tz.getOffset(cal.getTimeInMillis()) / 3600000.0;
        double[] hours = PrayerTimes.dayTimes(Prefs.lat(c), Prefs.lon(c), off, y, m, d);
        long base = cal.getTimeInMillis() - (cal.get(Calendar.HOUR_OF_DAY) * 3600000L
                + cal.get(Calendar.MINUTE) * 60000L + cal.get(Calendar.SECOND) * 1000L
                + cal.get(Calendar.MILLISECOND));
        long[] out = new long[5];
        for (int i = 0; i < 5; i++) out[i] = base + Math.round(hours[i] * 3600000.0);
        return out;
    }

    public static boolean canExact(AlarmManager am) {
        if (Build.VERSION.SDK_INT >= 31) return am.canScheduleExactAlarms();
        return true;
    }
}
