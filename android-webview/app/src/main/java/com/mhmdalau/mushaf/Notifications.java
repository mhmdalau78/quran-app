package com.mhmdalau.mushaf;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** قنوات الإشعارات وبناء إشعار الصلاة. */
public final class Notifications {

    public static final String CH_ADHAN = "prayer_adhan";
    public static final String CH_SILENT = "prayer_silent";
    public static final int ID = 7301;

    private Notifications() {}

    public static void ensureChannels(Context c) {
        if (Build.VERSION.SDK_INT < 26) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;

        NotificationChannel a = new NotificationChannel(CH_ADHAN, "الأذان", NotificationManager.IMPORTANCE_HIGH);
        a.setDescription("إشعار وقت الصلاة مع الأذان");
        a.setSound(null, null);
        a.enableVibration(false);
        a.setShowBadge(true);

        NotificationChannel s = new NotificationChannel(CH_SILENT, "تنبيه صامت", NotificationManager.IMPORTANCE_DEFAULT);
        s.setDescription("إشعار وقت الصلاة من غير صوت");
        s.setSound(null, null);
        s.enableVibration(false);

        nm.createNotificationChannel(a);
        nm.createNotificationChannel(s);
    }

    public static Notification build(Context c, int index, String time, boolean withAdhan, boolean playing) {
        ensureChannels(c);
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, 900 + index, open, flags);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, withAdhan ? CH_ADHAN : CH_SILENT)
                : new Notification.Builder(c);
        b.setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("حان الآن وقت صلاة " + Prefs.NAMES_AR[index])
                .setContentText(time + " · " + Prefs.cityRow(c)[1])
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setShowWhen(true);

        if (withAdhan) {
            Intent stop = new Intent(c, AdhanService.class);
            stop.setAction(AdhanService.ACTION_STOP);
            PendingIntent sp = PendingIntent.getService(c, 950, stop, flags);
            b.addAction(new Notification.Action.Builder(null, "إيقاف الأذان", sp).build());
            b.setOngoing(playing);
        }
        return b.build();
    }

    public static void show(Context c, int index, String time, boolean withAdhan, boolean playing) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        try {
            nm.notify(ID, build(c, index, time, withAdhan, playing));
        } catch (SecurityException ignored) {
            // إذن الإشعارات مش ممنوح
        }
    }

    public static void clear(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(ID);
    }
}
