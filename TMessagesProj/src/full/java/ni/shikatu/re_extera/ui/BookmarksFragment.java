package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Mesaj Yer İmleri (Message Bookmarks — NekoGram/OctoGram inspired).
 * Bookmark any message from any chat and jump directly back to it anytime.
 */
public class BookmarksFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_CLEAR = 2;
    private static final int ID_ROW_BASE = 3000;

    private final ArrayList<JSONObject> entries = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());

    public static void addBookmark(MessageObject msg) {
        if (msg == null || msg.messageOwner == null) return;
        try {
            long did = msg.getDialogId();
            int mid = msg.getId();
            String chatTitle = resolveTitle(msg.currentAccount, did);
            String body = !TextUtils.isEmpty(msg.messageOwner.message)
                    ? msg.messageOwner.message
                    : (msg.caption != null ? msg.caption.toString() : "[Medya / Mesaj #" + mid + "]");
            if (body.length() > 140) body = body.substring(0, 137) + "...";

            JSONArray arr = loadArray();
            JSONArray next = new JSONArray();
            JSONObject obj = new JSONObject();
            obj.put("did", did);
            obj.put("mid", mid);
            obj.put("chat", chatTitle);
            obj.put("text", body);
            obj.put("ts", System.currentTimeMillis());
            next.put(obj);
            for (int i = 0; i < arr.length() && next.length() < 150; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                if (o.optLong("did") == did && o.optInt("mid") == mid) continue;
                next.put(o);
            }
            Settings.setBookmarksJson(next.toString());
        } catch (Throwable ignored) {}
    }

    private static JSONArray loadArray() {
        try {
            String raw = Settings.getBookmarksJson();
            if (!TextUtils.isEmpty(raw)) return new JSONArray(raw);
        } catch (Throwable ignored) {}
        return new JSONArray();
    }

    private static String resolveTitle(int account, long did) {
        try {
            MessagesController mc = MessagesController.getInstance(account);
            if (did > 0) {
                TLRPC.User u = mc.getUser(did);
                if (u != null) return ContactsController.formatName(u.first_name, u.last_name);
            } else {
                TLRPC.Chat c = mc.getChat(-did);
                if (c != null && !TextUtils.isEmpty(c.title)) return c.title;
            }
        } catch (Throwable ignored) {}
        return "Sohbet " + did;
    }

    @Override
    public String getTitle() {
        return "Mesaj Yer İmleri";
    }

    @Override
    public View createView(Context context) {
        reloadData();
        return super.createView(context);
    }

    private void reloadData() {
        entries.clear();
        JSONArray arr = loadArray();
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o != null) entries.add(o);
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOOKMARK,
                    "Mesaj Yer İmleri",
                    entries.isEmpty() ? "Önemli mesajları işaretleyin, tek dokunuşla geri dönün" : (entries.size() + " kayıtlı mesaj yer imi"),
                    "HIZLI ERİŞİM",
                    0xFF283593,
                    0xFF3949AB
            )).setTransparent(true));
        }

        if (entries.isEmpty()) {
            items.add(UItem.asShadow("Henüz yer imi yok. Herhangi bir mesaja dokunup 'Yer İmine Kaydet' seçerek buraya ekleyebilirsiniz."));
            return;
        }
        items.add(UItem.asHeader("Kayıtlı Mesajlar (" + entries.size() + ")"));
        int accent = Theme.getColor(Theme.key_windowBackgroundWhiteBlueText4);
        for (int i = 0; i < entries.size(); i++) {
            JSONObject o = entries.get(i);
            String chat = o.optString("chat", "Sohbet");
            String text = o.optString("text", "");
            long ts = o.optLong("ts", 0L);
            String shortTxt = text.length() > 38 ? text.substring(0, 35) + "..." : text;
            items.add(UItem.asButton(
                    ID_ROW_BASE + i,
                    StgramDrawables.createIcon(StgramDrawables.ICON_BOOKMARK, accent, 22),
                    chat + (ts > 0 ? " (" + fmt.format(new Date(ts)) + ")" : "") + " — " + shortTxt
            ));
        }
        items.add(UItem.asShadow("Mesaja atlamak için dokunun, silmek için uzun basın."));
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, "Tüm Yer İmlerini Temizle").red());
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_CLEAR) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle("Yer İmlerini Temizle")
                    .setMessage("Tüm kayıtlı mesaj yer imleri silinsin mi?")
                    .setPositiveButton("Sil", (d, w) -> {
                        Settings.setBookmarksJson("[]");
                        reloadData();
                        if (listView != null && listView.adapter != null) listView.adapter.update(true);
                    })
                    .setNegativeButton("İptal", null)
                    .show();
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < entries.size()) {
            JSONObject o = entries.get(idx);
            long did = o.optLong("did", 0L);
            int mid = o.optInt("mid", 0);
            if (did == 0) return;
            Bundle args = new Bundle();
            if (DialogObject.isUserDialog(did)) args.putLong("user_id", did);
            else args.putLong("chat_id", -did);
            if (mid > 0) args.putInt("message_id", mid);
            presentFragment(new ChatActivity(args));
        }
    }

    @Override
    public boolean onLongClick(UItem item, View view, int position, float x, float y) {
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < entries.size()) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle("Yer İmini Kaldır")
                    .setMessage("Bu mesaj yer imlerinden kaldırılsın mı?")
                    .setPositiveButton("Kaldır", (d, w) -> {
                        entries.remove(idx);
                        JSONArray next = new JSONArray();
                        for (JSONObject o : entries) next.put(o);
                        Settings.setBookmarksJson(next.toString());
                        if (listView != null && listView.adapter != null) listView.adapter.update(true);
                        try {
                            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Yer imi kaldırıldı.").show();
                        } catch (Throwable ignored) {}
                    })
                    .setNegativeButton("İptal", null)
                    .show();
            return true;
        }
        return super.onLongClick(item, view, position, x, y);
    }
}
