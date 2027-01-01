package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Local Notification / Incoming Message History Log (max 100 entries, 13.2.2.48).
 *  - Default OFF (zero background write overhead until enabled).
 *  - Automatically skips Vault-locked chats so private chats stay completely hidden.
 *  - Zero raw Unicode emojis, 100% Theme.key_*.
 */
public class NotificationHistoryFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_TOGGLE = 2;
    private static final int ID_CLEAR = 3;
    private static final int ID_ENTRY_BASE = 200;
    private static final int MAX_ENTRIES = 100;

    @Override
    public String getTitle() {
        return "Yerel Bildirim Geçmişi";
    }

    public static void recordIncoming(long dialogId, String title, String text) {
        if (!Settings.getNotifHistoryEnabled()) return;
        if (text == null || text.trim().isEmpty()) return;
        try {
            if (dialogId != 0L && ChatVaultFragment.isChatLocked(dialogId)) {
                return;
            }
            String cleanText = text.trim();
            if (cleanText.length() > 220) cleanText = cleanText.substring(0, 220) + "...";
            String cleanTitle = (title == null || title.trim().isEmpty()) ? ("Sohbet " + dialogId) : title.trim();

            JSONArray oldArr;
            try {
                oldArr = new JSONArray(Settings.getNotifHistoryJson());
            } catch (Throwable ignored) {
                oldArr = new JSONArray();
            }

            // Avoid immediate duplicates
            if (oldArr.length() > 0) {
                JSONObject first = oldArr.optJSONObject(0);
                if (first != null && cleanText.equals(first.optString("text", ""))
                        && cleanTitle.equals(first.optString("title", ""))) {
                    return;
                }
            }

            JSONArray next = new JSONArray();
            JSONObject entry = new JSONObject();
            entry.put("ts", System.currentTimeMillis());
            entry.put("did", dialogId);
            entry.put("title", cleanTitle);
            entry.put("text", cleanText);
            next.put(entry);

            for (int i = 0; i < oldArr.length() && next.length() < MAX_ENTRIES; i++) {
                JSONObject o = oldArr.optJSONObject(i);
                if (o != null) next.put(o);
            }
            Settings.setNotifHistoryJson(next.toString());
        } catch (Throwable ignored) {}
    }

    private JSONArray loadEntries() {
        try {
            return new JSONArray(Settings.getNotifHistoryJson());
        } catch (Throwable t) {
            return new JSONArray();
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        JSONArray arr = loadEntries();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Yerel Bildirim Geçmişi",
                    "Son 100 gelen mesaj kaydı (Kasa kilitli sohbetler otomatik gizlenir)",
                    Settings.getNotifHistoryEnabled() ? (arr.length() + " KAYIT") : "KAPALI",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Kontrol"));
        items.add(UItem.asCheck(ID_TOGGLE, "Gelen Bildirim / Mesaj Geçmişini Kaydet").setChecked(Settings.getNotifHistoryEnabled()));
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, "Geçmişi Temizle", arr.length() + " kayıt"));

        items.add(UItem.asHeader("Son Kayıtlar (" + arr.length() + "/" + MAX_ENTRIES + ")"));
        if (arr.length() == 0) {
            items.add(UItem.asShadow("Henüz kayıt yok. Yukarıdan etkinleştirildiğinde gelen mesaj özetleri cihazında yerel olarak saklanır."));
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM HH:mm", Locale.US);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String t = o.optString("title", "Sohbet");
                String txt = o.optString("text", "");
                String when = sdf.format(new Date(o.optLong("ts", 0L)));
                items.add(UItem.asButton(ID_ENTRY_BASE + i, R.drawable.msg_notifications, t + " (" + when + ")", txt));
            }
        }
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_TOGGLE) {
            Settings.setNotifHistoryEnabled(!Settings.getNotifHistoryEnabled());
            reloadList();
        } else if (item.id == ID_CLEAR) {
            Settings.setNotifHistoryJson("[]");
            reloadList();
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_delete, "Bildirim geçmişi temizlendi").show();
        } else if (item.id >= ID_ENTRY_BASE) {
            int idx = item.id - ID_ENTRY_BASE;
            JSONArray arr = loadEntries();
            if (idx < 0 || idx >= arr.length()) return;
            final JSONObject o = arr.optJSONObject(idx);
            if (o == null) return;
            Context ctx = getParentActivity();
            if (ctx == null) return;
            final String txt = o.optString("text", "");
            new AlertDialog.Builder(ctx)
                    .setTitle(o.optString("title", "Kayıt"))
                    .setMessage(txt)
                    .setPositiveButton("Kapat", null)
                    .setNeutralButton("Kopyala", new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (AndroidUtilities.addToClipboard(txt)) {
                                BulletinFactory.of(NotificationHistoryFragment.this).createCopyBulletin("Kopyalandı").show();
                            }
                        }
                    })
                    .show();
        }
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
