package app.morphe.extension.tiktok.interaction;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.Log;

/**
 * Temporary diagnostic: when the UI thread stops answering, logs what it is doing under XORLAG.
 * Remove once the tab-switch freeze is understood.
 */
final class LagWatch {
    private static final String TAG = "XORLAG";
    private static final long STALL_MS = 200, SAMPLE_MS = 150;
    private static boolean started;
    private static volatile long answered;

    private LagWatch() {}

    static synchronized void start() {
        if (started) return;
        started = true;
        final Handler main = new Handler(Looper.getMainLooper());
        final Thread ui = Looper.getMainLooper().getThread();
        answered = SystemClock.uptimeMillis();
        final Runnable beat = new Runnable() {
            @Override public void run() {
                long now = SystemClock.uptimeMillis();
                if (now - answered > STALL_MS + 50) Log.w(TAG, "UI was stuck for " + (now - answered) + " ms");
                answered = now;
                main.postDelayed(this, 50);
            }
        };
        main.post(beat);
        Thread watcher = new Thread(() -> {
            while (true) {
                SystemClock.sleep(SAMPLE_MS);
                long stuck = SystemClock.uptimeMillis() - answered;
                if (stuck < STALL_MS) continue;
                StringBuilder trace = new StringBuilder("stuck ").append(stuck).append(" ms at:\n");
                StackTraceElement[] frames = ui.getStackTrace();
                for (int i = 0; i < frames.length && i < 30; i++) trace.append("  ").append(frames[i]).append('\n');
                Log.w(TAG, trace.toString());
            }
        }, "xor-lag-watch");
        watcher.setDaemon(true);
        watcher.start();
    }
}
