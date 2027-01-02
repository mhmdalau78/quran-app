package com.mhmdalau.mushaf.wird;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at the reminder time: reminds only if today's wird is not done, then reschedules tomorrow. */
public final class WirdAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!WirdScheduler.action(c).equals(intent.getAction())) {
            return;
        }
        WirdStore s = new WirdStore(c);
        if (!s.doneToday()) {
            WirdNotifier.show(c);
        }
        WirdScheduler.scheduleDaily(c);
    }
}
