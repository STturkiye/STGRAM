package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.DialogObject;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Kelime Alarmı & Avcısı (Keyword Alerts Watcher — AyuGram/NekoGram inspired, zero raw emojis).
 * Scans incoming messages locally for user-selected keywords and records 1-tap jumpable hits.
 */
public class KeywordAlertsFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90021;
    private static final int ID_TOGGLE = 1;
    private static final int ID_ADD_KW = 2;
    private static final int ID_PRESET_KW = 3;
    private static final int ID_CLEAR_HITS = 4;
    private static final int ID_KW_BASE = 200;
    private static final int ID_HIT_BASE = 1000;
    private static final int MAX_HITS = 80;
    private static final Object HIT_LOCK = new Object();

    private final ArrayList<String> keywords = new ArrayList<>();
    private final ArrayList<JSONObject> hits = new ArrayList<>();

    public static void scanIncoming(long did, int msgId, String senderName, String chatTitle, String text, int date) {
        if (!Settings.getKeywordAlertsEnabled() || did == 0 || msgId <= 0 || TextUtils.isEmpty(text)) {
            return;
        }
        try {
            ArrayList<String> kws = loadKeywords();
            if (kws.isEmpty()) return;
            Locale tr = new Locale("tr", "TR");
            String low = text.toLowerCase(tr);
            String matched = null;
            for (int i = 0; i < kws.size(); i++) {
                String k = kws.get(i).trim();
                if (!k.isEmpty() && low.contains(k.toLowerCase(tr))) {
                    matched = k;
                    break;
                }
            }
            if (matched == null) return;

            synchronized (HIT_LOCK) {
                JSONArray arr;
                try {
                    arr = new JSONArray(Settings.getKeywordHitsJson());
                } catch (Throwable t) {
                    arr = new JSONArray();
                }
                for (int i = 0; i < Math.min(arr.length(), 10); i++) {
                    JSONObject ex = arr.optJSONObject(i);
                    if (ex != null && ex.optLong("did") == did && ex.optInt("mid") == msgId) {
                        return;
                    }
                }
                JSONObject item = new JSONObject();
                item.put("did", did);
                item.put("mid", msgId);
                item.put("kw", matched);
                item.put("sender", senderName != null ? senderName : "");
                item.put("chat", chatTitle != null ? chatTitle : ("Sohbet " + did));
                item.put("text", text.length() > 140 ? text.substring(0, 137) + "..." : text);
                item.put("date", date > 0 ? date : (int) (System.currentTimeMillis() / 1000L));

                JSONArray next = new JSONArray();
                next.put(item);
                for (int i = 0; i < arr.length() && next.length() < MAX_HITS; i++) {
                    next.put(arr.get(i));
                }
                Settings.setKeywordHitsJson(next.toString());
            }
        } catch (Throwable ignored) {}
    }

    private static ArrayList<String> loadKeywords() {
        ArrayList<String> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Settings.getKeywordListJson());
            for (int i = 0; i < arr.length(); i++) {
                String s = arr.optString(i, "").trim();
                if (!s.isEmpty() && !out.contains(s)) out.add(s);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    private static void saveKeywords(ArrayList<String> list) {
        JSONArray arr = new JSONArray();
        for (int i = 0; i < list.size(); i++) arr.put(list.get(i));
        Settings.setKeywordListJson(arr.toString());
    }

    private static ArrayList<JSONObject> loadHits() {
        ArrayList<JSONObject> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Settings.getKeywordHitsJson());
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o != null) out.add(o);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    @Override
    public String getTitle() {
        return "Kelime Alarmı ve Avcısı";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        keywords.clear();
        keywords.addAll(loadKeywords());
        hits.clear();
        hits.addAll(loadHits());

        boolean enabled = Settings.getKeywordAlertsEnabled();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Kelime Alarmı ve Avcısı",
                    keywords.size() + " takip edilen kelime · " + hits.size() + " yakalanan eşleşme",
                    enabled ? "TARAMA AKTİF" : "PASİF",
                    0xFF1A237E,
                    0xFF283593
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Takip Ayarları"));
        items.add(UItem.asCheck(ID_TOGGLE, "Gelen mesajlarda anahtar kelime tara").setChecked(enabled));
        items.add(UItem.asButton(ID_ADD_KW, R.drawable.msg_add, "Yeni Takip Kelimesi Ekle"));
        items.add(UItem.asButton(ID_PRESET_KW, R.drawable.msg_folders, "Hazır Örnek Kelime Paketi Ekle"));

        if (!keywords.isEmpty()) {
            items.add(UItem.asHeader("Takip Edilen Kelimeler (" + keywords.size() + ")"));
            for (int i = 0; i < keywords.size(); i++) {
                items.add(UItem.asButton(ID_KW_BASE + i, R.drawable.msg_search, keywords.get(i), "Kaldır"));
            }
        }

        items.add(UItem.asHeader("Yakalanan Eşleşmeler (" + hits.size() + ")"));
        if (hits.isEmpty()) {
            items.add(UItem.asShadow("Henüz eşleşme yakalanmadı. Takip kelimesi ekleyip taramayı açtığınızda tüm sohbetlerden gelen eşleşmeler burada birikir."));
        } else {
            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM HH:mm", Locale.getDefault());
            int max = Math.min(hits.size(), 50);
            for (int i = 0; i < max; i++) {
                JSONObject h = hits.get(i);
                String kw = h.optString("kw", "");
                String chat = h.optString("chat", "Sohbet");
                String preview = h.optString("text", "");
                String timeStr = sdf.format(new Date(h.optLong("date", 0L) * 1000L));
                String title = "[" + kw + "] " + chat;
                String sub = timeStr + " · " + (preview.length() > 54 ? preview.substring(0, 51) + "..." : preview);
                items.add(UItem.asButtonWithSubtext(ID_HIT_BASE + i, R.drawable.msg_mention, title, sub, 64, 60));
            }
            items.add(UItem.asButton(ID_CLEAR_HITS, R.drawable.msg_clear, "Yakalanan Eşleşmeleri Temizle").red());
            items.add(UItem.asShadow("Herhangi bir eşleşmeye dokunarak doğrudan o mesaja zıplayabilirsiniz."));
        }
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_TOGGLE) {
            boolean next = !Settings.getKeywordAlertsEnabled();
            Settings.setKeywordAlertsEnabled(next);
            refreshCheckBox(item, position, next, true);
            return;
        }
        if (item.id == ID_ADD_KW) {
            showAddKeywordDialog();
            return;
        }
        if (item.id == ID_PRESET_KW) {
            showPresetPicker();
            return;
        }
        if (item.id == ID_CLEAR_HITS) {
            Settings.setKeywordHitsJson("[]");
            reload();
            showInfo("Eşleşme geçmişi temizlendi.");
            return;
        }
        int kwIdx = item.id - ID_KW_BASE;
        if (kwIdx >= 0 && kwIdx < keywords.size()) {
            String removed = keywords.remove(kwIdx);
            saveKeywords(keywords);
            reload();
            showInfo("Kelime kaldırıldı: " + removed);
            return;
        }
        int hitIdx = item.id - ID_HIT_BASE;
        if (hitIdx >= 0 && hitIdx < hits.size()) {
            JSONObject h = hits.get(hitIdx);
            long did = h.optLong("did", 0L);
            int mid = h.optInt("mid", 0);
            if (did != 0) {
                Bundle args = new Bundle();
                if (DialogObject.isUserDialog(did)) args.putLong("user_id", did);
                else args.putLong("chat_id", -did);
                if (mid > 0) args.putInt("message_id", mid);
                presentFragment(new ChatActivity(args));
            }
        }
    }

    private void showAddKeywordDialog() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setHint("Örn: acil, indirim, toplantı...");
        input.setSingleLine(true);

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        new AlertDialog.Builder(ctx)
                .setTitle("Takip Kelimesi Ekle")
                .setView(wrap)
                .setPositiveButton("Ekle", (d, w) -> {
                    String kw = input.getText().toString().trim();
                    if (kw.length() < 2) {
                        showInfo("En az 2 karakter girin.");
                        return;
                    }
                    if (!keywords.contains(kw)) {
                        keywords.add(0, kw);
                        saveKeywords(keywords);
                        Settings.setKeywordAlertsEnabled(true);
                        reload();
                        showOk("Takip eklendi: " + kw);
                    }
                })
                .setNegativeButton("İptal", null)
                .show();
    }

    private void showPresetPicker() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] labels = {
                "Acil / İş Takibi (acil, önemli, toplantı, onay)",
                "Fırsat / İndirim Avı (indirim, bedava, kampanya, kupon)",
                "Teknoloji / Güncelleme (apk, güncelleme, sürüm, eklenti)"
        };
        final String[][] sets = {
                {"acil", "önemli", "toplantı", "onay"},
                {"indirim", "bedava", "kampanya", "kupon"},
                {"apk", "güncelleme", "sürüm", "eklenti"}
        };
        int[] icons = {R.drawable.msg_info, R.drawable.msg_fave, R.drawable.msg_bot};
        BottomSheet.Builder b = new BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Hazır Kelime Paketleri", true);
        b.setItems(labels, icons, new DialogInterface.OnClickListener() {
            @Override
            public void onClick(DialogInterface dialog, int which) {
                for (String w : sets[which]) {
                    if (!keywords.contains(w)) keywords.add(w);
                }
                saveKeywords(keywords);
                Settings.setKeywordAlertsEnabled(true);
                reload();
                showOk("Kelime paketi eklendi ve tarama açıldı.");
            }
        });
        showDialog(b.create());
    }

    private void reload() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }

    private void showOk(String msg) {
        try { BulletinFactory.of(this).createSuccessBulletin(msg).show(); } catch (Throwable ignored) {}
    }

    private void showInfo(String msg) {
        try { BulletinFactory.of(this).createSimpleBulletin(R.raw.info, msg).show(); } catch (Throwable ignored) {}
    }
}
