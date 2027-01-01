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
import java.util.ArrayList;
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
 * Saved Search & Regex Query Templates Manager (13.2.2.48).
 * Lets users keep frequent keyword / extension / regex patterns ready for 1-tap copy
 * with JSON backup/import. Zero raw Unicode emojis, 100% Theme.key_*.
 */
public class SearchTemplatesFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_ADD = 2;
    private static final int ID_LOAD_PRESETS = 3;
    private static final int ID_EXPORT_JSON = 4;
    private static final int ID_IMPORT_JSON = 5;
    private static final int ID_ITEM_BASE = 200;

    private static final String[][] STARTER_PRESETS = {
            {"APK Dosyaları", ".apk"},
            {"PDF Belgeleri", ".pdf"},
            {"ZIP / Arşivler", ".zip"},
            {"Şifreli TEStgram Mesajları", "STGRAM_ENC:"},
            {"Sadece Bağlantılar", "https://"},
            {"GitHub Depoları", "github.com/"}
    };

    public static final class TemplateItem {
        public String name;
        public String query;

        public TemplateItem(String name, String query) {
            this.name = name;
            this.query = query;
        }
    }

    @Override
    public String getTitle() {
        return "Kayıtlı Arama Şablonları";
    }

    public static ArrayList<TemplateItem> loadTemplates() {
        ArrayList<TemplateItem> list = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Settings.getSearchTemplatesJson());
            for (int i = 0; i < arr.length() && i < 80; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String name = o.optString("name", "").trim();
                String query = o.optString("query", "").trim();
                if (!name.isEmpty() && !query.isEmpty()) {
                    list.add(new TemplateItem(name, query));
                }
            }
        } catch (Throwable ignored) {}
        return list;
    }

    private static void saveTemplates(ArrayList<TemplateItem> list) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size() && i < 80; i++) {
                TemplateItem t = list.get(i);
                JSONObject o = new JSONObject();
                o.put("name", t.name);
                o.put("query", t.query);
                arr.put(o);
            }
            Settings.setSearchTemplatesJson(arr.toString());
        } catch (Throwable ignored) {}
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        ArrayList<TemplateItem> list = loadTemplates();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "Kayıtlı Arama Şablonları",
                    "Sık kullandığın kelime, dosya uzantısı (.apk / .pdf) ve özel arama kalıpları",
                    list.size() + " ŞABLON",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Hızlı İşlemler"));
        items.add(UItem.asButton(ID_ADD, R.drawable.msg_add, "Yeni Arama Şablonu Ekle"));
        items.add(UItem.asButton(ID_LOAD_PRESETS, R.drawable.msg_fave, "Hazır Şablonları Yükle", "APK / PDF / ZIP / Link"));

        items.add(UItem.asHeader("Şablonlarım (" + list.size() + ")"));
        if (list.isEmpty()) {
            items.add(UItem.asShadow("Henüz şablon yok. Yeni ekle veya hazır şablonları yükleyip tek dokunuşla kopyala."));
        } else {
            for (int i = 0; i < list.size(); i++) {
                TemplateItem t = list.get(i);
                items.add(UItem.asButton(ID_ITEM_BASE + i, R.drawable.msg_search, t.name, t.query));
            }
        }

        items.add(UItem.asHeader("JSON Yedekleme"));
        items.add(UItem.asButton(ID_EXPORT_JSON, R.drawable.msg_copy, "Şablonları JSON Olarak Kopyala"));
        items.add(UItem.asButton(ID_IMPORT_JSON, R.drawable.msg_archive, "JSON Şablon Listesi İçe Aktar"));
        items.add(UItem.asShadow("Bir şablona dokununca kopyalanır; düzenlemek veya silmek için dokunup seçenekleri kullanabilirsin."));
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_ADD) {
            showEditSheet(-1, null);
        } else if (item.id == ID_LOAD_PRESETS) {
            ArrayList<TemplateItem> all = loadTemplates();
            int added = 0;
            for (String[] p : STARTER_PRESETS) {
                boolean exists = false;
                for (TemplateItem t : all) {
                    if (t.query.equals(p[1])) { exists = true; break; }
                }
                if (!exists) {
                    all.add(new TemplateItem(p[0], p[1]));
                    added++;
                }
            }
            saveTemplates(all);
            reloadList();
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_fave, added + " hazır şablon eklendi").show();
        } else if (item.id == ID_EXPORT_JSON) {
            try {
                if (AndroidUtilities.addToClipboard(Settings.getSearchTemplatesJson())) {
                    BulletinFactory.of(this).createCopyBulletin("Şablon JSON panoya kopyalandı").show();
                }
            } catch (Throwable ignored) {}
        } else if (item.id == ID_IMPORT_JSON) {
            showImportSheet();
        } else if (item.id >= ID_ITEM_BASE) {
            final int idx = item.id - ID_ITEM_BASE;
            final ArrayList<TemplateItem> all = loadTemplates();
            if (idx < 0 || idx >= all.size()) return;
            final TemplateItem t = all.get(idx);
            Context ctx = getParentActivity();
            if (ctx == null) return;
            new AlertDialog.Builder(ctx)
                    .setTitle(t.name)
                    .setItems(new CharSequence[]{"Kalıbı Kopyala", "Düzenle", "Sil"}, new DialogInterface.OnClickListener() {
                        @Override
                        public void onClick(DialogInterface dialog, int which) {
                            if (which == 0) {
                                if (AndroidUtilities.addToClipboard(t.query)) {
                                    BulletinFactory.of(SearchTemplatesFragment.this).createCopyBulletin("Kopyalandı: " + t.query).show();
                                }
                            } else if (which == 1) {
                                showEditSheet(idx, t);
                            } else if (which == 2) {
                                all.remove(idx);
                                saveTemplates(all);
                                reloadList();
                            }
                        }
                    })
                    .setNegativeButton("Kapat", null)
                    .show();
        }
    }

    private void showEditSheet(final int idx, TemplateItem existing) {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText(existing == null ? "Yeni Arama Şablonu" : "Şablonu Düzenle");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText nameEt = makeInput(ctx, "Şablon Adı (Örn: PDF Faturalar)", existing != null ? existing.name : "");
        root.addView(nameEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText queryEt = makeInput(ctx, "Arama Kalıbı (Örn: .pdf veya fatura)", existing != null ? existing.query : "");
        root.addView(queryEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView saveBtn = makePrimaryBtn(ctx, "Kaydet");
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String n = nameEt.getText().toString().trim();
                String q = queryEt.getText().toString().trim();
                if (n.isEmpty() || q.isEmpty()) return;
                ArrayList<TemplateItem> all = loadTemplates();
                if (idx >= 0 && idx < all.size()) {
                    all.set(idx, new TemplateItem(n, q));
                } else {
                    all.add(0, new TemplateItem(n, q));
                }
                saveTemplates(all);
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

        final EditText et = makeInput(ctx, "[{\"name\":\"APK\",\"query\":\".apk\"}]", "");
        et.setSingleLine(false);
        et.setMinLines(3);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView btn = makePrimaryBtn(ctx, "İçe Aktar");
        btn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    JSONArray arr = new JSONArray(et.getText().toString().trim());
                    ArrayList<TemplateItem> all = loadTemplates();
                    int added = 0;
                    for (int i = 0; i < arr.length() && all.size() < 80; i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        String n = o.optString("name", "").trim();
                        String q = o.optString("query", "").trim();
                        if (!n.isEmpty() && !q.isEmpty()) {
                            all.add(new TemplateItem(n, q));
                            added++;
                        }
                    }
                    saveTemplates(all);
                    if (ref[0] != null) ref[0].dismiss();
                    reloadList();
                    BulletinFactory.of(SearchTemplatesFragment.this).createSimpleBulletin(R.drawable.msg_archive, added + " şablon aktarıldı").show();
                } catch (Throwable t) {
                    BulletinFactory.of(SearchTemplatesFragment.this).createSimpleBulletin(R.drawable.msg_info, "Geçersiz JSON").show();
                }
            }
        });
        root.addView(btn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private EditText makeInput(Context ctx, String hint, String init) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(init);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS);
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
