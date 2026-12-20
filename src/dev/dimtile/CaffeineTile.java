package dev.dimtile;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

/** Each tap moves to the next preset (5, 15, 30, 60 min), then off. Independent from the Dim tile. */
public class CaffeineTile extends TileService {
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean busy;

    @Override
    public void onStartListening() {
        render(null);
    }

    @Override
    public void onClick() {
        if (busy) {
            return;
        }
        final Context app = getApplicationContext();
        final int next = Caffeine.isOn() ? Caffeine.index + 1 : 0;
        if (next >= Caffeine.PRESETS_MIN.length) {
            Caffeine.stop(app);
            render(null);
            return;
        }
        if (Caffeine.start(app, next)) {
            render(null);
            return;
        }
        // Android refused the start from the background. Turning off battery optimization for this app
        // lifts that restriction; do it once with root, then retry.
        busy = true;
        render("Allowing…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                Root.run("cmd deviceidle whitelist +" + app.getPackageName());
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        boolean ok = Caffeine.start(app, next);
                        render(ok ? null : "Set battery to Unrestricted");
                    }
                });
            }
        }).start();
    }

    private void render(String message) {
        try {
            Tile t = getQsTile();
            if (t == null) {
                return;
            }
            boolean on = Caffeine.isOn();
            t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            t.setLabel("Caffeine");
            t.setSubtitle(message != null ? message : on ? Caffeine.until(this, Caffeine.endWall) : "Off");
            t.updateTile();
        } catch (RuntimeException ignored) {
            // Tile no longer bound; the next panel open renders the current state.
        }
    }
}
