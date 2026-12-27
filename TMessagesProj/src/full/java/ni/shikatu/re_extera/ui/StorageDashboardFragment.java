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
    private static final int ID_HERO = 1;
    private static final int ID_BAR = 2;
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
