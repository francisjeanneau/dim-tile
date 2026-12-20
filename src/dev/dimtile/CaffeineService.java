package dev.dimtile;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;

/**
 * Keeps the screen on with a screen wake lock for the chosen preset, then stops.
 * Also stops when the screen turns off (power button). The wake lock has its own timeout as a
 * second guard, and the system drops it if the process dies.
 */
public class CaffeineService extends Service {
    static final String EXTRA_INDEX = "index";
    private static final String CHANNEL = "caffeine";
    private static final int NOTIFICATION_ID = 1;

    private final Handler main = new Handler(Looper.getMainLooper());
    private PowerManager.WakeLock lock;
    private boolean receiverRegistered;

    private final Runnable expire = new Runnable() {
        @Override
        public void run() {
            stopSelf();
        }
    };

    private final BroadcastReceiver screenOff = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            stopSelf();
        }
    };

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    @SuppressWarnings("deprecation") // SCREEN_BRIGHT_WAKE_LOCK: still honored, and the only way without a visible window.
    public int onStartCommand(Intent intent, int flags, int startId) {
        int i = intent != null ? intent.getIntExtra(EXTRA_INDEX, -1) : -1;
        long ms = i >= 0 ? Caffeine.PRESETS_MIN[i] * 60_000L : 0;
        long end = System.currentTimeMillis() + ms;

        // Always first: every start of this service comes from startForegroundService().
        startForeground(NOTIFICATION_ID, notification(end), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);

        if (i < 0) {
            stopSelf(startId); // a newer start, if any, wins
            return START_NOT_STICKY;
        }
        if (lock == null) {
            PowerManager pm = (PowerManager) getSystemService(POWER_SERVICE);
            lock = pm.newWakeLock(PowerManager.SCREEN_BRIGHT_WAKE_LOCK | PowerManager.ON_AFTER_RELEASE,
                    "dimtile:caffeine");
            lock.setReferenceCounted(false);
        }
        lock.acquire(ms); // non-reference-counted: replaces any previous timeout
        main.removeCallbacks(expire);
        main.postDelayed(expire, ms);
        if (!receiverRegistered) {
            registerReceiver(screenOff, new IntentFilter(Intent.ACTION_SCREEN_OFF));
            receiverRegistered = true;
        }
        Caffeine.index = i;
        Caffeine.endWall = end;
        return START_NOT_STICKY;
    }

    @Override
    public void onDestroy() {
        main.removeCallbacks(expire);
        if (receiverRegistered) {
            unregisterReceiver(screenOff);
            receiverRegistered = false;
        }
        if (lock != null && lock.isHeld()) {
            lock.release(); // ON_AFTER_RELEASE: screen then follows the normal timeout from now
        }
        Caffeine.index = -1;
        Caffeine.endWall = 0;
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }

    private Notification notification(long end) {
        NotificationManager nm = getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel(CHANNEL, "Caffeine", NotificationManager.IMPORTANCE_MIN));
        return new Notification.Builder(this, CHANNEL)
                .setSmallIcon(R.drawable.ic_caffeine)
                .setContentTitle("Caffeine")
                .setContentText("Screen stays on " + Caffeine.until(this, end))
                .setOngoing(true)
                .build();
    }
}
