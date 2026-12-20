package dev.dimtile;

import android.app.Activity;
import android.content.Context;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Opened by long-pressing the tile, or from the app drawer. */
public class SettingsActivity extends Activity {
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextView levelLabel;
    private TextView warmthLabel;
    private Button toggle;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        final Context app = getApplicationContext();
        int pad = Math.round(20 * getResources().getDisplayMetrics().density);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, pad, pad, pad);

        levelLabel = new TextView(this);
        SeekBar level = new SeekBar(this);
        level.setMax(100 - Dim.LEVEL_MIN);
        level.setProgress(Dim.level(app) - Dim.LEVEL_MIN);

        warmthLabel = new TextView(this);
        SeekBar warmth = new SeekBar(this);
        warmth.setMax(100);
        warmth.setProgress(Dim.warmth(app));

        toggle = new Button(this);

        TextView caffeine = new TextView(this);
        caffeine.setPadding(0, pad, 0, 0);
        caffeine.setText("Caffeine tile: each tap moves through 5, 15, 30 and 60 min, then off. "
                + "Turning the screen off also ends it.");

        root.addView(levelLabel);
        root.addView(level);
        root.addView(warmthLabel);
        root.addView(warmth);
        root.addView(toggle);
        root.addView(caffeine);
        setContentView(root);

        level.setOnSeekBarChangeListener(new Listener("level", Dim.LEVEL_MIN));
        warmth.setOnSeekBarChangeListener(new Listener("warmth", 0));
        toggle.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                apply(!Dim.isOn(app));
            }
        });
        refresh();
    }

    private void refresh() {
        Context app = getApplicationContext();
        levelLabel.setText("Brightness: " + Dim.level(app) + "%");
        warmthLabel.setText("Warmth: " + Dim.warmth(app) + "%");
        toggle.setText(Dim.isOn(app) ? "Turn off" : "Turn on");
    }

    private void apply(final boolean on) {
        final Context app = getApplicationContext();
        toggle.setEnabled(false);
        new Thread(new Runnable() {
            @Override
            public void run() {
                final boolean ok = Dim.set(app, on);
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        toggle.setEnabled(true);
                        refresh();
                        if (!ok) {
                            toggle.setText("No root, try again");
                        }
                    }
                });
            }
        }).start();
    }

    private final class Listener implements SeekBar.OnSeekBarChangeListener {
        private final String key;
        private final int offset;

        Listener(String key, int offset) {
            this.key = key;
            this.offset = offset;
        }

        @Override
        public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
            if (fromUser) {
                Dim.prefs(getApplicationContext()).edit().putInt(key, progress + offset).apply();
                refresh();
            }
        }

        @Override
        public void onStartTrackingTouch(SeekBar bar) {}

        @Override
        public void onStopTrackingTouch(SeekBar bar) {
            // Live update only when already dimmed; one root call per release, not per step.
            if (Dim.isOn(getApplicationContext())) {
                apply(true);
            }
        }
    }
}
