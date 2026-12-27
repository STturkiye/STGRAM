package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.view.View;
import java.io.File;
import java.util.ArrayList;
import ni.shikatu.re_extera.db.ReExteraDb;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.AdditionalFragment;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * TEStgram Veri ve Depolama Analiz Ekranı (Canvas Multi-Segment Storage Bar, zero emojis).
 */
public class StorageDashboardFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90020;
    private static final int ID_BAR = 90021;
    private static final int ID_DB_MB = 5;
    private static final int ID_AUTO_PRUNE_DAYS = 6;
    private static final int ID_PRUNE_NOW = 7;
    private static final int ID_TRACK_VISITS = 8;
    private static final int ID_TRACK_STATS = 9;
    private static final int ID_CLEAR_CACHE = 10;
    private static final int ID_CLEAR_HISTORY = 11;
    private static final int ID_CLEAR_STATS = 12;
    private static final int ID_OPEN_BACKUP = 13;

    private long dbBytes;
    private long cacheBytes;
    private long prefsBytes;
    private int deletedDialogsCount;
    private int visitCount;
    private int mentionCount;
    private int bookmarkCount;
    private int lockedCount;

    @Override
    public String getTitle() {
        return "Veri ve Depolama Analizi";
    }

    @Override
    public boolean onFragmentCreate() {
        measureStorage();
        return super.onFragmentCreate();
    }

    private void measureStorage() {
        Context app = ApplicationLoader.applicationContext;
        if (app == null) return;
        dbBytes = 0L;
        File filesDir = app.getFilesDir();
        if (filesDir != null) {
            dbBytes += safeSize(new File(filesDir, ReExteraDb.DB_NAME));
            dbBytes += safeSize(new File(filesDir, ReExteraDb.DB_NAME + "-wal"));
            dbBytes += safeSize(new File(filesDir, ReExteraDb.DB_NAME + "-shm"));
        }
        cacheBytes = dirSize(app.getCacheDir(), 0) + dirSize(app.getExternalCacheDir(), 0);

        String bk = Settings.getBookmarksJson();
        String qr = Settings.getQuickRepliesJson();
        String notes = Settings.getChatNotesJson();
        String prof = Settings.getLocalProfilesJson();
        prefsBytes = (bk.length() + qr.length() + notes.length() + prof.length()) * 2L;

        bookmarkCount = countJsonArray(bk);
        lockedCount = countJsonArray(Settings.getVaultLockedChatsJson());

        ReExteraDb db = ReExteraDb.get();
        if (db != null) {
            long realDb = db.getDatabaseSizeBytes();
            if (realDb > dbBytes) dbBytes = realDb;
            try { deletedDialogsCount = db.getDialogIdWithSavedMessages().size(); } catch (Throwable ignored) {}
            try { visitCount = db.getChatVisitsSync(500).size(); } catch (Throwable ignored) {}
            try { mentionCount = db.getMentionsSync(500).size(); } catch (Throwable ignored) {}
        }
    }

    private static long safeSize(File f) {
        return (f != null && f.exists() && f.isFile()) ? f.length() : 0L;
    }

    private static long dirSize(File dir, int depth) {
        if (dir == null || !dir.exists() || depth > 4) return 0L;
        if (dir.isFile()) return dir.length();
        File[] children = dir.listFiles();
        if (children == null) return 0L;
        long total = 0L;
        for (File c : children) {
            total += dirSize(c, depth + 1);
        }
        return total;
    }

    private static void deleteDirContents(File dir, int depth) {
        if (dir == null || !dir.exists() || depth > 4) return;
        File[] children = dir.listFiles();
        if (children == null) return;
        for (File c : children) {
            if (c.isDirectory()) {
                deleteDirContents(c, depth + 1);
                c.delete();
            } else {
                c.delete();
            }
        }
    }

    private static int countJsonArray(String json) {
        try {
            return new JSONArray(json).length();
        } catch (Throwable t) {
            return 0;
        }
    }

    private static int countJsonObject(String json) {
        try {
            return new JSONObject(json).length();
        } catch (Throwable t) {
            return 0;
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        long totalBytes = dbBytes + cacheBytes + prefsBytes;
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Veri ve Depolama Analizi",
                    "Toplam yerel önbellek ve TEStgram verisi: " + AndroidUtilities.formatFileSize(totalBytes),
                    "CANLI ANALİZ",
                    0xFF1B3B6F,
                    0xFF065A82
            )).setTransparent(true));

            String[] labels = {
                    "TEStgram Veritabanı (" + AndroidUtilities.formatFileSize(dbBytes) + ")",
                    "Uygulama Önbelleği (" + AndroidUtilities.formatFileSize(cacheBytes) + ")",
                    "Yerel Ayarlar & Notlar (" + AndroidUtilities.formatFileSize(prefsBytes) + ")"
            };
            long[] vals = {
                    Math.max(1024L, dbBytes),
                    Math.max(1024L, cacheBytes),
                    Math.max(512L, prefsBytes)
            };
            int[] cols = {
                    org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_featuredStickers_addButton),
                    org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_avatar_backgroundCyan),
                    org.telegram.ui.ActionBar.Theme.getColor(org.telegram.ui.ActionBar.Theme.key_avatar_backgroundOrange)
            };
            items.add(UItem.asCustom(ID_BAR, StgramDrawables.createSegmentedStorageBar(ctx, labels, vals, cols)).setTransparent(true));
        }

        String dbMbStr = String.format(java.util.Locale.US, "%.2f MB", dbBytes / (1024.0 * 1024.0));
        int pruneDays = Settings.getAutoPruneDays();
        String pruneLabel = pruneDays <= 0 ? "Asla" : (pruneDays + " Gün");

        items.add(UItem.asHeader("SQLite Otomatik Temizlik (Auto-Prune)"));
        items.add(UItem.asButton(ID_DB_MB, R.drawable.msg_archive, "ReExteraDb Boyutu", dbMbStr));
        items.add(UItem.asButton(ID_AUTO_PRUNE_DAYS, R.drawable.msg_autodelete, "Otomatik Saklama Süresi", pruneLabel));
        items.add(UItem.asButton(ID_PRUNE_NOW, R.drawable.msg_clear, "Eski Kayıtları Şimdi Temizle"));
        items.add(UItem.asShadow("Süresi dolan tek seferlik medya BLOB'ları, mesaj düzenlemeleri, etiketler ve sohbet ziyaretleri arka planda temizlenir ve gerekirse VACUUM çalıştırılır."));

        items.add(UItem.asHeader("Arka Plan I/O Kontrolü"));
        items.add(UItem.asCheck(ID_TRACK_VISITS, "Sohbet ziyaretlerini kaydet (track_chat_visits)").setChecked(Settings.getTrackChatVisits()));
        items.add(UItem.asCheck(ID_TRACK_STATS, "Mesaj istatistiklerini kaydet (track_chat_stats)").setChecked(Settings.getTrackChatStats()));
        items.add(UItem.asShadow("Gereksiz SQLite yazma yükünü önlemek için bu iki kayıt seçeneği varsayılan olarak kapalıdır."));

        items.add(UItem.asHeader("Yerel Kayıt İstatistikleri"));
        items.add(UItem.asButton(100, R.drawable.msg_archive, "Silinen Mesajlı Sohbet", String.valueOf(deletedDialogsCount)));
        items.add(UItem.asButton(101, R.drawable.msg_recent, "Kayıtlı Sohbet Ziyareti", String.valueOf(visitCount)));
        items.add(UItem.asButton(102, R.drawable.msg_mention, "Kayıtlı Etiket (Mention)", String.valueOf(mentionCount)));
        items.add(UItem.asButton(103, R.drawable.msg_fave, "Mesaj Yer İmi", String.valueOf(bookmarkCount)));
        items.add(UItem.asButton(104, R.drawable.msg_secret, "Kasa Kilitli Sohbet", String.valueOf(lockedCount)));
        items.add(UItem.asButton(105, R.drawable.msg_log, "Özel Sohbet Notu", String.valueOf(countJsonObject(Settings.getChatNotesJson()))));
        items.add(UItem.asShadow());

        items.add(UItem.asHeader("Hızlı Bakım ve Yedekleme"));
        items.add(UItem.asButton(ID_CLEAR_CACHE, R.drawable.msg_clear, "Uygulama Önbelleğini Temizle", AndroidUtilities.formatFileSize(cacheBytes)));
        items.add(UItem.asButton(ID_CLEAR_HISTORY, R.drawable.msg_recent, "Ziyaret ve Etiket Kayıtlarını Temizle"));
        items.add(UItem.asButton(ID_CLEAR_STATS, R.drawable.msg_stats, "Sohbet İstatistiklerini Sıfırla"));
        items.add(UItem.asButton(ID_OPEN_BACKUP, R.drawable.msg_download, "JSON Ayar ve Veritabanı Yedekleme Ekranı"));
        items.add(UItem.asShadow("Önbellek temizliği yalnızca geçici dosyaları siler; sohbetleriniz, silinen mesaj kayıtlarınız ve ayarlarınız korunur."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        switch (item.id) {
            case ID_AUTO_PRUNE_DAYS:
                showPruneDaysSheet();
                break;
            case ID_PRUNE_NOW:
                runPruneNow();
                break;
            case ID_TRACK_VISITS:
                Settings.setTrackChatVisits(!Settings.getTrackChatVisits());
                refreshCheckBox(item, position, Settings.getTrackChatVisits(), false);
                break;
            case ID_TRACK_STATS:
                Settings.setTrackChatStats(!Settings.getTrackChatStats());
                refreshCheckBox(item, position, Settings.getTrackChatStats(), false);
                break;
            case ID_CLEAR_CACHE:
                confirm("Önbelleği Temizle", "Geçici önbellek dosyaları (" + AndroidUtilities.formatFileSize(cacheBytes) + ") temizlensin mi?", () -> {
                    Context app = ApplicationLoader.applicationContext;
                    if (app != null) {
                        deleteDirContents(app.getCacheDir(), 0);
                        deleteDirContents(app.getExternalCacheDir(), 0);
                    }
                    measureStorage();
                    reload();
                    showOk("Geçici önbellek temizlendi.");
                });
                break;
            case ID_CLEAR_HISTORY:
                confirm("Geçmiş Kayıtlarını Temizle", "Sohbet ziyaret ve etiket geçmişi temizlensin mi?", () -> {
                    ReExteraDb db = ReExteraDb.get();
                    if (db != null) {
                        db.clearChatVisitsAsync();
                        db.clearMentionsAsync();
                    }
                    visitCount = 0;
                    mentionCount = 0;
                    reload();
                    showOk("Ziyaret ve etiket geçmişi temizlendi.");
                });
                break;
            case ID_CLEAR_STATS:
                confirm("İstatistikleri Sıfırla", "Tüm sohbet mesaj ve spam sayaçları sıfırlansın mi?", () -> {
                    ReExteraDb db = ReExteraDb.get();
                    if (db != null) db.clearChatStatsAsync(0L);
                    reload();
                    showOk("Sohbet istatistikleri sıfırlandı.");
                });
                break;
            case ID_OPEN_BACKUP:
                presentFragment(new AdditionalFragment());
                break;
        }
    }

    private void showPruneDaysSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final CharSequence[] labels = {"7 Gün", "30 Gün (Varsayılan)", "90 Gün", "Asla (Temizleme)"};
        final int[] vals = {7, 30, 90, 0};
        final int[] icons = {R.drawable.msg_autodelete, R.drawable.msg_autodelete, R.drawable.msg_autodelete, R.drawable.msg_block};
        org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Otomatik Saklama Süresi", true);
        b.setItems(labels, icons, (d, which) -> {
            Settings.setAutoPruneDays(vals[which]);
            reload();
            showOk("Saklama süresi güncellendi: " + labels[which]);
        });
        showDialog(b.create());
    }

    private void runPruneNow() {
        ReExteraDb db = ReExteraDb.get();
        if (db == null) return;
        int days = Settings.getAutoPruneDays();
        int effectiveDays = days > 0 ? days : 30;
        showOk("Eski kayıtlar arka planda taranıyor...");
        db.pruneOldRecordsAsync(effectiveDays, true, result -> {
            measureStorage();
            reload();
            long freed = Math.max(0L, result.bytesBefore - result.bytesAfter);
            String freedStr = String.format(java.util.Locale.US, "%.2f MB", freed / (1024.0 * 1024.0));
            showOk(result.totalDeleted() + " eski kayıt temizlendi" + (result.vacuumed ? " · VACUUM (" + freedStr + " kazanıldı)" : "."));
        });
    }

    private void confirm(String title, String msg, Runnable onYes) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle(title)
                .setMessage(msg)
                .setPositiveButton("Evet", (d, w) -> onYes.run())
                .setNegativeButton("İptal", null)
                .show();
    }

    private void reload() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }

    private void showOk(String msg) {
        try {
            BulletinFactory.of(this).createSuccessBulletin(msg).show();
        } catch (Throwable ignored) {}
    }
}
