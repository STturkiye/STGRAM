package ni.shikatu.re_extera.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.Log;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.ui.DevToolsFragment;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.LaunchActivity;

/**
 * Crash-loop detector and Safe Mode guard for TEStgram.
 * If 2 consecutive uncaught crashes occur within the first 10 seconds of launch,
 * the next launch automatically disables InuHookBridge hooks, opens in Safe Mode,
 * persists the last stack trace for DevToolsFragment, and offers recovery options.
 */
public final class SafeModeGuard {
    private static final String PREF_NAME = "stgram_safe_mode";
    private static final String KEY_CRASH_COUNT = "consecutive_crashes";
    private static final String KEY_SAFE_MODE = "safe_mode_active";
    private static final String KEY_LAST_TRACE = "last_crash_trace";
    private static final String KEY_LAST_TIME = "last_crash_time";
    private static final long STARTUP_WINDOW_MS = 10_000L;
    private static final int CRASH_THRESHOLD = 2;

    private static volatile boolean handlerInstalled;
    private static volatile long bootStartMs;
    private static volatile boolean activeThisSession;
    private static volatile boolean dialogShown;

    private SafeModeGuard() {}

    private static SharedPreferences prefs(Context ctx) {
        Context app = ctx != null ? ctx.getApplicationContext() : ApplicationLoader.applicationContext;
        if (app == null) return null;
        return app.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    /**
     * Call at the very beginning of Main.start().
     * Installs the uncaught crash listener, starts the 10-second stability timer,
     * and returns true if this session must run in Safe Mode.
     */
    public static boolean onStartup(Context ctx) {
        bootStartMs = System.currentTimeMillis();
        installCrashHandler(ctx);
        SharedPreferences p = prefs(ctx);
        boolean safe = false;
        if (p != null) {
            safe = p.getBoolean(KEY_SAFE_MODE, false) || p.getInt(KEY_CRASH_COUNT, 0) >= CRASH_THRESHOLD;
            if (safe && !p.getBoolean(KEY_SAFE_MODE, false)) {
                p.edit().putBoolean(KEY_SAFE_MODE, true).apply();
            }
        }
        activeThisSession = safe;

        // If the app survives 10 seconds without crashing, clear consecutive crash counter.
        final Context appCtx = ctx != null ? ctx.getApplicationContext() : ApplicationLoader.applicationContext;
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                SharedPreferences sp = prefs(appCtx);
                if (sp != null && sp.getInt(KEY_CRASH_COUNT, 0) > 0) {
                    sp.edit().putInt(KEY_CRASH_COUNT, 0).apply();
                }
            }
        }, STARTUP_WINDOW_MS);

        return safe;
    }

    private static synchronized void installCrashHandler(Context ctx) {
        if (handlerInstalled) {
            return;
        }
        handlerInstalled = true;
        final Context appCtx = ctx != null ? ctx.getApplicationContext() : ApplicationLoader.applicationContext;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler(new Thread.UncaughtExceptionHandler() {
            @Override
            public void uncaughtException(Thread t, Throwable e) {
                try {
                    recordCrashSync(appCtx, t, e);
                } catch (Throwable ignored) {}
                if (previous != null) {
                    previous.uncaughtException(t, e);
                }
            }
        });
    }

    private static void recordCrashSync(Context ctx, Thread thread, Throwable throwable) {
        SharedPreferences p = prefs(ctx);
        if (p == null) return;
        long now = System.currentTimeMillis();
        String trace = "Thread: " + (thread != null ? thread.getName() : "unknown") + "\n"
                + Log.getStackTraceString(throwable);
        if (trace.length() > 16000) {
            trace = trace.substring(0, 16000) + "\n... (kısaltıldı)";
        }
        SharedPreferences.Editor ed = p.edit();
        ed.putString(KEY_LAST_TRACE, trace);
        ed.putLong(KEY_LAST_TIME, now);

        long elapsed = now - bootStartMs;
        if (bootStartMs > 0 && elapsed >= 0 && elapsed <= STARTUP_WINDOW_MS) {
            int nextCount = p.getInt(KEY_CRASH_COUNT, 0) + 1;
            ed.putInt(KEY_CRASH_COUNT, nextCount);
            if (nextCount >= CRASH_THRESHOLD) {
                ed.putBoolean(KEY_SAFE_MODE, true);
            }
        }
        // Synchronous commit so crash data survives immediate process termination.
        ed.commit();
    }

    public static boolean isSafeModeActive() {
        if (activeThisSession) return true;
        SharedPreferences p = prefs(null);
        return p != null && p.getBoolean(KEY_SAFE_MODE, false);
    }

    public static int getConsecutiveCrashCount() {
        SharedPreferences p = prefs(null);
        return p != null ? p.getInt(KEY_CRASH_COUNT, 0) : 0;
    }

    public static String getLastCrashTrace() {
        SharedPreferences p = prefs(null);
        return p != null ? p.getString(KEY_LAST_TRACE, "") : "";
    }

    public static long getLastCrashTime() {
        SharedPreferences p = prefs(null);
        return p != null ? p.getLong(KEY_LAST_TIME, 0L) : 0L;
    }

    public static void clearLastCrashTrace() {
        SharedPreferences p = prefs(null);
        if (p != null) {
            p.edit().remove(KEY_LAST_TRACE).remove(KEY_LAST_TIME).apply();
        }
    }

    public static void enterSafeMode(Context ctx) {
        activeThisSession = true;
        InuHookBridge.setSafeMode(true);
        SharedPreferences p = prefs(ctx);
        if (p != null) {
            p.edit().putBoolean(KEY_SAFE_MODE, true).apply();
        }
    }

    public static void exitSafeMode(Context ctx) {
        activeThisSession = false;
        InuHookBridge.setSafeMode(false);
        SharedPreferences p = prefs(ctx);
        if (p != null) {
            p.edit().putBoolean(KEY_SAFE_MODE, false).putInt(KEY_CRASH_COUNT, 0).commit();
        }
    }

    /**
     * Shows a non-blocking Telegram AlertDialog once LaunchActivity is ready,
     * informing the user that Safe Mode is active and offering recovery actions.
     */
    public static void notifySafeModeDialogIfNeeded() {
        if (!activeThisSession || dialogShown) {
            return;
        }
        tryShowDialog(0);
    }

    private static void tryShowDialog(final int attempt) {
        if (dialogShown || attempt > 15) {
            return;
        }
        AndroidUtilities.runOnUIThread(new Runnable() {
            @Override
            public void run() {
                if (dialogShown) return;
                final LaunchActivity act = LaunchActivity.instance;
                if (act == null || act.isFinishing()) {
                    tryShowDialog(attempt + 1);
                    return;
                }
                dialogShown = true;
                try {
                    AlertDialog.Builder b = new AlertDialog.Builder(act);
                    b.setTitle("Güvenli Modda Açıldı");
                    String msg = "Uygulama açılışının ilk 10 saniyesinde ardışık çökme algılandığı için TEStgram kancaları geçici olarak devre dışı bırakıldı. Ayarlarınız ve veritabanınız korundu.";
                    if (!TextUtils.isEmpty(getLastCrashTrace())) {
                        msg += "\n\nSon hata kaydını Geliştirici ve Mini Araçlar ekranından inceleyebilirsiniz.";
                    }
                    b.setMessage(msg);
                    b.setPositiveButton("Hata Kaydı / Ayarlar", new AlertDialog.OnButtonClickListener() {
                        @Override
                        public void onClick(AlertDialog dialog, int which) {
                            try {
                                act.presentFragment(new DevToolsFragment());
                            } catch (Throwable ignored) {}
                        }
                    });
                    b.setNeutralButton("Normal Moda Dön", new AlertDialog.OnButtonClickListener() {
                        @Override
                        public void onClick(AlertDialog dialog, int which) {
                            exitSafeMode(act);
                            Main.log("SafeModeGuard: exited safe mode by user request");
                            try {
                                Main.getInstance().enableHooksAfterSafeMode();
                            } catch (Throwable ignored) {}
                        }
                    });
                    b.setNegativeButton("Kapat", null);
                    b.show();
                } catch (Throwable t) {
                    Main.log("SafeModeGuard dialog error: %s", t.getMessage());
                }
            }
        }, attempt == 0 ? 1200L : 800L);
    }
}
