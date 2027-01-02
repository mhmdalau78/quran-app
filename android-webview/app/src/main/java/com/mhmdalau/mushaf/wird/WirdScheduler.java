package com.mhmdalau.mushaf.wird;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/**
 * Schedules the daily reminder at the user's chosen time (default 20:00).
 * Exact alarm when allowed; on Android 12+ without the exact-alarm permission
 * it falls back to an inexact allow-while-idle alarm (still fires daily).
 * The receiver reschedules the next day's alarm after each firing.
 */
public final class WirdScheduler {

    private static final int REQ_CODE = 4002;

    private WirdScheduler() {
    }

    public static String action(Context c) {
        return c.getPackageName() + ".ACTION_WIRD_ALARM";
    }

    public static void scheduleDaily(Context c) {
        WirdStore s = new WirdStore(c);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, s.reminderHour());
        cal.set(Calendar.MINUTE, s.reminderMinute());
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (!cal.after(Calendar.getInstance())) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pending(c);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

    private static PendingIntent pending(Context c) {
        Intent i = new Intent(c, WirdAlarmReceiver.class);
        i.setAction(action(c));
        return PendingIntent.getBroadcast(
                c, REQ_CODE, i, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
