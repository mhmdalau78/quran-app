package com.mhmdalau.mushaf;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.os.Build;

/** بيتنادى وقت الصلاة: بيطلع الإشعار، بيشغّل الأذان لو مفعّل، وبيرتب الصلاة الجاية. */
public class PrayerReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        int index = intent.getIntExtra("index", -1);
        if (index < 0 || index >= Prefs.N) return;

        String time = PrayerScheduler.todayTimesText(context)[index];
        boolean withAdhan = Prefs.adhan(context);

        if (withAdhan) {
            Notifications.show(context, index, time, true, true);
            try {
                Intent svc = new Intent(context, AdhanService.class);
                svc.putExtra("index", index);
                if (Build.VERSION.SDK_INT >= 26) context.startForegroundService(svc);
                else context.startService(svc);
            } catch (Exception e) {
                // لو أندرويد رفض تشغيل الخدمة في الخلفية، بنشغّل الصوت من هنا مباشرة
                AdhanService.playDirect(context);
            }
        } else {
            Notifications.show(context, index, time, false, false);
        }

        PrayerScheduler.reschedule(context);
    }
}
