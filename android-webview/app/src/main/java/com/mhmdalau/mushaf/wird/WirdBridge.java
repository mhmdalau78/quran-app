package com.mhmdalau.mushaf.wird;

import android.content.Context;
import android.webkit.JavascriptInterface;

/**
 * Wird logic behind the app's EXISTING JS bridge (window.MushafNative).
 * Do not register a second interface: add four forwarding methods to the
 * existing MushafNative class (snippet in INTEGRATION.md step 3), e.g.
 *   private final WirdBridge wird = new WirdBridge(context);
 *   @JavascriptInterface public void setLastPage(int page) { wird.setLastPage(page); }
 * JS then calls window.MushafNative.setLastPage(page) on every page turn.
 */
public final class WirdBridge {

    private final Context ctx;
    private final WirdStore store;

    public WirdBridge(Context ctx) {
        this.ctx = ctx.getApplicationContext();
        this.store = new WirdStore(ctx);
    }

    @JavascriptInterface
    public void setLastPage(int page) {
        store.onPageRead(page);
        WirdNotifier.refresh(ctx);
        WirdWidgetProvider.refreshAll(ctx);
    }

    @JavascriptInterface
    public void setWirdTarget(int pages) {
        store.setTarget(pages);
        WirdWidgetProvider.refreshAll(ctx);
    }

    @JavascriptInterface
    public void setReminderTime(int hour, int minute) {
        store.setReminderTime(hour, minute);
        WirdScheduler.scheduleDaily(ctx);
    }

    @JavascriptInterface
    public String getWirdJson() {
        return store.toJson();
    }

    @JavascriptInterface
    public void setAdhkarEnabled(boolean enabled) {
        new AdhkarStore(ctx).setEnabled(enabled);
        if (enabled) {
            AdhkarScheduler.scheduleAll(ctx);
        }
    }

    @JavascriptInterface
    public void setAdhkarTimes(int morningHour, int morningMinute, int eveningHour, int eveningMinute) {
        new AdhkarStore(ctx).setTimes(morningHour, morningMinute, eveningHour, eveningMinute);
        AdhkarScheduler.scheduleAll(ctx);
    }

    @JavascriptInterface
    public String getAdhkarJson() {
        return new AdhkarStore(ctx).toJson();
    }
}
