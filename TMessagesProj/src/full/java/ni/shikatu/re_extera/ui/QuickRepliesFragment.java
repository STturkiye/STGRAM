package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.text.TextUtils;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.Toast;
import java.util.ArrayList;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.EditTextBoldCursor;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Hızlı Cevap Şablonları (Quick Replies Manager + In-Chat Picker).
 * Stored strictly locally in Settings JSON.
 */
public class QuickRepliesFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 90050;
    private static final int ID_ADD = 1;
    private static final int ID_PRESETS = 3;
    private static final int ID_VARS_HELP = 4;
    private static final int ID_RESET = 2;
    private static final int ID_ROW_BASE = 1000;

    private static final String[] PACK_BUSY = {
            "Merhaba {isim}, şu an toplantıdayım; saat {saat} sonrası mutlaka dönüş yapacağım.",
            "Şu an yoldayım {isim}, müsait olunca hemen yazıyorum.",
            "Bugün ({tarih}) biraz yoğunum, akşam detaylı bakalım."
    };
    private static final String[] PACK_WORK = {
            "Merhaba {isim}, talebiniz alındı ({tarih} · {saat}). En kısa sürede bilgi vereceğim.",
            "Kontrol ettim, her şey yolunda görünüyor. Başka bir konu olursa yazabilirsiniz.",
            "Teşekkürler {isim}, dosyayı inceleyip dönüş yapacağım."
    };
    private static final String[] PACK_SHORT = {
            "Tamamdır, haberleşiriz!",
            "Anlaşıldı, teşekkürler.",
            "Birazdan bakıyorum.",
            "İyi {gun} günleri dilerim!"
    };

    private static final String[] DEFAULT_TEMPLATES = {
            "Merhaba {isim}, şu an müsait değilim; saat {saat} sonrası dönüş yapacağım.",
            "Tamam {isim}, kontrol edip haber veriyorum.",
            "Teşekkürler, eline sağlık!",
            "Görüşmek üzere, iyi {gun} günleri."
    };

    public static String expandPlaceholders(ChatActivity chatActivity, String template) {
        if (TextUtils.isEmpty(template)) return "";
        String res = template;
        try {
            java.util.Date now = new java.util.Date();
            java.util.Locale tr = new java.util.Locale("tr", "TR");
            String tarih = new java.text.SimpleDateFormat("dd.MM.yyyy", tr).format(now);
            String saat = new java.text.SimpleDateFormat("HH:mm", tr).format(now);
            String gun = new java.text.SimpleDateFormat("EEEE", tr).format(now);
            String isim = "";
            if (chatActivity != null) {
                long did = chatActivity.getDialogId();
                org.telegram.messenger.MessagesController mc = org.telegram.messenger.MessagesController.getInstance(chatActivity.getCurrentAccount());
                if (did > 0) {
                    org.telegram.tgnet.TLRPC.User u = mc.getUser(did);
                    if (u != null && !TextUtils.isEmpty(u.first_name)) isim = u.first_name;
                } else if (did < 0) {
                    org.telegram.tgnet.TLRPC.Chat c = mc.getChat(-did);
                    if (c != null && !TextUtils.isEmpty(c.title)) isim = c.title;
                }
            }
            res = res.replace("{tarih}", tarih)
                    .replace("{saat}", saat)
                    .replace("{gun}", gun)
                    .replace("{isim}", isim.isEmpty() ? "dostum" : isim);
        } catch (Throwable ignored) {}
        return res;
    }

    private final ArrayList<String> templates = new ArrayList<>();

    public static ArrayList<String> loadTemplates() {
        ArrayList<String> out = new ArrayList<>();
        try {
            String raw = Settings.getQuickRepliesJson();
            if (!TextUtils.isEmpty(raw)) {
                JSONArray arr = new JSONArray(raw);
                for (int i = 0; i < arr.length(); i++) {
                    String s = arr.optString(i, "").trim();
                    if (!s.isEmpty()) out.add(s);
                }
            }
        } catch (Throwable ignored) {}
        if (out.isEmpty()) {
            for (String d : DEFAULT_TEMPLATES) out.add(d);
        }
        return out;
    }

    public static void saveTemplates(ArrayList<String> list) {
        JSONArray arr = new JSONArray();
        for (String s : list) {
            if (!TextUtils.isEmpty(s)) arr.put(s);
        }
        Settings.setQuickRepliesJson(arr.toString());
    }

    /**
     * Shows a fast in-chat picker that inserts text into the chat input box (or copies to clipboard).
     */
    public static void showChatPicker(final ChatActivity chatActivity) {
        if (chatActivity == null || chatActivity.getParentActivity() == null) return;
        final Context ctx = chatActivity.getParentActivity();
        final ArrayList<String> list = loadTemplates();
        CharSequence[] items = new CharSequence[list.size() + 1];
        int[] icons = new int[list.size() + 1];
        for (int i = 0; i < list.size(); i++) {
            String s = list.get(i);
            items[i] = s.length() > 64 ? s.substring(0, 61) + "..." : s;
            icons[i] = R.drawable.menu_quickreply;
        }
        items[list.size()] = "Şablonları Düzenle / Yönet";
        icons[list.size()] = R.drawable.msg_edit;

        org.telegram.ui.ActionBar.BottomSheet.Builder sheet = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, chatActivity.getResourceProvider());
        sheet.setTitle("Hızlı Cevaplar", true);
        sheet.setItems(items, icons, (d, which) -> {
            if (which == list.size()) {
                chatActivity.presentFragment(new QuickRepliesFragment());
                return;
            }
            String text = expandPlaceholders(chatActivity, list.get(which));
            boolean inserted = false;
            try {
                if (chatActivity.getChatActivityEnterView() != null && chatActivity.getChatActivityEnterView().getEditField() != null) {
                    chatActivity.getChatActivityEnterView().setFieldText(text);
                    chatActivity.getChatActivityEnterView().openKeyboard();
                    inserted = true;
                }
            } catch (Throwable ignored) {}
            if (!inserted) {
                AndroidUtilities.addToClipboard(text);
                Toast.makeText(ctx, "Hızlı cevap panoya kopyalandı", Toast.LENGTH_SHORT).show();
            }
        });
        chatActivity.showDialog(sheet.create());
    }

    @Override
    public String getTitle() {
        return "Hızlı Cevaplar";
    }

    @Override
    public View createView(Context context) {
        templates.clear();
        templates.addAll(loadTemplates());
        return super.createView(context);
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity();
        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Hızlı Cevap Şablonları",
                    templates.size() + " hazır şablon · Sohbette tek tıkla yazma kutusuna aktar",
                    "HIZLI ŞABLON",
                    0,
                    0
            )).setTransparent(true));
        }
        items.add(UItem.asHeader("Şablon Ekle ve Paketler"));
        items.add(UItem.asButton(ID_ADD, R.drawable.msg_add, "Yeni Hızlı Cevap Ekle"));
        items.add(UItem.asButton(ID_PRESETS, R.drawable.msg_folders, "Hazır Türkçe Şablon Paketi Ekle", "3 Paket"));
        items.add(UItem.asButton(ID_VARS_HELP, R.drawable.msg_info, "Dinamik Değişken Rehberi", "{isim} {saat} {tarih}"));

        items.add(UItem.asHeader("Kayıtlı Şablonlar (" + templates.size() + ")"));
        for (int i = 0; i < templates.size(); i++) {
            String t = templates.get(i);
            String shortLabel = t.length() > 54 ? t.substring(0, 51) + "..." : t;
            items.add(UItem.asButton(ID_ROW_BASE + i, R.drawable.menu_quickreply, shortLabel));
        }
        items.add(UItem.asShadow("Desteklenen dinamik değişkenler: {isim}, {tarih}, {saat}, {gun}. Sohbet içindeki 3-nokta → STGRAM → Hızlı Cevaplar menüsünden tek dokunuşla aktarabilirsiniz."));
        items.add(UItem.asButton(ID_RESET, R.drawable.msg_reset, "Varsayılan Şablonları Geri Yükle"));
        items.add(UItem.asShadow());
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ADD) {
            showEditDialog(-1, "");
            return;
        }
        if (item.id == ID_PRESETS) {
            showPresetsSheet();
            return;
        }
        if (item.id == ID_VARS_HELP) {
            showPlaceholdersSheet();
            return;
        }
        if (item.id == ID_RESET) {
            templates.clear();
            for (String d : DEFAULT_TEMPLATES) templates.add(d);
            saveTemplates(templates);
            reload();
            showInfo("Varsayılan şablonlar geri yüklendi.");
            return;
        }
        int idx = item.id - ID_ROW_BASE;
        if (idx >= 0 && idx < templates.size()) {
            showEditDialog(idx, templates.get(idx));
        }
    }

    private void showPresetsSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        CharSequence[] opts = {
                "Müsait Değilim / Toplantı Paketi (3 şablon)",
                "İş ve Hızlı Destek Paketi (3 şablon)",
                "Kısa Günlük Yanıtlar Paketi (4 şablon)"
        };
        int[] icons = {R.drawable.msg_recent, R.drawable.msg_log, R.drawable.menu_quickreply};
        org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Hazır Şablon Paketi Ekle", true);
        b.setItems(opts, icons, (d, which) -> {
            String[] pack = which == 0 ? PACK_BUSY : (which == 1 ? PACK_WORK : PACK_SHORT);
            int added = 0;
            for (String s : pack) {
                if (!templates.contains(s)) {
                    templates.add(s);
                    added++;
                }
            }
            saveTemplates(templates);
            reload();
            showInfo(added > 0 ? (added + " yeni şablon eklendi.") : "Bu paketteki şablonlar zaten mevcut.");
        });
        showDialog(b.create());
    }

    private void showPlaceholdersSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        java.util.Date now = new java.util.Date();
        java.util.Locale tr = new java.util.Locale("tr", "TR");
        String saat = new java.text.SimpleDateFormat("HH:mm", tr).format(now);
        String tarih = new java.text.SimpleDateFormat("dd.MM.yyyy", tr).format(now);
        String gun = new java.text.SimpleDateFormat("EEEE", tr).format(now);
        final String[] tokens = {"{isim}", "{saat}", "{tarih}", "{gun}"};
        CharSequence[] opts = {
                "{isim}  →  Karşı tarafın adı / sohbet adı",
                "{saat}  →  Şu anki saat (" + saat + ")",
                "{tarih}  →  Bugünün tarihi (" + tarih + ")",
                "{gun}  →  Haftanın günü (" + gun + ")"
        };
        int[] icons = {R.drawable.msg_openprofile, R.drawable.msg_recent, R.drawable.msg_calendar2, R.drawable.msg_info};
        org.telegram.ui.ActionBar.BottomSheet.Builder b = new org.telegram.ui.ActionBar.BottomSheet.Builder(ctx, false, getResourceProvider());
        b.setTitle("Dinamik Değişkenler (Kopyalamak İçin Dokun)", true);
        b.setItems(opts, icons, (d, which) -> {
            AndroidUtilities.addToClipboard(tokens[which]);
            try { BulletinFactory.of(this).createCopyBulletin("Kopyalandı: " + tokens[which]).show(); } catch (Throwable ignored) {}
        });
        showDialog(b.create());
    }

    private void showEditDialog(final int index, String initial) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        final EditTextBoldCursor input = new EditTextBoldCursor(ctx);
        input.setBackground(Theme.createEditTextDrawable(ctx, false));
        input.setTextColor(Theme.getColor(Theme.key_dialogTextBlack));
        input.setHintTextColor(Theme.getColor(Theme.key_dialogTextHint));
        input.setTextSize(16f);
        input.setHint("Hazır cevap ({isim}, {tarih}, {saat}, {gun})...");
        input.setSingleLine(false);
        input.setMaxLines(6);
        input.setText(initial);
        input.setSelection(initial.length());

        FrameLayout wrap = new FrameLayout(ctx);
        wrap.addView(input, LayoutHelper.createFrame(-1, -2, 0, 24, 12, 24, 0));

        AlertDialog.Builder b = new AlertDialog.Builder(ctx)
                .setTitle(index < 0 ? "Yeni Hızlı Cevap" : "Hızlı Cevabı Düzenle")
                .setView(wrap)
                .setPositiveButton("Kaydet", (d, w) -> {
                    String txt = input.getText().toString().trim();
                    if (txt.isEmpty()) return;
                    if (index < 0) templates.add(0, txt);
                    else templates.set(index, txt);
                    saveTemplates(templates);
                    reload();
                    showInfo("Şablon kaydedildi.");
                })
                .setNegativeButton("İptal", null);
        if (index >= 0) {
            b.setNeutralButton("Sil", (d, w) -> {
                templates.remove(index);
                saveTemplates(templates);
                reload();
                showInfo("Şablon silindi.");
            });
        }
        b.show();
    }

    private void reload() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }

    private void showInfo(String msg) {
        try {
            BulletinFactory.of(this).createSimpleBulletin(R.raw.info, msg).show();
        } catch (Throwable ignored) {}
    }
}
