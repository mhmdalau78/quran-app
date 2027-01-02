package com.mhmdalau.mushaf.wird;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;

import com.mhmdalau.mushaf.R;

/**
 * Home-screen widget: today's wird progress, last page, and a "continue reading"
 * button that opens the app at the last page (MainActivity reads the
 * "resume_page" extra — see INTEGRATION.md step 5).
 */
public final class WirdWidgetProvider extends AppWidgetProvider {

    @Override
    public void onUpdate(Context c, AppWidgetManager mgr, int[] ids) {
        WirdStore s = new WirdStore(c);
        for (int id : ids) {
            RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.wird_widget);
            v.setTextViewText(R.id.wird_title, "ورد النهاردة");
            v.setTextViewText(R.id.wird_progress,
                    Math.min(s.todayPages(), s.target()) + " / " + s.target() + " صفحات");
            v.setTextViewText(R.id.wird_last, "آخر صفحة: " + s.lastPage());

            Intent launch = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            if (launch != null) {
                launch.putExtra("resume_page", s.lastPage());
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
                PendingIntent pi = PendingIntent.getActivity(
                        c, 1, launch, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
                v.setOnClickPendingIntent(R.id.wird_resume, pi);
            }
            mgr.updateAppWidget(id, v);
        }
    }

    /** Push fresh progress to every placed widget (called after each page turn). */
    public static void refreshAll(Context c) {
        AppWidgetManager mgr = AppWidgetManager.getInstance(c);
        int[] ids = mgr.getAppWidgetIds(new ComponentName(c, WirdWidgetProvider.class));
        if (ids.length > 0) {
            new WirdWidgetProvider().onUpdate(c, mgr, ids);
        }
    }
}
