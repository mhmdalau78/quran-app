package com.mhmdalau.mushaf;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.IBinder;
import android.os.PowerManager;

/** بيشغّل الأذان في خدمة أمامية عشان الصوت يكمّل والتطبيق مقفول. */
public class AdhanService extends Service {

    public static final String ACTION_STOP = "com.mhmdalau.mushaf.ADHAN_STOP";
    private static MediaPlayer player;
    private static PowerManager.WakeLock wake;

    @Override
    public IBinder onBind(Intent intent) { return null; }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent != null && ACTION_STOP.equals(intent.getAction())) {
            stop();
            stopSelf();
            return START_NOT_STICKY;
        }
        int index = intent != null ? intent.getIntExtra("index", 0) : 0;
        if (index < 0 || index >= Prefs.N) index = 0;
        Notifications.ensureChannels(this);
        try {
            Notification n = Notifications.build(this, index, PrayerScheduler.todayTimesText(this)[index], true, true);
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(Notifications.ID, n, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
            } else {
                startForeground(Notifications.ID, n);
            }
        } catch (Exception ignored) { }

        play(this);
        return START_NOT_STICKY;
    }

    private static void play(Context c) {
        try {
            stopPlayer();
            player = MediaPlayer.create(c, Prefs.rawFor(c));
            if (player == null) return;
            player.setWakeMode(c, PowerManager.PARTIAL_WAKE_LOCK);
            player.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            player.setOnCompletionListener(mp -> { Notifications.clear(c); stopPlayer(); });
            player.start();
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            if (pm != null) {
                wake = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "mushaf:adhan");
                wake.acquire(10 * 60 * 1000L);
            }
        } catch (Exception ignored) { }
    }

    /** لو الخدمة اترفضت، بنشغّل الصوت على طول من غير خدمة. */
    public static void playDirect(Context c) { play(c); }

    private static void stopPlayer() {
        try {
            if (player != null) {
                if (player.isPlaying()) player.stop();
                player.release();
            }
        } catch (Exception ignored) { }
        player = null;
        try { if (wake != null && wake.isHeld()) wake.release(); } catch (Exception ignored) { }
        wake = null;
    }

    public static boolean isPlaying() {
        try { return player != null && player.isPlaying(); } catch (Exception e) { return false; }
    }

    private void stop() {
        stopPlayer();
        Notifications.clear(this);
    }

    @Override
    public void onDestroy() {
        stopPlayer();
        super.onDestroy();
    }
}
