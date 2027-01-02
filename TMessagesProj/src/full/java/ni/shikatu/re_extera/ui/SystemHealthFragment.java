package ni.shikatu.re_extera.ui;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.text.TextUtils;
import android.view.View;
import java.io.File;
import java.util.ArrayList;
import java.util.Locale;
import ni.shikatu.re_extera.Main;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.SafeModeGuard;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Live TEStgram System Health & Diagnostic Report Screen (13.2.2.49).
 * Shows ABI architecture, Android version, RAM, free storage, active features,
 * safety shields, saved routines, local DB size, and provides a 1-tap support report copy.
 * Zero raw Unicode emojis, 100% Telegram Theme.key_*.
 */
public class SystemHealthFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_COPY_REPORT = 2;
    private static final int ID_REFRESH = 3;
    private static final int ID_NETWORK_DIAG = 4;
    private static final int ID_INFO_BASE = 100;

    @Override
    public String getTitle() {
        return "Sistem Sağlığı ve Tanılama";
    }

    private static String fmtBytes(long bytes) {
        if (bytes < 1024L) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        if (mb < 1024.0) return String.format(Locale.US, "%.1f MB", mb);
        return String.format(Locale.US, "%.2f GB", mb / 1024.0);
    }

    private String[] readRamStats(Context ctx) {
        try {
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                String val = fmtBytes(mi.availMem) + " boş / " + fmtBytes(mi.totalMem);
                return new String[]{val, mi.lowMemory ? "DÜŞÜK BELLEK" : "NORMAL"};
            }
        } catch (Throwable ignored) {}
        return new String[]{"Bilinmiyor", "NORMAL"};
    }

    private String readStorageStats() {
        try {
            StatFs sf = new StatFs(Environment.getDataDirectory().getPath());
            long avail;
            long total;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR2) {
                avail = sf.getAvailableBytes();
                total = sf.getTotalBytes();
            } else {
                avail = (long) sf.getAvailableBlocks() * (long) sf.getBlockSize();
                total = (long) sf.getBlockCount() * (long) sf.getBlockSize();
            }
            return fmtBytes(avail) + " boş / " + fmtBytes(total);
        } catch (Throwable t) {
            return "Bilinmiyor";
        }
    }

    private String readDbSize(Context ctx) {
        try {
            File db = ctx.getDatabasePath("re_extera.db");
            if (db != null && db.exists()) return fmtBytes(db.length());
            return "0 KB";
        } catch (Throwable t) {
            return "Bilinmiyor";
        }
    }

    private String readAbis() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP && Build.SUPPORTED_ABIS != null) {
                return TextUtils.join(", ", Build.SUPPORTED_ABIS);
            }
            return Build.CPU_ABI != null ? Build.CPU_ABI : "Bilinmiyor";
        } catch (Throwable t) {
            return "Bilinmiyor";
        }
    }

    private String buildReportText(Context ctx) {
        String[] ram = readRamStats(ctx);
        int activeFeat = FeatureControlCenterFragment.countActiveManagedFeatures();
        int totalFeat = FeatureControlCenterFragment.getTotalManagedFeatures();
        int routines = RoutineHubFragment.loadRoutines().size();
        int templates = SearchTemplatesFragment.loadTemplates().size();
        int activeAccounts = 0;
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            try {
                if (UserConfig.getInstance(i).isClientActivated()) activeAccounts++;
            } catch (Throwable ignored) {}
        }

        StringBuilder sb = new StringBuilder();
        sb.append("TEStgram Tanılama Raporu\n");
        sb.append("Sürüm: v").append(BuildVars.BUILD_VERSION_STRING).append(" (").append(Main.VERSION).append(")\n");
        sb.append("Paket: ").append(ctx.getPackageName()).append("\n");
        sb.append("Cihaz: ").append(Build.MANUFACTURER).append(" ").append(Build.MODEL).append("\n");
        sb.append("Android: ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append(")\n");
        sb.append("Mimari (ABI): ").append(readAbis()).append("\n");
        sb.append("RAM: ").append(ram[0]).append(" (").append(ram[1]).append(")\n");
        sb.append("Depolama: ").append(readStorageStats()).append("\n");
        sb.append("Yerel DB: ").append(readDbSize(ctx)).append("\n");
        sb.append("Aktif Hesap Sayısı: ").append(activeAccounts).append("\n");
        sb.append("Yönetilen Özellik: ").append(activeFeat).append("/").append(totalFeat).append("\n");
        sb.append("Hayalet Modu: ").append(Settings.getGhostModeEnabledGlobal() ? "Açık" : "Kapalı").append("\n");
        sb.append("Güvenli Mod: ").append(SafeModeGuard.isSafeModeActive() ? "Açık" : "Normal").append("\n");
        sb.append("Günlük Rutinler: ").append(routines).append("\n");
        sb.append("Arama Şablonları: ").append(templates).append("\n");
        sb.append("Animasyonları Azalt: ").append(Settings.getReduceAnimations() ? "Açık" : "Kapalı").append("\n");
        return sb.toString();
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx == null) return;

        String[] ram = readRamStats(ctx);
        int activeFeat = FeatureControlCenterFragment.countActiveManagedFeatures();
        int totalFeat = FeatureControlCenterFragment.getTotalManagedFeatures();

        items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                ctx,
                StgramDrawables.ICON_SHIELD,
                "Sistem Sağlığı ve Tanılama",
                "TEStgram v" + BuildVars.BUILD_VERSION_STRING + " · Android " + Build.VERSION.RELEASE + " · " + ram[1],
                SafeModeGuard.isSafeModeActive() ? "GÜVENLİ MOD" : "SAĞLIKLI",
                0,
                0
        )).setTransparent(true));

        items.add(UItem.asHeader("Cihaz ve Mimari Bilgisi"));
        items.add(UItem.asButton(ID_INFO_BASE + 1, R.drawable.msg_info, "Cihaz Modeli", Build.MANUFACTURER + " " + Build.MODEL));
        items.add(UItem.asButton(ID_INFO_BASE + 2, R.drawable.msg_bot, "Android Sürümü", Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")"));
        items.add(UItem.asButton(ID_INFO_BASE + 3, R.drawable.msg_speed, "CPU Mimarisi (ABI)", readAbis()));
        items.add(UItem.asButton(ID_INFO_BASE + 4, R.drawable.msg_archive, "RAM Kullanımı", ram[0]));
        items.add(UItem.asButton(ID_INFO_BASE + 5, R.drawable.msg_folders, "Dahili Depolama", readStorageStats()));

        items.add(UItem.asHeader("TEStgram Modül Durumu"));
        items.add(UItem.asButton(ID_INFO_BASE + 6, R.drawable.msg_settings, "Aktif Yönetilen Özellik", activeFeat + " / " + totalFeat));
        items.add(UItem.asButton(ID_INFO_BASE + 7, R.drawable.ghost, "Hayalet Modu", Settings.getGhostModeEnabledGlobal() ? "Açık" : "Kapalı"));
        items.add(UItem.asButton(ID_INFO_BASE + 8, R.drawable.msg_secret, "Sohbet Kasası (PIN)", ChatVaultFragment.hasPin() ? "Kurulu" : "Yok"));
        items.add(UItem.asButton(ID_INFO_BASE + 9, R.drawable.msg_recent, "Kayıtlı Günlük Rutinler", String.valueOf(RoutineHubFragment.loadRoutines().size())));
        items.add(UItem.asButton(ID_INFO_BASE + 10, R.drawable.msg_search, "Kayıtlı Arama Şablonları", String.valueOf(SearchTemplatesFragment.loadTemplates().size())));
        items.add(UItem.asButton(ID_INFO_BASE + 11, R.drawable.msg_log, "Yerel SQLite Veritabanı", readDbSize(ctx)));

        items.add(UItem.asHeader("Rapor ve Yenileme"));
        items.add(UItem.asButton(ID_NETWORK_DIAG, R.drawable.msg_speed, "Ağ ve Telegram DC 1-5 Tanılama", "Wi-Fi / DNS / TCP"));
        items.add(UItem.asButton(ID_COPY_REPORT, R.drawable.msg_copy, "Tanılama Raporunu Kopyala"));
        items.add(UItem.asButton(ID_REFRESH, R.drawable.msg_reset, "Bilgileri Yenile"));
        items.add(UItem.asShadow("Kopyalanan rapor yalnızca cihaz donanımı ve modül özetini içerir; mesaj, token veya kişisel bilgi eklenmez."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_NETWORK_DIAG) {
            presentFragment(new NetworkDiagnosticsFragment());
        } else if (item.id == ID_COPY_REPORT) {
            Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
            if (ctx != null && AndroidUtilities.addToClipboard(buildReportText(ctx))) {
                BulletinFactory.of(this).createCopyBulletin("Tanılama raporu panoya kopyalandı").show();
            }
        } else if (item.id == ID_REFRESH) {
            if (listView != null && listView.adapter != null) listView.adapter.update(true);
        }
    }
}
