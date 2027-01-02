package com.mhmdalau.mushaf.wird;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/**
 * Morning/evening adhkar notification: shows one dhikr from the rotation with
 * its repetition count, expandable (BigTextStyle). Tapping opens the app.
 * Quranic adhkar are referenced, not copied (see AdhkarStore).
 */
public final class AdhkarNotifier {

    public static final String CHANNEL_ID = "adhkar";
    private static final int NOTIF_BASE = 4010;

    private AdhkarNotifier() {
    }

    public static void ensureChannel(Context c) {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
            NotificationChannel ch = new NotificationChannel(
                    CHANNEL_ID, "الأذكار", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("تذكير بأذكار الصباح والمساء");
            nm.createNotificationChannel(ch);
        }
    }

    public static void show(Context c, int slot) {
        AdhkarStore s = new AdhkarStore(c);
        if (!s.enabled()) {
            return;
        }
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (Build.VERSION.SDK_INT >= 24 && !nm.areNotificationsEnabled()) {
            return;
        }
        ensureChannel(c);
        String[] item = s.nextItem(slot);
        String title = slot == AdhkarStore.SLOT_MORNING ? "أذكار الصباح" : "أذكار المساء";
        String body = item[1].isEmpty() ? item[0] : item[0] + " (" + item[1] + ")";

        Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (launch == null) {
            return;
        }
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent pi = PendingIntent.getActivity(
                c, NOTIF_BASE + slot, launch,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder b = Build.VERSION.SDK_INT >= 26
                ? new Notification.Builder(c, CHANNEL_ID)
                : new Notification.Builder(c);
        b.setSmallIcon(c.getApplicationInfo().icon)
                .setContentTitle(title)
                .setContentText(item[0])
                .setStyle(new Notification.BigTextStyle().bigText(body))
                .setContentIntent(pi)
                .setAutoCancel(true);
        nm.notify(NOTIF_BASE + slot, b.build());
    }
}
