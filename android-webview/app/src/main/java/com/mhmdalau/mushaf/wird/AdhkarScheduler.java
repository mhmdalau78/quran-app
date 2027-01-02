package com.mhmdalau.mushaf.wird;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

import java.util.Calendar;

/**
 * Two daily adhkar alarms (morning/evening), same exact/inexact policy as the
 * wird reminder. Each firing reschedules its own slot for the next day.
 */
public final class AdhkarScheduler {

    private static final int REQ_BASE = 4004;
    public static final String EXTRA_SLOT = "slot";

    private AdhkarScheduler() {
    }

    public static String action(Context c) {
        return c.getPackageName() + ".ACTION_ADHKAR_ALARM";
    }

    public static void scheduleAll(Context c) {
        scheduleSlot(c, AdhkarStore.SLOT_MORNING);
        scheduleSlot(c, AdhkarStore.SLOT_EVENING);
    }

    public static void scheduleSlot(Context c, int slot) {
        AdhkarStore s = new AdhkarStore(c);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, s.hour(slot));
        cal.set(Calendar.MINUTE, s.minute(slot));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (!cal.after(Calendar.getInstance())) {
            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        PendingIntent pi = pending(c, slot);
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
        }
    }

    private static PendingIntent pending(Context c, int slot) {
        Intent i = new Intent(c, AdhkarAlarmReceiver.class);
        i.setAction(action(c));
        i.putExtra(EXTRA_SLOT, slot);
        return PendingIntent.getBroadcast(
                c, REQ_BASE + slot, i,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
    }
}
