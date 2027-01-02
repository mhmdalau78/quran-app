package com.mhmdalau.mushaf.wird;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Re-arms the daily alarm after device reboot or app update (alarms do not survive either). */
public final class WirdBootReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        String a = intent.getAction();
        if (Intent.ACTION_BOOT_COMPLETED.equals(a) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(a)) {
            WirdScheduler.scheduleDaily(c);
            AdhkarScheduler.scheduleAll(c);
        }
    }
}
