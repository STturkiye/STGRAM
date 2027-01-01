package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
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
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Categorized Message Templates & Personal Snippet Vault (13.2.2.51).
 * Supports dynamic variables ({saat}, {tarih}, {gun}), JSON backup/import,
 * starter presets, and 1-tap copy. Zero raw Unicode emojis, 100% Theme.key_*.
 */
public class MessageTemplatesFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_ADD = 2;
    private static final int ID_LOAD_PRESETS = 3;
    private static final int ID_EXPORT_JSON = 4;
    private static final int ID_IMPORT_JSON = 5;
    private static final int ID_ITEM_BASE = 200;

    private static final String[] CATEGORIES = {"Selam", "İş", "Destek", "Kod", "Özel"};
    private static final String[][] PRESETS = {
            {"Selam", "Günaydın Karşılama", "Günaydın! Bugün ({tarih}, {saat}) nasıl yardımcı olabilirim?"},
            {"İş", "Geri Dönüş Notu", "Mesajını aldım ({saat}), en kısa sürede detaylı dönüş yapacağım."},
            {"Destek", "Hata Raporu İsteği", "Sorunu hızlı inceleyebilmek için cihaz modelini, Android sürümünü ve varsa ekran görüntüsünü paylaşabilir misin?"},
            {"Kod", "GitHub Bağlantısı", "STGRAM / TEStgram kaynak kodu: https://github.com/STturkiye/STGRAM"}
    };

    public static final class Snippet {
        public String category;
        public String title;
        public String body;

        public Snippet(String category, String title, String body) {
            this.category = category;
            this.title = title;
            this.body = body;
        }
    }

    @Override
    public String getTitle() {
        return "Hazır Mesaj Şablonları";
    }

    public static ArrayList<Snippet> loadSnippets() {
        ArrayList<Snippet> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Settings.getMsgTemplatesJson());
            for (int i = 0; i < arr.length() && i < 100; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String cat = o.optString("cat", "Özel").trim();
                String title = o.optString("title", "").trim();
                String body = o.optString("body", "").trim();
                if (!title.isEmpty() && !body.isEmpty()) {
                    list.add(new Snippet(cat, title, body));
                }
            }
        } catch (Throwable ignored) {}
        return list;
    }

    private static void saveSnippets(ArrayList<Snippet> list) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size() && i < 100; i++) {
                Snippet s = list.get(i);
                JSONObject o = new JSONObject();
                o.put("cat", s.category);
                o.put("title", s.title);
                o.put("body", s.body);
                arr.put(o);
            }
            Settings.setMsgTemplatesJson(arr.toString());
        } catch (Throwable ignored) {}
    }

    private static String renderVariables(String raw) {
        Date now = new Date();
        String timeStr = new SimpleDateFormat("HH:mm", Locale.US).format(now);
        String dateStr = new SimpleDateFormat("dd.MM.yyyy", Locale.US).format(now);
        String dayStr = new SimpleDateFormat("EEEE", new Locale("tr", "TR")).format(now);
        return raw.replace("{saat}", timeStr).replace("{tarih}", dateStr).replace("{gun}", dayStr);
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        ArrayList<Snippet> list = loadSnippets();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Hazır Mesaj Şablonları",
                    "Dinamik değişkenler: {saat}, {tarih}, {gun} · JSON yedeklemeli",
                    list.size() + " ŞABLON",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Hızlı İşlemler"));
        items.add(UItem.asButton(ID_ADD, R.drawable.msg_add, "Yeni Mesaj Şablonu Ekle"));
        items.add(UItem.asButton(ID_LOAD_PRESETS, R.drawable.msg_fave, "Örnek Şablonları Yükle", "4 Hazır Şablon"));

        items.add(UItem.asHeader("Şablonlarım (" + list.size() + ")"));
        if (list.isEmpty()) {
            items.add(UItem.asShadow("Henüz şablon eklemedin. Örnek şablonları yükleyebilir veya kendin oluşturabilirsin."));
        } else {
            for (int i = 0; i < list.size(); i++) {
                Snippet s = list.get(i);
                items.add(UItem.asButton(ID_ITEM_BASE + i, R.drawable.msg_edit, "[" + s.category + "] " + s.title, s.body));
            }
        }

        items.add(UItem.asHeader("JSON Yedekleme"));
        items.add(UItem.asButton(ID_EXPORT_JSON, R.drawable.msg_copy, "Şablonları JSON Olarak Kopyala"));
        items.add(UItem.asButton(ID_IMPORT_JSON, R.drawable.msg_archive, "JSON Şablon Listesi İçe Aktar"));
        items.add(UItem.asShadow("Kopyaladığında {saat}, {tarih} ve {gun} değişkenleri güncel değerleriyle otomatik doldurulur."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ADD) {
            showEditSheet(-1, null);
        } else if (item.id == ID_LOAD_PRESETS) {
            ArrayList<Snippet> all = loadSnippets();
            int added = 0;
            for (String[] p : PRESETS) {
                boolean exists = false;
                for (Snippet s : all) {
                    if (s.title.equals(p[1])) { exists = true; break; }
                }
                if (!exists) {
                    all.add(new Snippet(p[0], p[1], p[2]));
                    added++;
                }
            }
            saveSnippets(all);
            reloadList();
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_fave, added + " hazır şablon eklendi").show();
        } else if (item.id == ID_EXPORT_JSON) {
            if (AndroidUtilities.addToClipboard(Settings.getMsgTemplatesJson())) {
                BulletinFactory.of(this).createCopyBulletin("Şablon JSON kopyalandı").show();
            }
        } else if (item.id == ID_IMPORT_JSON) {
            showImportSheet();
        } else if (item.id >= ID_ITEM_BASE) {
            final int idx = item.id - ID_ITEM_BASE;
            final ArrayList<Snippet> all = loadSnippets();
            if (idx < 0 || idx >= all.size()) return;
            final Snippet s = all.get(idx);
            Context ctx = getParentActivity();
            if (ctx == null) return;
            new AlertDialog.Builder(ctx)
                    .setTitle(s.title)
                    .setItems(new CharSequence[]{"Doldur ve Kopyala", "Düzenle", "Sil"}, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (which == 0) {
                                String filled = renderVariables(s.body);
                                if (AndroidUtilities.addToClipboard(filled)) {
                                    BulletinFactory.of(MessageTemplatesFragment.this).createCopyBulletin("Şablon kopyalandı").show();
                                }
                            } else if (which == 1) {
                                showEditSheet(idx, s);
                            } else if (which == 2) {
                                all.remove(idx);
                                saveSnippets(all);
                                reloadList();
                            }
                        }
                    })
                    .setNegativeButton("Kapat", null)
                    .show();
        }
    }

    private void showEditSheet(final int idx, Snippet existing) {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText(existing == null ? "Yeni Mesaj Şablonu" : "Şablonu Düzenle");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final String[] chosenCat = {existing != null ? existing.category : CATEGORIES[0]};
        final TextView catBtn = new TextView(ctx);
        catBtn.setText("Kategori: " + chosenCat[0]);
        catBtn.setGravity(Gravity.CENTER);
        catBtn.setTypeface(AndroidUtilities.bold());
        catBtn.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        catBtn.setPadding(AndroidUtilities.dp(10), AndroidUtilities.dp(9), AndroidUtilities.dp(10), AndroidUtilities.dp(9));
        GradientDrawable cbg = new GradientDrawable();
        cbg.setCornerRadius(AndroidUtilities.dp(10));
        cbg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.12f));
        catBtn.setBackground(cbg);
        catBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(ctx)
                        .setTitle("Kategori Seç")
                        .setItems(CATEGORIES, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                chosenCat[0] = CATEGORIES[w];
                                catBtn.setText("Kategori: " + chosenCat[0]);
                            }
                        }).show();
            }
        });
        root.addView(catBtn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText titleEt = makeInput(ctx, "Başlık (Örn: Günaydın)", existing != null ? existing.title : "", false);
        root.addView(titleEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText bodyEt = makeInput(ctx, "Metin ({saat}, {tarih}, {gun} desteklenir)", existing != null ? existing.body : "", true);
        root.addView(bodyEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView saveBtn = makePrimaryBtn(ctx, "Kaydet");
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String t = titleEt.getText().toString().trim();
                String b = bodyEt.getText().toString().trim();
                if (t.isEmpty() || b.isEmpty()) return;
                ArrayList<Snippet> all = loadSnippets();
                if (idx >= 0 && idx < all.size()) all.set(idx, new Snippet(chosenCat[0], t, b));
                else all.add(0, new Snippet(chosenCat[0], t, b));
                saveSnippets(all);
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
            }
        });
        root.addView(saveBtn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private void showImportSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        final EditText et = makeInput(ctx, "[{\"cat\":\"Selam\",\"title\":\"Merhaba\",\"body\":\"Selam!\"}]", "", true);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView btn = makePrimaryBtn(ctx, "İçe Aktar");
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONArray arr = new JSONArray(et.getText().toString().trim());
                    ArrayList<Snippet> all = loadSnippets();
                    int added = 0;
                    for (int i = 0; i < arr.length() && all.size() < 100; i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        String t = o.optString("title", "").trim();
                        String b = o.optString("body", "").trim();
                        if (!t.isEmpty() && !b.isEmpty()) {
                            all.add(new Snippet(o.optString("cat", "Özel"), t, b));
                            added++;
                        }
                    }
                    saveSnippets(all);
                    if (ref[0] != null) ref[0].dismiss();
                    reloadList();
                    BulletinFactory.of(MessageTemplatesFragment.this).createSimpleBulletin(R.drawable.msg_archive, added + " şablon aktarıldı").show();
                } catch (Throwable t) {
                    BulletinFactory.of(MessageTemplatesFragment.this).createSimpleBulletin(R.drawable.msg_info, "Geçersiz JSON").show();
                }
            }
        });
        root.addView(btn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private EditText makeInput(Context ctx, String hint, String init, boolean multi) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(init);
        et.setSingleLine(!multi);
        et.setInputType(multi
                ? (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES)
                : (InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES));
        if (multi) { et.setMinLines(3); et.setMaxLines(6); }
        et.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        return et;
    }

    private TextView makePrimaryBtn(Context ctx, String label) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(12));
        bg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        tv.setBackground(bg);
        return tv;
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) listView.adapter.update(true);
    }
}
