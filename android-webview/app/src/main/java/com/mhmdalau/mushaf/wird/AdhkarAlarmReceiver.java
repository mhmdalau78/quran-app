package com.mhmdalau.mushaf.wird;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Fires at an adhkar slot: shows the next dhikr, then reschedules that slot for tomorrow. */
public final class AdhkarAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!AdhkarScheduler.action(c).equals(intent.getAction())) {
            return;
        }
        int slot = intent.getIntExtra(AdhkarScheduler.EXTRA_SLOT, AdhkarStore.SLOT_MORNING);
        AdhkarNotifier.show(c, slot);
        AdhkarScheduler.scheduleSlot(c, slot);
    }
}
