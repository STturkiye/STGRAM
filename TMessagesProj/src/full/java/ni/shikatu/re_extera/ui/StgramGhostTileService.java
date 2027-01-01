package ni.shikatu.re_extera.ui;

import android.annotation.TargetApi;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.utils.GhostMenuHelper;

/**
 * Android Quick Settings Tile (API 24+) to toggle TEStgram Ghost Mode
 * directly from the system pull-down panel without opening the app (13.2.2.44).
 */
@TargetApi(Build.VERSION_CODES.N)
public final class StgramGhostTileService extends TileService {

    @Override
    public void onStartListening() {
        super.onStartListening();
        syncTileUi();
    }

    @Override
    public void onClick() {
        super.onClick();
        try {
            boolean next = !Settings.getGhostModeEnabledGlobal();
            Settings.setGhostModeEnabledGlobal(next);
            try {
                GhostMenuHelper.syncOnlineStatus();
                GhostMenuHelper.notifyGhostStateChanged();
            } catch (Throwable ignored) {}
        } catch (Throwable ignored) {}
        syncTileUi();
    }

    private void syncTileUi() {
        try {
            Tile tile = getQsTile();
            if (tile == null) return;
            boolean ghostOn = Settings.getGhostModeEnabledGlobal();
            tile.setState(ghostOn ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
            tile.setLabel(ghostOn ? "TEStgram Hayalet" : "Hayalet Kapalı");
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.setSubtitle(ghostOn ? "Gizli Mod Açık" : "Normal Mod");
            }
            tile.updateTile();
        } catch (Throwable ignored) {}
    }
}
