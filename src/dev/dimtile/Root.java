package dev.dimtile;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;

/** Runs one command through su. Blocks: call it off the main thread. */
final class Root {
    private Root() {}

    /** Returns the combined output, or null if root was denied or the command failed. */
    static String run(String cmd) {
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
            return p.waitFor() == 0 ? out.toString() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
