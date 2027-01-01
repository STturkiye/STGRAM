package ni.shikatu.re_extera.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import java.security.MessageDigest;
import ni.shikatu.re_extera.settings.Settings;

/**
 * 60-second Auto-Clearing Clipboard Helper for sensitive secrets / encrypted text (13.2.2.47).
 *  - Default OFF (user-controlled in Privacy & Security).
 *  - Only clears the clipboard if it still contains the exact same sensitive payload
 *    so it never wipes unrelated text copied afterwards.
 */
public final class ClipboardAutoClearHelper {
    public static final long DEFAULT_DELAY_MS = 60_000L;
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static volatile Runnable pendingTask;

    private ClipboardAutoClearHelper() {}

    public static void scheduleIfEnabled(final Context ctx, String copiedText) {
        if (ctx == null || copiedText == null || copiedText.isEmpty()) return;
        if (!Settings.getClipboardAutoClearEnabled()) return;
        scheduleClear(ctx.getApplicationContext(), copiedText, DEFAULT_DELAY_MS);
    }

    public static synchronized void scheduleClear(final Context appCtx, String expectedText, long delayMs) {
        if (appCtx == null || expectedText == null) return;
        if (pendingTask != null) {
            HANDLER.removeCallbacks(pendingTask);
        }
        final String expectedHash = sha256(expectedText);
        final Runnable task = new Runnable() {
            @Override
            public void run() {
                try {
                    ClipboardManager cm = (ClipboardManager) appCtx.getSystemService(Context.CLIPBOARD_SERVICE);
                    if (cm == null || !cm.hasPrimaryClip()) return;
                    ClipData clip = cm.getPrimaryClip();
                    if (clip == null || clip.getItemCount() == 0) return;
                    CharSequence current = clip.getItemAt(0).getText();
                    if (current != null && expectedHash.equals(sha256(current.toString()))) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            cm.clearPrimaryClip();
                        } else {
                            cm.setPrimaryClip(ClipData.newPlainText("", ""));
                        }
                    }
                } catch (Throwable ignored) {}
            }
        };
        pendingTask = task;
        HANDLER.postDelayed(task, Math.max(5_000L, delayMs));
    }

    private static String sha256(String s) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] d = md.digest(s.getBytes("UTF-8"));
            StringBuilder sb = new StringBuilder(d.length * 2);
            for (byte b : d) {
                sb.append(String.format("%02x", b & 0xFF));
            }
            return sb.toString();
        } catch (Throwable t) {
            return String.valueOf(s.hashCode());
        }
    }
}
