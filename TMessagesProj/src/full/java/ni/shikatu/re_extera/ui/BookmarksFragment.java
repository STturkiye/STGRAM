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
    private static final int ID_HERO = 90051;
    private static final int ID_SEARCH = 3;
    private static final int ID_COPY_ALL = 4;
    private static final int ID_CLEAR = 2;
    private static final int ID_ROW_BASE = 3000;

    private final ArrayList<JSONObject> entries = new ArrayList<>();
    private final SimpleDateFormat fmt = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
    private String searchQuery = "";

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
        String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
        ArrayList<Integer> filteredIdx = new ArrayList<>();
        for (int i = 0; i < entries.size(); i++) {
            JSONObject o = entries.get(i);
            String chat = o.optString("chat", "").toLowerCase(Locale.ROOT);
            String text = o.optString("text", "").toLowerCase(Locale.ROOT);
            if (q.isEmpty() || chat.contains(q) || text.contains(q)) {
                filteredIdx.add(i);
            }
        }
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOOKMARK,
                    "Mesaj Yer İmleri",
                    entries.isEmpty() ? "Önemli mesajları işaretleyin, tek dokunuşla geri dönün" : (entries.size() + " kayıtlı mesaj yer imi"),
                    "HIZLI ERİŞİM",
                    0,
                    0
            )).setTransparent(true));
        }

        if (entries.isEmpty()) {
            items.add(UItem.asShadow("Henüz yer imi yok. Herhangi bir mesaja dokunup 'Yer İmine Kaydet' seçerek buraya ekleyebilirsiniz."));
            return;
        }
        items.add(UItem.asHeader("Ara ve Dışa Aktar"));
        items.add(UItem.asButton(ID_SEARCH, R.drawable.msg_search, "Yer İmlerinde Ara", q.isEmpty() ? "Tümü" : ("\"" + searchQuery + "\"")));
        items.add(UItem.asButton(ID_COPY_ALL, R.drawable.msg_copy, "Tüm Yer İmlerini Kopyala", String.valueOf(filteredIdx.size())));

        items.add(UItem.asHeader("Kayıtlı Mesajlar (" + filteredIdx.size() + ")"));
        int iconTint = Theme.getColor(Theme.key_windowBackgroundWhiteGrayIcon);
        for (int k = 0; k < filteredIdx.size(); k++) {
            int origIdx = filteredIdx.get(k);
            JSONObject o = entries.get(origIdx);
            String chat = o.optString("chat", "Sohbet");
            String text = o.optString("text", "");
            long ts = o.optLong("ts", 0L);
            String shortTxt = text.length() > 38 ? text.substring(0, 35) + "..." : text;
            items.add(UItem.asButton(
                    ID_ROW_BASE + origIdx,
                    StgramDrawables.createIcon(StgramDrawables.ICON_BOOKMARK, iconTint, 22),
                    chat + (ts > 0 ? " (" + fmt.format(new Date(ts)) + ")" : "") + " — " + shortTxt
            ));
        }
        items.add(UItem.asShadow("Mesaja atlamak, metni kopyalamak veya kaldırmak için dokunun."));
        items.add(UItem.asButton(ID_CLEAR, R.drawable.msg_delete, "Tüm Yer İmlerini Temizle").red());
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_SEARCH) {
            showSearchPrompt();
            return;
        }
        if (item.id == ID_COPY_ALL) {
            StringBuilder sb = new StringBuilder();
            String q = searchQuery != null ? searchQuery.trim().toLowerCase(Locale.ROOT) : "";
            for (JSONObject o : entries) {
                String chat = o.optString("chat", "Sohbet");
                String text = o.optString("text", "");
                if (q.isEmpty() || chat.toLowerCase(Locale.ROOT).contains(q) || text.toLowerCase(Locale.ROOT).contains(q)) {
                    sb.append("[").append(chat).append("] ").append(text).append("\n");
                }
            }
            if (sb.length() > 0) {
                org.telegram.messenger.AndroidUtilities.addToClipboard(sb.toString().trim());
                try { BulletinFactory.of(this).createCopyBulletin("Yer imleri panoya kopyalandı.").show(); } catch (Throwable ignored) {}
            }
            return;
        }
        if (item.id == ID_CLEAR) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle("Yer İmlerini Temizle")
                    .setMessage("Tüm kayıtlı mesaj yer imleri silinsin mi?")
                    .setPositiveButton("Sil", (d, w) -> {
                        Settings.setBookmarksJson("[]");
                        searchQuery = "";
                        reloadData();
                        if (listView != null && listView.adapter != null) listView.adapter.update(true);
                    })
                    .setNegativeButton("İptal", null)
                    .show();
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < entries.size()) {
            showRowSheet(idx);
        }
    }

    private void showRowSheet(final int idx) {
        Context ctx = getParentActivity();
        if (ctx == null || idx < 0 || idx >= entries.size()) return;
        final JSONObject o = entries.get(idx);
        final long did = o.optLong("did", 0L);
        final int mid = o.optInt("mid", 0);
        final String chat = o.optString("chat", "Sohbet");
        final String text = o.optString("text", "");
        CharSequence[] opts = {"Mesaja Atla", "Metni Kopyala", "Yer İmini Kaldır"};
        int[] icons = {R.drawable.msg_discussion, R.drawable.msg_copy, R.drawable.msg_delete};
        org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle(chat, true);
        b.setItems(opts, icons, (d, which) -> {
            if (which == 0 && did != 0) {
                Bundle args = new Bundle();
                if (DialogObject.isUserDialog(did)) args.putLong("user_id", did);
                else args.putLong("chat_id", -did);
                if (mid > 0) args.putInt("message_id", mid);
                presentFragment(new ChatActivity(args));
            } else if (which == 1 && !TextUtils.isEmpty(text)) {
                org.telegram.messenger.AndroidUtilities.addToClipboard(text);
                try { BulletinFactory.of(this).createCopyBulletin("Mesaj metni kopyalandı.").show(); } catch (Throwable ignored) {}
            } else if (which == 2) {
                entries.remove(idx);
                JSONArray next = new JSONArray();
                for (JSONObject itemObj : entries) next.put(itemObj);
                Settings.setBookmarksJson(next.toString());
                if (listView != null && listView.adapter != null) listView.adapter.update(true);
                try { BulletinFactory.of(this).createSimpleBulletin(R.raw.info, "Yer imi kaldırıldı.").show(); } catch (Throwable ignored) {}
            }
        });
        showDialog(b.create());
    }

    private void showSearchPrompt() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final org.telegram.ui.Components.EditTextBoldCursor input = new org.telegram.ui.Components.EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Sohbet adı veya mesaj metni ara...");
        input.setSingleLine(true);
        if (!TextUtils.isEmpty(searchQuery)) {
            input.setText(searchQuery);
            input.setSelection(searchQuery.length());
        }
        android.widget.FrameLayout wrap = new android.widget.FrameLayout(ctx);
        wrap.addView(input, org.telegram.ui.Components.LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));
        new AlertDialog.Builder(ctx)
                .setTitle("Yer İmlerinde Ara")
                .setView(wrap)
                .setPositiveButton("Filtrele", (d, w) -> {
                    searchQuery = input.getText().toString().trim();
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                })
                .setNeutralButton("Temizle", (d, w) -> {
                    searchQuery = "";
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                })
                .setNegativeButton("İptal", null)
                .show();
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
