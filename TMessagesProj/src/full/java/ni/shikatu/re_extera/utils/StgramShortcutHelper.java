package ni.shikatu.re_extera.utils;

import android.annotation.TargetApi;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Build;
import java.util.ArrayList;
import java.util.List;
import org.telegram.messenger.R;

/**
 * Registers dynamic Android Launcher App Shortcuts (API 25+) on the TEStgram icon (13.2.2.46).
 * Long-press the home-screen app icon for instant jumps to Ghost Mode, Daily Routines,
 * Chat Vault, and Mini Games.
 */
public final class StgramShortcutHelper {
    private StgramShortcutHelper() {}

    public static void installShortcuts(Context context) {
        if (context == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N_MR1) return;
        try {
            installApi25(context);
        } catch (Throwable ignored) {}
    }

    @TargetApi(Build.VERSION_CODES.N_MR1)
    private static void installApi25(Context context) {
        ShortcutManager sm = context.getSystemService(ShortcutManager.class);
        if (sm == null) return;
        String pkg = context.getPackageName();
        List<ShortcutInfo> shortcuts = new ArrayList<>();
        shortcuts.add(buildShortcut(context, pkg, "stgram_ghost", "Hayalet Modu", "Hayalet ayarlarını aç",
                R.drawable.ghost, "https://t.me/stgramSettings?s=page_Ghost"));
        shortcuts.add(buildShortcut(context, pkg, "stgram_routines", "Günlük Rutinler", "Çoklu hesap rutin listesi",
                R.drawable.msg_recent, "https://t.me/stgramSettings?s=page_RoutineHub"));
        shortcuts.add(buildShortcut(context, pkg, "stgram_vault", "Sohbet Kasası", "Kilitli sohbet kasası",
                R.drawable.msg_secret, "https://t.me/stgramSettings?s=page_ChatVault"));
        shortcuts.add(buildShortcut(context, pkg, "stgram_arcade", "Mini Oyunlar", "Çevrimdışı mini oyunlar",
                R.drawable.msg_fave, "https://t.me/stgramSettings?s=page_CompanionArcade"));
        sm.setDynamicShortcuts(shortcuts);
    }

    @TargetApi(Build.VERSION_CODES.N_MR1)
    private static ShortcutInfo buildShortcut(Context context, String pkg, String id, String shortLabel,
                                              String longLabel, int iconRes, String deepLink) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(deepLink));
        intent.setPackage(pkg);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        return new ShortcutInfo.Builder(context, id)
                .setShortLabel(shortLabel)
                .setLongLabel(longLabel)
                .setIcon(Icon.createWithResource(context, iconRes))
                .setIntent(intent)
                .build();
    }
}
