package dev.dimtile;

import android.content.Context;
import android.content.SharedPreferences;
import android.provider.Settings;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.util.Locale;

/** Shared state and the root call. set() blocks: call it off the main thread. */
final class Dim {
    static final int LEVEL_MIN = 2;      // % output, lower bound of the slider
    static final int LEVEL_DEFAULT = 30;
    static final int WARMTH_DEFAULT = 0; // %

    private static final String SF = "/system/bin/service call SurfaceFlinger 1015 ";

    private Dim() {}

    static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("dim", Context.MODE_PRIVATE);
    }

    /** Settings.Global.BOOT_COUNT; the matrix does not survive a reboot, so neither does "on". */
    static int bootCount(Context c) {
        return Settings.Global.getInt(c.getContentResolver(), "boot_count", -1);
    }

    static boolean isOn(Context c) {
        SharedPreferences p = prefs(c);
        return p.getBoolean("on", false) && p.getInt("boot", -2) == bootCount(c);
    }

    static int level(Context c) {
        return prefs(c).getInt("level", LEVEL_DEFAULT);
    }

    static int warmth(Context c) {
        return prefs(c).getInt("warmth", WARMTH_DEFAULT);
    }

    /** Column-major 4x4 scale matrix. Warmth lowers green a little and blue more. */
    static String matrixCmd(int level, int warmth) {
        double s = Math.max(LEVEL_MIN, Math.min(100, level)) / 100.0;
        double w = Math.max(0, Math.min(100, warmth)) / 100.0;
        double r = s;
        double g = s * (1.0 - 0.30 * w);
        double b = s * (1.0 - 0.70 * w);
        return String.format(Locale.US,
                SF + "i32 1 f %.4f f 0 f 0 f 0 f 0 f %.4f f 0 f 0 f 0 f 0 f %.4f f 0 f 0 f 0 f 0 f 1",
                r, g, b);
    }

    static String resetCmd() {
        return SF + "i32 0";
    }

    /** Applies (on=true) or clears the matrix. Returns false if root was denied or the call failed. */
    static synchronized boolean set(Context c, boolean on) {
        String cmd = on ? matrixCmd(level(c), warmth(c)) : resetCmd();
        boolean ok = runSu(cmd);
        if (ok) {
            prefs(c).edit().putBoolean("on", on).putInt("boot", bootCount(c)).apply();
        }
        return ok;
    }

    private static boolean runSu(String cmd) {
        try {
            Process p = new ProcessBuilder("su").redirectErrorStream(true).start();
            OutputStream os = p.getOutputStream();
            os.write((cmd + "\nexit\n").getBytes("UTF-8"));
            os.flush();
            os.close();
            BufferedReader in = new BufferedReader(new InputStreamReader(p.getInputStream(), "UTF-8"));
            StringBuilder out = new StringBuilder();
            String line;
            while ((line = in.readLine()) != null) {
                out.append(line).append('\n');
            }
            int rc = p.waitFor();
            return rc == 0 && out.indexOf("Result: Parcel") >= 0 && out.indexOf("Error") < 0;
        } catch (Exception e) {
            return false;
        }
    }
}
