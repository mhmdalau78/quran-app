package com.mhmdalau.mushaf;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** بعد إعادة تشغيل الجهاز أو تغيير الوقت أو تحديث التطبيق: نعيد جدولة المواقيت. */
public class BootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        try {
            Prefs.applyMethod(context);
            PrayerScheduler.reschedule(context);
        } catch (Exception ignored) { }
    }
}
