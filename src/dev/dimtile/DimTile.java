package dev.dimtile;

import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;

public class DimTile extends TileService {
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile boolean busy;

    @Override
    public void onStartListening() {
        render(Dim.isOn(this), null);
    }

    @Override
    public void onClick() {
        if (busy) {
            return;
        }
        busy = true;
        final Context app = getApplicationContext();
        final boolean target = !Dim.isOn(app);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = Dim.set(app, target);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        busy = false;
                        render(Dim.isOn(app), ok ? null : "No root");
                    }
                });
            }
        }).start();
    }

    private void render(boolean on, String error) {
        try {
            Tile t = getQsTile();
            if (t == null) {
                return;
            }
            t.setState(on ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            t.setLabel("Dim");
            if (Build.VERSION.SDK_INT >= 29) {
                t.setSubtitle(error != null ? error : on ? Dim.level(this) + "%" : "Off");
            }
            t.updateTile();
        } catch (RuntimeException ignored) {
            // Tile no longer bound (panel closed); state is in prefs, next open renders it.
        }
    }
}
