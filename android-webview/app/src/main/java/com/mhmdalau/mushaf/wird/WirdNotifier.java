package com.mhmdalau.mushaf.wird;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Daily wird reminder notification. Uses the app's own launcher icon so no
 * extra drawable resource is required (replace with a white silhouette icon
 * later if you want the classic status-bar look).
 */
public final class WirdNotifier {

    public static final String CHANNEL_ID = "wird_daily";
    private static final int NOTIF_ID = 4001;

    private WirdNotifier() {
    }

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "الورد اليومي", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("تذكير بورد القراءة اليومي");
            nm.createNotificationChannel(ch);
        }
    }

    public static void show(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) {
            return; // permission not granted yet; see INTEGRATION.md step 4
        }
        ensureChannel(c);
        WirdStore s = new WirdStore(c);
        int remaining = Math.max(0, s.target() - s.todayPages());
        String text = remaining > 0
                ? "فاضل لك " + remaining + " صفحات من ورد النهاردة — كمل من صفحة " + s.lastPage()
                : "تم ورد النهاردة، ما شاء الله! سلسلة المواظبة: " + s.streak() + " يوم";

        Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (launch == null) {
            return;
        }
        launch.putExtra("resume_page", s.lastPage());
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                c, 0, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL_ID)
                : new Notification.Builder(c);
        b.setSmallIcon(c.getApplicationInfo().icon)
                .setContentTitle("ورد النهاردة")
                .setContentText(text)
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setOngoing(false);
        nm.notify(NOTIF_ID, b.build());
    }

    /** Dismiss the reminder once today's wird is complete. */
    public static void refresh(Context c) {
        if (new WirdStore(c).doneToday()) {
            cancel(c);
        }
    }

    public static void cancel(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        nm.cancel(NOTIF_ID);
    }
}
