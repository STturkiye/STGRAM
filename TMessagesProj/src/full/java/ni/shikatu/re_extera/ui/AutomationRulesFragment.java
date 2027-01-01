package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.IntentFilter;
import android.graphics.drawable.GradientDrawable;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.os.BatteryManager;
import android.os.Build;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import ni.shikatu.re_extera.utils.GhostMenuHelper;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;

/**
 * Local On-Device IF-THEN Automation Rule Engine & Manager (13.2.2.44 - Paket 3).
 *  - 8 real local conditions x 8 real TEStgram actions = full rule studio.
 *  - JSON export/import, live manual evaluation, throttled auto-evaluation on chat open,
 *    and local execution audit log.
 *  - 100% offline, default 0 active rules, zero emojis, 100% Theme.key_*.
 */
public class AutomationRulesFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_MASTER_TOGGLE = 2;
    private static final int ID_ADD_RULE = 3;
    private static final int ID_RUN_NOW = 4;
    private static final int ID_EXPORT_JSON = 5;
    private static final int ID_IMPORT_JSON = 6;
    private static final int ID_VIEW_LOG = 7;
    private static final int ID_RULE_BASE = 200;

    public static final String[] CONDITION_NAMES = {
            "Pil %20 Altına Düştüğünde",
            "Cihaz Şarja Takıldığında",
            "Gece Saatleri (23:00–07:00)",
            "Sabah / Gündüz Saatleri (07:00–22:00)",
            "Hafta Sonu Günü (Cmt / Paz)",
            "Wi-Fi Ağına Bağlıyken",
            "Mobil Veri Kullanırken",
            "Karanlık Tema Aktifken"
    };

    public static final String[] ACTION_NAMES = {
            "Hayalet Modunu Aç",
            "Hayalet Modunu Kapat",
            "Yayıncı (Gizli Ekran) Modunu Aç",
            "Yayıncı Modunu Kapat",
            "8 Mevsim Sahnesini Tasarrufa Al (Redmi 9A)",
            "8 Mevsim Sahnesini Duraklat (Kapat)",
            "8 Mevsim: Yıldız Yağmurunu Aç",
            "Otomatik Bağlantı İzleyici Temizliğini Aç"
    };

    private static volatile long lastEvalMs = 0L;

    public static final class AutoRule {
        public String id;
        public int condIdx;
        public int actionIdx;
        public boolean enabled;
    }

    @Override
    public String getTitle() {
        return "Eğer -> O Zaman Otomasyon Kuralları";
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadList();
    }

    public static ArrayList<AutoRule> loadRules() {
        ArrayList<AutoRule> out = new ArrayList<>();
        try {
            JSONArray arr = new JSONArray(Settings.getAutomationRulesJson());
            for (int i = 0; i < arr.length() && i < 64; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                AutoRule r = new AutoRule();
                r.id = o.optString("id", UUID.randomUUID().toString());
                r.condIdx = Math.max(0, Math.min(CONDITION_NAMES.length - 1, o.optInt("cond", 0)));
                r.actionIdx = Math.max(0, Math.min(ACTION_NAMES.length - 1, o.optInt("act", 0)));
                r.enabled = o.optBoolean("en", true);
                out.add(r);
            }
        } catch (Throwable ignored) {}
        return out;
    }

    public static void saveRules(ArrayList<AutoRule> rules) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < rules.size() && i < 64; i++) {
                AutoRule r = rules.get(i);
                JSONObject o = new JSONObject();
                o.put("id", r.id != null ? r.id : UUID.randomUUID().toString());
                o.put("cond", r.condIdx);
                o.put("act", r.actionIdx);
                o.put("en", r.enabled);
                arr.put(o);
            }
            Settings.setAutomationRulesJson(arr.toString());
        } catch (Throwable ignored) {}
    }

    /** Throttled safe evaluator called from chat open (at most once per 60s). */
    public static int evaluateAllIfDue(Context ctx, int account, boolean force) {
        if (ctx == null || !Settings.getAutomationEnabled()) return 0;
        long now = System.currentTimeMillis();
        if (!force && (now - lastEvalMs) < 60_000L) return 0;
        lastEvalMs = now;

        ArrayList<AutoRule> rules = loadRules();
        if (rules.isEmpty()) return 0;

        int triggered = 0;
        for (int i = 0; i < rules.size(); i++) {
            AutoRule r = rules.get(i);
            if (!r.enabled) continue;
            if (isConditionMet(ctx, r.condIdx)) {
                if (applyRuleAction(r.actionIdx, account)) {
                    triggered++;
                    appendAuditLog(CONDITION_NAMES[r.condIdx] + " -> " + ACTION_NAMES[r.actionIdx]);
                }
            }
        }
        return triggered;
    }

    private static boolean isConditionMet(Context ctx, int condIdx) {
        try {
            Calendar cal = Calendar.getInstance();
            int hour = cal.get(Calendar.HOUR_OF_DAY);
            int dow = cal.get(Calendar.DAY_OF_WEEK);
            switch (condIdx) {
                case 0: // Battery <= 20%
                case 1: { // Charging
                    Intent st = ctx.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                    if (st == null) return false;
                    int lvl = st.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int sc = st.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    int plug = st.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
                    int pct = sc > 0 ? (lvl * 100 / sc) : 100;
                    return condIdx == 0 ? (pct <= 20 && plug == 0) : (plug != 0);
                }
                case 2:
                    return hour >= 23 || hour < 7;
                case 3:
                    return hour >= 7 && hour < 22;
                case 4:
                    return dow == Calendar.SATURDAY || dow == Calendar.SUNDAY;
                case 5: // Wi-Fi
                case 6: { // Cellular
                    ConnectivityManager cm = (ConnectivityManager) ctx.getSystemService(Context.CONNECTIVITY_SERVICE);
                    if (cm == null) return false;
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        Network nw = cm.getActiveNetwork();
                        NetworkCapabilities caps = nw != null ? cm.getNetworkCapabilities(nw) : null;
                        if (caps == null) return false;
                        return condIdx == 5
                                ? caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                                : caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR);
                    }
                    return false;
                }
                case 7:
                    return Theme.isCurrentThemeDark();
                default:
                    return false;
            }
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static boolean applyRuleAction(int actionIdx, int account) {
        switch (actionIdx) {
            case 0:
                if (Settings.getGhostModeEnabledGlobal()) return false;
                Settings.setGhostModeEnabledGlobal(true);
                syncGhost(account);
                return true;
            case 1:
                if (!Settings.getGhostModeEnabledGlobal()) return false;
                Settings.setGhostModeEnabledGlobal(false);
                syncGhost(account);
                return true;
            case 2:
                if (Settings.getStreamerMode()) return false;
                Settings.setStreamerMode(true);
                return true;
            case 3:
                if (!Settings.getStreamerMode()) return false;
                Settings.setStreamerMode(false);
                return true;
            case 4:
                if (Settings.getScenePerfProfile() == 0) return false;
                Settings.setScenePerfProfile(0);
                return true;
            case 5:
                if (Settings.getSceneSeason() == 0) return false;
                Settings.setSceneSeason(0);
                return true;
            case 6:
                if (Settings.getSceneSeason() == SeasonWeatherEngine.SEASON_STAR_SHOWER) return false;
                Settings.setSceneSeason(SeasonWeatherEngine.SEASON_STAR_SHOWER);
                return true;
            case 7:
                if (Settings.getCleanUrlTrackers()) return false;
                Settings.setCleanUrlTrackers(true);
                return true;
            default:
                return false;
        }
    }

    private static void syncGhost(int account) {
        try {
            GhostMenuHelper.syncOnlineStatus();
            GhostMenuHelper.notifyGhostStateChanged();
            NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.mainUserInfoChanged);
        } catch (Throwable ignored) {}
    }

    private static void appendAuditLog(String line) {
        try {
            JSONArray arr = new JSONArray(Settings.getAutomationLogJson());
            JSONArray next = new JSONArray();
            String ts = new SimpleDateFormat("dd.MM HH:mm", Locale.forLanguageTag("tr")).format(new Date());
            next.put("[" + ts + "] " + line);
            for (int i = 0; i < arr.length() && i < 29; i++) {
                next.put(arr.getString(i));
            }
            Settings.setAutomationLogJson(next.toString());
        } catch (Throwable ignored) {}
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        ArrayList<AutoRule> rules = loadRules();
        boolean master = Settings.getAutomationEnabled();

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_SPARKLE,
                    "IF-THEN Otomasyon Motoru",
                    "Tanımlı Kural: " + rules.size() + " · Durum: " + (master ? "Aktif" : "Kapalı"),
                    master ? "OTOMASYON AÇIK" : "HAZIR",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Motor Kontrolü"));
        items.add(UItem.asCheck(ID_MASTER_TOGGLE, "Cihaz İçi Otomasyon Motoru Aktif").setChecked(master));
        items.add(UItem.asButton(ID_ADD_RULE, R.drawable.msg_add, "Yeni Kural Oluştur (Eğer -> O Zaman)"));
        items.add(UItem.asButton(ID_RUN_NOW, R.drawable.msg_speed, "Kuralları Şimdi Değerlendir ve Test Et"));
        items.add(UItem.asShadow("Tüm kurallar tamamen telefon içinde çalışır, sıfır internet kullanır ve pil/saat/ağ koşullarına göre TEStgram ayarlarını otomatik uyarlar."));

        items.add(UItem.asHeader("Kayıtlı Kurallar (" + rules.size() + ")"));
        if (rules.isEmpty()) {
            items.add(UItem.asShadow("Henüz kural eklenmedi. Örnek: \"Pil %20 Altına Düştüğünde -> 8 Mevsim Sahnesini Duraklat\" veya \"Gece Saatleri -> Hayalet Modunu Aç\"."));
        } else if (ctx != null) {
            for (int i = 0; i < rules.size(); i++) {
                items.add(UItem.asCustom(ID_RULE_BASE + i, buildRuleCard(ctx, rules.get(i))).setTransparent(true));
            }
        }

        items.add(UItem.asHeader("Yedekleme ve Denetim Günlüğü"));
        items.add(UItem.asButton(ID_EXPORT_JSON, R.drawable.msg_copy, "Kuralları JSON Olarak Kopyala"));
        items.add(UItem.asButton(ID_IMPORT_JSON, R.drawable.msg_archive, "JSON Kuralları İçe Aktar"));
        items.add(UItem.asButton(ID_VIEW_LOG, R.drawable.msg_log, "Yerel Çalışma Günlüğünü Gör"));
        items.add(UItem.asShadow("İpucu: Android üst bildirim paneline \"TEStgram Hayalet\" Hızlı Ayar Karesi (Quick Settings Tile) de ekleyebilirsin."));
    }

    private View buildRuleCard(Context ctx, final AutoRule r) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(4));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(11), AndroidUtilities.dp(14), AndroidUtilities.dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(14));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(r.enabled ? 1.2f : 0.8f)),
                r.enabled ? Theme.getColor(Theme.key_featuredStickers_addButton) : Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        TextView condTv = new TextView(ctx);
        condTv.setText("EĞER: " + CONDITION_NAMES[r.condIdx]);
        condTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12.5f);
        condTv.setTypeface(AndroidUtilities.bold());
        condTv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        card.addView(condTv);

        TextView actTv = new TextView(ctx);
        actTv.setText("O ZAMAN: " + ACTION_NAMES[r.actionIdx]);
        actTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14f);
        actTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        card.addView(actTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 8));

        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);

        TextView toggleBtn = new TextView(ctx);
        toggleBtn.setText(r.enabled ? "Duraklat" : "Etkinleştir");
        toggleBtn.setTypeface(AndroidUtilities.bold());
        toggleBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        toggleBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        toggleBtn.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(5), AndroidUtilities.dp(14), AndroidUtilities.dp(5));
        toggleBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ArrayList<AutoRule> all = loadRules();
                for (int i = 0; i < all.size(); i++) {
                    if (r.id.equals(all.get(i).id)) all.get(i).enabled = !all.get(i).enabled;
                }
                saveRules(all);
                reloadList();
            }
        });
        row.addView(toggleBtn);

        TextView delBtn = new TextView(ctx);
        delBtn.setText("Sil");
        delBtn.setTypeface(AndroidUtilities.bold());
        delBtn.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        delBtn.setTextColor(Theme.getColor(Theme.key_text_RedBold));
        delBtn.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(5), AndroidUtilities.dp(8), AndroidUtilities.dp(5));
        delBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                ArrayList<AutoRule> all = loadRules();
                for (int i = all.size() - 1; i >= 0; i--) {
                    if (r.id.equals(all.get(i).id)) all.remove(i);
                }
                saveRules(all);
                reloadList();
            }
        });
        row.addView(delBtn);

        card.addView(row);
        wrap.addView(card);
        return wrap;
    }

    private void showCreateRuleWizard() {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        new AlertDialog.Builder(ctx)
                .setTitle("1/2 — Koşul Seç (EĞER...)")
                .setItems(CONDITION_NAMES, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, final int condIdx) {
                        new AlertDialog.Builder(ctx)
                                .setTitle("2/2 — Eylem Seç (O ZAMAN...)")
                                .setItems(ACTION_NAMES, new DialogInterface.OnClickListener() {
                                    @Override
                                    public void onClick(DialogInterface d2, int actIdx) {
                                        ArrayList<AutoRule> all = loadRules();
                                        AutoRule r = new AutoRule();
                                        r.id = UUID.randomUUID().toString();
                                        r.condIdx = condIdx;
                                        r.actionIdx = actIdx;
                                        r.enabled = true;
                                        all.add(0, r);
                                        saveRules(all);
                                        Settings.setAutomationEnabled(true);
                                        reloadList();
                                        BulletinFactory.of(AutomationRulesFragment.this).createSimpleBulletin(
                                                R.drawable.msg_fave, "Kural eklendi ve motor aktifleştirildi").show();
                                    }
                                }).show();
                    }
                }).show();
    }

    private void showImportJsonSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText("JSON Otomasyon Kurallarını İçe Aktar");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText et = new EditText(ctx);
        et.setHint("JSON kural metnini yapıştır...");
        et.setMinLines(3);
        et.setMaxLines(7);
        et.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        et.setHintTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteHintText));
        et.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(10), AndroidUtilities.dp(12), AndroidUtilities.dp(10));
        GradientDrawable ibg = new GradientDrawable();
        ibg.setCornerRadius(AndroidUtilities.dp(12));
        ibg.setStroke(Math.max(1, AndroidUtilities.dp(1)), Theme.getColor(Theme.key_divider));
        ibg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        et.setBackground(ibg);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView saveBtn = new TextView(ctx);
        saveBtn.setText("İçe Aktar");
        saveBtn.setGravity(Gravity.CENTER);
        saveBtn.setTypeface(AndroidUtilities.bold());
        saveBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        saveBtn.setBackground(sbg);
        saveBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                try {
                    String raw = et.getText().toString().trim();
                    JSONArray arr = raw.startsWith("{") ? new JSONObject(raw).getJSONArray("rules") : new JSONArray(raw);
                    ArrayList<AutoRule> existing = loadRules();
                    int added = 0;
                    for (int i = 0; i < arr.length() && existing.size() < 64; i++) {
                        JSONObject o = arr.optJSONObject(i);
                        if (o == null) continue;
                        AutoRule r = new AutoRule();
                        r.id = UUID.randomUUID().toString();
                        r.condIdx = Math.max(0, Math.min(CONDITION_NAMES.length - 1, o.optInt("cond", 0)));
                        r.actionIdx = Math.max(0, Math.min(ACTION_NAMES.length - 1, o.optInt("act", 0)));
                        r.enabled = o.optBoolean("en", true);
                        existing.add(r);
                        added++;
                    }
                    saveRules(existing);
                    if (ref[0] != null) ref[0].dismiss();
                    reloadList();
                    BulletinFactory.of(AutomationRulesFragment.this).createSimpleBulletin(R.drawable.msg_archive,
                            added + " kural içe aktarıldı").show();
                } catch (Throwable t) {
                    BulletinFactory.of(AutomationRulesFragment.this).createSimpleBulletin(R.drawable.msg_info, "Geçersiz JSON").show();
                }
            }
        });
        root.addView(saveBtn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        Context ctx = getParentActivity();
        if (item.id == ID_MASTER_TOGGLE) {
            Settings.setAutomationEnabled(!Settings.getAutomationEnabled());
            reloadList();
        } else if (item.id == ID_ADD_RULE) {
            showCreateRuleWizard();
        } else if (item.id == ID_RUN_NOW && ctx != null) {
            boolean prevMaster = Settings.getAutomationEnabled();
            Settings.setAutomationEnabled(true);
            int hits = evaluateAllIfDue(ctx, currentAccount, true);
            if (!prevMaster) Settings.setAutomationEnabled(false);
            reloadList();
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_speed,
                    hits > 0 ? (hits + " kural eşleşip uygulandı") : "Şu an tetiklenen yeni kural yok").show();
        } else if (item.id == ID_EXPORT_JSON) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("app", "TEStgram");
                obj.put("type", "automation_rules_v1");
                obj.put("rules", new JSONArray(Settings.getAutomationRulesJson()));
                if (AndroidUtilities.addToClipboard(obj.toString(2))) {
                    BulletinFactory.of(this).createCopyBulletin("Otomasyon kuralları kopyalandı").show();
                }
            } catch (Throwable ignored) {}
        } else if (item.id == ID_IMPORT_JSON) {
            showImportJsonSheet();
        } else if (item.id == ID_VIEW_LOG && ctx != null) {
            StringBuilder sb = new StringBuilder();
            try {
                JSONArray arr = new JSONArray(Settings.getAutomationLogJson());
                for (int i = 0; i < arr.length(); i++) {
                    sb.append("• ").append(arr.getString(i)).append("\n");
                }
            } catch (Throwable ignored) {}
            new AlertDialog.Builder(ctx)
                    .setTitle("Yerel Otomasyon Günlüğü")
                    .setMessage(sb.length() > 0 ? sb.toString().trim() : "Henüz tetiklenen kural kaydı yok.")
                    .setPositiveButton("Tamam", null)
                    .setNeutralButton("Temizle", new AlertDialog.OnButtonClickListener() {
                        @Override
                        public void onClick(AlertDialog dialog, int which) {
                            Settings.setAutomationLogJson("[]");
                        }
                    }).show();
        }
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
