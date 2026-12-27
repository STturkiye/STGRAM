package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import java.util.ArrayList;
import java.util.Iterator;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONObject;
import org.telegram.messenger.ContactsController;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Private Local Notes per user / group / channel (never sent to Telegram servers).
 */
public class ChatNotesFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90025;
    private static final int ID_SEARCH = 2;
    private static final int ID_COPY_ALL = 3;
    private static final int ID_CLEAR_ALL = 1;
    private static final int ID_ROW_BASE = 1000;

    private String searchQuery = "";

    private static final class NoteRow {
        final long did;
        final String title;
        final String note;

        NoteRow(long did, String title, String note) {
            this.did = did;
            this.title = title;
            this.note = note;
        }
    }

    private final ArrayList<NoteRow> rows = new ArrayList<>();

    private static JSONObject loadRoot() {
        try {
            String raw = Settings.getChatNotesJson();
            if (!TextUtils.isEmpty(raw)) return new JSONObject(raw);
        } catch (Throwable ignored) {}
        return new JSONObject();
    }

    private static void saveRoot(JSONObject root) {
        Settings.setChatNotesJson(root.toString());
    }

    public static String getNote(long did) {
        JSONObject o = loadRoot().optJSONObject(String.valueOf(did));
        return o != null ? o.optString("note", "") : "";
    }

    public static void setNote(long did, String title, String note) {
        JSONObject root = loadRoot();
        String key = String.valueOf(did);
        if (TextUtils.isEmpty(note)) {
            root.remove(key);
        } else {
            try {
                JSONObject o = new JSONObject();
                o.put("title", title != null ? title : "");
                o.put("note", note);
                o.put("ts", System.currentTimeMillis());
                root.put(key, o);
            } catch (Throwable ignored) {}
        }
        saveRoot(root);
    }

    public static void showNoteDialog(final BaseFragment fragment, final long did, final String fallbackTitle, final Runnable onSaved) {
        if (fragment == null || fragment.getParentActivity() == null || did == 0) return;
        showNoteDialog(fragment.getParentActivity(), fragment.getCurrentAccount(), did, fallbackTitle, () -> {
            try {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.info, "Özel not güncellendi.").show();
            } catch (Throwable ignored) {}
            if (onSaved != null) onSaved.run();
        });
    }

    public static void showNoteDialog(final Context ctx, final int account, final long did, final String fallbackTitle, final Runnable onSaved) {
        if (ctx == null || did == 0) return;
        final String title = resolveName(account, did, fallbackTitle);
        final String existing = getNote(did);

        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setTextSize(16f);
        input.setHint("Bu kişi veya sohbet için özel yerel notunuz...");
        input.setSingleLine(false);
        input.setMaxLines(8);
        input.setText(existing);
        input.setSelection(existing.length());

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 10, 24, 0));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx)
                .setTitle("Özel Not · " + title)
                .setMessage("Yalnızca cihazınızda saklanır; karşı taraf asla göremez.")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    setNote(did, title, input.getText().toString().trim());
                    if (onSaved != null) onSaved.run();
                })
                .setNegativeButton("İptal", null);
        if (!existing.isEmpty()) {
            b.setNeutralButton("Notu Sil", (d, w) -> {
                setNote(did, title, "");
                if (onSaved != null) onSaved.run();
            });
        }
        b.show();
    }

    private static String resolveName(int account, long did, String fallback) {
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
        return !TextUtils.isEmpty(fallback) ? fallback : ("ID: " + did);
    }

    @Override
    public String getTitle() {
        return "Kişi & Sohbet Notları";
    }

    @Override
    public View createView(Context context) {
        reloadData();
        return super.createView(context);
    }

    private void reloadData() {
        rows.clear();
        JSONObject root = loadRoot();
        Iterator<String> keys = root.keys();
        while (keys.hasNext()) {
            String k = keys.next();
            try {
                long did = Long.parseLong(k);
                JSONObject o = root.optJSONObject(k);
                if (o == null) continue;
                String note = o.optString("note", "").trim();
                if (note.isEmpty()) continue;
                String title = resolveName(currentAccount, did, o.optString("title", ""));
                rows.add(new NoteRow(did, title, note));
            } catch (Throwable ignored) {}
        }
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        String q = searchQuery != null ? searchQuery.trim().toLowerCase(java.util.Locale.ROOT) : "";
        ArrayList<NoteRow> filtered = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            NoteRow r = rows.get(i);
            if (q.isEmpty() || r.title.toLowerCase(java.util.Locale.ROOT).contains(q) || r.note.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                filtered.add(r);
            }
        }
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOOKMARK,
                    "Kişi ve Sohbet Notları",
                    rows.isEmpty() ? "Kişilere ve gruplara özel yerel notlar ekleyin" : (rows.size() + " özel not yalnızca cihazınızda saklanıyor"),
                    "GİZLİ NOTLAR",
                    0,
                    0
            )).setTransparent(true));
        }
        if (rows.isEmpty()) {
            items.add(UItem.asShadow("Henüz kayıtlı özel not yok. Bir kişinin profilinden, Hesap/DC kartından veya sohbet 3-nokta → STGRAM menüsünden özel not ekleyebilirsiniz."));
            return;
        }
        items.add(UItem.asHeader("Ara ve Dışa Aktar"));
        items.add(UItem.asButton(ID_SEARCH, R.drawable.msg_search, "Notlarda Ara / Filtrele", q.isEmpty() ? "Tümü" : ("\"" + searchQuery + "\"")));
        items.add(UItem.asButton(ID_COPY_ALL, R.drawable.msg_copy, "Tüm Notları Panoya Kopyala", String.valueOf(filtered.size())));

        items.add(UItem.asHeader("Kayıtlı Notlar (" + filtered.size() + ")"));
        for (int i = 0; i < filtered.size(); i++) {
            NoteRow r = filtered.get(i);
            int origIdx = rows.indexOf(r);
            String preview = r.note.length() > 38 ? r.note.substring(0, 35) + "..." : r.note;
            items.add(UItem.asButton(ID_ROW_BASE + origIdx, R.drawable.msg_edit, r.title, preview));
        }
        items.add(UItem.asShadow("Notu düzenlemek, kopyalamak veya sohbete gitmek için dokunun."));
        items.add(UItem.asButton(ID_CLEAR_ALL, R.drawable.msg_delete, "Tüm Notları Temizle").red());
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
            String q = searchQuery != null ? searchQuery.trim().toLowerCase(java.util.Locale.ROOT) : "";
            for (NoteRow r : rows) {
                if (q.isEmpty() || r.title.toLowerCase(java.util.Locale.ROOT).contains(q) || r.note.toLowerCase(java.util.Locale.ROOT).contains(q)) {
                    sb.append(r.title).append(" (ID: ").append(r.did).append("): ").append(r.note).append("\n");
                }
            }
            if (sb.length() > 0) {
                org.telegram.messenger.AndroidUtilities.addToClipboard(sb.toString().trim());
                try { BulletinFactory.of(this).createCopyBulletin("Notlar panoya kopyalandı.").show(); } catch (Throwable ignored) {}
            }
            return;
        }
        if (item.id == ID_CLEAR_ALL) {
            new AlertDialog.Builder(getParentActivity())
                    .setTitle("Tüm Notları Temizle")
                    .setMessage("Kayıtlı tüm özel sohbet notları silinsin mi?")
                    .setPositiveButton("Sil", (d, w) -> {
                        Settings.setChatNotesJson("{}");
                        searchQuery = "";
                        reloadData();
                        if (listView != null && listView.adapter != null) listView.adapter.update(true);
                    })
                    .setNegativeButton("İptal", null)
                    .show();
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < rows.size()) {
            final NoteRow r = rows.get(idx);
            CharSequence[] opts = {"Notu Düzenle", "Notu Kopyala", "Sohbeti Aç", "Notu Sil"};
            int[] icons = {R.drawable.msg_edit, R.drawable.msg_copy, R.drawable.msg_discussion, R.drawable.msg_delete};
            org.telegram.ui.ActionBar.BottomSheet.Builder sheet = new org.telegram.ui.ActionBar.BottomSheet.Builder(getParentActivity(), false, getResourceProvider());
            sheet.setTitle(r.title, true);
            sheet.setItems(opts, icons, (d, which) -> {
                if (which == 0) {
                    showNoteDialog(this, r.did, r.title, () -> {
                        reloadData();
                        if (listView != null && listView.adapter != null) listView.adapter.update(true);
                    });
                } else if (which == 1) {
                    org.telegram.messenger.AndroidUtilities.addToClipboard(r.note);
                    try { BulletinFactory.of(this).createCopyBulletin("Not kopyalandı.").show(); } catch (Throwable ignored) {}
                } else if (which == 2) {
                    Bundle args = new Bundle();
                    if (DialogObject.isUserDialog(r.did)) args.putLong("user_id", r.did);
                    else args.putLong("chat_id", -r.did);
                    presentFragment(new ChatActivity(args));
                } else if (which == 3) {
                    setNote(r.did, r.title, "");
                    reloadData();
                    if (listView != null && listView.adapter != null) listView.adapter.update(true);
                }
            });
            showDialog(sheet.create());
        }
    }

    private void showSearchPrompt() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Kişi adı veya not metni ara...");
        input.setSingleLine(true);
        if (!TextUtils.isEmpty(searchQuery)) {
            input.setText(searchQuery);
            input.setSelection(searchQuery.length());
        }
        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));
        new AlertDialog.Builder(ctx)
                .setTitle("Notlarda Ara")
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
}
