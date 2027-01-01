package ni.shikatu.re_extera.ui;

import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Build;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import ni.shikatu.re_extera.settings.Settings;
import ni.shikatu.re_extera.settings.newui.BasePreferencesActivityExtended;
import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.messenger.browser.Browser;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.BottomSheet;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.LayoutHelper;
import org.telegram.ui.Components.UItem;
import org.telegram.ui.Components.UniversalAdapter;
import org.telegram.ui.LaunchActivity;

/**
 * Human-in-the-Loop Multi-Account Daily Routine & Task Manager (13.2.2.44).
 *  - Per-account or all-accounts daily bot / Mini App / chat checklist with countdown timers.
 *  - Full JSON export & import (shareable across devices).
 *  - One-tap "Open Target" + manual "Mark Done" + "Jump to Next Account/Task" workflow.
 *  - Optional lightweight in-app floating capsule (no SYSTEM_ALERT_WINDOW permission needed).
 *  - Strictly user-initiated: zero background auto-tapping, zero anti-bot/CAPTCHA bypass.
 * Zero raw Unicode emojis, 100% Telegram Theme.key_* UI.
 */
public class RoutineHubFragment extends BasePreferencesActivityExtended {
    private static final int ID_HERO = 1;
    private static final int ID_NEXT_DUE = 2;
    private static final int ID_ADD_ROUTINE = 3;
    private static final int ID_OVERLAY_TOGGLE = 4;
    private static final int ID_MINIAPP_OVERLAY_TOGGLE = 8;
    private static final int ID_JSON_EXPORT = 5;
    private static final int ID_JSON_IMPORT = 6;
    private static final int ID_RESET_TODAY = 7;
    private static final int ID_ITEM_BASE = 200;

    private static final int[] INTERVAL_HOURS = {12, 24, 48, 168};
    private static final String[] INTERVAL_LABELS = {
            "12 Saatte Bir",
            "24 Saatte Bir (Günlük)",
            "48 Saatte Bir (2 Günde Bir)",
            "Haftalık (7 Günde Bir)"
    };

    public static final class RoutineItem {
        public String id;
        public String title;
        public String target; // @username or https://t.me/...
        public int account;   // -1 = All active accounts, >=0 = specific account index
        public int intervalHours;
        public String note;
        public ArrayList<String> steps = new ArrayList<>();
        public JSONObject doneMap; // key = String.valueOf(accIdx), val = lastDoneMs

        public boolean isApplicableTo(int accIdx) {
            return account == -1 || account == accIdx;
        }

        public long getLastDoneMs(int accIdx) {
            if (doneMap == null) return 0L;
            return doneMap.optLong(String.valueOf(accIdx), 0L);
        }

        public long getRemainingMs(int accIdx, long nowMs) {
            long last = getLastDoneMs(accIdx);
            if (last <= 0L) return 0L;
            long periodMs = Math.max(1, intervalHours) * 3600_000L;
            long dueAt = last + periodMs;
            return Math.max(0L, dueAt - nowMs);
        }

        public boolean isDue(int accIdx, long nowMs) {
            return isApplicableTo(accIdx) && getRemainingMs(accIdx, nowMs) <= 0L;
        }
    }

    public static final class DueTaskRef {
        public final RoutineItem item;
        public final int accountIndex;
        public final int totalDue;

        public DueTaskRef(RoutineItem item, int accountIndex, int totalDue) {
            this.item = item;
            this.accountIndex = accountIndex;
            this.totalDue = totalDue;
        }
    }

    @Override
    public String getTitle() {
        return "Çoklu Hesap Günlük Rutinler";
    }

    @Override
    public void onResume() {
        super.onResume();
        reloadList();
    }

    public static ArrayList<RoutineItem> loadRoutines() {
        ArrayList<RoutineItem> list = new ArrayList<>();
        try {
            String raw = Settings.getDailyRoutinesJson();
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length() && i < 120; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                RoutineItem r = new RoutineItem();
                r.id = o.optString("id", UUID.randomUUID().toString());
                r.title = o.optString("title", "").trim();
                r.target = o.optString("target", "").trim();
                r.account = o.optInt("account", -1);
                r.intervalHours = Math.max(1, o.optInt("intervalHours", 24));
                r.note = o.optString("note", "").trim();
                r.steps = new ArrayList<>();
                JSONArray sa = o.optJSONArray("steps");
                if (sa != null) {
                    for (int s = 0; s < sa.length() && s < 20; s++) {
                        String st = sa.optString(s, "").trim();
                        if (!st.isEmpty()) r.steps.add(st);
                    }
                }
                r.doneMap = o.optJSONObject("doneMap");
                if (r.doneMap == null) r.doneMap = new JSONObject();
                if (!r.title.isEmpty() && !r.target.isEmpty()) {
                    list.add(r);
                }
            }
        } catch (Throwable ignored) {}
        return list;
    }

    public static void saveRoutines(ArrayList<RoutineItem> list) {
        try {
            JSONArray arr = new JSONArray();
            for (int i = 0; i < list.size() && i < 120; i++) {
                RoutineItem r = list.get(i);
                JSONObject o = new JSONObject();
                o.put("id", r.id != null ? r.id : UUID.randomUUID().toString());
                o.put("title", r.title);
                o.put("target", r.target);
                o.put("account", r.account);
                o.put("intervalHours", Math.max(1, r.intervalHours));
                o.put("note", r.note != null ? r.note : "");
                JSONArray sa = new JSONArray();
                if (r.steps != null) {
                    for (int s = 0; s < r.steps.size() && s < 20; s++) sa.put(r.steps.get(s));
                }
                o.put("steps", sa);
                o.put("doneMap", r.doneMap != null ? r.doneMap : new JSONObject());
                arr.put(o);
            }
            Settings.setDailyRoutinesJson(arr.toString());
        } catch (Throwable ignored) {}
    }

    public static ArrayList<Integer> getActiveAccountIndices() {
        ArrayList<Integer> res = new ArrayList<>();
        for (int i = 0; i < UserConfig.MAX_ACCOUNT_COUNT; i++) {
            try {
                if (UserConfig.getInstance(i).isClientActivated()) {
                    res.add(i);
                }
            } catch (Throwable ignored) {}
        }
        if (res.isEmpty()) res.add(UserConfig.selectedAccount);
        return res;
    }

    public static String getAccountLabel(int accIdx) {
        if (accIdx == -1) return "Tüm Aktif Hesaplar";
        try {
            TLRPC.User u = UserConfig.getInstance(accIdx).getCurrentUser();
            if (u != null) {
                String name = u.first_name != null ? u.first_name.trim() : "";
                if (!name.isEmpty()) return "Hesap #" + (accIdx + 1) + " (" + name + ")";
            }
        } catch (Throwable ignored) {}
        return "Hesap #" + (accIdx + 1);
    }

    /** Finds the next due routine, prioritizing the current active account first. */
    public static DueTaskRef findNextDueTask(int currentAccount) {
        ArrayList<RoutineItem> items = loadRoutines();
        if (items.isEmpty()) return null;
        ArrayList<Integer> accounts = getActiveAccountIndices();
        long now = System.currentTimeMillis();

        int totalDue = 0;
        RoutineItem curAccPick = null;
        RoutineItem otherAccPick = null;
        int otherAccIdx = currentAccount;

        for (int i = 0; i < items.size(); i++) {
            RoutineItem r = items.get(i);
            for (int j = 0; j < accounts.size(); j++) {
                int acc = accounts.get(j);
                if (r.isDue(acc, now)) {
                    totalDue++;
                    if (acc == currentAccount && curAccPick == null) {
                        curAccPick = r;
                    } else if (acc != currentAccount && otherAccPick == null) {
                        otherAccPick = r;
                        otherAccIdx = acc;
                    }
                }
            }
        }
        if (curAccPick != null) return new DueTaskRef(curAccPick, currentAccount, totalDue);
        if (otherAccPick != null) return new DueTaskRef(otherAccPick, otherAccIdx, totalDue);
        return null;
    }

    public static void markRoutineDone(String routineId, int accIdx, boolean done) {
        ArrayList<RoutineItem> list = loadRoutines();
        for (int i = 0; i < list.size(); i++) {
            RoutineItem r = list.get(i);
            if (routineId != null && routineId.equals(r.id)) {
                if (r.doneMap == null) r.doneMap = new JSONObject();
                try {
                    if (done) r.doneMap.put(String.valueOf(accIdx), System.currentTimeMillis());
                    else r.doneMap.remove(String.valueOf(accIdx));
                } catch (Throwable ignored) {}
                break;
            }
        }
        saveRoutines(list);
    }

    /**
     * Opens the target @bot or https://t.me/... link for the user to complete manually.
     * If assigned to a different account, switches to that account cleanly on user click.
     */
    public static void openRoutineTarget(BaseFragment fragment, RoutineItem item, int targetAccount) {
        if (fragment == null || item == null || item.target == null) return;
        Context ctx = fragment.getParentActivity();
        if (ctx == null) return;

        if (targetAccount >= 0 && targetAccount != fragment.getCurrentAccount() && ctx instanceof LaunchActivity) {
            try {
                ((LaunchActivity) ctx).switchToAccount(targetAccount, true);
                BulletinFactory.of(fragment).createSimpleBulletin(
                        R.drawable.msg_contacts,
                        getAccountLabel(targetAccount) + " hesabına geçildi; hedefi tekrar açabilirsin."
                ).show();
                return;
            } catch (Throwable ignored) {}
        }

        String t = item.target.trim();
        if (t.startsWith("http://") || t.startsWith("https://") || t.startsWith("tg://")) {
            Browser.openUrl(ctx, t);
            return;
        }
        if (t.startsWith("t.me/")) {
            Browser.openUrl(ctx, "https://" + t);
            return;
        }
        String uname = t.startsWith("@") ? t.substring(1) : t;
        int slash = uname.indexOf('/');
        if (slash > 0) {
            Browser.openUrl(ctx, "https://t.me/" + uname);
        } else {
            MessagesController.getInstance(fragment.getCurrentAccount()).openByUserName(uname, fragment, 1);
        }
    }

    public static String formatRemaining(long remMs) {
        if (remMs <= 0L) return "Hazır";
        long mins = (remMs + 59_999L) / 60_000L;
        long hrs = mins / 60L;
        long remM = mins % 60L;
        if (hrs > 0) return hrs + "sa " + remM + "dk kaldı";
        return remM + "dk kaldı";
    }

    @Override
    public void fillItems(ArrayList<UItem> items, UniversalAdapter adapter) {
        items.clear();
        Context ctx = getParentActivity() != null ? getParentActivity() : getContext();
        ArrayList<RoutineItem> routines = loadRoutines();
        DueTaskRef nextDue = findNextDueTask(currentAccount);
        int pendingCount = nextDue != null ? nextDue.totalDue : 0;

        if (ctx != null) {
            items.add(UItem.asCustom(ID_HERO, StgramDrawables.createHeroBanner(
                    ctx,
                    StgramDrawables.ICON_BOLT,
                    "Çoklu Hesap Günlük Rutinler",
                    "Kayıtlı Görev: " + routines.size() + " · Bekleyen: " + pendingCount
                            + " · Aktif Hesap: " + getAccountLabel(currentAccount),
                    pendingCount > 0 ? (pendingCount + " BEKLİYOR") : "TAMAMLANDI",
                    0,
                    0
            )).setTransparent(true));
        }

        items.add(UItem.asHeader("Hızlı Akış ve Kontrol"));
        if (nextDue != null) {
            items.add(UItem.asButton(
                    ID_NEXT_DUE,
                    R.drawable.msg_fave,
                    "Sıradaki Görevi Aç: " + nextDue.item.title,
                    getAccountLabel(nextDue.accountIndex) + " · " + nextDue.item.target
            ));
        }
        items.add(UItem.asButton(ID_ADD_ROUTINE, R.drawable.msg_add, "Yeni Rutin Görevi Ekle", "@bot veya t.me bağlantısı"));
        items.add(UItem.asCheck(ID_OVERLAY_TOGGLE, "Sohbet İçi Hafif Yüzen Rutin Kapsülü").setChecked(Settings.getRoutineOverlayEnabled()));
        boolean sysOverlayOn = RoutineOverlayService.isRunning();
        items.add(UItem.asButton(
                ID_MINIAPP_OVERLAY_TOGGLE,
                R.drawable.msg_openprofile,
                sysOverlayOn ? "Mini App Üstü Kapsülü Kapat" : "Mini App Üstü Elle Kontrollü Kapsülü Aç",
                sysOverlayOn ? "Çalışıyor" : (RoutineOverlayService.canDrawOverlays(ctx) ? "Hazır" : "İzin Gerekli")
        ));
        items.add(UItem.asShadow("Mini App açıkken üstte kalan sürüklenebilir kontrol kartı: kendi adım listeni, sayacını ve sıradaki göreve/hesaba geçişi tek dokunuşla yönetir. Otomatik tıklama veya dokunma kaydı içermez."));

        items.add(UItem.asHeader("Kayıtlı Rutinler (" + routines.size() + ")"));
        if (routines.isEmpty()) {
            items.add(UItem.asShadow("Henüz kayıtlı günlük rutinin yok. \"Yeni Rutin Görevi Ekle\" ile @bot veya Mini App kısayollarını ekleyebilir, JSON ile başka cihazlara aktarabilirsin."));
        } else if (ctx != null) {
            long now = System.currentTimeMillis();
            for (int i = 0; i < routines.size(); i++) {
                items.add(UItem.asCustom(ID_ITEM_BASE + i, buildRoutineCard(ctx, routines.get(i), now)).setTransparent(true));
            }
        }

        items.add(UItem.asHeader("JSON Yedekleme ve Sıfırlama"));
        items.add(UItem.asButton(ID_JSON_EXPORT, R.drawable.msg_copy, "Rutin Listesini JSON Olarak Kopyala"));
        items.add(UItem.asButton(ID_JSON_IMPORT, R.drawable.msg_archive, "JSON Rutin Listesi İçe Aktar"));
        items.add(UItem.asButton(ID_RESET_TODAY, R.drawable.msg_reset, "Tüm Tamamlanma Sayaçlarını Sıfırla"));
        items.add(UItem.asShadow("Rutin listen tamamen cihazında yerel saklanır ve JSON metni olarak kolayca paylaşılıp yedeklenebilir."));
    }

    private View buildRoutineCard(Context ctx, final RoutineItem item, long now) {
        LinearLayout wrap = new LinearLayout(ctx);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(AndroidUtilities.dp(12), AndroidUtilities.dp(4), AndroidUtilities.dp(12), AndroidUtilities.dp(4));

        LinearLayout card = new LinearLayout(ctx);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(AndroidUtilities.dp(14), AndroidUtilities.dp(12), AndroidUtilities.dp(14), AndroidUtilities.dp(10));

        final int targetAcc = item.account == -1 ? currentAccount : item.account;
        final long remMs = item.getRemainingMs(targetAcc, now);
        final boolean isDue = remMs <= 0L;

        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(15));
        bg.setColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        bg.setStroke(Math.max(1, AndroidUtilities.dp(isDue ? 1.4f : 0.8f)),
                isDue ? Theme.getColor(Theme.key_featuredStickers_addButton) : Theme.getColor(Theme.key_divider));
        card.setBackground(bg);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);

        TextView titleTv = new TextView(ctx);
        titleTv.setText(item.title);
        titleTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15f);
        titleTv.setTypeface(AndroidUtilities.bold());
        titleTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        top.addView(titleTv, LayoutHelper.createLinear(0, -2, 1f));

        TextView badge = new TextView(ctx);
        badge.setText(isDue ? "HAZIR" : formatRemaining(remMs));
        badge.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 10.5f);
        badge.setTypeface(AndroidUtilities.bold());
        badge.setPadding(AndroidUtilities.dp(9), AndroidUtilities.dp(3.5f), AndroidUtilities.dp(9), AndroidUtilities.dp(3.5f));
        GradientDrawable bbg = new GradientDrawable();
        bbg.setCornerRadius(AndroidUtilities.dp(9));
        if (isDue) {
            bbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
            badge.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        } else {
            bbg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.14f));
            badge.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
        }
        badge.setBackground(bbg);
        top.addView(badge, LayoutHelper.createLinear(-2, -2, 0, 8, 0, 0, 0));
        card.addView(top);

        TextView metaTv = new TextView(ctx);
        metaTv.setText(item.target + "  ·  " + getAccountLabel(item.account) + "  ·  " + item.intervalHours + "sa");
        metaTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        metaTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlueText));
        card.addView(metaTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 0));

        if (item.note != null && !item.note.isEmpty()) {
            TextView noteTv = new TextView(ctx);
            noteTv.setText("Not: " + item.note);
            noteTv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
            noteTv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText));
            card.addView(noteTv, LayoutHelper.createLinear(-1, -2, 0, 0, 3, 0, 0));
        }

        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);

        TextView openBtn = makeInlineBtn(ctx, "Hedefi Aç", true);
        openBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openRoutineTarget(RoutineHubFragment.this, item, targetAcc);
            }
        });
        actions.addView(openBtn, LayoutHelper.createLinear(0, -2, 1f, 0, 0, 4, 0));

        TextView doneBtn = makeInlineBtn(ctx, isDue ? "Tamamlandı" : "Tekrar Aç", false);
        doneBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                markRoutineDone(item.id, targetAcc, isDue);
                try { v.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP); } catch (Throwable ignored) {}
                reloadList();
            }
        });
        actions.addView(doneBtn, LayoutHelper.createLinear(0, -2, 1f, 4, 0, 4, 0));

        TextView moreBtn = makeInlineBtn(ctx, "Düzenle", false);
        moreBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAddOrEditRoutineSheet(item);
            }
        });
        actions.addView(moreBtn, LayoutHelper.createLinear(0, -2, 0.8f, 4, 0, 0, 0));

        card.addView(actions, LayoutHelper.createLinear(-1, -2, 0, 0, 9, 0, 0));
        wrap.addView(card);
        return wrap;
    }

    private TextView makeInlineBtn(Context ctx, String label, boolean primary) {
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setGravity(Gravity.CENTER);
        tv.setSingleLine(true);
        tv.setTypeface(AndroidUtilities.bold());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12f);
        tv.setPadding(AndroidUtilities.dp(8), AndroidUtilities.dp(8), AndroidUtilities.dp(8), AndroidUtilities.dp(8));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(AndroidUtilities.dp(10));
        if (primary) {
            bg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_featuredStickers_addButton), 0.14f));
            tv.setTextColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        } else {
            bg.setColor(Theme.multAlpha(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText), 0.10f));
            tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        }
        tv.setBackground(bg);
        return tv;
    }

    private void showAddOrEditRoutineSheet(final RoutineItem existing) {
        final Context ctx = getParentActivity();
        if (ctx == null) return;
        final BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        ScrollView scroll = new ScrollView(ctx);
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText(existing == null ? "Yeni Günlük Rutin Ekle" : "Rutin Görevini Düzenle");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 17f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final EditText titleEt = createStyledInput(ctx, "Görev Adı (Örn: Günlük Kontrol)", existing != null ? existing.title : "");
        root.addView(titleEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText targetEt = createStyledInput(ctx, "Bot veya Link (Örn: @stgramua veya t.me/bot/app)", existing != null ? existing.target : "");
        root.addView(targetEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final EditText noteEt = createStyledInput(ctx, "Kısa Hatırlatma Notu (İsteğe Bağlı)", existing != null ? existing.note : "");
        root.addView(noteEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        StringBuilder stepsJoined = new StringBuilder();
        if (existing != null && existing.steps != null) {
            for (int i = 0; i < existing.steps.size(); i++) {
                if (i > 0) stepsJoined.append("\n");
                stepsJoined.append(existing.steps.get(i));
            }
        }
        final EditText stepsEt = createStyledInput(ctx, "Kontrol Adımları (her satıra bir adım, isteğe bağlı)", stepsJoined.toString());
        stepsEt.setSingleLine(false);
        stepsEt.setMinLines(2);
        stepsEt.setMaxLines(5);
        root.addView(stepsEt, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 10));

        final int[] pickedAccount = {existing != null ? existing.account : -1};
        final int[] pickedInterval = {existing != null ? existing.intervalHours : 24};

        final TextView accBtn = makeInlineBtn(ctx, "Hesap: " + getAccountLabel(pickedAccount[0]), false);
        accBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                final ArrayList<Integer> accs = getActiveAccountIndices();
                CharSequence[] opts = new CharSequence[accs.size() + 1];
                opts[0] = "Tüm Aktif Hesaplar (" + accs.size() + " hesap)";
                for (int i = 0; i < accs.size(); i++) opts[i + 1] = getAccountLabel(accs.get(i));
                new AlertDialog.Builder(ctx)
                        .setTitle("Hangi Hesap İçin?")
                        .setItems(opts, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                pickedAccount[0] = (w == 0) ? -1 : accs.get(w - 1);
                                accBtn.setText("Hesap: " + getAccountLabel(pickedAccount[0]));
                            }
                        }).show();
            }
        });
        root.addView(accBtn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 8));

        final TextView intBtn = makeInlineBtn(ctx, "Tekrar Periyodu: " + pickedInterval[0] + " saat", false);
        intBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                new AlertDialog.Builder(ctx)
                        .setTitle("Tekrar Aralığı Seç")
                        .setItems(INTERVAL_LABELS, new DialogInterface.OnClickListener() {
                            @Override
                            public void onClick(DialogInterface d, int w) {
                                pickedInterval[0] = INTERVAL_HOURS[w];
                                intBtn.setText("Tekrar Periyodu: " + INTERVAL_LABELS[w]);
                            }
                        }).show();
            }
        });
        root.addView(intBtn, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        LinearLayout btnRow = new LinearLayout(ctx);
        btnRow.setOrientation(LinearLayout.HORIZONTAL);

        if (existing != null) {
            TextView delBtn = new TextView(ctx);
            delBtn.setText("Sil");
            delBtn.setGravity(Gravity.CENTER);
            delBtn.setTypeface(AndroidUtilities.bold());
            delBtn.setTextColor(Theme.getColor(Theme.key_text_RedBold));
            delBtn.setBackground(Theme.createRadSelectorDrawable(Theme.getColor(Theme.key_listSelector), 12, 12));
            delBtn.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    ArrayList<RoutineItem> all = loadRoutines();
                    for (int i = all.size() - 1; i >= 0; i--) {
                        if (existing.id.equals(all.get(i).id)) all.remove(i);
                    }
                    saveRoutines(all);
                    if (ref[0] != null) ref[0].dismiss();
                    reloadList();
                }
            });
            btnRow.addView(delBtn, LayoutHelper.createLinear(0, 44, 0.7f, 0, 0, 6, 0));
        }

        TextView saveBtn = new TextView(ctx);
        saveBtn.setText("Kaydet");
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
                String title = titleEt.getText().toString().trim();
                String target = targetEt.getText().toString().trim();
                if (title.isEmpty() || target.isEmpty()) {
                    BulletinFactory.of(RoutineHubFragment.this).createSimpleBulletin(R.drawable.msg_info, "Görev adı ve hedef boş bırakılamaz").show();
                    return;
                }
                ArrayList<RoutineItem> all = loadRoutines();
                ArrayList<String> parsedSteps = new ArrayList<>();
                String[] sLines = stepsEt.getText().toString().split("\\r?\\n");
                for (int s = 0; s < sLines.length && parsedSteps.size() < 20; s++) {
                    String st = sLines[s].trim();
                    if (!st.isEmpty()) parsedSteps.add(st);
                }
                if (existing == null) {
                    RoutineItem r = new RoutineItem();
                    r.id = UUID.randomUUID().toString();
                    r.title = title;
                    r.target = target;
                    r.note = noteEt.getText().toString().trim();
                    r.steps = parsedSteps;
                    r.account = pickedAccount[0];
                    r.intervalHours = pickedInterval[0];
                    r.doneMap = new JSONObject();
                    all.add(0, r);
                } else {
                    for (int i = 0; i < all.size(); i++) {
                        if (existing.id.equals(all.get(i).id)) {
                            RoutineItem r = all.get(i);
                            r.title = title;
                            r.target = target;
                            r.note = noteEt.getText().toString().trim();
                            r.steps = parsedSteps;
                            r.account = pickedAccount[0];
                            r.intervalHours = pickedInterval[0];
                            break;
                        }
                    }
                }
                saveRoutines(all);
                RoutineOverlayService.refreshIfRunning(getParentActivity());
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
                BulletinFactory.of(RoutineHubFragment.this).createSimpleBulletin(R.drawable.msg_fave, "Rutin kaydedildi").show();
            }
        });
        btnRow.addView(saveBtn, LayoutHelper.createLinear(0, 44, 1.3f, 6, 0, 0, 0));

        root.addView(btnRow, LayoutHelper.createLinear(-1, -2));
        scroll.addView(root);
        builder.setCustomView(scroll);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private void showJsonImportSheet() {
        Context ctx = getParentActivity();
        if (ctx == null) return;
        BottomSheet.Builder builder = new BottomSheet.Builder(ctx, true, getResourceProvider());
        final BottomSheet[] ref = new BottomSheet[1];

        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(16), AndroidUtilities.dp(18));

        TextView head = new TextView(ctx);
        head.setText("JSON Rutin Listesi İçe Aktar");
        head.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16.5f);
        head.setTypeface(AndroidUtilities.bold());
        head.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        root.addView(head, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 6));

        final EditText et = createStyledInput(ctx, "TEStgram rutin JSON metnini buraya yapıştır...", "");
        et.setSingleLine(false);
        et.setMinLines(4);
        et.setMaxLines(8);
        root.addView(et, LayoutHelper.createLinear(-1, -2, 0, 0, 0, 0, 12));

        TextView impBtn = new TextView(ctx);
        impBtn.setText("Doğrula ve İçe Aktar");
        impBtn.setGravity(Gravity.CENTER);
        impBtn.setTypeface(AndroidUtilities.bold());
        impBtn.setTextColor(Theme.getColor(Theme.key_featuredStickers_buttonText));
        GradientDrawable sbg = new GradientDrawable();
        sbg.setCornerRadius(AndroidUtilities.dp(12));
        sbg.setColor(Theme.getColor(Theme.key_featuredStickers_addButton));
        impBtn.setBackground(sbg);
        impBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                int imported = importRoutinesJson(et.getText().toString().trim());
                if (imported < 0) {
                    BulletinFactory.of(RoutineHubFragment.this).createSimpleBulletin(R.drawable.msg_info, "Geçersiz JSON biçimi").show();
                    return;
                }
                if (ref[0] != null) ref[0].dismiss();
                reloadList();
                BulletinFactory.of(RoutineHubFragment.this).createSimpleBulletin(R.drawable.msg_archive,
                        imported + " rutin başarıyla içe aktarıldı").show();
            }
        });
        root.addView(impBtn, LayoutHelper.createLinear(-1, 44));
        builder.setCustomView(root);
        ref[0] = builder.create();
        showDialog(ref[0]);
    }

    private int importRoutinesJson(String raw) {
        try {
            if (raw == null || raw.isEmpty() || raw.length() > 200_000) return -1;
            JSONArray arr;
            if (raw.startsWith("{")) {
                JSONObject obj = new JSONObject(raw);
                arr = obj.optJSONArray("items");
                if (arr == null) return -1;
            } else {
                arr = new JSONArray(raw);
            }
            ArrayList<RoutineItem> existing = loadRoutines();
            int added = 0;
            for (int i = 0; i < arr.length() && existing.size() < 120; i++) {
                JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String title = o.optString("title", "").trim();
                String target = o.optString("target", "").trim();
                if (title.isEmpty() || target.isEmpty()) continue;
                RoutineItem r = new RoutineItem();
                r.id = UUID.randomUUID().toString();
                r.title = title;
                r.target = target;
                r.account = o.optInt("account", -1);
                r.intervalHours = Math.max(1, Math.min(720, o.optInt("intervalHours", 24)));
                r.note = o.optString("note", "").trim();
                r.steps = new ArrayList<>();
                JSONArray sa = o.optJSONArray("steps");
                if (sa != null) {
                    for (int s = 0; s < sa.length() && s < 20; s++) {
                        String st = sa.optString(s, "").trim();
                        if (!st.isEmpty()) r.steps.add(st);
                    }
                }
                r.doneMap = new JSONObject();
                existing.add(r);
                added++;
            }
            saveRoutines(existing);
            return added;
        } catch (Throwable t) {
            return -1;
        }
    }

    private EditText createStyledInput(Context ctx, String hint, String initial) {
        EditText et = new EditText(ctx);
        et.setHint(hint);
        et.setText(initial);
        et.setSingleLine(true);
        et.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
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

    @Override
    public void onClick(UItem item, View view, int position, float x, float y) {
        if (item.id == ID_NEXT_DUE) {
            DueTaskRef next = findNextDueTask(currentAccount);
            if (next != null) openRoutineTarget(this, next.item, next.accountIndex);
        } else if (item.id == ID_ADD_ROUTINE) {
            showAddOrEditRoutineSheet(null);
        } else if (item.id == ID_OVERLAY_TOGGLE) {
            Settings.setRoutineOverlayEnabled(!Settings.getRoutineOverlayEnabled());
            reloadList();
        } else if (item.id == ID_MINIAPP_OVERLAY_TOGGLE) {
            Context act = getParentActivity();
            if (act == null) return;
            if (RoutineOverlayService.isRunning()) {
                RoutineOverlayService.stopOverlay(act);
                reloadList();
                BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_info, "Mini App üstü rutin kapsülü kapatıldı").show();
            } else if (!RoutineOverlayService.canDrawOverlays(act)) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    try {
                        Intent perm = new Intent(
                                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                Uri.parse("package:" + act.getPackageName())
                        );
                        act.startActivity(perm);
                    } catch (Throwable ignored) {}
                }
                BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_info,
                        "Mini App üstünde göstermek için 'Diğer uygulamaların üzerinde göster' iznini açıp tekrar dokun").show();
            } else {
                RoutineOverlayService.startOverlay(act);
                reloadList();
                BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_fave,
                        "Rutin kapsülü açıldı (sürükle, dokunup genişlet)").show();
            }
        } else if (item.id == ID_JSON_EXPORT) {
            try {
                JSONObject wrap = new JSONObject();
                wrap.put("app", "TEStgram");
                wrap.put("type", "routines_v1");
                wrap.put("items", new JSONArray(Settings.getDailyRoutinesJson()));
                if (AndroidUtilities.addToClipboard(wrap.toString(2))) {
                    BulletinFactory.of(this).createCopyBulletin("Rutin JSON listesi panoya kopyalandı").show();
                }
            } catch (Throwable ignored) {}
        } else if (item.id == ID_JSON_IMPORT) {
            showJsonImportSheet();
        } else if (item.id == ID_RESET_TODAY) {
            ArrayList<RoutineItem> all = loadRoutines();
            for (int i = 0; i < all.size(); i++) all.get(i).doneMap = new JSONObject();
            saveRoutines(all);
            reloadList();
            BulletinFactory.of(this).createSimpleBulletin(R.drawable.msg_reset, "Tüm rutin sayaçları sıfırlandı").show();
        }
    }

    private void reloadList() {
        if (listView != null && listView.adapter != null) {
            listView.adapter.update(true);
        }
    }
}
