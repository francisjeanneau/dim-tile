package dev.dimtile;

import android.content.Context;
import android.content.Intent;

import java.util.Date;

/**
 * Caffeine state, shared by the tile and the service. Independent from Dim.
 * State is in memory on purpose: if the process dies, the wake lock dies with it, and so does "on".
 */
final class Caffeine {
    static final int[] PRESETS_MIN = {5, 15, 30, 60};

    /** Index into PRESETS_MIN, or -1 when off. Written on the main thread. */
    static volatile int index = -1;
    /** Wall-clock end time, for display. */
    static volatile long endWall;

    private Caffeine() {}

    static boolean isOn() {
        return index >= 0;
    }

    static String until(Context c, long wall) {
        return "until " + android.text.format.DateFormat.getTimeFormat(c).format(new Date(wall));
    }

    /** Starts or extends caffeine with preset i. Returns false if Android refused the background start. */
    static boolean start(Context c, int i) {
        int prevIndex = index;
        long prevEnd = endWall;
        index = i;
        endWall = System.currentTimeMillis() + PRESETS_MIN[i] * 60_000L;
        try {
            c.startForegroundService(intent(c, i));
            return true;
        } catch (IllegalStateException e) {
            // ForegroundServiceStartNotAllowedException on API 31+.
            index = prevIndex;
            endWall = prevEnd;
            return false;
        }
    }

    static void stop(Context c) {
        if (!isOn()) {
            return;
        }
        index = -1;
        try {
            // Goes through onStartCommand, which calls startForeground before stopping: no
            // "startForegroundService() did not then call startForeground()" race.
            c.startForegroundService(intent(c, -1));
        } catch (IllegalStateException e) {
            c.stopService(intent(c, -1));
        }
    }

    private static Intent intent(Context c, int i) {
        return new Intent(c, CaffeineService.class).putExtra(CaffeineService.EXTRA_INDEX, i);
    }
}
