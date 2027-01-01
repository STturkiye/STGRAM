package ni.shikatu.re_extera.utils;

import android.content.Context;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.ui.ChatVaultFragment;
import ni.shikatu.re_extera.ui.CompanionArcadeFragment;
import ni.shikatu.re_extera.ui.RoutineHubFragment;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.LaunchActivity;

/**
 * Customizable Hardware Shake Gesture Action Mapper (13.2.2.46).
 * Default action (0) preserves existing snow/petal/leaf shake interaction.
 */
public final class GestureMapperHelper {
    public static final int SHAKE_SNOW_CLEAR = 0;
    public static final int SHAKE_TOGGLE_GHOST = 1;
    public static final int SHAKE_TOGGLE_STREAMER = 2;
    public static final int SHAKE_OPEN_ROUTINES = 3;
    public static final int SHAKE_OPEN_ARCADE = 4;
    public static final int SHAKE_OPEN_VAULT = 5;
    public static final int SHAKE_DISABLED = 6;

    public static final String[] SHAKE_LABELS = {
            "Kar / Yaprak Silkele (Varsayılan)",
            "Hayalet Modunu Aç / Kapat",
            "Yayıncı Modunu Aç / Kapat",
            "Günlük Rutinler Ekranını Aç",
            "Mini Oyunlar Ekranını Aç",
            "Sohbet Kasasını Aç",
            "Kapalı"
    };

    public static final String[] SHAKE_SHORT = {
            "Kar Silkele",
            "Hayalet Mod",
            "Yayıncı Mod",
            "Rutinler",
            "Mini Oyun",
            "Kasa",
            "Kapalı"
    };

    private GestureMapperHelper() {}

    public static String getShortLabel(int action) {
        if (action < 0 || action >= SHAKE_SHORT.length) return SHAKE_SHORT[0];
        return SHAKE_SHORT[action];
    }

    /**
     * Executes custom mapped shake action if configured.
     * @return true if handled exclusively (caller should skip default shake effect).
     */
    public static boolean handleShakeAction(Context ctx) {
        int action = Settings.getShakeGestureAction();
        if (action == SHAKE_SNOW_CLEAR) return false;
        if (action == SHAKE_DISABLED) return true;

        BaseFragment last = LaunchActivity.getLastFragment();
        try {
            switch (action) {
                case SHAKE_TOGGLE_GHOST: {
                    boolean next = !Settings.getGhostModeEnabledGlobal();
                    Settings.setGhostModeEnabledGlobal(next);
                    GhostMenuHelper.syncOnlineStatus();
                    GhostMenuHelper.notifyGhostStateChanged();
                    if (last != null) {
                        BulletinFactory.of(last).createSimpleBulletin(
                                R.drawable.ghost,
                                next ? "Sallama: Hayalet Modu Açıldı" : "Sallama: Hayalet Modu Kapatıldı"
                        ).show();
                    }
                    return true;
                }
                case SHAKE_TOGGLE_STREAMER: {
                    boolean next = !Settings.getStreamerMode();
                    Settings.setStreamerMode(next);
                    if (last != null) {
                        BulletinFactory.of(last).createSimpleBulletin(
                                R.drawable.msg_secret,
                                next ? "Sallama: Yayıncı Modu Açıldı" : "Sallama: Yayıncı Modu Kapatıldı"
                        ).show();
                    }
                    return true;
                }
                case SHAKE_OPEN_ROUTINES:
                    if (last != null) last.presentFragment(new RoutineHubFragment());
                    return true;
                case SHAKE_OPEN_ARCADE:
                    if (last != null) last.presentFragment(new CompanionArcadeFragment());
                    return true;
                case SHAKE_OPEN_VAULT:
                    if (last != null) last.presentFragment(new ChatVaultFragment());
                    return true;
                default:
                    return false;
            }
        } catch (Throwable ignored) {}
        return false;
    }
}
